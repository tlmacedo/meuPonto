// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/security/ChamadoSyncHasher.kt
package br.com.tlmacedo.meuponto.util.security

import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gera e verifica tokens HMAC-SHA256 para o protocolo de sincronização de chamados via ZIP.
 *
 * O [tokenSync] é gerado uma vez na criação do chamado e embutido em todos os ZIPs trocados
 * entre o usuário e a equipe de suporte. A equipe deve devolvê-lo intacto na resposta, provando
 * que processou o ZIP original.
 */
@Singleton
class ChamadoSyncHasher @Inject constructor() {

    /**
     * Gera um token HMAC-SHA256 vinculado ao chamado.
     *
     * @param identificador Identificador único do chamado (ex: "CHM-20260523-A1B2C3D4")
     * @param email         E-mail do usuário que abriu o chamado
     * @param criadoEm      Timestamp ISO-8601 da criação do chamado
     * @return Token codificado em Base64
     */
    fun gerarTokenSync(identificador: String, email: String, criadoEm: String): String {
        val message = "$identificador:$email:$criadoEm"
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        val key = SecretKeySpec(APP_SYNC_SECRET.toByteArray(Charsets.UTF_8), HMAC_ALGORITHM)
        mac.init(key)
        return Base64.getEncoder().encodeToString(mac.doFinal(message.toByteArray(Charsets.UTF_8)))
    }

    /**
     * Gera um hash SHA-256 do e-mail para uso nos manifests sem expor o e-mail completo.
     */
    fun hashEmail(email: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return Base64.getEncoder().encodeToString(
            digest.digest(email.lowercase().toByteArray(Charsets.UTF_8))
        )
    }

    companion object {
        private const val HMAC_ALGORITHM = "HmacSHA256"

        // Segredo fixo do app para autenticar a origem do ZIP.
        // Não é uma chave de criptografia de dados de usuário — apenas impede
        // ZIPs forjados por terceiros sem acesso ao app compilado.
        private const val APP_SYNC_SECRET = "mp-zip-sync\$v1#8f4a2c1e9b7d6035af2b"
    }
}
