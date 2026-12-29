// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/foto/AusenciaImageStorage.kt
package br.com.tlmacedo.meuponto.util.foto

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Armazenamento de imagens de comprovante de ausência.
 *
 * Pipeline idêntico ao de pontos:
 * - Resize max 1920px
 * - Compressão JPEG qualidade 85
 * - Diretório organizado por emprego/ano/mês
 * - Nomenclatura: ausencia_{id}_{timestamp}.jpg
 * - Compatibilidade com referências legadas contendo apenas o nome do arquivo
 */
@Singleton
class AusenciaImageStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val ROOT_DIR = "comprovantes"
        private const val AUSENCIA_DIR = "ausencias"
        private const val IMAGE_QUALITY = 85
        private const val MAX_IMAGE_DIMENSION = 1920
        private const val THUMBNAIL_SIZE = 200
    }

    private val timestampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    fun getRootDirectory(): File =
        File(context.filesDir, ROOT_DIR).apply { if (!exists()) mkdirs() }

    suspend fun saveFromUri(
        uri: Uri,
        empregoId: Long,
        ausenciaId: Long,
        data: LocalDate
    ): String? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (originalBitmap == null) {
                Timber.w("Falha ao decodificar bitmap da URI de ausência")
                return@withContext null
            }

            val resizedBitmap = resizeIfNeeded(originalBitmap)
            val result = saveBitmap(resizedBitmap, empregoId, ausenciaId, data)

            if (resizedBitmap !== originalBitmap) resizedBitmap.recycle()
            originalBitmap.recycle()

            result
        } catch (e: Exception) {
            Timber.e(e, "Falha ao salvar imagem de ausência do URI")
            null
        }
    }

    suspend fun saveFromBitmap(
        bitmap: Bitmap,
        empregoId: Long,
        ausenciaId: Long,
        data: LocalDate
    ): String? = withContext(Dispatchers.IO) {
        try {
            val resized = resizeIfNeeded(bitmap)
            val result = saveBitmap(resized, empregoId, ausenciaId, data)
            if (resized !== bitmap) resized.recycle()
            result
        } catch (e: Exception) {
            Timber.e(e, "Falha ao salvar bitmap de ausência")
            null
        }
    }

    private fun saveBitmap(
        bitmap: Bitmap,
        empregoId: Long,
        ausenciaId: Long,
        data: LocalDate
    ): String? {
        return try {
            val directory = getOrCreateDirectory(empregoId, data)
            val timestamp = LocalDateTime.now().format(timestampFormatter)
            val fileName = "ausencia_${ausenciaId}_$timestamp.jpg"
            val file = File(directory, fileName)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, IMAGE_QUALITY, out)
                out.flush()
            }

            getRelativePath(empregoId, data, fileName)
        } catch (e: Exception) {
            Timber.e(e, "Falha ao gravar arquivo de imagem de ausência")
            null
        }
    }

    suspend fun loadBitmap(relativePath: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = getFileFromRelativePath(relativePath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)
            else {
                Timber.w("Arquivo de ausência não encontrado"); null
            }
        } catch (e: Exception) {
            Timber.e(e, "Falha ao carregar bitmap de ausência")
            null
        }
    }

    fun getAbsoluteFile(relativePath: String): File = getFileFromRelativePath(relativePath)

    fun exists(relativePath: String): Boolean = try {
        getFileFromRelativePath(relativePath).exists()
    } catch (e: Exception) {
        false
    }

    suspend fun delete(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = getFileFromRelativePath(relativePath)
            if (file.exists()) file.delete() else true
        } catch (e: Exception) {
            Timber.e(e, "Falha ao deletar imagem de ausência")
            false
        }
    }

    private fun getOrCreateDirectory(empregoId: Long, data: LocalDate): File {
        val path = "$AUSENCIA_DIR/emprego_$empregoId/${data.year}/${
            String.format(
                "%02d",
                data.monthValue
            )
        }"
        return File(getRootDirectory(), path).apply { if (!exists()) mkdirs() }
    }

    private fun getRelativePath(empregoId: Long, data: LocalDate, fileName: String): String =
        "$AUSENCIA_DIR/emprego_$empregoId/${data.year}/${
            String.format(
                "%02d",
                data.monthValue
            )
        }/$fileName"

    /**
     * Resolve o caminho persistido da imagem de ausência.
     *
     * O formato atual armazena o caminho relativo completo:
     * ausencias/emprego_<id>/<ano>/<mes>/<arquivo>.
     *
     * Versões antigas podiam armazenar somente o nome do arquivo. Para manter
     * compatibilidade com backups anteriores, nomes simples são procurados
     * recursivamente dentro da árvore de imagens de ausências.
     */
    private fun getFileFromRelativePath(relativePath: String): File {
        val normalizedPath = relativePath
            .trim()
            .replace('\\', '/')
            .removePrefix("/")

        require(normalizedPath.isNotBlank()) {
            textoTecnico("Caminho da imagem de ausência está vazio")
        }

        val pathParts = normalizedPath
            .split('/')
            .filter { it.isNotBlank() }

        require(".." !in pathParts) {
            textoTecnico("Caminho inválido para imagem de ausência")
        }

        val rootDirectory = getRootDirectory().canonicalFile
        val directFile = File(rootDirectory, normalizedPath).canonicalFile

        require(
            directFile.path == rootDirectory.path ||
                    directFile.path.startsWith(rootDirectory.path + File.separator)
        ) {
            textoTecnico("Caminho fora do diretório de comprovantes")
        }

        if (directFile.exists()) {
            return directFile
        }

        /*
         * Compatibilidade com registros antigos que armazenaram apenas o
         * nome do arquivo, sem o caminho relativo completo.
         */
        if (pathParts.size == 1) {
            val legacyFileName = pathParts.first()
            val absencesRoot = File(rootDirectory, AUSENCIA_DIR)

            val legacyMatch = absencesRoot
                .takeIf { it.exists() && it.isDirectory }
                ?.walkTopDown()
                ?.firstOrNull { candidate ->
                    candidate.isFile && candidate.name == legacyFileName
                }

            if (legacyMatch != null) {
                Timber.i(
                    "Imagem de ausência legada localizada: %s",
                    legacyMatch.relativeTo(rootDirectory).invariantSeparatorsPath
                )
                return legacyMatch
            }
        }

        return directFile
    }

    private fun resizeIfNeeded(bitmap: Bitmap): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= MAX_IMAGE_DIMENSION && h <= MAX_IMAGE_DIMENSION) return bitmap
        val ratio = minOf(MAX_IMAGE_DIMENSION.toFloat() / w, MAX_IMAGE_DIMENSION.toFloat() / h)
        return try {
            Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt(), (h * ratio).toInt(), true)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao redimensionar bitmap de ausência. Retornando original.")
            bitmap
        }
    }
}
