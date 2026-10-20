// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/foto/DocumentoFeriasStorage.kt
package br.com.tlmacedo.meuponto.util.foto

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/** Resultado de guardar um documento das férias em disco. */
sealed interface ResultadoArmazenamento {
    /** [relativePath] é relativo a `filesDir/comprovantes`. */
    data class Salvo(
        val relativePath: String,
        val mimeType: String,
        val tamanhoBytes: Long,
        val hash: String?
    ) : ResultadoArmazenamento

    /** Arquivo que o app não aceita (tipo ou tamanho). */
    data class Recusado(val mensagem: String) : ResultadoArmazenamento

    /** Arquivo aceito em tese, mas que não pôde ser lido ou gravado. */
    data class Erro(val mensagem: String) : ResultadoArmazenamento
}

/**
 * Abre PDFs com [PdfRenderer]. Fica separado do armazenamento porque o PdfRenderer real
 * não roda na JVM (Robolectric), o que permite trocá-lo nos testes.
 */
@Singleton
class LeitorPdf @Inject constructor() {
    /** Número de páginas do PDF, ou 0 se não abre (corrompido, protegido por senha etc.). */
    fun contarPaginas(arquivo: File): Int = try {
        ParcelFileDescriptor.open(arquivo, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { it.pageCount }
        }
    } catch (e: Exception) {
        Timber.w(e, "PDF inválido")
        0
    }
}

/**
 * Armazenamento dos documentos das férias (aviso, recibo e outros).
 *
 * - Imagem: decodificada, reduzida (lado máximo 1920) e recomprimida em JPEG qualidade 85,
 *   reaproveitando [ImageResizer] e [ImageCompressor] como no comprovante de ausência.
 * - PDF: copiado como está, depois de validado com [PdfRenderer].
 * - Limite de [LIMITE_PDF_BYTES] por arquivo importado (vale para imagem e PDF).
 * - Nunca deixa arquivo parcial: tudo é gravado em arquivo temporário (`.tmp`) e só
 *   renomeado ao final; qualquer falha apaga os temporários.
 *
 * Caminho: `comprovantes/ausencias/documentos_ferias/emprego_{id}/ausencia_{id}/doc_{timestamp}.{jpg|pdf}`.
 * Essa pasta é preservada por `ComprovanteImageStorage.cleanupOrphanImages` e entra no backup completo.
 */
@Singleton
class DocumentoFeriasStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val imageCompressor: ImageCompressor,
    private val imageResizer: ImageResizer,
    private val hashCalculator: ImageHashCalculator,
    private val leitorPdf: LeitorPdf
) {
    companion object {
        /** Limite de tamanho por arquivo importado (25 MB). */
        const val LIMITE_PDF_BYTES = 25L * 1024 * 1024

        /** Prefixo relativo (a `comprovantes`) dos documentos das férias. */
        const val PREFIXO_DOCUMENTOS = "ausencias/documentos_ferias"

        private const val ROOT_DIR = "comprovantes"
        private const val QUALIDADE_JPEG = 85
        private const val LADO_MAXIMO = 1920
        private const val MIME_JPEG = "image/jpeg"
        private const val MIME_PDF = "application/pdf"
        private const val SUFIXO_TEMPORARIO = ".tmp"

        private const val MSG_TIPO_NAO_ACEITO =
            "Tipo de arquivo não aceito. Escolha uma imagem ou PDF."
        private const val MSG_ACIMA_LIMITE =
            "O arquivo tem mais de 25 MB. Escolha um arquivo menor."
        private const val MSG_IMAGEM_INVALIDA =
            "Não foi possível abrir a imagem. O arquivo pode estar corrompido."
        private const val MSG_PDF_INVALIDO =
            "Não foi possível abrir o PDF. O arquivo pode estar corrompido ou protegido por senha."
        private const val MSG_INACESSIVEL =
            "Não foi possível ler o arquivo. Verifique se ele ainda existe e tente de novo."
    }

    private val formatoNome = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS")

    private enum class Tipo { IMAGEM, PDF }

    /** Importa o conteúdo de [uri] como documento da férias [ausenciaId]. */
    suspend fun salvar(uri: Uri, empregoId: Long, ausenciaId: Long): ResultadoArmazenamento =
        withContext(Dispatchers.IO) {
            val diretorio = File(
                raiz(),
                "$PREFIXO_DOCUMENTOS/emprego_$empregoId/ausencia_$ausenciaId"
            )
            val temporarios = mutableListOf<File>()
            try {
                if (!diretorio.exists() && !diretorio.mkdirs()) return@withContext erroInacessivel()

                // 1) Copia a origem para um temporário, respeitando o limite de tamanho.
                val entrada = File(diretorio, "entrada_${System.nanoTime()}$SUFIXO_TEMPORARIO")
                temporarios += entrada
                val copiado = copiarLimitado(uri, entrada)
                if (copiado == null) return@withContext erroInacessivel()
                if (copiado < 0) return@withContext ResultadoArmazenamento.Recusado(MSG_ACIMA_LIMITE)

                // 2) Decide o tipo pelo conteúdo, com o MIME informado como apoio.
                val tipo = detectarTipo(entrada, context.contentResolver.getType(uri))
                    ?: return@withContext ResultadoArmazenamento.Recusado(MSG_TIPO_NAO_ACEITO)

                when (tipo) {
                    Tipo.IMAGEM -> salvarImagem(entrada, diretorio, empregoId, ausenciaId, temporarios)
                    Tipo.PDF -> salvarPdf(entrada, diretorio, empregoId, ausenciaId)
                }
            } catch (e: Exception) {
                Timber.e(e, "Falha ao importar documento das férias")
                erroInacessivel()
            } finally {
                temporarios.forEach { if (it.exists() && !it.delete()) Timber.w("Temporário não apagado") }
            }
        }

    /** Arquivo absoluto de um caminho relativo a `comprovantes`; recusa caminhos fora da pasta. */
    fun arquivo(relativePath: String): File {
        val normalizado = relativePath.trim().replace('\\', '/').removePrefix("/")
        require(normalizado.isNotBlank()) { "Caminho do documento está vazio" }
        require(".." !in normalizado.split('/')) { "Caminho inválido para documento" }
        val raiz = raiz().canonicalFile
        val arquivo = File(raiz, normalizado).canonicalFile
        require(arquivo.path.startsWith(raiz.path + File.separator)) {
            "Caminho fora do diretório de comprovantes"
        }
        return arquivo
    }

    /** Apaga o arquivo; devolve `false` se ele não existe ou não pôde ser apagado. */
    suspend fun remover(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val arquivo = arquivo(relativePath)
            arquivo.isFile && arquivo.delete()
        } catch (e: Exception) {
            Timber.w(e, "Falha ao remover documento das férias")
            false
        }
    }

    // ------------------------------------------------------------------------

    private fun salvarImagem(
        entrada: File,
        diretorio: File,
        empregoId: Long,
        ausenciaId: Long,
        temporarios: MutableList<File>
    ): ResultadoArmazenamento {
        val bitmap = imageResizer.loadAndResize(entrada, LADO_MAXIMO)
            ?: return ResultadoArmazenamento.Erro(MSG_IMAGEM_INVALIDA)
        val bytes = try {
            imageCompressor.compressToJpeg(bitmap, QUALIDADE_JPEG)
        } finally {
            bitmap.recycle()
        }
        val saida = File(diretorio, "saida_${System.nanoTime()}$SUFIXO_TEMPORARIO")
        temporarios += saida
        saida.writeBytes(bytes)
        return promover(saida, diretorio, empregoId, ausenciaId, "jpg", MIME_JPEG)
    }

    private fun salvarPdf(
        entrada: File,
        diretorio: File,
        empregoId: Long,
        ausenciaId: Long
    ): ResultadoArmazenamento {
        if (!pdfValido(entrada)) return ResultadoArmazenamento.Erro(MSG_PDF_INVALIDO)
        // O temporário de entrada já é a cópia byte a byte; basta promovê-lo.
        return promover(entrada, diretorio, empregoId, ausenciaId, "pdf", MIME_PDF)
    }

    /** Renomeia o temporário para o nome final e monta o resultado. */
    private fun promover(
        temporario: File,
        diretorio: File,
        empregoId: Long,
        ausenciaId: Long,
        extensao: String,
        mime: String
    ): ResultadoArmazenamento {
        val base = "doc_${LocalDateTime.now().format(formatoNome)}"
        var final = File(diretorio, "$base.$extensao")
        var sufixo = 1
        while (final.exists()) final = File(diretorio, "${base}_${sufixo++}.$extensao")

        if (!temporario.renameTo(final)) return erroInacessivel()
        return ResultadoArmazenamento.Salvo(
            relativePath = final.relativeTo(raiz()).invariantSeparatorsPath,
            mimeType = mime,
            tamanhoBytes = final.length(),
            hash = hashCalculator.calculateSha256(final)
        ).also { Timber.d("Documento da férias salvo (emprego=$empregoId, ausencia=$ausenciaId)") }
    }

    /**
     * Copia [uri] para [destino] sem passar de [LIMITE_PDF_BYTES].
     * Devolve o total copiado, `-1` se passou do limite ou `null` se a origem não pôde ser lida.
     */
    private fun copiarLimitado(uri: Uri, destino: File): Long? {
        val entrada = context.contentResolver.openInputStream(uri) ?: return null
        return entrada.use { origem ->
            destino.outputStream().use { saida ->
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val lidos = origem.read(buffer)
                    if (lidos < 0) break
                    total += lidos
                    if (total > LIMITE_PDF_BYTES) return -1L
                    saida.write(buffer, 0, lidos)
                }
                total
            }
        }
    }

    /** Identifica o tipo pelos primeiros bytes; se não reconhece, usa o MIME informado. */
    private fun detectarTipo(arquivo: File, mimeInformado: String?): Tipo? {
        val cabecalho = ByteArray(16)
        val lidos = arquivo.inputStream().use { it.read(cabecalho) }
        if (lidos >= 5 && String(cabecalho, 0, 5, Charsets.ISO_8859_1) == "%PDF-") return Tipo.PDF
        val ehJpeg = lidos >= 3 && cabecalho[0] == 0xFF.toByte() &&
                cabecalho[1] == 0xD8.toByte() && cabecalho[2] == 0xFF.toByte()
        val ehPng = lidos >= 8 && cabecalho[0] == 0x89.toByte() &&
                String(cabecalho, 1, 3, Charsets.ISO_8859_1) == "PNG"
        val ehHeic = lidos >= 12 && String(cabecalho, 4, 4, Charsets.ISO_8859_1) == "ftyp"
        if (ehJpeg || ehPng || ehHeic) return Tipo.IMAGEM
        val mime = mimeInformado?.lowercase()
        return when {
            mime == MIME_PDF -> Tipo.PDF
            mime != null && mime.startsWith("image/") -> Tipo.IMAGEM
            else -> null
        }
    }

    /** O PDF é válido se abre e tem pelo menos uma página. */
    private fun pdfValido(arquivo: File): Boolean = leitorPdf.contarPaginas(arquivo) >= 1

    private fun erroInacessivel() = ResultadoArmazenamento.Erro(MSG_INACESSIVEL)

    private fun raiz(): File = File(context.filesDir, ROOT_DIR).apply { if (!exists()) mkdirs() }
}
