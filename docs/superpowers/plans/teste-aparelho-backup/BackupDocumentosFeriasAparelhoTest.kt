package br.com.tlmacedo.meuponto.backup

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.AdicionarDocumentoFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ExcluirDocumentoFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ResultadoDocumento
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ResultadoExcluirDocumento
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.Properties
import java.util.zip.ZipInputStream
import javax.inject.Inject

/**
 * Validação ponta a ponta, NO APARELHO, de que o backup completo e a restauração levam junto
 * os documentos das férias (linha em `documentos_ferias` + arquivo em
 * `files/comprovantes/ausencias/documentos_ferias/`), usando o grafo Hilt real do app
 * (Room real, `filesDir` real, mesmos casos de uso e repositório da tela de backup).
 *
 * ATENÇÃO: roda sobre o banco REAL do app instalado e a etapa 2 RESTAURA um backup por cima dele.
 * Por isso cada etapa só roda com o argumento `-e zz_teste_pr90 sim`; sem ele, o teste é ignorado
 * (um `connectedAndroidTest` comum não executa nada aqui). Faça backup (tar) do app antes.
 *
 * Etapas, cada uma num processo separado (`am instrument -e class ...#etapaN`):
 * 1. cria um PDF de teste e o anexa, pelo caso de uso, a uma férias existente (`-e ausencia_id N`);
 * 2. gera o backup completo, confere o ZIP, exclui o documento e restaura o ZIP;
 * 3. (processo novo) confere que a linha e o arquivo voltaram idênticos;
 * 4. exclui o documento de teste, apaga os temporários e confere a limpeza.
 */
@HiltAndroidTest
class BackupDocumentosFeriasAparelhoTest {

    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject lateinit var database: MeuPontoDatabase
    @Inject lateinit var backupRepository: BackupRepository
    @Inject lateinit var adicionarDocumento: AdicionarDocumentoFeriasUseCase
    @Inject lateinit var excluirDocumento: ExcluirDocumentoFeriasUseCase
    @Inject lateinit var storage: DocumentoFeriasStorage

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val args get() = InstrumentationRegistry.getArguments()

    private val arquivoEstado get() = File(context.cacheDir, "zz_teste_pr90_estado.properties")
    private val arquivoZip get() = File(context.cacheDir, "zz_teste_pr90_backup.zip")
    private val arquivoPdf get() = File(context.cacheDir, "zz_teste_pr90_origem.pdf")
    private val pastaDocumentos
        get() = File(context.filesDir, "comprovantes/${DocumentoFeriasStorage.PREFIXO_DOCUMENTOS}")

    @Before
    fun preparar() {
        // Guarda de segurança: sem o argumento explícito nada roda (e nada é injetado).
        assumeTrue(
            "Teste destrutivo: exige -e zz_teste_pr90 sim",
            args.getString("zz_teste_pr90") == "sim"
        )
        hilt.inject()
    }

    // ---------------------------------------------------------------------------------------

    @Test
    fun etapa1_criaDocumentoDeTeste() = runBlocking {
        assertFalse("Já existe estado de uma execução anterior: limpe antes", arquivoEstado.exists())
        val ausenciaId = args.getString("ausencia_id")?.toLongOrNull()
        assertNotNull("Informe -e ausencia_id <id de uma férias existente>", ausenciaId)

        val dao = database.documentoFeriasDao()
        val existentes = dao.listarTodos()
        assertTrue(
            "Já existe documento de teste ZZ_TESTE_PR90",
            existentes.none { it.nome?.startsWith(PREFIXO) == true }
        )

        val estado = Properties()
        estado["pasta_documentos_existia"] = pastaDocumentos.exists().toString()
        estado["documentos_antes"] = existentes.size.toString()
        estado["pontos_antes"] = contar("pontos").toString()
        estado["ausencias_antes"] = contar("ausencias").toString()

        gerarPdf(arquivoPdf)
        val resultado = adicionarDocumento(
            ausenciaId = ausenciaId!!,
            tipo = TipoDocumentoFerias.OUTRO,
            nome = "${PREFIXO}_documento",
            uri = Uri.fromFile(arquivoPdf)
        )
        assertTrue("Falha ao anexar: $resultado", resultado is ResultadoDocumento.Sucesso)
        val doc = (resultado as ResultadoDocumento.Sucesso).documento

        val arquivo = storage.arquivo(doc.arquivoPath)
        assertTrue(arquivo.isFile)
        estado["documento_id"] = doc.id.toString()
        estado["arquivo_path"] = doc.arquivoPath
        estado["arquivo_sha256"] = sha256(arquivo)
        estado["arquivo_tamanho"] = arquivo.length().toString()
        linhaBruta(database.openHelper.readableDatabase.query(SQL_LINHA, arrayOf(doc.id)))!!
            .forEach { (coluna, valor) -> estado["linha.$coluna"] = valor ?: NULO }

        arquivoEstado.outputStream().use { estado.store(it, "ZZ_TESTE_PR90") }
    }

    @Test
    fun etapa2_backupExcluiERestaura() = runBlocking {
        val estado = carregarEstado()
        val id = estado.getProperty("documento_id").toLong()
        val path = estado.getProperty("arquivo_path")
        val sha = estado.getProperty("arquivo_sha256")
        val linhaEsperada = linhaDoEstado(estado)

        // Antes do backup: linha e arquivo presentes como na etapa 1.
        assertEquals(
            linhaEsperada,
            linhaBruta(database.openHelper.readableDatabase.query(SQL_LINHA, arrayOf(id)))
        )
        assertEquals(sha, sha256(storage.arquivo(path)))

        // 1) Backup completo pelo mesmo método da exportação da tela de backup.
        arquivoZip.delete()
        val exportacao = backupRepository.exportarBanco(FileOutputStream(arquivoZip))
        assertTrue("Exportação falhou: ${exportacao.exceptionOrNull()}", exportacao.isSuccess)

        // 2) O ZIP tem o arquivo (mesmo hash) e o banco com a linha (mesmas colunas).
        var shaNoZip: String? = null
        val bancoDoZip = File(context.cacheDir, "zz_teste_pr90_banco_do_zip.db")
        ZipInputStream(FileInputStream(arquivoZip).buffered()).use { zip ->
            var entrada = zip.nextEntry
            while (entrada != null) {
                when (entrada.name) {
                    "files/comprovantes/$path" -> shaNoZip = sha256(zip)
                    "database/${MeuPontoDatabase.DATABASE_NAME}" ->
                        bancoDoZip.outputStream().use { zip.copyTo(it) }
                }
                zip.closeEntry()
                entrada = zip.nextEntry
            }
        }
        assertEquals("Arquivo do documento no ZIP", sha, shaNoZip)
        try {
            SQLiteDatabase.openDatabase(bancoDoZip.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                assertEquals(
                    "Linha do documento no banco do ZIP",
                    linhaEsperada,
                    linhaBruta(db.rawQuery(SQL_LINHA, arrayOf(id.toString())))
                )
            }
        } finally {
            // O banco do ZIP é uma cópia dos dados reais: apaga também os arquivos auxiliares.
            listOf("", "-journal", "-wal", "-shm").forEach { File(bancoDoZip.path + it).delete() }
        }

        // 3) Exclui o documento pelo caso de uso: linha e arquivo somem.
        assertEquals(ResultadoExcluirDocumento.Sucesso, excluirDocumento(id))
        assertEquals(null, database.documentoFeriasDao().buscarPorId(id))
        assertFalse(storage.arquivo(path).exists())

        // 4) Restaura o ZIP pelo mesmo método da importação da tela de backup.
        //    Depois disso o Room fica fechado: a conferência é feita na etapa 3, em outro processo.
        val restauracao = backupRepository.importarBanco(FileInputStream(arquivoZip))
        assertTrue("Restauração falhou: ${restauracao.exceptionOrNull()}", restauracao.isSuccess)
    }

    @Test
    fun etapa3_confereRestauracao() = runBlocking {
        val estado = carregarEstado()
        val id = estado.getProperty("documento_id").toLong()
        val arquivo = storage.arquivo(estado.getProperty("arquivo_path"))

        val db = database.openHelper.readableDatabase
        assertEquals(linhaDoEstado(estado), linhaBruta(db.query(SQL_LINHA, arrayOf(id))))
        assertTrue("Arquivo do documento não voltou", arquivo.isFile)
        assertEquals(estado.getProperty("arquivo_tamanho").toLong(), arquivo.length())
        assertEquals(estado.getProperty("arquivo_sha256"), sha256(arquivo))

        db.query("PRAGMA integrity_check").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("ok", c.getString(0))
        }
        assertEquals(estado.getProperty("pontos_antes").toInt(), contar("pontos"))
        assertEquals(estado.getProperty("ausencias_antes").toInt(), contar("ausencias"))
        assertEquals(estado.getProperty("documentos_antes").toInt() + 1, contar("documentos_ferias"))
    }

    @Test
    fun etapa4_limpa() = runBlocking {
        val estado = carregarEstado()
        val id = estado.getProperty("documento_id").toLong()
        val arquivo = storage.arquivo(estado.getProperty("arquivo_path"))

        if (database.documentoFeriasDao().buscarPorId(id) != null) {
            assertEquals(ResultadoExcluirDocumento.Sucesso, excluirDocumento(id))
        }
        assertEquals(null, database.documentoFeriasDao().buscarPorId(id))
        if (arquivo.exists()) arquivo.delete()
        assertFalse(arquivo.exists())

        // Remove só as pastas vazias que o teste criou (ausencia_N, emprego_N e, se não existia, a raiz).
        val pastaAusencia = arquivo.parentFile!!
        val pastaEmprego = pastaAusencia.parentFile!!
        listOf(pastaAusencia, pastaEmprego).forEach { if (it.list()?.isEmpty() == true) it.delete() }
        if (estado.getProperty("pasta_documentos_existia") == "false" &&
            pastaDocumentos.list()?.isEmpty() == true
        ) {
            pastaDocumentos.delete()
        }

        assertEquals(estado.getProperty("documentos_antes").toInt(), contar("documentos_ferias"))
        assertEquals(estado.getProperty("pontos_antes").toInt(), contar("pontos"))
        assertEquals(estado.getProperty("ausencias_antes").toInt(), contar("ausencias"))

        // O ZIP tem uma cópia dos dados reais: não pode ficar no cache.
        arquivoZip.delete()
        arquivoPdf.delete()
        arquivoEstado.delete()
        assertFalse(arquivoZip.exists())
    }

    // ---------------------------------------------------------------------------------------

    private fun contar(tabela: String): Int =
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $tabela").use {
            it.moveToFirst(); it.getInt(0)
        }

    private fun carregarEstado(): Properties {
        assertTrue("Estado da etapa 1 não encontrado", arquivoEstado.exists())
        return Properties().apply { arquivoEstado.inputStream().use { load(it) } }
    }

    private fun linhaDoEstado(estado: Properties): Map<String, String?> =
        estado.stringPropertyNames()
            .filter { it.startsWith("linha.") }
            .associate { it.removePrefix("linha.") to estado.getProperty(it).takeIf { v -> v != NULO } }

    /** Todas as colunas da primeira linha do cursor, como texto (ou null se não há linha). */
    private fun linhaBruta(cursor: Cursor): Map<String, String?>? = cursor.use { c ->
        if (!c.moveToFirst()) return null
        (0 until c.columnCount).associate { c.getColumnName(it) to c.getString(it) }
    }

    private fun gerarPdf(destino: File) {
        val pdf = PdfDocument()
        try {
            val pagina = pdf.startPage(PdfDocument.PageInfo.Builder(300, 200, 1).create())
            pagina.canvas.drawText("$PREFIXO documento de teste", 20f, 100f, Paint())
            pdf.finishPage(pagina)
            destino.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
    }

    private fun sha256(arquivo: File): String = arquivo.inputStream().use { sha256(it) }

    private fun sha256(entrada: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val lidos = entrada.read(buffer)
            if (lidos < 0) break
            digest.update(buffer, 0, lidos)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val PREFIXO = "ZZ_TESTE_PR90"
        const val NULO = "\u0000NULL"
        const val SQL_LINHA = "SELECT * FROM documentos_ferias WHERE id = ?"
    }
}
