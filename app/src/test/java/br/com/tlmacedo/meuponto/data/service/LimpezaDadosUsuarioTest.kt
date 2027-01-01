package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Operation
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.wear.WearSyncService
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.common.util.concurrent.ListenableFuture
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.data.local.restauracao.DiscoDoSistema
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.ResultadoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.aplicarRestauracaoPendente
import br.com.tlmacedo.meuponto.data.local.restauracao.conferirBancoNovo
import br.com.tlmacedo.meuponto.data.local.restauracao.construtorDoBanco
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncConstants
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncServiceImpl
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import timber.log.Timber
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LimpezaDadosUsuarioTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferencias = mockk<PreferenciasRepository>(relaxed = true)
    private val globais = mockk<PreferenciasGlobaisDataStore>(relaxed = true)
    private val notificacoes = mockk<NotificacaoDiaRepository>(relaxed = true)
    private val tokens = mockk<SecureTokenStorage>(relaxed = true)
    private val chamados = mockk<ChamadoSyncPreferences>(relaxed = true)

    private val alarmes = mockk<LembreteAlarmScheduler>(relaxed = true)
    private val geofence = mockk<GeofenceManager> {
        every { pararMonitoramento() } returns Tasks.forResult(null)
    }
    private val relogio = mockk<WearSyncService>(relaxed = true)
    private val configuracoes = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    private val workManager = mockk<WorkManagerImpl>(relaxed = true) {
        every { cancelAllWork() } returns operacao(concluido())
        every { pruneWork() } returns operacao(concluido())
    }

    private val limpeza = LimpezaDadosUsuario(
        context, preferencias, globais, mockk(relaxed = true), notificacoes,
        tokens, chamados, alarmes, geofence, relogio, configuracoes
    )

    private fun limpezaComRelogio() = LimpezaDadosUsuario(
        context, preferencias, globais, mockk(relaxed = true), notificacoes,
        tokens, chamados, alarmes, geofence, WearSyncServiceImpl(context), configuracoes
    )

    /** Usa o [WearSyncServiceImpl] de produção; só o cliente do Google Play Services é simulado. */
    private inline fun comRelogioReal(bloco: (DataClient) -> Unit) {
        val dataClient = mockk<DataClient>()
        mockkStatic(Wearable::class)
        try {
            every { Wearable.getDataClient(any<Context>()) } returns dataClient
            bloco(dataClient)
        } finally {
            unmockkStatic(Wearable::class)
        }
    }

    private val logs = mutableListOf<String>()
    private val arvore = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            logs += message
        }
    }

    @Before
    fun preparar() {
        Timber.plant(arvore)
        mockkStatic(WorkManagerImpl::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns workManager
    }

    @After
    fun encerrar() {
        Timber.uproot(arvore)
        unmockkStatic(WorkManagerImpl::class)
    }

    private fun concluido(): ListenableFuture<Operation.State.SUCCESS> =
        com.google.common.util.concurrent.Futures.immediateFuture(Operation.SUCCESS)

    private fun operacao(futuro: ListenableFuture<Operation.State.SUCCESS>) =
        mockk<Operation> { every { result } returns futuro }

    @Test
    fun `falha ao cancelar tarefas e devolvida e os demais agendamentos ficam como estao`() = runBlocking {
        every { workManager.cancelAllWork() } throws IllegalStateException("sem work")

        assertThat(limpeza.cancelarAgendamentos()).containsExactly("agendamento.tarefas")
        verify(exactly = 0) { alarmes.cancelarTodos() }
    }

    @Test
    fun `falha na limpeza do historico de tarefas nao aborta a exclusao`() = runBlocking {
        every { workManager.pruneWork() } throws IllegalStateException("x")

        assertThat(limpeza.cancelarAgendamentos()).isEmpty()
        verify { alarmes.cancelarTodos() }
    }

    @Test
    fun `falha assincrona do geofence entra no resultado sem interromper os demais`() = runBlocking {
        every { geofence.pararMonitoramento() } returns Tasks.forException(IllegalStateException("gps"))

        assertThat(limpeza.cancelarAgendamentos()).containsExactly("agendamento.geofence")
        assertThat(logs.any { "agendamento.geofence" in it }).isTrue()
    }

    @Test
    fun `status enviado ao relogio pede para abrir o app e nao leva dados`() = runBlocking<Unit> {
        val pedido = slot<PutDataRequest>()
        comRelogioReal { dataClient ->
            every { dataClient.putDataItem(capture(pedido)) } returns Tasks.forResult(mockk<DataItem>())

            limpezaComRelogio().apagarDados()
        }

        val enviado = DataMap.fromByteArray(pedido.captured.data!!)
        assertThat(pedido.captured.uri.path).isEqualTo(WearSyncConstants.PATH_PONTO_STATUS)
        assertThat(enviado.getBoolean(WearSyncConstants.KEY_PRECISA_ABRIR_APP)).isTrue()
        assertThat(enviado.getString(WearSyncConstants.KEY_SALDO_ATUAL)).isEqualTo("--:--")
        assertThat(enviado.getString(WearSyncConstants.KEY_ULTIMO_PONTO)).isEmpty()
    }

    // O serviço real engole exceções, inclusive o cancelamento: o limite de tempo precisa valer mesmo assim.
    @Test
    fun `relogio que nunca responde nao prende a exclusao`() = runTest {
        comRelogioReal { dataClient ->
            every { dataClient.putDataItem(any()) } returns TaskCompletionSource<DataItem>().task

            limpezaComRelogio().apagarDados()
        }

        assertThat(logs.any { it.lineSequence().first().endsWith("falha em tela.relogio") }).isTrue()
    }

    @Test
    fun `preferencias que nunca respondem viram falha em vez de prender a exclusao`() = runTest {
        coEvery { globais.limparTudo() } coAnswers { awaitCancellation() }

        assertThat(limpeza.apagarDados()).contains("preferencias.globais")
    }

    @Test
    fun `cache que nao pode ser listado e falha essencial`() = runBlocking<Unit> {
        context.cacheDir.mkdirs()
        context.cacheDir.setReadable(false)
        try {
            assertThat(limpeza.apagarDados()).containsExactly("cache")
        } finally {
            context.cacheDir.setReadable(true)
        }
    }

    @Test
    fun `arquivo do cache que nao pode ser apagado e falha essencial`() = runBlocking {
        val preso = arquivo(context.cacheDir, "preso/a.zip")
        preso.parentFile!!.setWritable(false)
        try {
            assertThat(limpeza.apagarDados()).contains("cache:preso")
        } finally {
            preso.parentFile!!.setWritable(true)
        }
    }

    @Test
    fun `reporGeofence registra de novo apenas o local com localizacao automatica`() = runBlocking {
        coEvery { configuracoes.listarTodas() } returns listOf(
            ConfiguracaoEmprego(empregoId = 1, localizacaoAutomatica = true, latitude = -3.1, longitude = -60.0),
            ConfiguracaoEmprego(empregoId = 2, localizacaoAutomatica = false, latitude = 1.0, longitude = 1.0),
            ConfiguracaoEmprego(empregoId = 3, localizacaoAutomatica = true)
        )
        every { geofence.monitorarTrabalho(any(), any(), any()) } returns Unit

        limpeza.reporGeofence()

        verify(exactly = 1) { geofence.monitorarTrabalho(-3.1, -60.0, any()) }
        verify(exactly = 1) { geofence.monitorarTrabalho(any(), any(), any()) }
    }

    private fun arquivo(base: File, caminho: String) =
        File(base, caminho).apply {
            parentFile?.mkdirs()
            writeText(CONTEUDO)
        }

    @Test
    fun `apagarDados remove arquivos, preferencias e tokens`() = runBlocking {
        val apagados = listOf("comprovantes/1/a.jpg", ".trash/b.jpg", "logos/c.png", "chamados/X/d.json")
            .map { arquivo(context.filesDir, it) } + arquivo(context.cacheDir, "temp_camera/e.jpg")
        val log = arquivo(context.filesDir, "logs/app.log")
        val catalogoRemoto = arquivo(context.filesDir, "notificacoes/catalogo.json")

        val falhas = limpeza.apagarDados()

        assertThat(falhas).isEmpty()
        assertThat(apagados.filter { it.exists() }).isEmpty()
        // O logger segue ativo e pode recriar o arquivo; o que importa é o conteúdo antigo sumir.
        assertThat(log.exists() && CONTEUDO in log.readText()).isFalse()
        assertThat(catalogoRemoto.exists()).isTrue()
        coVerify { preferencias.limparTudo() }
        coVerify { globais.limparTudo() }
        coVerify { notificacoes.limparTudo() }
        verify { tokens.limparParaExclusaoConta() }
        verify { chamados.limparParaExclusaoConta() }
    }

    @Test
    fun `falha ao gravar a limpeza das credenciais entra no resultado`() = runBlocking<Unit> {
        every { tokens.limparParaExclusaoConta() } throws IOException("tokens_nao_apagados")
        every { chamados.limparParaExclusaoConta() } throws IOException("estado_chamados_nao_apagado")

        assertThat(limpeza.apagarDados()).containsExactly("credenciais.tokens", "credenciais.chamados")
    }

    @Test
    fun `apagarDados informa a pasta que nao pode ser apagada e segue com as demais`() = runBlocking {
        val preso = arquivo(context.filesDir, "comprovantes/1/a.jpg")
        val logo = arquivo(context.filesDir, "logos/c.png")
        preso.parentFile!!.setWritable(false)

        try {
            val falhas = limpeza.apagarDados()

            assertThat(falhas).contains("pasta:comprovantes")
            assertThat(logo.exists()).isFalse()
        } finally {
            preso.parentFile!!.setWritable(true)
        }
    }

    // ---- restauração local (C-122) ----

    private val restauracao = PastasRestauracao.de(context)

    @Test
    fun `backup em preparo e estado antigo de uma restauracao somem, e o marcador da exclusao fica`() = runBlocking {
        val marcador = MarcadorExclusaoConta(context).apply { marcarInicio() }
        for (estado in listOf(EstadoRestauracao.PREPARANDO, EstadoRestauracao.APLICADO)) {
            arquivo(restauracao.de(estado), "novo/banco/meuponto.db")
            arquivo(restauracao.de(estado), "antigo/comprovantes/a.jpg")

            assertThat(limpeza.apagarDados()).isEmpty()
            assertThat(restauracao.trabalho.exists()).isFalse()
            assertThat(marcador.existe()).isTrue()
        }
        // Sem a pasta não há falha.
        assertThat(limpeza.apagarDados()).isEmpty()
    }

    @Test
    fun `pasta da restauracao que nao pode ser apagada e falha essencial`() = runBlocking<Unit> {
        val preso = arquivo(restauracao.de(EstadoRestauracao.APLICADO), "antigo/a.jpg")
        preso.parentFile!!.setWritable(false)
        try {
            assertThat(limpeza.apagarDados()).containsExactly("pasta:restauracao_local")
        } finally {
            preso.parentFile!!.setWritable(true)
        }
    }

    /**
     * Uma queda de energia na exclusão pode trazer `conferindo/` de volta. As tabelas estão vazias, mas o arquivo do banco
     * continua no lugar: ele passa na conferência, o app abre e a limpeza repetida termina (spec §10).
     */
    @Test
    fun `conferindo no lugar de aplicado com as tabelas vazias abre o app, e a limpeza repetida termina`() = runBlocking {
        val nome = "exclusao-c122.db"
        val versao = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }
        construtorDoBanco(context, nome).build().run { openHelper.writableDatabase; close() }
        arquivo(restauracao.de(EstadoRestauracao.CONFERINDO), "antigo/comprovantes/a.jpg")
        try {
            val partida = aplicarRestauracaoPendente(restauracao, codigoDoApp = 1, versao, DiscoDoSistema()) {
                conferirBancoNovo(context, versao, nome)
            }
            assertThat(partida).isEqualTo(ResultadoDaPartida.Aplicada)
            assertThat(limpeza.apagarDados()).isEmpty()
            assertThat(restauracao.trabalho.exists()).isFalse()
        } finally {
            context.deleteDatabase(nome)
        }
    }

    private companion object {
        const val CONTEUDO = "registro-anterior-do-usuario"
    }
}
