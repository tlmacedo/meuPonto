package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.migration.ChamadoStatusLegacyNormalizer
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.BANCO
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.MANIFESTO
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.VERSAO
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.chaveDa
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.comUltimaMigracao
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.pacote
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import br.com.tlmacedo.meuponto.di.DatabaseModule
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.usecase.backup.ImpressaoDigitalDadosBackup
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.buffer
import okio.sink
import okio.source
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import kotlin.random.Random

/**
 * Preparo com o app em uso (C-122, spec §6, §6.3, §10 e §11, plano Tarefas 2.2 a 2.4). O banco oficial fica aberto pelo
 * Room durante todos os testes, como no app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class PreparoRestauracaoTest {

    @get:Rule
    val portao = PortaoAbertoRule()

    @get:Rule
    val temporaria = TemporaryFolder()

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), MeuPontoDatabase::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory()
    )

    private lateinit var context: Context
    private lateinit var c: CenarioPreparo
    private lateinit var doApp: MeuPontoDatabase
    private lateinit var bancoDoBackup: File
    private val trava = TravaRestauracao()
    private val linhas = 2_000

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        bancoDoBackup = BancosReais.criar(context, File(temporaria.newFolder("backup"), "meuponto.db"), "Do backup", linhas)
        c = CenarioPreparo(context).montar {}
        doApp = DatabaseModule.provideDatabase(context)
        BancosReais.preencher(doApp.openHelper.writableDatabase, "Atual", linhas = 0)
    }

    @After
    fun fechar() = doApp.close()

    private fun preparar(
        bytes: ByteArray, preparo: PreparoRestauracao = c.preparo(trava = trava), primeiroUso: Boolean = false,
        tamanho: Long? = bytes.size.toLong()
    ): Result<Unit> = runBlocking { preparo.preparar(ByteArrayInputStream(bytes), tamanho, primeiroUso) }

    private fun zip(mudar: MutableMap<String, ByteArray>.() -> Unit = {}) = pacote(bancoDoBackup.readBytes(), mudar)

    private fun bancoRuim(estragar: (File) -> Unit): ByteArray =
        File(temporaria.newFolder(), "ruim.db").also { bancoDoBackup.copyTo(it); estragar(it) }.readBytes()

    /** O app continua em uso: mesmo estado oficial, trava livre, banco aberto e respondendo, e nada em `preparando/`. */
    private fun exigirNadaMudou(antes: Map<String, String>, caso: String) {
        assertWithMessage(caso).that(c.oficial()).isEqualTo(antes)
        assertWithMessage(caso).that(trava.estado.value).isEqualTo(EstadoDaTrava.LIVRE)
        assertWithMessage(caso).that(c.preparando.exists() || c.pronto.exists()).isFalse()
        val nome = doApp.openHelper.writableDatabase.query("SELECT nome FROM empregos").use { it.moveToFirst(); it.getString(0) }
        assertWithMessage(caso).that(nome).isEqualTo("Atual")
    }

    private fun exigirFalha(
        bytes: ByteArray, chave: TextoBackupLocal, caso: String, preparo: PreparoRestauracao = c.preparo(trava = trava),
        tamanho: Long? = bytes.size.toLong()
    ) {
        val antes = c.oficial()
        assertWithMessage(caso).that(chaveDa(preparar(bytes, preparo, tamanho = tamanho))).isEqualTo(chave)
        exigirNadaMudou(antes, caso)
    }

    /** Fecha o banco do app, como o fim do processo, e abre de novo. */
    private fun abrirDeNovo(app: Int = BuildConfig.VERSION_CODE): ResultadoDaPartida {
        doApp.close()
        return c.abertura(app)
    }

    // ---- caminho feliz ----

    @Test
    fun `pacote completo chega a pronto sem mudar nada, e a abertura o aplica`() {
        val antes = c.oficial()
        val vistos = mutableSetOf<String>()
        val disco = DiscoDoPreparo(aoOperar = { _, _ ->
            (c.noBackup.walk() + context.cacheDir.walk()).filter { it.isFile && !it.name.endsWith(".lck") }
                .forEach { vistos += it.relativeTo(c.noBackup.parentFile!!).path }
        })
        val preparo = c.preparo(disco, trava)

        assertThat(preparar(zip(), preparo, primeiroUso = true).exceptionOrNull()).isNull()
        assertThat(c.oficial()).isEqualTo(antes)
        assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.LOCAL)
        assertThat(File(c.preparando, "antigo/banco").list()).isEmpty()

        assertThat(runBlocking { preparo.confirmar() }.isSuccess).isTrue()
        assertThat(c.oficial()).isEqualTo(antes)
        // Depois de `pronto/` a trava só cai com o processo.
        assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.LOCAL)
        assertThat(c.pastas.trabalho.list()).asList().containsExactly("pronto")

        // Nenhuma cópia do pacote em `cache/` nem na pasta de trabalho, em nenhum momento.
        val permitido = Regex("no_backup/restauracao_local/(preparando|pronto)/(pacote\\.lista|novo/(banco|comprovantes|logos|chamados|datastore)/.*)")
        assertThat(vistos.filterNot { it.matches(permitido) }).isEmpty()

        val lista = c.lista(PRONTO)
        val banco = File(c.pronto, "novo/banco/meuponto.db")
        assertThat(lista.tipo).isEqualTo(TipoPacote.COMPLETO)
        assertThat(lista.app).isEqualTo(BuildConfig.VERSION_CODE)
        assertThat(lista.banco).isEqualTo(BancoDaLista(banco.length(), sha256De(banco), VERSAO))
        assertThat(lista.aoConcluir).containsExactly(AcaoAoConcluir.ONBOARDING_CONCLUIDO)
        // A pasta que não veio no pacote existe vazia.
        assertThat(File(c.pronto, "novo/chamados").list()).isEmpty()

        assertThat(abrirDeNovo()).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
        assertThat(BancosReais.auditorias(c.pastas.banco)).isEqualTo(linhas)
        for ((entrada, conteudo) in CenarioPreparo.fotos()) {
            val destino = File(c.pastas.arquivos, entrada.removePrefix("files/"))
            assertWithMessage(entrada).that(destino.readBytes()).isEqualTo(conteudo)
        }
        assertThat(File(c.pastas.arquivos, "comprovantes/atual.jpg").exists()).isFalse()
        assertThat(File(c.pastas.de(APLICADO), "antigo/comprovantes/atual.jpg").readText()).isEqualTo("foto-atual")
    }

    @Test
    fun `db solto vira pacote so com o banco, pede as acoes dele e preserva as pastas`() {
        for (primeiroUso in listOf(false, true)) {
            val preparo = c.preparo(trava = trava)
            assertThat(preparar(bancoDoBackup.readBytes(), preparo, primeiroUso).exceptionOrNull()).isNull()
            val lista = c.lista(PREPARANDO)
            assertThat(lista.tipo).isEqualTo(TipoPacote.SO_BANCO)
            val doTipo = setOf(AcaoAoConcluir.LIMPAR_REFERENCIAS, AcaoAoConcluir.REFAZER_RECALCULOS)
            assertThat(lista.aoConcluir).isEqualTo(if (primeiroUso) doTipo + AcaoAoConcluir.ONBOARDING_CONCLUIDO else doTipo)
            runBlocking { if (primeiroUso) preparo.confirmar() else preparo.descartar() }
        }
        assertThat(abrirDeNovo()).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
        assertThat(File(c.pastas.arquivos, "comprovantes/atual.jpg").readText()).isEqualTo("foto-atual")
    }

    @Test
    fun `as impressoes digitais saem antes da lista, e arquivo ilegivel segue como veio`() {
        val prefs = mutablePreferencesOf(
            stringPreferencesKey("tema") to "x", stringPreferencesKey("backup_impressao_digital_local") to "fp",
            longPreferencesKey("backup_local_em_dia_em") to 5L
        )
        val origem = temporaria.newFile()
        origem.sink().buffer().use { runBlocking { PreferencesSerializer.writeTo(prefs, it) } }
        val nome = "datastore/meuponto_preferencias_globais.preferences_pb"
        for (bytes in listOf(origem.readBytes(), byteArrayOf(1, 2, 3, 4, 5, 99, 99, 99))) {
            val preparo = c.preparo(trava = trava)
            assertThat(preparar(zip { put(nome, bytes) }, preparo).exceptionOrNull()).isNull()
            val noPacote = File(c.preparando, "novo/$nome")
            assertThat(c.lista(PREPARANDO).arquivos[nome]).isEqualTo(noPacote.length())
            if (bytes.size == 8) assertThat(noPacote.readBytes()).isEqualTo(bytes)
            else {
                val lidas = noPacote.source().buffer().use { runBlocking { PreferencesSerializer.readFrom(it) } }
                assertThat(lidas.asMap().keys.map { it.name }).containsExactly("tema")
            }
            runBlocking { preparo.confirmar() }
            // Só para conferir o pacote: a troca é desfeita com a pasta inteira.
            assertThat(c.lista(PRONTO).arquivosDe(ItemRestaurado.DATASTORE)).hasSize(2)
            c.pastas.trabalho.deleteRecursively()
            trava.soltar(EstadoDaTrava.LOCAL)
        }
    }

    // ---- que arquivo é este ----

    @Test
    fun `o que nao e zip nem banco e recusado sem criar nada, sem apagar a sobra e com a trava livre`() {
        val sobra = File(c.preparando, "novo/sobra.txt").apply { parentFile!!.mkdirs(); writeText("sobra") }
        val antes = retratoDe(c.noBackup)
        val casos = mapOf(
            "texto" to "isto é só um texto comprido".toByteArray() to TextoBackupLocal.ZIP_INVALIDO,
            "imagem" to ByteArray(500) { if (it == 0) 0xFF.toByte() else 0xD8.toByte() } to TextoBackupLocal.ZIP_INVALIDO,
            "menor que o cabeçalho" to "SQLite format 3".toByteArray() to TextoBackupLocal.ZIP_INVALIDO,
            "PK curto" to "PK\u0003\u0004".toByteArray() to TextoBackupLocal.ZIP_INVALIDO,
            "vazio" to ByteArray(0) to TextoBackupLocal.ARQUIVO_VAZIO
        )
        for ((caso, chave) in casos) {
            val (nome, bytes) = caso
            val disco = DiscoDoPreparo()
            assertWithMessage(nome).that(chaveDa(preparar(bytes, c.preparo(disco, trava)))).isEqualTo(chave)
            assertWithMessage(nome).that(disco.operacoes).isEmpty()
            assertWithMessage(nome).that(retratoDe(c.noBackup)).isEqualTo(antes)
            assertWithMessage(nome).that(trava.estado.value).isEqualTo(EstadoDaTrava.LIVRE)
        }
        assertThat(sobra.exists()).isTrue()
    }

    @Test
    fun `quem decide e o comeco do conteudo, mesmo entregue aos pedacos`() {
        fun lento(bytes: ByteArray) = object : FilterInputStream(ByteArrayInputStream(bytes)) {
            override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, minOf(len, 1))
        }
        assertThat(reconhecerOrigem(lento(zip()))).isEqualTo(OrigemDoBackup.PACOTE_ZIP)
        assertThat(reconhecerOrigem(lento(bancoDoBackup.readBytes()))).isEqualTo(OrigemDoBackup.BANCO_SOLTO)
    }

    // ---- pacote ruim ----

    @Test
    fun `comeco certo e resto ruim e falha do preparo, com nada mudado`() {
        val inteiro = zip()
        val cortadoNaEntrada = inteiro.copyOf(inteiro.size / 2)
        val semIndice = inteiro.copyOf(
            (0..inteiro.size - 4).first { inteiro[it] == 'P'.code.toByte() && inteiro[it + 1] == 'K'.code.toByte() && inteiro[it + 2] == 1.toByte() && inteiro[it + 3] == 2.toByte() }
        )
        val comByteTrocado = inteiro.clone().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }

        exigirFalha(semIndice, TextoBackupLocal.PACOTE_CORTADO, "cortado antes do índice")
        exigirFalha(cortadoNaEntrada, TextoBackupLocal.PACOTE_CORTADO, "cortado no meio de uma entrada")
        exigirFalha(comByteTrocado, TextoBackupLocal.ZIP_INVALIDO, "byte trocado")
        exigirFalha("PK e mais nada que preste".toByteArray(), TextoBackupLocal.PACOTE_CORTADO, "só o PK")
        exigirFalha(zip { remove(MANIFESTO) }, TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO, "sem manifesto")
        exigirFalha(zip { remove(BANCO) }, TextoBackupLocal.BANCO_NAO_ENCONTRADO_NO_BACKUP, "sem banco")
        exigirFalha(zip { put(MANIFESTO, "version=1".toByteArray()) }, TextoBackupLocal.TIPO_INCOMPATIVEL, "manifesto de outro tipo")
        exigirFalha(zip { put(MANIFESTO, ByteArray(70_000)) }, TextoBackupLocal.TIPO_INCOMPATIVEL, "manifesto enorme")
        exigirFalha(
            zip { put("files/comprovantes/../../../fora.txt", ByteArray(1)) }, TextoBackupLocal.ENTRADA_INSEGURA, "caminho com .."
        )
        exigirFalha(zip { put("/etc/passwd", ByteArray(1)) }, TextoBackupLocal.ENTRADA_ABSOLUTA, "caminho absoluto")
        exigirFalha(
            zip { put("files/logos\\l.png", ByteArray(1)) }, TextoBackupLocal.PREPARO_RECUSADO, "duas entradas no mesmo destino"
        )
    }

    @Test
    fun `entrada desconhecida e auxiliar do banco no zip sao ignorados`() {
        val bytes = zip { put("$BANCO-wal", ByteArray(100)); put("outra/coisa.txt", ByteArray(1)); put("files/logos/vazia/", ByteArray(0)) }
        assertThat(preparar(bytes).exceptionOrNull()).isNull()
        assertThat(File(c.preparando, "novo/banco").list()).asList().containsExactly("meuponto.db")
        assertThat(File(c.preparando, "novo").list()).asList()
            .containsExactly("banco", "comprovantes", "logos", "chamados", "datastore")
    }

    /** A cobrança da revisão do PR 1: quem barra o índice incoerente é o `integrity_check` do preparo, não o `quick_check`. */
    @Test
    fun `banco ruim e recusado, no zip e solto`() {
        val incoerente = File(temporaria.newFolder(), "i.db").also { bancoDoBackup.copyTo(it); BancosReais.indiceIncoerente(it) }
        assertThat(c.conferirDeVerdade(incoerente)).isEqualTo(ResultadoDaConferencia.Passou)

        val casos = mapOf(
            "índice incoerente" to (BancosReais::indiceIncoerente to TextoBackupLocal.BANCO_CORROMPIDO),
            "folha da tabela" to (BancosReais::folhaDaTabela to TextoBackupLocal.BANCO_CORROMPIDO),
            "versão maior" to (BancosReais::versaoMaior to TextoBackupLocal.BANCO_DE_VERSAO_MAIS_NOVA),
            "sem versão" to (BancosReais::semVersao to TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA)
        )
        for ((caso, dano) in casos) {
            val (estragar, chave) = dano
            val bytes = bancoRuim(estragar)
            val abriu = mutableListOf<File>()
            val preparo = c.preparo(trava = trava, conferir = { abriu += it; c.conferirDeVerdade(it) })
            exigirFalha(pacote(bytes), chave, "$caso no zip", preparo)
            exigirFalha(bytes, chave, "$caso solto", preparo)
            assertWithMessage("$caso: o Room não pode abrir").that(abriu).isEmpty()
        }
        exigirFalha(bancoRuim(BancosReais::esquemaComLixo), TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA, "esquema com lixo")
    }

    /** Aceite §18.12. A versão é a atual e o arquivo está íntegro: quem percebe é o Room, na abertura da cópia. */
    @Test
    fun `banco da versao atual com esquema errado e recusado, no zip e solto`() {
        fun comSql(vararg comandos: String) = bancoRuim { arquivo ->
            SQLiteDatabase.openDatabase(arquivo.path, null, SQLiteDatabase.OPEN_READWRITE).use { db -> comandos.forEach(db::execSQL) }
            assertThat(BancosReais.versao(arquivo)).isEqualTo(VERSAO)
            assertThat(BancosReais.integridade(arquivo)).isEqualTo("ok")
        }
        val esquemas = mapOf(
            "tabela a menos" to "DROP TABLE audit_logs",
            "coluna a mais" to "ALTER TABLE audit_logs ADD COLUMN estranha TEXT",
            "coluna com outro nome" to "ALTER TABLE audit_logs RENAME COLUMN motivo TO razao"
        )
        val identidades = mapOf(
            "identidade errada" to "UPDATE room_master_table SET identity_hash = 'outra'",
            "sem a linha da identidade" to "DELETE FROM room_master_table",
            "sem room_master_table" to "DROP TABLE room_master_table"
        )
        for ((esquema, mudar) in esquemas) for ((identidade, tirar) in identidades) {
            val bytes = comSql(mudar, tirar)
            for ((origem, conteudo) in listOf("zip" to pacote(bytes), "solto" to bytes)) {
                val caso = "$esquema, $identidade, $origem"
                var abriu = false
                val preparo = c.preparo(trava = trava, conferir = { abriu = true; c.conferirDeVerdade(it) })
                exigirFalha(conteudo, TextoBackupLocal.BANCO_NAO_MIGROU, caso, preparo)
                assertWithMessage(caso).that(abriu).isTrue()
            }
        }
    }

    /** Sem a identidade gravada, o Room confere tabela por tabela; com tudo certo, ele a grava de novo. */
    @Test
    fun `banco sem room_master_table e com o esquema certo e aceito`() {
        val bytes = bancoRuim { arquivo ->
            SQLiteDatabase.openDatabase(arquivo.path, null, SQLiteDatabase.OPEN_READWRITE).use { it.execSQL("DROP TABLE room_master_table") }
        }
        val preparo = c.preparo(trava = trava)
        assertThat(preparar(bytes, preparo).exceptionOrNull()).isNull()
        runBlocking { preparo.confirmar() }
        assertThat(abrirDeNovo()).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(BancosReais.auditorias(c.pastas.banco)).isEqualTo(linhas)
    }

    @Test
    fun `falha de migracao e falha do preparo, e o app segue em uso`() {
        val preparo = c.preparo(trava = trava, conferir = { ResultadoDaConferencia.NaoPassou("de teste") })
        exigirFalha(zip(), TextoBackupLocal.BANCO_NAO_MIGROU, "não migrou", preparo)
    }

    /** O fechamento no aparelho (API 37) deixou os dois ao lado do banco; `pronto/` com eles seria recusado. */
    @Test
    fun `wal vazio e shm que sobram do fechamento nao chegam a pronto, e com dados e falha`() {
        fun sobrando(wal: ByteArray) = c.preparo(trava = trava, conferir = { banco ->
            c.conferirDeVerdade(banco).also {
                File(banco.path + "-wal").writeBytes(wal)
                File(banco.path + "-shm").writeBytes(ByteArray(32_768))
            }
        })
        exigirFalha(zip(), TextoBackupLocal.PREPARO_RECUSADO, "-wal com dados", sobrando(ByteArray(10)))

        val preparo = sobrando(ByteArray(0))
        assertThat(preparar(zip(), preparo).exceptionOrNull()).isNull()
        runBlocking { preparo.confirmar() }
        assertThat(abrirDeNovo()).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
    }

    /** P11: mesmo sem mudar a versão do banco. */
    @Test
    fun `app atualizado depois de pronto recusa o pacote e fica com o estado antigo`() {
        val preparo = c.preparo(trava = trava)
        preparar(zip(), preparo)
        runBlocking { preparo.confirmar() }
        doApp.close()
        val antes = c.oficial()
        assertThat(c.abertura(app = BuildConfig.VERSION_CODE + 1)).isEqualTo(ResultadoDaPartida.NaoConcluida)
        assertThat(c.oficial()).isEqualTo(antes)
    }

    // ---- espaço ----

    @Test
    fun `pouco espaco antes e durante e falha que diz quanto falta`() {
        val mb = 1024L * 1024
        val tamanho = 100 * mb
        exigirFalha(zip(), TextoBackupLocal.SEM_ESPACO, "antes", c.preparo(trava = trava, espacoLivre = { 219 * mb }), tamanho)

        // Com 220 MB a checagem prévia passa; o espaço acaba no meio.
        var consultas = 0
        val acabando = { _: File -> if (consultas++ < 3) 220 * mb else 49 * mb }
        exigirFalha(zip(), TextoBackupLocal.SEM_ESPACO, "durante", c.preparo(trava = trava, espacoLivre = acabando), tamanho)
        assertThat(consultas).isEqualTo(4)

        // Tamanho desconhecido pula só a checagem prévia.
        for (desconhecido in listOf(null, 0L, -1L)) {
            val preparo = c.preparo(trava = trava, espacoLivre = { 51 * mb })
            assertThat(preparar(zip(), preparo, tamanho = desconhecido).exceptionOrNull()).isNull()
            runBlocking { preparo.descartar() }
        }
        val falha = preparar(zip(), c.preparo(trava = trava, espacoLivre = { 0L }), tamanho = null).exceptionOrNull() as FalhaDominio
        assertThat(falha.texto.args.single() as String).contains("52")
    }

    /** O backup presta: dizer que ele não pôde ser convertido faria a pessoa desistir dele. */
    @Test
    fun `disco cheio na migracao e falta de espaco, e nao backup que nao converte`() {
        val anterior = c.bancoAnterior(helper, linhas = 20)
        val motivo = "No space left on device"
        val casos = mapOf<String, (SupportSQLiteDatabase) -> Unit>(
            // O SQLite de verdade sem página livre: é o mesmo SQLITE_FULL do disco cheio.
            "SQLITE_FULL" to { db ->
                db.query("PRAGMA max_page_count=1").use { it.moveToFirst() }
                db.execSQL("CREATE TABLE enche AS SELECT randomblob(1000000) AS b")
            },
            "embrulhado" to { _ -> throw IllegalStateException("de teste", RuntimeException(SQLiteFullException("de teste"))) },
            "do sistema de arquivos" to { _ -> throw IllegalStateException(IOException(motivo)) }
        )
        for ((caso, encher) in casos) for ((origem, bytes) in listOf("zip" to pacote(anterior), "solto" to anterior)) {
            var migrou = false
            val preparo = c.preparo(trava = trava, conferir = { banco ->
                c.conferirDeVerdade(banco, comUltimaMigracao { _, db -> migrou = true; encher(db) })
            })
            exigirFalha(bytes, TextoBackupLocal.SEM_ESPACO, "$caso, $origem", preparo)
            assertWithMessage("$caso, $origem").that(migrou).isTrue()
        }

        // A quantia é a mínima: este banco é menor que ela.
        val cheio = c.preparo(trava = trava, conferir = { ResultadoDaConferencia.NaoPassou("de teste", SQLiteFullException()) })
        val falha = preparar(anterior, cheio).exceptionOrNull() as FalhaDominio
        assertThat(falha.texto.args.single() as String).contains("52")

        // Ao gravar o banco já migrado, também.
        val naGravacao = c.preparo(trava = trava, conferir = { banco -> c.conferirDeVerdade(banco).also { throw IOException(motivo) } })
        exigirFalha(pacote(anterior), TextoBackupLocal.SEM_ESPACO, "depois de migrar", naGravacao)

        // Com espaço, o mesmo banco migra; e outra falha continua sendo falha de conversão.
        val outra = c.preparo(trava = trava, conferir = { c.conferirDeVerdade(it, comUltimaMigracao { _, _ -> error("de teste") }) })
        exigirFalha(pacote(anterior), TextoBackupLocal.BANCO_NAO_MIGROU, "outra falha", outra)
        assertThat(preparar(pacote(anterior)).exceptionOrNull()).isNull()
    }

    /** Passo 5: a normalização dos chamados também grava na cópia, com o SQLite de verdade sem página livre. */
    @Test
    fun `disco cheio ao normalizar os chamados e falta de espaco, e nao banco sem integridade`() {
        val comChamados = bancoRuim { arquivo ->
            SQLiteDatabase.openDatabase(arquivo.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                for (i in 1..200) db.execSQL(
                    "INSERT INTO chamados (identificador, titulo, descricao, categoria, status, prioridade, usuarioNome, usuarioEmail, criadoEm, " +
                        "atualizadoEm, tokenSync, sequenciaSync, syncStatus, sequenciaRemota, estadoVerificacaoIntegridade) " +
                        "VALUES ('c$i', 't', 'd', 'c', 'RECEBIDO', 'NORMAL', 'n', 'e', '2026', '2026', '', 0, 'LOCAL_ONLY', 0, 'PENDENTE')"
                )
            }
        }
        mockkObject(ChamadoStatusLegacyNormalizer)
        try {
            var normalizou = 0
            every { ChamadoStatusLegacyNormalizer.normalize(any<SQLiteDatabase>()) } answers {
                normalizou++
                firstArg<SQLiteDatabase>().rawQuery("PRAGMA max_page_count=1", null).use { it.moveToFirst() }
                callOriginal()
            }
            exigirFalha(pacote(comChamados), TextoBackupLocal.SEM_ESPACO, "zip")
            exigirFalha(comChamados, TextoBackupLocal.SEM_ESPACO, "solto")
            assertThat(normalizou).isEqualTo(2)

            // Outra falha continua sendo falha de integridade.
            every { ChamadoStatusLegacyNormalizer.normalize(any<SQLiteDatabase>()) } throws SQLiteException("de teste")
            exigirFalha(comChamados, TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA, "outra falha")
        } finally {
            unmockkObject(ChamadoStatusLegacyNormalizer)
        }
        // Com espaço, o mesmo banco é aceito.
        assertThat(preparar(comChamados).exceptionOrNull()).isNull()
    }

    @Test
    fun `disco cheio em qualquer outra gravacao do preparo tambem e falta de espaco`() {
        fun cheio() = IOException("write failed: ENOSPC (No space left on device)")
        val pontos = mapOf<String, (String, File) -> Boolean>(
            "ao criar a pasta" to { op, alvo -> op == "criar" && alvo == File(c.preparando, "novo") },
            "ao extrair" to { op, alvo -> op == "sincronizar arquivo" && alvo.name == "nova foto.jpg" },
            "ao gravar a lista" to { op, alvo -> op == "sincronizar arquivo" && alvo.name == "pacote.lista" },
            "ao confirmar as pastas" to { op, alvo -> op == "sincronizar pasta" && alvo == c.preparando }
        )
        for ((caso, ehAqui) in pontos) {
            var encheu = false
            val disco = DiscoDoPreparo(aoOperar = { op, alvo -> if (ehAqui(op, alvo)) { encheu = true; throw cheio() } })
            exigirFalha(zip(), TextoBackupLocal.SEM_ESPACO, caso, c.preparo(disco, trava))
            assertWithMessage(caso).that(encheu).isTrue()
        }

        // Passo 8: seguir em frente levaria as impressões digitais do pacote.
        val comPreferencias = zip { put("datastore/meuponto_preferencias_globais.preferences_pb", ByteArray(0)) }
        mockkObject(ImpressaoDigitalDadosBackup.Companion)
        try {
            every { ImpressaoDigitalDadosBackup.removerReferenciasDeBackupDoArquivo(any()) } throws cheio()
            exigirFalha(comPreferencias, TextoBackupLocal.SEM_ESPACO, "ao tirar as impressões digitais")
        } finally {
            unmockkObject(ImpressaoDigitalDadosBackup.Companion)
        }
    }

    // ---- recusas do passo 1 ----

    @Test
    fun `cada estado ativo, nome estranho ou dois nomes recusam, sem apagar nada`() {
        val casos = EstadoRestauracao.entries.filter { it.ativo }.associate { listOf(it.pasta) to TextoBackupLocal.RESTAURACAO_EM_ANDAMENTO } +
            mapOf(
                listOf("outro") to TextoBackupLocal.PREPARO_RECUSADO,
                listOf("preparando", "aplicado") to TextoBackupLocal.PREPARO_RECUSADO
            )
        for ((nomes, chave) in casos) {
            c.pastas.trabalho.deleteRecursively()
            nomes.forEach { File(c.pastas.trabalho, "$it/a.txt").apply { parentFile!!.mkdirs(); writeText("a") } }
            val antes = retratoDe(c.noBackup)
            assertWithMessage("$nomes").that(chaveDa(preparar(zip()))).isEqualTo(chave)
            assertWithMessage("$nomes").that(retratoDe(c.noBackup)).isEqualTo(antes)
            assertWithMessage("$nomes").that(trava.estado.value).isEqualTo(EstadoDaTrava.LIVRE)
        }
    }

    @Test
    fun `preparando com conteudo em antigo nao e apagada`() {
        val guardado = File(c.preparando, "antigo/banco/meuponto.db").apply { parentFile!!.mkdirs(); writeText("x") }
        assertThat(chaveDa(preparar(zip()))).isEqualTo(TextoBackupLocal.PREPARO_RECUSADO)
        assertThat(guardado.exists()).isTrue()
    }

    @Test
    fun `exclusao de conta em andamento e banco oficial ausente recusam`() {
        c.marcador.marcarInicio()
        exigirFalha(zip(), TextoBackupLocal.PREPARO_RECUSADO, "exclusão em andamento")
        c.marcador.limpar()

        doApp.close()
        c.pastas.banco.delete()
        assertThat(chaveDa(preparar(zip()))).isEqualTo(TextoBackupLocal.ARQUIVO_DE_BANCO_NAO_ENCONTRADO)
        assertThat(c.pastas.trabalho.exists()).isFalse()
        assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.LIVRE)
    }

    /** S19: a navegação consulta o banco antes de a pessoa chegar ao "Importar", e isso cria o arquivo. */
    @Test
    fun `no primeiro uso a consulta da navegacao ja criou o banco oficial`() {
        doApp.close()
        c.montar {}
        assertThat(c.pastas.banco.exists()).isFalse()
        doApp = DatabaseModule.provideDatabase(context)
        runBlocking { doApp.empregoDao().contarTodos() }
        assertThat(c.pastas.banco.exists()).isTrue()
        assertThat(preparar(zip(), primeiroUso = true).exceptionOrNull()).isNull()
    }

    @Test
    fun `sobra de preparando e de aplicado e apagada depois de sincronizar o nome`() {
        for (estado in listOf(PREPARANDO, APLICADO)) {
            fun sobrar() = File(c.pastas.de(estado), "novo/sobra.txt").apply { parentFile!!.mkdirs(); writeText("sobra") }
            val nome = estado.pasta

            // Recusar a sincronização ou o apagamento impede o começo, e a sobra fica.
            for ((operacao, chave) in listOf(
                "sincronizar pasta" to TextoBackupLocal.GRAVACAO_NAO_CONFIRMADA, "apagar" to TextoBackupLocal.PREPARO_RECUSADO
            )) {
                val sobra = sobrar()
                val recusa = DiscoDoPreparo { _, op, alvo ->
                    Falha.RECUSAR.takeIf { op == operacao && alvo == (if (op == "apagar") c.pastas.de(estado) else c.pastas.trabalho) }
                }
                assertWithMessage("$nome $operacao").that(chaveDa(preparar(zip(), c.preparo(recusa, trava)))).isEqualTo(chave)
                assertWithMessage("$nome $operacao").that(sobra.exists()).isTrue()
                assertWithMessage("$nome $operacao").that(trava.estado.value).isEqualTo(EstadoDaTrava.LIVRE)
            }

            sobrar()
            val disco = DiscoDoPreparo()
            val preparo = c.preparo(disco, trava)
            assertThat(preparar(zip(), preparo).exceptionOrNull()).isNull()
            val apagou = disco.operacoes.indexOf("apagar restauracao_local/$nome")
            val sincronizou = "sincronizar pasta no_backup/restauracao_local"
            assertThat(disco.operacoes.subList(apagou - 1, apagou + 2))
                .containsExactly(sincronizou, "apagar restauracao_local/$nome", sincronizou).inOrder()
            assertThat(File(c.preparando, "novo/sobra.txt").exists()).isFalse()
            runBlocking { preparo.descartar() }
        }
    }

    // ---- sincronização recusada ----

    @Test
    fun `aparelho que nao sincroniza uma pasta oficial e recusado antes de criar qualquer coisa`() {
        for (pasta in listOf(c.noBackup, c.pastas.arquivos, c.pastas.banco.parentFile!!)) {
            val disco = DiscoDoPreparo { _, _, alvo -> Falha.RECUSAR.takeIf { alvo == pasta } }
            exigirFalha(zip(), TextoBackupLocal.GRAVACAO_NAO_CONFIRMADA, pasta.name, c.preparo(disco, trava))
            assertThat(c.pastas.trabalho.exists()).isFalse()
        }
    }

    @Test
    fun `renomeacao recusada na confirmacao apaga o pacote e diz que nada mudou`() {
        val antes = c.oficial()
        val preparo = c.preparo(DiscoDoPreparo { _, op, _ -> Falha.RECUSAR.takeIf { op == "mover" } }, trava)
        assertThat(preparar(zip(), preparo).isSuccess).isTrue()
        assertThat(chaveDa(runBlocking { preparo.confirmar() })).isEqualTo(TextoBackupLocal.PREPARO_RECUSADO)
        exigirNadaMudou(antes, "renomeação recusada")
    }

    @Test
    fun `depois de renomear, qualquer problema ainda e sucesso e a trava fica`() {
        for (falha in listOf(Falha.RECUSAR, Falha.FALTAR_MEMORIA)) {
            var renomeou = false
            val disco = DiscoDoPreparo { _, op, _ ->
                if (op == "mover") renomeou = true
                falha.takeIf { renomeou && op == "sincronizar pasta" }
            }
            val preparo = c.preparo(disco, trava)
            assertThat(preparar(zip(), preparo).isSuccess).isTrue()
            assertWithMessage("$falha").that(runBlocking { preparo.confirmar() }.isSuccess).isTrue()
            assertThat(c.pronto.isDirectory).isTrue()
            assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.LOCAL)
            // Como o fim do processo.
            c.pastas.trabalho.deleteRecursively()
            trava.soltar(EstadoDaTrava.LOCAL)
        }
    }

    // ---- trava, descarte e cancelamento ----

    @Test
    fun `segunda restauracao falha na hora e nao atrapalha a primeira`() {
        val preparo = c.preparo(trava = trava)
        assertThat(preparar(zip(), preparo).isSuccess).isTrue()
        for (outra in listOf(preparo, c.preparo(trava = trava))) {
            assertThat(chaveDa(preparar(zip(), outra))).isEqualTo(TextoBackupLocal.RESTAURACAO_EM_ANDAMENTO)
        }
        assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.LOCAL)
        assertThat(runBlocking { preparo.confirmar() }.isSuccess).isTrue()
    }

    @Test
    fun `com a nuvem restaurando, a local falha na hora e a trava continua com ela`() {
        trava.tentarPegar(EstadoDaTrava.NUVEM)
        assertThat(chaveDa(preparar(zip()))).isEqualTo(TextoBackupLocal.RESTAURACAO_EM_ANDAMENTO)
        assertThat(trava.estado.value).isEqualTo(EstadoDaTrava.NUVEM)
        assertThat(c.pastas.trabalho.exists()).isFalse()
    }

    @Test
    fun `descartar apaga o pacote, e sem pacote confirmar falha e descartar nao faz nada`() {
        val antes = c.oficial()
        val preparo = c.preparo(trava = trava)
        assertThat(chaveDa(runBlocking { preparo.confirmar() })).isEqualTo(TextoBackupLocal.PREPARO_RECUSADO)
        preparar(zip(), preparo)
        runBlocking { preparo.descartar(); preparo.descartar() }
        exigirNadaMudou(antes, "descartado")
        assertThat(chaveDa(runBlocking { preparo.confirmar() })).isEqualTo(TextoBackupLocal.PREPARO_RECUSADO)

        preparar(zip(), preparo)
        runBlocking { preparo.confirmar(); preparo.descartar() }
        assertThat(c.pronto.isDirectory).isTrue()
    }

    private fun cancelando(disco: DiscoDoPreparo, origem: InputStream): Job {
        lateinit var job: Job
        val preparo = c.preparo(disco, trava)
        runBlocking {
            job = launch { preparo.preparar(origem, null, primeiroUso = false); throw AssertionError("não foi cancelado") }
            emCurso = job
        }
        return job
    }

    private var emCurso: Job? = null

    @Test
    fun `cancelar no meio da leitura apaga o pacote e solta a trava`() {
        val antes = c.oficial()
        val grande = zip { put("files/comprovantes/grande.jpg", Random(1).nextBytes(2_000_000)) }
        var entregues = 0
        val origem = object : FilterInputStream(ByteArrayInputStream(grande)) {
            override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also {
                entregues += it
                if (entregues > 65_536) emCurso?.cancel()
            }
        }
        assertThat(cancelando(DiscoDoPreparo(), origem).isCancelled).isTrue()
        assertThat(entregues).isLessThan(grande.size)
        exigirNadaMudou(antes, "cancelado na leitura")
    }

    /** O cancelamento chega com tudo pronto: quem chamou não recebe o resultado, e a trava não pode ficar presa. */
    @Test
    fun `cancelar na ultima operacao tambem apaga o pacote e solta a trava`() {
        val antes = c.oficial()
        val disco = DiscoDoPreparo(aoOperar = { op, alvo -> if (op == "sincronizar pasta" && alvo == c.noBackup && c.preparando.exists()) emCurso?.cancel() })
        assertThat(cancelando(disco, ByteArrayInputStream(zip())).isCancelled).isTrue()
        assertThat(disco.operacoes).contains("apagar restauracao_local/preparando")
        exigirNadaMudou(antes, "cancelado no fim")
    }

    /** Sem o resultado, quem chamou não encerraria o processo com `pronto/` no disco. */
    @Test
    fun `cancelar durante a confirmacao nao perde o resultado`() {
        var resultado: Result<Unit>? = null
        val preparo = c.preparo(DiscoDoPreparo(aoOperar = { op, _ -> if (op == "mover") emCurso?.cancel() }), trava)
        preparar(zip(), preparo)
        runBlocking { emCurso = launch { resultado = preparo.confirmar() } }
        assertThat(emCurso!!.isCancelled).isTrue()
        assertThat(resultado?.isSuccess).isTrue()
        assertThat(c.pronto.isDirectory).isTrue()
    }
}
