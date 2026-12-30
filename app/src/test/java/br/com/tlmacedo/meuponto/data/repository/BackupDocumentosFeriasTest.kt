package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Prova que o backup de imagens/comprovantes leva os documentos das férias (PDF e JPG) em
 * `comprovantes/ausencias/documentos_ferias/…` e que a restauração os religa pelos mesmos
 * caminhos relativos, sem permitir que uma entrada com `..` escape da pasta.
 */
@RunWith(RobolectricTestRunner::class)
// Application vazia: a MeuPontoApplication real abre o Room do app no mesmo meuponto.db em segundo plano
// e, com a máquina carregada, cria ou altera o arquivo no meio do teste (C-116).
@Config(sdk = [35], application = android.app.Application::class)
class BackupDocumentosFeriasTest {

    private lateinit var context: Context
    private lateinit var filesDirOriginal: File

    private val pdf = ByteArray(300) { (it * 7).toByte() } + "%PDF-1.4".toByteArray()
    private val jpg = ByteArray(500) { (it * 13).toByte() }

    private fun repo() = BackupRepositoryImpl(
        context = context,
        database = mockk(relaxed = true),
        checkpointManager = mockk(relaxed = true),
        preferencesDataStore = mockk(relaxed = true),
        preferencesRepository = mockk(relaxed = true)
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        filesDirOriginal = context.filesDir
        File(context.filesDir, "comprovantes").deleteRecursively()
    }

    @After
    fun limpar() {
        File(context.filesDir, "comprovantes").deleteRecursively()
        File(context.filesDir.parentFile, "fora.txt").delete()
        File(context.cacheDir, "fora.txt").delete()
        File(context.filesDir, "comprovantes_x").deleteRecursively()
        val banco = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        banco.delete()
        File(banco.path + "-wal").delete()
        File(banco.path + "-shm").delete()
    }

    /** Cria um banco SQLite real (vazio de tabelas do app) no caminho oficial do banco. */
    private fun criarBancoReal() {
        val db = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
        db.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(db, null).use {
            it.execSQL("CREATE TABLE t (id INTEGER PRIMARY KEY)")
            it.execSQL("INSERT INTO t VALUES (1)")
            // A restauração recusa banco sem versão de esquema ou de versão mais nova que a do app.
            it.version = MeuPontoDatabase.MIGRATIONS.maxOf { m -> m.endVersion }
            // Os testes comparam o arquivo byte a byte: sem isto, parte do conteúdo pode ficar no
            // WAL e ser consolidada depois, mudando o arquivo sem mudar os dados (o resultado
            // dependia da ordem dos testes).
            it.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { c -> c.moveToFirst() }
        }
    }

    private fun manifesto() = "backup_type=meuponto_full_zip\nversion=1\n" +
        "database=${MeuPontoDatabase.DATABASE_NAME}\n"

    /** ZIP completo válido (manifesto + banco real) acrescido de uma entrada maliciosa. */
    private fun zipCompletoMalicioso(entradaRuim: String): ByteArray {
        val bancoBytes = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).readBytes()
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use {
            it.putNextEntry(ZipEntry("manifest/backup_manifest.txt")); it.write(manifesto().toByteArray()); it.closeEntry()
            it.putNextEntry(ZipEntry("database/${MeuPontoDatabase.DATABASE_NAME}")); it.write(bancoBytes); it.closeEntry()
            it.putNextEntry(ZipEntry(entradaRuim)); it.write("x".toByteArray()); it.closeEntry()
        }
        return out.toByteArray()
    }

    private fun docs() = File(context.filesDir, "comprovantes/ausencias/documentos_ferias/emprego_1/ausencia_3")

    @Test
    fun `exporta e restaura PDF e JPG dos documentos das ferias pelos mesmos caminhos`() = runTest {
        docs().mkdirs()
        File(docs(), "aviso.pdf").writeBytes(pdf)
        File(docs(), "recibo.jpg").writeBytes(jpg)

        val zip = ByteArrayOutputStream()
        val exportados = repo().exportarImagens(zip).getOrThrow()
        assertThat(exportados).isEqualTo(2)

        // Aparelho "limpo": nada em comprovantes
        File(context.filesDir, "comprovantes").deleteRecursively()
        assertThat(docs().exists()).isFalse()

        val restaurados = repo().importarImagens(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        assertThat(restaurados).isEqualTo(2)
        assertThat(File(docs(), "aviso.pdf").readBytes()).isEqualTo(pdf)
        assertThat(File(docs(), "recibo.jpg").readBytes()).isEqualTo(jpg)
    }

    @Test
    fun `entrada de ZIP com pontos-pontos nao escapa da pasta de comprovantes`() = runTest {
        val zip = ByteArrayOutputStream()
        ZipOutputStream(zip).use {
            it.putNextEntry(ZipEntry("comprovantes/../../fora.txt"))
            it.write("malicioso".toByteArray())
            it.closeEntry()
            it.putNextEntry(ZipEntry("comprovantes/ausencias/documentos_ferias/emprego_1/ausencia_3/ok.pdf"))
            it.write(pdf)
            it.closeEntry()
        }

        val restaurados = repo().importarImagens(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        assertThat(restaurados).isEqualTo(1)
        assertThat(File(context.filesDir.parentFile, "fora.txt").exists()).isFalse()
        assertThat(File(context.filesDir, "fora.txt").exists()).isFalse()
        assertThat(File(docs(), "ok.pdf").readBytes()).isEqualTo(pdf)
    }

    @Test
    fun `limpeza de orfaos nao apaga JPG dos documentos das ferias`() = runTest {
        docs().mkdirs()
        val jpgDoc = File(docs(), "recibo.jpg").apply { writeBytes(jpg) }

        ComprovanteImageStorage(context).cleanupOrphanImages(emptySet())

        assertThat(jpgDoc.exists()).isTrue()
    }

    @Test
    fun `entrada comprovantes_x via pontos-pontos nao escreve fora da pasta`() = runTest {
        val zip = ByteArrayOutputStream()
        ZipOutputStream(zip).use {
            it.putNextEntry(ZipEntry("comprovantes/../comprovantes_x/a.bin"))
            it.write("x".toByteArray())
            it.closeEntry()
        }

        val restaurados = repo().importarImagens(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        assertThat(restaurados).isEqualTo(0)
        assertThat(File(context.filesDir, "comprovantes_x/a.bin").exists()).isFalse()
    }

    @Test
    fun `backup completo leva PDF e JPG e a restauracao os religa byte a byte`() = runTest {
        criarBancoReal()
        docs().mkdirs()
        File(docs(), "aviso.pdf").writeBytes(pdf)
        File(docs(), "recibo.jpg").writeBytes(jpg)

        val zip = ByteArrayOutputStream()
        repo().exportarBanco(zip).getOrThrow()

        val entradas = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zip.toByteArray())).use { z ->
            generateSequence { z.nextEntry }.forEach { entradas += it.name }
        }
        val base = "files/comprovantes/ausencias/documentos_ferias/emprego_1/ausencia_3"
        assertThat(entradas).containsAtLeast("$base/aviso.pdf", "$base/recibo.jpg")

        // Aparelho "novo": some a pasta de comprovantes
        File(context.filesDir, "comprovantes").deleteRecursively()
        assertThat(docs().exists()).isFalse()

        repo().importarBanco(ByteArrayInputStream(zip.toByteArray())).getOrThrow()

        assertThat(File(docs(), "aviso.pdf").readBytes()).isEqualTo(pdf)
        assertThat(File(docs(), "recibo.jpg").readBytes()).isEqualTo(jpg)
    }

    @Test
    fun `backup completo com entrada pontos-pontos e recusado e nao escapa do staging`() = runTest {
        criarBancoReal()
        docs().mkdirs()
        File(docs(), "aviso.pdf").writeBytes(pdf)
        val bancoAntes = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).readBytes()

        // staging = cacheDir/backup_restore_X/staging; staging/files/comprovantes + 4 ".." = cacheDir
        val escaparia = File(context.cacheDir, "fora.txt")
        escaparia.delete()

        val res = repo().importarBanco(
            ByteArrayInputStream(zipCompletoMalicioso("files/comprovantes/../../../../fora.txt"))
        )

        // (1) falha, (2) pelo motivo certo: a entrada insegura, não banco/manifesto ausentes
        assertThat(res.isFailure).isTrue()
        // A frase em português é conferida em TextosBackupLocalFidelidadeTest; aqui, a chave e a entrada.
        assertThat((res.exceptionOrNull() as? FalhaDominio)?.texto).isEqualTo(
            TextoBackupLocal.ENTRADA_INSEGURA.texto("files/comprovantes/../../../../fora.txt")
        )
        // (3) nada escapou do staging
        assertThat(escaparia.exists()).isFalse()
        // (4) arquivos oficiais intactos
        assertThat(File(docs(), "aviso.pdf").readBytes()).isEqualTo(pdf)
        assertThat(context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).readBytes())
            .isEqualTo(bancoAntes)
    }
}
