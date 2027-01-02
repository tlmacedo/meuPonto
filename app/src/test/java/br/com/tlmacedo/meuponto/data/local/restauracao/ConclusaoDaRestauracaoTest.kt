package br.com.tlmacedo.meuponto.data.local.restauracao

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.Operation
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.PartidaSimulada
import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.CONFERINDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import br.com.tlmacedo.meuponto.data.repository.PreferenciasRepositoryImpl
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.service.MigracaoManager
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularToleranciasPontosUseCase
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
import br.com.tlmacedo.meuponto.worker.ChamadoSyncWorker
import br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler
import br.com.tlmacedo.meuponto.worker.CloudSyncQueueWorker
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.google.common.util.concurrent.Futures
import io.mockk.Called
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/**
 * O que roda depois de o portão abrir (C-122, spec §7.6, plano Tarefa 4.1). Arquivos reais; o que grava no banco e nas
 * preferências é trocado, e cada chamada fica em [ordem]. O escopo não troca de thread: [ConclusaoDaRestauracao.iniciar]
 * volta com os passos feitos, ou parados onde o teste os segurou.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ConclusaoDaRestauracaoTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private lateinit var context: Application
    private lateinit var pastas: PastasRestauracao
    private lateinit var marcador: MarcadorExclusaoConta
    private val ordem = mutableListOf<String>()
    private val migracoes = mockk<MigracaoManager>()
    private val preferencias = mockk<PreferenciasRepositoryImpl>(relaxed = true)
    private val globais = mockk<PreferenciasGlobaisDataStore>(relaxed = true)
    private val syncDeChamados = mockk<ChamadoSyncRepository>()
    private val workManager = mockk<WorkManagerImpl>(relaxed = true)
    private val naoEnfileira = mutableSetOf<String>()
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        pastas = PastasRestauracao.de(context)
        marcador = MarcadorExclusaoConta(context)
        mockkStatic(WorkManagerImpl::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns workManager
        every { workManager.enqueueUniqueWork(any<String>(), any(), any<OneTimeWorkRequest>()) } answers {
            val nome = firstArg<String>()
            ordem += "$nome ${secondArg<ExistingWorkPolicy>()}"
            mockk<Operation> {
                every { result } returns
                    if (nome in naoEnfileira) Futures.immediateFailedFuture(IOException("de teste"))
                    else Futures.immediateFuture(Operation.SUCCESS)
            }
        }
        coEvery { preferencias.marcarOnboardingConcluido() } answers { ordem += ONBOARDING }
        coEvery { globais.limparReferenciasBackup() } answers { ordem += REFERENCIAS }
        coEvery { migracoes.desmarcarRecalculos() } answers { ordem += DESMARCAR }
        coEvery { migracoes.executarMigracoesPendentes() } answers { ordem += MIGRAR }
        every { syncDeChamados.habilitado } returns true
        comBackup(true)
    }

    @After
    fun encerrar() {
        escopo.cancel()
        unmockkStatic(WorkManagerImpl::class)
        PortaoDaPartida.redefinir()
    }

    private fun comBackup(ligado: Boolean) =
        every { globais.preferenciasGlobais } returns flowOf(PreferenciasGlobais(backupNuvemAtivo = ligado))

    private fun conclusao(disco: OperacoesDisco = DiscoDoSistema(), migracaoManager: MigracaoManager = migracoes) =
        ConclusaoDaRestauracao(
            context, migracaoManager, preferencias, globais, ChamadoSyncScheduler(context, syncDeChamados),
            CloudImageSyncScheduler(context, globais), marcador, disco
        )

    /** Um processo novo que encontrou [resultado]. */
    private fun partida(resultado: ResultadoDaPartida, disco: OperacoesDisco = DiscoDoSistema()): ConclusaoDaRestauracao {
        ordem.clear()
        PortaoDaPartida.decidir(resultado)
        return conclusao(disco).apply { iniciar(escopo) }
    }

    private fun cenario(estado: EstadoRestauracao, tipo: TipoPacote = TipoPacote.SO_BANCO, acoes: Set<AcaoAoConcluir> = acoesDe(tipo)) =
        CenarioRestauracao(temporaria.newFolder(), tipo, pastas = pastas).montar(estado).also {
            val lista = (lerListaDoPacote(pastas.lista(estado)) as LeituraDaLista.Lida).lista
            pastas.lista(estado).writeText(lista.copy(aoConcluir = acoes).comoTexto())
        }

    private fun acoesDe(tipo: TipoPacote) = AcaoAoConcluir.entries.filter { tipo == TipoPacote.SO_BANCO || !it.soBanco }.toSet()

    /** `aplicado/` como a aplicação deixa: `antigo/` com o estado de antes e o pacote já vazio. */
    private fun aplicado(acoes: Set<AcaoAoConcluir> = acoesDe(TipoPacote.SO_BANCO)) = cenario(APLICADO, acoes = acoes).also {
        File(pastas.antigo(APLICADO), "banco/meuponto.db").writeText("banco-antigo")
    }

    @Test
    fun `aplicado - apaga o antigo, age, migra e so entao enfileira`() {
        aplicado()
        val noDisco = mutableMapOf<String, Boolean>()
        coEvery { preferencias.marcarOnboardingConcluido() } answers {
            ordem += ONBOARDING
            noDisco["antigo"] = pastas.antigo(APLICADO).exists()
            noDisco["novo"] = pastas.novo(APLICADO).exists()
            noDisco["lista"] = pastas.lista(APLICADO).exists()
        }
        coEvery { migracoes.executarMigracoesPendentes() } answers {
            ordem += MIGRAR
            noDisco["lista depois das ações"] = pastas.lista(APLICADO).exists()
        }

        val conclusao = partida(ResultadoDaPartida.Aplicada)

        assertThat(ordem).containsExactlyElementsIn(listOf(ONBOARDING, REFERENCIAS, DESMARCAR, MIGRAR) + ENFILEIRADAS).inOrder()
        assertThat(noDisco).containsExactly("antigo", false, "novo", false, "lista", true, "lista depois das ações", false)
        // Continua até alguém ver o aviso, que não depende de tela na partida.
        assertThat(pastas.de(APLICADO).exists()).isTrue()
        assertThat(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida = true))

        conclusao.entendi()
        assertThat(pastas.trabalho.exists()).isFalse()
        assertThat(conclusao.aviso.value).isNull()
    }

    @Test
    fun `aplicado sem a lista nao refaz acao nenhuma`() {
        aplicado()
        check(pastas.lista(APLICADO).delete())
        partida(ResultadoDaPartida.Aplicada)
        assertThat(ordem).containsExactlyElementsIn(listOf(MIGRAR) + ENFILEIRADAS).inOrder()
    }

    /** O nome da pasta pode voltar no tempo numa queda de energia, e com ele `antigo/` seria o único estado inteiro. */
    @Test
    fun `sincronizacao recusada guarda o antigo para a proxima partida, e o resto roda`() {
        aplicado()
        val recusa = object : DiscoDoSistema() {
            override fun sincronizarPasta(pasta: File) = throw IOException("recusa de teste")
        }
        val antigo = retratoDe(pastas.antigo(APLICADO))
        val primeira = partida(ResultadoDaPartida.Aplicada, recusa)
        assertThat(retratoDe(pastas.antigo(APLICADO))).isEqualTo(antigo)
        assertThat(pastas.lista(APLICADO).exists()).isFalse()
        assertThat(ordem).containsExactlyElementsIn(listOf(ONBOARDING, REFERENCIAS, DESMARCAR, MIGRAR) + ENFILEIRADAS).inOrder()

        primeira.entendi()
        assertThat(primeira.aviso.value).isNull()
        assertThat(retratoDe(pastas.antigo(APLICADO))).isEqualTo(antigo)

        val segunda = partida(ResultadoDaPartida.Aplicada)
        assertThat(pastas.antigo(APLICADO).exists()).isFalse()
        segunda.entendi()
        assertThat(pastas.trabalho.exists()).isFalse()
    }

    @Test
    fun `limpeza que falha fecha o dialogo e fica para a proxima partida`() {
        aplicado()
        val naoApaga = object : DiscoDoSistema() {
            override fun apagarTudo(alvo: File) = if (alvo.name == APLICADO.pasta) false else super.apagarTudo(alvo)
        }
        val conclusao = partida(ResultadoDaPartida.Aplicada, naoApaga)
        conclusao.entendi()
        assertThat(conclusao.aviso.value).isNull()
        assertThat(pastas.de(APLICADO).exists()).isTrue()
        assertThat(partida(ResultadoDaPartida.Aplicada).aviso.value).isEqualTo(AvisoDaRestauracao(concluida = true))
    }

    @Test
    fun `acao que falha nao impede as outras, segura a lista e repete na proxima partida`() {
        aplicado()
        coEvery { preferencias.marcarOnboardingConcluido() } throws IOException("de teste")
        val primeira = partida(ResultadoDaPartida.Aplicada)
        assertThat(ordem).containsExactlyElementsIn(listOf(REFERENCIAS, DESMARCAR, MIGRAR) + ENFILEIRADAS).inOrder()
        primeira.entendi()
        assertThat(primeira.aviso.value).isNull()
        assertThat(pastas.lista(APLICADO).exists()).isTrue()

        coEvery { preferencias.marcarOnboardingConcluido() } answers { ordem += ONBOARDING }
        val segunda = partida(ResultadoDaPartida.Aplicada)
        assertThat(ordem).containsExactlyElementsIn(listOf(ONBOARDING, REFERENCIAS, DESMARCAR, MIGRAR) + ENFILEIRADAS).inOrder()
        segunda.entendi()
        assertThat(pastas.trabalho.exists()).isFalse()
    }

    /** P42: fica como está. Nada é refeito nem apagado sem a lista, e o aviso volta a cada abertura. */
    @Test
    fun `aplicado com a lista ilegivel - nenhuma acao roda, a pasta fica e o aviso volta a cada partida`() {
        comBancosReais(APLICADO)
        check(File(pastas.novo(APLICADO), "banco/meuponto.db").renameTo(pastas.banco.also { it.delete() }))
        pastas.lista(APLICADO).writeText("lixo")
        repeat(2) { vez ->
            val conclusao = partidaDeVerdade()
            assertWithMessage("partida $vez").that(ordem).containsExactlyElementsIn(listOf(MIGRAR) + ENFILEIRADAS).inOrder()
            assertThat(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida = true))
            conclusao.entendi()
            assertThat(conclusao.aviso.value).isNull()
            assertThat(pastas.lista(APLICADO).readText()).isEqualTo("lixo")
            // O estado anterior sai no passo 1, que não depende da lista.
            assertThat(listar(pastas.de(APLICADO))).containsExactly(pastas.lista(APLICADO))
            assertThat(BancosReais.empregos(pastas.banco)).containsExactly("Do backup")
        }
    }

    /** O processo morre com a pasta do estado pela metade: a partida seguinte abre, avisa de novo e termina de apagar. */
    @Test
    fun `queda no meio do apagar do Entendi - a partida seguinte avisa de novo e termina`() {
        for (estado in listOf(APLICADO, PREPARANDO)) {
            comBancosReais(estado)
            if (estado == APLICADO) check(File(pastas.novo(APLICADO), "banco/meuponto.db").renameTo(pastas.banco.also { it.delete() }))
            val emprego = if (estado == APLICADO) "Do backup" else "Atual"
            // Em `aplicado/` os passos já esvaziaram a pasta, e só falta ela mesma.
            val sobra = if (estado == APLICADO) emptyList() else listOf("novo")
            val morreNoMeio = object : DiscoDoSistema() {
                override fun apagarTudo(alvo: File): Boolean {
                    if (alvo != pastas.de(estado)) return super.apagarTudo(alvo)
                    listar(alvo).filter { it.name !in sobra }.forEach { check(super.apagarTudo(it)) }
                    throw IOException("queda de teste")
                }
            }
            val resultado = if (estado == APLICADO) ResultadoDaPartida.Aplicada else ResultadoDaPartida.NaoConcluida
            val primeira = partida(resultado, morreNoMeio)
            primeira.entendi()
            assertWithMessage("$estado").that(listar(pastas.de(estado)).map { it.name }).isEqualTo(sobra)

            val segunda = partidaDeVerdade()
            assertWithMessage("$estado").that(ordem).containsExactlyElementsIn(listOf(MIGRAR) + ENFILEIRADAS)
            assertWithMessage("$estado").that(segunda.aviso.value).isEqualTo(AvisoDaRestauracao(concluida = estado == APLICADO))
            segunda.entendi()
            assertWithMessage("$estado").that(pastas.trabalho.exists()).isFalse()
            assertWithMessage("$estado").that(BancosReais.empregos(pastas.banco)).containsExactly(emprego)
            pastas.banco.parentFile!!.deleteRecursively()
        }
    }

    @Test
    fun `migracao que falha nao impede os widgets nem a limpeza`() {
        aplicado()
        coEvery { migracoes.executarMigracoesPendentes() } throws IllegalStateException("de teste")
        val conclusao = partida(ResultadoDaPartida.Aplicada)
        assertThat(ordem).containsAtLeastElementsIn(ENFILEIRADAS)
        conclusao.entendi()
        assertThat(pastas.trabalho.exists()).isFalse()
    }

    /** O diálogo não se dispensa: o que quer que um passo lance, ele fecha, e o app não cai. */
    @Test
    fun `passo cancelado por dentro ou com erro grave nao prende o aviso`() {
        for (erro in listOf(CancellationException("de teste"), OutOfMemoryError("de teste"))) {
            aplicado()
            coEvery { globais.limparReferenciasBackup() } throws erro
            val conclusao = partida(ResultadoDaPartida.Aplicada)
            if (erro is CancellationException) assertThat(ordem).containsAtLeastElementsIn(listOf(MIGRAR) + ENFILEIRADAS)
            conclusao.entendi()
            assertWithMessage("$erro").that(conclusao.aviso.value).isNull()
            assertWithMessage("$erro").that(pastas.lista(APLICADO).exists()).isTrue()
            pastas.trabalho.deleteRecursively()
        }
    }

    @Test
    fun `preparando - nada da lista roda, e o pacote fica inteiro ate o Entendi`() {
        val c = cenario(PREPARANDO)
        val antes = c.retrato()

        val conclusao = partida(ResultadoDaPartida.NaoConcluida)

        assertThat(ordem).containsExactlyElementsIn(listOf(MIGRAR) + ENFILEIRADAS)
        assertThat(c.retrato()).isEqualTo(antes)
        assertThat(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida = false))

        conclusao.entendi()
        assertThat(conclusao.aviso.value).isNull()
        assertThat(c.retrato()).isEqualTo(antes.filterKeys { !it.startsWith("no_backup/restauracao_local") })
    }

    /** Os recálculos dela não são da restauração: o "Entendi" da T3 não espera por eles. */
    @Test
    fun `preparando - o Entendi nao espera as migracoes`() {
        cenario(PREPARANDO)
        coEvery { migracoes.executarMigracoesPendentes() } coAnswers { CompletableDeferred<Unit>().await() }
        val conclusao = partida(ResultadoDaPartida.NaoConcluida)
        conclusao.entendi()
        assertThat(conclusao.aviso.value).isNull()
        assertThat(pastas.trabalho.exists()).isFalse()
    }

    @Test
    fun `pasta vazia - sem aviso, e sai depois de enfileirar`() {
        check(pastas.trabalho.mkdirs())
        var haviaPasta: Boolean? = null
        coEvery { syncDeChamados.habilitado } answers { haviaPasta = pastas.trabalho.exists(); true }
        val conclusao = partida(ResultadoDaPartida.NadaAFazer)
        assertThat(ordem).containsExactlyElementsIn(listOf(MIGRAR) + ENFILEIRADAS)
        assertThat(haviaPasta).isTrue()
        assertThat(pastas.trabalho.exists()).isFalse()
        assertThat(conclusao.aviso.value).isNull()
    }

    @Test
    fun `a remocao da pasta vazia nunca atinge um preparo que comecou`() {
        check(pastas.trabalho.mkdirs())
        every { syncDeChamados.habilitado } answers { pastas.de(PREPARANDO).mkdirs(); true }
        partida(ResultadoDaPartida.NadaAFazer)
        assertThat(pastas.de(PREPARANDO).exists()).isTrue()
    }

    @Test
    fun `sem a pasta, so as migracoes de sempre`() {
        val conclusao = partida(ResultadoDaPartida.NadaAFazer)
        assertThat(ordem).containsExactly(MIGRAR)
        assertThat(conclusao.aviso.value).isNull()
        verify { workManager wasNot Called }
    }

    @Test
    fun `fila que nao pode rodar nao e trocada, e isso nao e falha`() {
        val casos = mapOf<String, Pair<() -> Unit, List<String>>>(
            "chamados desabilitados" to ({ every { syncDeChamados.habilitado } returns false; Unit } to listOf(WIDGETS, FOTOS)),
            "sem backup" to ({ every { syncDeChamados.habilitado } returns true; comBackup(false); Unit } to listOf(WIDGETS, CHAMADOS)),
            "exclusão de conta pendente" to ({ comBackup(true); marcador.marcarInicio() } to listOf(WIDGETS))
        )
        for ((nome, caso) in casos) {
            cenario(PREPARANDO)
            caso.first()
            val conclusao = partida(ResultadoDaPartida.NaoConcluida)
            assertWithMessage(nome).that(ordem - MIGRAR).isEqualTo(caso.second)
            conclusao.entendi()
            assertWithMessage(nome).that(pastas.trabalho.exists()).isFalse()
        }
    }

    /** Sem a pasta, a partida seguinte não teria motivo para enfileirar de novo. */
    @Test
    fun `se uma fila nao foi gravada a pasta fica, nos tres casos, e a partida seguinte repete`() {
        for (ruim in listOf(WidgetUpdateWorker.WORK_NAME, ChamadoSyncWorker.WORK_NAME, CloudSyncQueueWorker.WORK_NAME)) {
            val preparos = mapOf<ResultadoDaPartida, () -> Unit>(
                ResultadoDaPartida.Aplicada to { aplicado(); Unit },
                ResultadoDaPartida.NaoConcluida to { cenario(PREPARANDO); Unit },
                ResultadoDaPartida.NadaAFazer to { check(pastas.trabalho.mkdirs()) }
            )
            for ((resultado, preparar) in preparos) {
                preparar()
                naoEnfileira += ruim
                val primeira = partida(resultado)
                primeira.entendi()
                assertWithMessage("$ruim $resultado").that(ordem).containsAtLeastElementsIn(ENFILEIRADAS)
                assertWithMessage("$ruim $resultado").that(primeira.aviso.value).isNull()
                assertWithMessage("$ruim $resultado").that(pastas.trabalho.exists()).isTrue()

                naoEnfileira.clear()
                partida(resultado).entendi()
                assertWithMessage("$ruim $resultado").that(ordem).containsAtLeastElementsIn(ENFILEIRADAS)
                assertWithMessage("$ruim $resultado").that(pastas.trabalho.exists()).isFalse()
            }
        }
    }

    @Test
    fun `no uso normal as duas filas continuam em KEEP`() {
        ChamadoSyncScheduler(context, syncDeChamados).agendarSyncImediato()
        val fotos = CloudImageSyncScheduler(context, globais)
        fotos.enqueue(apenasWifi = true)
        runBlocking { fotos.enqueueIfAutomaticBackupEnabled() }
        assertThat(ordem).containsExactly(
            "${ChamadoSyncWorker.WORK_NAME} KEEP", "${CloudSyncQueueWorker.WORK_NAME} KEEP", "${CloudSyncQueueWorker.WORK_NAME} KEEP"
        )
    }

    /** P35: do toque até fechar, e o segundo toque não faz nada. Nada é apagado antes de os passos acabarem. */
    @Test
    fun `Concluindo fica ate os passos terminarem`() {
        for (resultado in listOf(ResultadoDaPartida.Aplicada, ResultadoDaPartida.NaoConcluida)) {
            val concluida = resultado == ResultadoDaPartida.Aplicada
            val estado = if (concluida) APLICADO else PREPARANDO
            if (concluida) aplicado() else cenario(PREPARANDO)
            val segura = CompletableDeferred<Unit>()
            every { globais.preferenciasGlobais } returns flow {
                segura.await()
                emit(PreferenciasGlobais(backupNuvemAtivo = true))
            }
            val conclusao = partida(resultado)
            assertThat(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida))
            repeat(2) {
                conclusao.entendi()
                assertThat(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida, concluindo = true))
            }
            assertThat(pastas.de(estado).exists()).isTrue()

            segura.complete(Unit)
            assertThat(conclusao.aviso.value).isNull()
            assertThat(pastas.trabalho.exists()).isFalse()
            // Toque atrasado, com o diálogo já fechado.
            conclusao.entendi()
            assertThat(conclusao.aviso.value).isNull()
        }
    }

    /** As marcas em disco são do [MigracaoManager] de verdade; o apelido do backup não pode ser trocado pelo do aparelho. */
    @Test
    fun `so com o banco, os recalculos rodam de novo e o apelido nao`() {
        val recalcular = mockk<RecalcularToleranciasPontosUseCase>()
        val notificacoes = mockk<ConfiguracaoNotificacaoEmpregoRepository>(relaxed = true)
        val usuarios = mockk<UsuarioDao>(relaxed = true)
        coEvery { recalcular(any()) } returns RecalcularToleranciasPontosUseCase.Resultado(0, 0, 0, emptyList())
        coEvery { preferencias.obterApelidoUsuario() } returns "Do aparelho"
        val reais = MigracaoManager(context, recalcular, preferencias, notificacoes, usuarios)
        runBlocking { reais.executarMigracoesPendentes() }

        fun rodar(resultado: ResultadoDaPartida) {
            clearMocks(recalcular, notificacoes, usuarios, answers = false)
            PortaoDaPartida.decidir(resultado)
            conclusao(migracaoManager = reais).iniciar(escopo)
            runBlocking { escopo.coroutineContext.job.children.forEach { it.join() } }
        }

        cenario(PREPARANDO)
        rodar(ResultadoDaPartida.NaoConcluida)
        coVerify(exactly = 0) { recalcular(any()) }
        coVerify(exactly = 0) { notificacoes.garantirParaEmpregosSemConfiguracao(any()) }
        // Uma marca faltando roda como em qualquer partida, e nenhuma outra é desfeita.
        runBlocking { reais.resetarMigracao("hora_considerada_20260604") }
        rodar(ResultadoDaPartida.NaoConcluida)
        coVerify(exactly = 1) { recalcular(any()) }
        coVerify(exactly = 0) { notificacoes.garantirParaEmpregosSemConfiguracao(any()) }
        pastas.trabalho.deleteRecursively()

        // Duas vezes, como depois de uma queda antes de apagar a lista: o resultado é o mesmo.
        repeat(2) {
            aplicado()
            rodar(ResultadoDaPartida.Aplicada)
            coVerify(exactly = 4) { recalcular(any()) }
            coVerify(exactly = 1) { notificacoes.garantirParaEmpregosSemConfiguracao(any()) }
            coVerify(exactly = 0) { usuarios.atualizarApelido(any(), any()) }
            pastas.trabalho.deleteRecursively()
        }

        rodar(ResultadoDaPartida.NadaAFazer)
        coVerify(exactly = 0) { recalcular(any()) }
    }

    // ---- da partida de verdade até o fim ----

    private fun partidaDeVerdade(): ConclusaoDaRestauracao {
        ordem.clear()
        PartidaSimulada(context).anexar()
        assertThat(PortaoDaPartida.aberto).isTrue()
        return conclusao().apply { iniciar(escopo) }
    }

    private fun comBancosReais(estado: EstadoRestauracao, app: Int = BuildConfig.VERSION_CODE) = CenarioRestauracao(
        raiz = temporaria.newFolder(),
        auxiliaresAntigos = emptyMap(),
        gravarBancoAntigo = { BancosReais.criar(context, it, "Atual") },
        gravarBancoNovo = { BancosReais.criar(context, it, "Do backup") },
        pastas = pastas
    ).montar(estado, app = app)

    /** Inclui o pacote recusado de `pronto/`: app atualizado entre o preparo e a abertura (P11). */
    @Test
    fun `preparando ou pacote recusado - o estado antigo nao muda um byte`() {
        for (estado in listOf(PREPARANDO, PRONTO)) {
            val c = comBancosReais(estado, app = if (estado == PRONTO) BuildConfig.VERSION_CODE - 1 else BuildConfig.VERSION_CODE)
            val pacote = retratoDe(pastas.de(estado))
            val resto = c.retrato().filterKeys { !it.startsWith("no_backup/restauracao_local/") }

            val conclusao = partidaDeVerdade()
            assertThat(ordem).containsExactlyElementsIn(listOf(MIGRAR) + ENFILEIRADAS)
            assertThat(retratoDe(pastas.de(PREPARANDO))).isEqualTo(pacote)
            assertThat(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida = false))

            conclusao.entendi()
            assertThat(c.retrato()).isEqualTo(resto - "no_backup/restauracao_local")
            assertThat(BancosReais.empregos(pastas.banco)).containsExactly("Atual")
            pastas.banco.parentFile!!.deleteRecursively()
        }
    }

    /** "Tentar de novo" que dá certo passa pelo passo 4, seja qual for o estado de onde a Parada saiu. */
    @Test
    fun `parada resolvida enfileira as tres, partindo de cada estado`() {
        for (estado in EstadoRestauracao.entries) {
            comBancosReais(estado)
            when (estado) {
                // A troca já terminou; em `aplicado/` a conferência também.
                CONFERINDO, APLICADO -> {
                    check(File(pastas.novo(estado), "banco/meuponto.db").copyTo(pastas.banco, overwrite = true).exists())
                    check(File(pastas.novo(estado), "banco/meuponto.db").delete())
                }
                PREPARANDO, PRONTO, APLICANDO -> Unit
            }
            // A Parada: a pasta não pode ser lida nesta partida.
            PartidaSimulada(context, semBackup = { throw IOException("de teste") }).anexar()
            assertWithMessage("$estado").that(PortaoDaPartida.aberto).isFalse()

            val conclusao = partidaDeVerdade()
            assertWithMessage("$estado").that(ordem).containsAtLeastElementsIn(ENFILEIRADAS)
            assertWithMessage("$estado").that(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida = estado != PREPARANDO))
            conclusao.entendi()
            assertWithMessage("$estado").that(pastas.trabalho.exists()).isFalse()
            pastas.banco.parentFile!!.deleteRecursively()
            pastas.arquivos.deleteRecursively()
        }
    }

    /** S20: as ações já foram feitas, a lista se foi, e uma queda de energia trouxe o nome anterior de volta. */
    @Test
    fun `conferindo sem a lista conclui e nao refaz acao nenhuma`() {
        comBancosReais(CONFERINDO)
        check(pastas.lista(CONFERINDO).delete())
        val conclusao = partidaDeVerdade()
        assertThat(ordem).containsExactlyElementsIn(listOf(MIGRAR) + ENFILEIRADAS).inOrder()
        assertThat(conclusao.aviso.value).isEqualTo(AvisoDaRestauracao(concluida = true))
    }

    private companion object {
        const val ONBOARDING = "marcarOnboardingConcluido"
        const val REFERENCIAS = "limparReferenciasBackup"
        const val DESMARCAR = "desmarcarRecalculos"
        const val MIGRAR = "executarMigracoesPendentes"
        val WIDGETS = "${WidgetUpdateWorker.WORK_NAME} REPLACE"
        val CHAMADOS = "${ChamadoSyncWorker.WORK_NAME} REPLACE"
        val FOTOS = "${CloudSyncQueueWorker.WORK_NAME} REPLACE"
        val ENFILEIRADAS = listOf(WIDGETS, CHAMADOS, FOTOS)
    }
}
