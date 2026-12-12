package br.com.tlmacedo.meuponto.domain.usecase.backup

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoFeriasEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoComprovanteEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoCargoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ExtratoOficialEventoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.JustificativaDiaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.PontoEntity
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Usa o banco Room real (em memória) e os DAOs para provar que edição, inclusão e
 * exclusão de dados de verdade mudam a impressão, e que o estado de sincronização
 * das fotos e as chaves de controle do backup não mudam.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImpressaoDigitalEntidadesReaisTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var room: MeuPontoDatabase
    private lateinit var dirDataStore: File
    private lateinit var calculadora: ImpressaoDigitalDadosBackup

    @Before
    fun setup() {
        val context = RuntimeEnvironment.getApplication() as Context
        room = Room.inMemoryDatabaseBuilder(context, MeuPontoDatabase::class.java)
            .allowMainThreadQueries().build()
        dirDataStore = pasta.newFolder("datastore")
        calculadora = ImpressaoDigitalDadosBackup(
            abrirBanco = { room.openHelper.readableDatabase },
            colunasIgnoradas = ImpressaoDigitalDadosBackup.COLUNAS_IGNORADAS,
            tabelas = ImpressaoDigitalDadosBackup.TABELAS_INCLUIDAS,
            diretorioDataStore = { dirDataStore }
        )
    }

    @After
    fun tearDown() = room.close()

    private suspend fun novoEmprego(): Long = room.empregoDao().inserir(EmpregoEntity(nome = "Empresa"))

    private fun ponto(empregoId: Long, hora: LocalTime = LocalTime.of(8, 0)) = PontoEntity(
        empregoId = empregoId,
        dataHora = LocalDateTime.of(2026, 1, 5, hora.hour, hora.minute),
        data = LocalDate.of(2026, 1, 5),
        hora = hora,
        horaConsiderada = hora
    )

    private fun foto(pontoId: Long, empregoId: Long, observacao: String? = null) = FotoComprovanteEntity(
        pontoId = pontoId,
        empregoId = empregoId,
        data = LocalDate.of(2026, 1, 5),
        diaSemana = DayOfWeek.MONDAY,
        hora = LocalTime.of(8, 0),
        indicePontoDia = 1,
        versaoJornada = 1,
        tipoJornadaDia = TipoJornadaDia.values().first(),
        horasTrabalhadasDiaMinutos = 0,
        saldoDiaMinutos = 0,
        saldoBancoHorasMinutos = 0,
        fotoPath = "comprovantes/a.jpg",
        fotoTimestamp = Instant.parse("2026-01-05T11:00:00Z"),
        fotoOrigem = FotoOrigem.values().first { it != FotoOrigem.NENHUMA },
        fotoTamanhoBytes = 10,
        fotoHashSha256 = "abc",
        observacao = observacao
    )

    @Test
    fun `ponto incluido editado e excluido muda a impressao`() = runBlocking {
        val emp = novoEmprego()
        val vazio = calculadora.calcular()
        val id = room.pontoDao().inserir(ponto(emp))
        val incluido = calculadora.calcular()
        room.pontoDao().atualizar(ponto(emp, LocalTime.of(9, 0)).copy(id = id))
        val editado = calculadora.calcular()
        room.pontoDao().excluirPermanente(id)
        val excluido = calculadora.calcular()

        assertNotEquals(vazio, incluido)
        assertNotEquals(incluido, editado)
        assertNotEquals(editado, excluido)
        assertEquals(vazio, excluido)
    }

    @Test
    fun `justificativa de dia incluida editada e desfeita muda a impressao`() = runBlocking {
        // A impressão é por conteúdo das linhas das tabelas incluídas; justificativas_dia está na lista.
        val emp = novoEmprego()
        val dia = LocalDate.of(2026, 10, 5)
        fun justificativa(motivo: String) = JustificativaDiaEntity(
            empregoId = emp, data = dia, motivo = motivo, criadoEm = LocalDateTime.of(2026, 10, 18, 9, 0)
        )
        val vazio = calculadora.calcular()
        room.justificativaDiaDao().salvar(justificativa("Consulta"))
        val incluida = calculadora.calcular()
        room.justificativaDiaDao().salvar(justificativa("Greve do transporte"))
        val editada = calculadora.calcular()
        room.justificativaDiaDao().excluir(emp, dia)
        val desfeita = calculadora.calcular()

        assertNotEquals(vazio, incluida)
        assertNotEquals(incluida, editada)
        assertNotEquals(editada, desfeita)
        assertEquals(vazio, desfeita)
    }

    @Test
    fun `extrato oficial e movimento de conciliacao mudam a impressao`() = runBlocking {
        val emp = novoEmprego()
        val dia = LocalDate.of(2026, 10, 5)
        val t = LocalDateTime.of(2026, 10, 18, 9, 0)
        val vazio = calculadora.calcular()
        room.extratoOficialEventoDao().inserirTodos(
            listOf(
                ExtratoOficialEventoEntity(
                    empregoId = emp, data = dia, codigoEvento = "001", descricao = "HE", minutosCredito = 30,
                    minutosDebito = 0, saldoOficialMin = null, statusOficial = "OK", criadoEm = t
                )
            )
        )
        val comExtrato = calculadora.calcular()
        val id = room.conciliacaoMovimentoDao().inserir(
            ConciliacaoMovimentoEntity(
                empregoId = emp, dataReferencia = dia, categoria = "DIURNA", tipo = "PAGO", minutos = 30,
                chaveIdempotencia = "k1", extratoEventoId = null, competencia = null, justificativa = "x",
                ajusteSaldoId = null, criadoEm = t, revertidoEm = null
            )
        )
        val comMovimento = calculadora.calcular()
        room.conciliacaoMovimentoDao().carimbarRevertidoLiberandoChave(id, t.plusHours(1))
        val revertido = calculadora.calcular()

        assertNotEquals(vazio, comExtrato)
        assertNotEquals(comExtrato, comMovimento)
        assertNotEquals(comMovimento, revertido)
    }

    @Test
    fun `cargo e salario editado muda a impressao`() = runBlocking {
        val emp = novoEmprego()
        val id = room.historicoCargoDao().inserir(
            HistoricoCargoEntity(empregoId = emp, funcao = "Analista", salarioInicial = 1000.0, dataInicio = LocalDate.of(2025, 1, 1))
        )
        val antes = calculadora.calcular()
        val cargo = room.historicoCargoDao().buscarPorId(id)!!
        room.historicoCargoDao().atualizar(cargo.copy(salarioInicial = 1500.0))
        assertNotEquals(antes, calculadora.calcular())
    }

    @Test
    fun `configuracao de ferias muda a impressao`() = runBlocking {
        val emp = novoEmprego()
        room.configuracaoFeriasDao().salvar(ConfiguracaoFeriasEntity(empregoId = emp))
        val antes = calculadora.calcular()
        room.configuracaoFeriasDao().salvar(ConfiguracaoFeriasEntity(empregoId = emp, avisoPagamento = true))
        assertNotEquals(antes, calculadora.calcular())
    }

    @Test
    fun `marcar foto como sincronizada nao muda a impressao mas editar incluir e excluir foto mudam`() = runBlocking {
        val emp = novoEmprego()
        val pontoId = room.pontoDao().inserir(ponto(emp))
        val fotoId = room.fotoComprovanteDao().inserir(foto(pontoId, emp))
        val antes = calculadora.calcular()

        room.fotoComprovanteDao().marcarComoSincronizado(
            id = fotoId, sincronizadoEm = Instant.now(), cloudFileId = "nuvem-1", atualizadoEm = Instant.now().plusSeconds(60)
        )
        assertEquals("sincronizar a foto nao e alteracao do usuario", antes, calculadora.calcular())

        room.fotoComprovanteDao().atualizar(foto(pontoId, emp, observacao = "nova").copy(id = fotoId))
        val editada = calculadora.calcular()
        assertNotEquals(antes, editada)

        val outra = room.fotoComprovanteDao().inserir(foto(pontoId, emp).copy(fotoHashSha256 = "def"))
        val incluida = calculadora.calcular()
        assertNotEquals(editada, incluida)

        room.fotoComprovanteDao().excluirPorId(outra)
        assertNotEquals(incluida, calculadora.calcular())
    }

    // ── DataStores (só no destino LOCAL) ────────────────────────────────────

    private fun escrever(nome: String, bloco: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) = runBlocking {
        // Escopo próprio, cancelado ao fim, para não deixar dois DataStores ativos no mesmo arquivo.
        val escopo = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob())
        try {
            val ds = PreferenceDataStoreFactory.create(scope = escopo, produceFile = { File(dirDataStore, "$nome.preferences_pb") })
            ds.edit { bloco(it) }
        } finally {
            escopo.coroutineContext[kotlinx.coroutines.Job]!!.let { it.cancel(); it.join() }
        }
    }

    private fun escreverEm(arquivo: File, bloco: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) = runBlocking {
        val escopo = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + kotlinx.coroutines.SupervisorJob())
        try {
            PreferenceDataStoreFactory.create(scope = escopo, produceFile = { arquivo }).edit { bloco(it) }
        } finally {
            escopo.coroutineContext[kotlinx.coroutines.Job]!!.let { it.cancel(); it.join() }
        }
    }

    @Test
    fun `datastores so entram na impressao quando pedido`() = runBlocking {
        val semDs = calculadora.calcular(incluirDataStores = false)
        escrever("meu_ponto_preferences") { it[stringPreferencesKey("tema")] = "ESCURO" }
        assertEquals(semDs, calculadora.calcular(incluirDataStores = false))
        assertNotEquals(semDs, calculadora.calcular(incluirDataStores = true))
    }

    @Test
    fun `mudar configuracao de um DataStore incluido muda a impressao local`() = runBlocking {
        escrever("meu_ponto_preferences") { it[stringPreferencesKey("tema")] = "CLARO" }
        val antes = calculadora.calcular(true)
        escrever("meu_ponto_preferences") { it[stringPreferencesKey("tema")] = "ESCURO" }
        assertNotEquals(antes, calculadora.calcular(true))
        val comEscuro = calculadora.calcular(true)
        escrever("widget_config_padrao") { it[stringPreferencesKey("cor")] = "azul" }
        assertNotEquals(comEscuro, calculadora.calcular(true))
    }

    @Test
    fun `chaves de controle do proprio backup e valores volateis nao mudam a impressao`() = runBlocking {
        escrever("meuponto_preferencias_globais") { it[stringPreferencesKey("tema")] = "x" }
        val antes = calculadora.calcular(true)
        escrever("meuponto_preferencias_globais") {
            it[longPreferencesKey("ultimo_backup_local")] = 123L
            it[longPreferencesKey("backup_local_em_dia_em")] = 5L
            it[stringPreferencesKey("backup_impressao_digital_dropbox")] = "fp"
            it[stringPreferencesKey("google_drive_hash_folder_id")] = "pasta"
            it[stringPreferencesKey("pending_import_result")] = "ok"
        }
        escrever("meu_ponto_preferences") { it[stringPreferencesKey("data_alerta_banco_horas")] = "2026-01-05" }
        // Arquivos inteiros que mudam sozinhos em segundo plano.
        escrever("meuponto_app_update") { it[stringPreferencesKey("v")] = "1" }
        escrever("notificacoes_dia_preferences") { it[stringPreferencesKey("notificacoes_2026-01-05")] = "x" }
        escrever("appWidget-12") { it[stringPreferencesKey("ultima_atualizacao")] = "10:00" }
        escrever("assinatura_prefs") { it[stringPreferencesKey("s")] = "1" }
        escrever("migracoes") { it[stringPreferencesKey("m")] = "1" }

        // meu_ponto_preferences passou a existir (vazio de chaves relevantes): refaz a referência.
        val referencia = calculadora.calcular(true)
        escrever("meuponto_preferencias_globais") { it[longPreferencesKey("ultimo_backup_local")] = 999L }
        escrever("appWidget-12") { it[stringPreferencesKey("ultima_atualizacao")] = "11:00" }
        assertEquals(referencia, calculadora.calcular(true))
        // Só chaves de controle e arquivos voláteis: equivale a ter só a preferência relevante (tema=x).
        assertEquals(antes, referencia)
    }

    @Test
    fun `arquivo desconhecido em datastore fica fora do hash por padrao`() = runBlocking {
        escrever("meu_ponto_preferences") { it[stringPreferencesKey("tema")] = "CLARO" }
        val antes = calculadora.calcular(true)
        escrever("GlanceAppWidgetManager") { it[stringPreferencesKey("x")] = "1" }
        escrever("arquivo_novo_nao_classificado") { it[stringPreferencesKey("y")] = "2" }
        assertEquals(antes, calculadora.calcular(true))
    }

    @Test
    fun `remover referencias do staging apaga so as chaves de referencia sem deixar tmp`() = runBlocking {
        escrever("meuponto_preferencias_globais") {
            it[stringPreferencesKey("tema")] = "x"
            it[stringPreferencesKey("backup_impressao_digital_local")] = "fp"
            it[longPreferencesKey("backup_local_em_dia_em")] = 5L
        }
        val arq = File(dirDataStore, "meuponto_preferencias_globais.preferences_pb")

        ImpressaoDigitalDadosBackup.removerReferenciasDeBackupDoArquivo(arq)

        val esperado = File(pasta.newFolder("ref"), "meuponto_preferencias_globais.preferences_pb")
        escreverEm(esperado) { it[stringPreferencesKey("tema")] = "x" }
        assertEquals(esperado.readBytes().toList(), arq.readBytes().toList())
        assertEquals(emptyList<String>(), dirDataStore.listFiles { f -> f.name.endsWith(".tmp") }!!.map { it.name })
    }

    @Test
    fun `arquivo ilegivel no staging lanca erro e permanece intacto`() {
        val arq = File(dirDataStore, "meuponto_preferencias_globais.preferences_pb")
        arq.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 99, 99, 99))
        val antes = arq.readBytes().toList()

        val falhou = try {
            ImpressaoDigitalDadosBackup.removerReferenciasDeBackupDoArquivo(arq); false
        } catch (e: Exception) { true }

        assertEquals(true, falhou)
        assertEquals(antes, arq.readBytes().toList())
        assertEquals(emptyList<String>(), dirDataStore.listFiles { f -> f.name.endsWith(".tmp") }!!.map { it.name })
    }

    @Test
    fun `todo DataStore declarado no codigo esta classificado e toda chave de controle esta na lista`() {
        val raiz = File("src/main/java")
        val fontes = raiz.walkTopDown().filter { it.extension == "kt" }.toList()
        val nomes = fontes.flatMap { f ->
            Regex("""preferencesDataStore\(\s*(?:name\s*=\s*)?"([^"]+)"""").findAll(f.readText()).map { it.groupValues[1] }.toList()
        }.toSet()
        assertNotEquals("nenhum DataStore encontrado - caminho do teste mudou?", 0, nomes.size)
        val classificados = ImpressaoDigitalDadosBackup.DATASTORES_INCLUIDOS + ImpressaoDigitalDadosBackup.DATASTORES_EXCLUIDOS
        assertEquals("DataStores sem classificacao: ${nomes - classificados}", emptySet<String>(), nomes - classificados)

        // Toda chave com cara de controle/volátil nas fontes deve estar na denylist.
        val suspeitas = fontes.flatMap { f ->
            Regex("""PreferencesKey\(\s*"([^"]+)"""").findAll(f.readText()).map { it.groupValues[1] }.toList()
        }.filter { Regex("ultimo_backup|em_dia_em|impressao_digital|hash_folder|pending_|data_alerta_").containsMatchIn(it) }
        suspeitas.forEach { assertEquals("chave $it fora da denylist", true, ImpressaoDigitalDadosBackup.chaveDeControle(it)) }
    }
}
