package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Dispara [naJanela] uma vez, na primeira consulta ao caminho do banco em que o arquivo não existe.
 *
 * É a costura da caracterização, sem tocar em produção: `aplicarStaging` pede o caminho do banco
 * logo depois de `limparDestinosAtuais()` apagar o banco e as quatro pastas, e antes de copiar o
 * banco do pacote. Só o [BackupRepositoryImpl] recebe este contexto; o Room usa o contexto base.
 */
class ContextoComGanchoNaJanela(base: Context, private val naJanela: () -> Unit) : ContextWrapper(base) {

    @Volatile
    var janelaAberta = false
        private set

    override fun getDatabasePath(name: String): File {
        val caminho = super.getDatabasePath(name)
        if (name == MeuPontoDatabase.DATABASE_NAME && !janelaAberta && !caminho.exists()) {
            janelaAberta = true
            naJanela()
        }
        return caminho
    }
}

/** Simula o processo morrendo: é [Error] para atravessar os `catch (e: Exception)` do fluxo. */
class QuedaSimulada : Error()

/**
 * Caracterização da C-122 (spec §2.1, §2.2 e §3): o fluxo de restauração local DE HOJE, observado
 * dentro da janela em que o caminho oficial fica sem banco (defeito D1).
 *
 * Os testes têm o prefixo `hoje` porque afirmam o defeito e ficam verdes. O PR que troca a
 * restauração (PR 3 do plano) inverte estas asserções.
 *
 * Monta um [MeuPontoDatabase] real, como em `di/DatabaseModule.kt`, com um emprego "Atual", e um
 * pacote no formato do backup com um banco de um emprego "Do backup" e uma foto. A Application é
 * vazia para que só o Room deste teste abra o `meuponto.db` (C-116).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class RestauracaoLocalJanelaTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var database: MeuPontoDatabase
    private lateinit var arquivoDb: File
    private lateinit var comprovantes: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        arquivoDb = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        comprovantes = File(context.filesDir, "comprovantes")

        database = bancoRoom(MeuPontoDatabase.DATABASE_NAME)
        runBlocking { database.empregoDao().inserir(EmpregoEntity(nome = "Atual")) }
        comprovantes.mkdirs()
        File(comprovantes, "atual.jpg").writeText("foto-atual")
    }

    @After
    fun limpar() {
        runCatching { database.close() }
        // Se a consulta na janela reabriu o banco, a conexão nova pode ter ficado fora do close() do Room.
        runCatching { database.openHelper.close() }
        context.deleteDatabase(MeuPontoDatabase.DATABASE_NAME)
        context.deleteDatabase(BANCO_DE_ORIGEM)
        comprovantes.deleteRecursively()
    }

    /** Room montado como em `di/DatabaseModule.kt`, sem `allowMainThreadQueries`. */
    private fun bancoRoom(nome: String): MeuPontoDatabase =
        Room.databaseBuilder(context, MeuPontoDatabase::class.java, nome)
            .addMigrations(*MeuPontoDatabase.MIGRATIONS)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()

    /** Banco na versão atual com um emprego "Do backup", como o backup local o grava (checkpoint TRUNCATE). */
    private fun bytesDoBancoDoBackup(): ByteArray {
        val origem = bancoRoom(BANCO_DE_ORIGEM)
        try {
            runBlocking { origem.empregoDao().inserir(EmpregoEntity(nome = "Do backup")) }
            origem.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        } finally {
            origem.close()
        }
        return context.getDatabasePath(BANCO_DE_ORIGEM).readBytes()
    }

    /** Pacote no formato do backup completo: manifesto, banco e uma foto de comprovante. */
    private fun pacote(): ByteArray {
        val manifesto = "backup_type=meuponto_full_zip\nversion=1\n" +
            "database=${MeuPontoDatabase.DATABASE_NAME}\n"
        val saida = ByteArrayOutputStream()
        ZipOutputStream(saida).use { zip ->
            fun entrada(nome: String, conteudo: ByteArray) {
                zip.putNextEntry(ZipEntry(nome)); zip.write(conteudo); zip.closeEntry()
            }
            entrada("manifest/backup_manifest.txt", manifesto.toByteArray())
            entrada("database/${MeuPontoDatabase.DATABASE_NAME}", bytesDoBancoDoBackup())
            entrada("files/comprovantes/a.jpg", "foto-do-backup".toByteArray())
        }
        return saida.toByteArray()
    }

    private fun repositorio(contexto: Context) = BackupRepositoryImpl(
        context = contexto,
        database = database,
        checkpointManager = DatabaseCheckpointManager(database),
        preferencesDataStore = mockk(relaxed = true),
        preferencesRepository = mockk(relaxed = true)
    )

    private fun restaurar(contexto: Context): Result<Unit> =
        runBlocking { repositorio(contexto).importarBanco(ByteArrayInputStream(pacote())) }

    private fun wal(db: File) = File(db.path + "-wal")

    /** Abre o arquivo em leitura e escrita (como o app abriria ao reiniciar), conta os empregos e fecha. */
    private fun empregosNoArquivo(db: File): Int =
        SQLiteDatabase.openDatabase(db.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { sqlite ->
            sqlite.rawQuery("SELECT COUNT(*) FROM empregos", null).use { it.moveToFirst(); it.getInt(0) }
        }

    @Test
    fun `hoje a restauracao deixa o caminho oficial sem banco`() {
        var haviaComprovantesNaJanela: Boolean? = null
        val contexto = ContextoComGanchoNaJanela(context) {
            haviaComprovantesNaJanela = comprovantes.exists()
        }

        val resultado = restaurar(contexto)

        assertWithMessage("a janela sem banco no caminho oficial foi vista").that(contexto.janelaAberta).isTrue()
        // D1: a janela inclui a remoção das quatro pastas.
        assertWithMessage("files/comprovantes existia na janela").that(haviaComprovantesNaJanela).isFalse()
        assertWithMessage("resultado: %s", resultado.exceptionOrNull()).that(resultado.isSuccess).isTrue()
        assertThat(File(comprovantes, "a.jpg").exists()).isTrue()
        assertThat(File(comprovantes, "atual.jpg").exists()).isFalse()
    }

    @Test
    fun `hoje consulta do DAO na janela nao termina no limite e nao recria o banco`() {
        var consultaTerminou = true
        var bancoExisteDepoisDaConsulta = true
        var consultaEncerrouAoInterromper = true
        val contexto = ContextoComGanchoNaJanela(context) {
            // Um widget, lembrete ou tarefa de fundo da MESMA instância do Room, já fechada.
            val consulta = Thread({
                runCatching { runBlocking { database.empregoDao().contarTodos() } }
            }, "c122-consulta-na-janela").apply { isDaemon = true }
            consulta.start()
            consulta.join(LIMITE_MS)
            consultaTerminou = !consulta.isAlive
            if (!consultaTerminou) {
                // Interrompe e espera terminar: a thread não pode seguir viva usando o Room
                // enquanto a restauração continua e o @After apaga o banco.
                consulta.interrupt()
                consulta.join(LIMITE_MS)
                consultaEncerrouAoInterromper = !consulta.isAlive
            }
            bancoExisteDepoisDaConsulta = arquivoDb.exists()
        }

        val resultado = restaurar(contexto)

        // Medido em 2026-12-29: a consulta do DAO depois de close() não termina no limite de 5 s (H1 não vale para os DAOs).
        assertWithMessage("a consulta na janela terminou em %s ms", LIMITE_MS).that(consultaTerminou).isFalse()
        assertWithMessage("a consulta recriou o banco no caminho oficial").that(bancoExisteDepoisDaConsulta).isFalse()
        assertWithMessage("a thread da consulta terminou depois de interrompida").that(consultaEncerrouAoInterromper).isTrue()
        assertWithMessage("resultado: %s", resultado.exceptionOrNull()).that(resultado.isSuccess).isTrue()
        assertWithMessage("empregos no banco restaurado").that(empregosNoArquivo(arquivoDb)).isEqualTo(1)
    }

    @Test
    fun `hoje outra instancia do Room na janela encobre o banco restaurado depois de reiniciar`() {
        var outra: MeuPontoDatabase? = null
        val lidoNaJanela = AtomicReference<Any?>()
        val contexto = ContextoComGanchoNaJanela(context) {
            // Outra instância do Room sobre o mesmo arquivo (foi o que a Application real fazia nos
            // testes da C-116): encontra o caminho vazio e cria um banco novo, em WAL.
            outra = bancoRoom(MeuPontoDatabase.DATABASE_NAME)
            lidoNaJanela.set(runBlocking { outra!!.empregoDao().contarTodos() })
        }

        val resultado = restaurar(contexto)

        // A imagem de processo morto é copiada ANTES de fechar a outra instância (foco de revisão F2).
        try {
            assertWithMessage("empregos lidos na janela (banco vazio recém-criado)").that(lidoNaJanela.get()).isEqualTo(0)
            // D2: a restauração devolve sucesso mesmo assim.
            assertWithMessage("resultado: %s", resultado.exceptionOrNull()).that(resultado.isSuccess).isTrue()

            val estado = "db=${arquivoDb.length()} bytes, wal existe=${wal(arquivoDb).exists()} " +
                "(${wal(arquivoDb).length()} bytes)"
            assertWithMessage("-wal ao lado do banco restaurado: %s", estado)
                .that(wal(arquivoDb).length()).isGreaterThan(0L)
            val imagem = File(pasta.newFolder(), MeuPontoDatabase.DATABASE_NAME)
            arquivoDb.copyTo(imagem)
            wal(arquivoDb).copyTo(wal(imagem))

            assertWithMessage("empregos depois de reiniciar (%s)", estado).that(empregosNoArquivo(imagem)).isEqualTo(0)
        } finally {
            runCatching { outra?.close() }
        }
    }

    @Test
    fun `hoje queda na janela deixa o aparelho sem banco e sem fotos`() {
        val contexto = ContextoComGanchoNaJanela(context) { throw QuedaSimulada() }

        val falha = runCatching { restaurar(contexto) }.exceptionOrNull()

        assertWithMessage("o que importarBanco propagou").that(falha).isInstanceOf(QuedaSimulada::class.java)
        assertWithMessage("databases/meuponto.db existe").that(arquivoDb.exists()).isFalse()
        assertWithMessage("files/comprovantes existe").that(comprovantes.exists()).isFalse()
    }

    private companion object {
        const val BANCO_DE_ORIGEM = "c122-banco-do-backup.db"
        const val LIMITE_MS = 5_000L
    }
}
