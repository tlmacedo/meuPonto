// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/foto/ImageHashCalculator.kt
package br.com.tlmacedo.meuponto.util.foto

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Utilitário para cálculo de hash SHA-256 de imagens.
 *
 * Usado para verificar a integridade de arquivos e detectar duplicatas.
 * Migrado de MD5 para SHA-256 para maior segurança na auditoria antifraude.
 *
 * @param context Contexto da aplicação para acesso ao ContentResolver
 *
 * @author Thiago
 * @since 10.0.0
 * @updated 15.0.0 - Migrado de MD5 para SHA-256 (auditoria antifraude)
 */
@Singleton
class ImageHashCalculator @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private const val HASH_ALGORITHM = "SHA-256"
        private const val BUFFER_SIZE = 8192
    }

    fun calculateSha256(file: File): String? {
        return try {
            FileInputStream(file).use { inputStream ->
                calculateSha256(inputStream)
            }
        } catch (e: Exception) {
            Timber.e(e, "Falha ao calcular SHA-256 do arquivo")
            null
        }
    }

    fun calculateSha256(uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                calculateSha256(inputStream)
            }
        } catch (e: Exception) {
            Timber.e(e, "Falha ao calcular SHA-256 de conteúdo externo")
            null
        }
    }

    fun calculateSha256(inputStream: InputStream): String? {
        return try {
            val digest = MessageDigest.getInstance(HASH_ALGORITHM)
            val buffer = ByteArray(BUFFER_SIZE)
            var bytesRead: Int

            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }

            bytesToHex(digest.digest())
        } catch (e: Exception) {
            Timber.e(e, "Falha ao calcular SHA-256 do InputStream")
            null
        }
    }

    fun calculateSha256(data: ByteArray): String? {
        return try {
            val digest = MessageDigest.getInstance(HASH_ALGORITHM)
            bytesToHex(digest.digest(data))
        } catch (e: Exception) {
            Timber.e(e, "Falha ao calcular SHA-256 do ByteArray")
            null
        }
    }

    fun verifyHash(file: File, expectedHash: String): Boolean {
        val calculatedHash = calculateSha256(file) ?: return false
        return calculatedHash.equals(expectedHash, ignoreCase = true)
    }

    fun verifyHash(uri: Uri, expectedHash: String): Boolean {
        val calculatedHash = calculateSha256(uri) ?: return false
        return calculatedHash.equals(expectedHash, ignoreCase = true)
    }

    fun areFilesIdentical(file1: File, file2: File): Boolean {
        val hash1 = calculateSha256(file1) ?: return false
        val hash2 = calculateSha256(file2) ?: return false
        return hash1.equals(hash2, ignoreCase = true)
    }

    /** Verifica se uma string está em formato SHA-256 válido (64 caracteres hexadecimais). */
    fun isValidSha256Format(hash: String): Boolean {
        return hash.length == 64 &&
                hash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        return bytes.joinToString("") { byte -> "%02x".format(byte) }
    }
}

/**
 * Resultado da verificação de integridade de uma imagem.
 *
 * @property isValid true se o hash calculado corresponde ao esperado
 * @property expectedHash Hash SHA-256 que era esperado
 * @property actualHash Hash SHA-256 que foi calculado (pode ser null se houve erro)
 * @property errorMessage Mensagem de erro, se houver
 */
data class IntegrityCheckResult(
    val isValid: Boolean,
    val expectedHash: String,
    val actualHash: String?,
    val errorMessage: String? = null
) {
    val hasError: Boolean get() = errorMessage != null
}
