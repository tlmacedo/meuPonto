package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.texto.textoTecnico

/**
 * Tag única de log para todo o fluxo de backup em nuvem (login, upload, download,
 * sincronização de fotos, listagem, exclusão, desconexão), nos 3 provedores.
 * Permite filtrar com `adb logcat -s MeuPontoBackupNuvem:*`, no mesmo padrão já usado
 * por "MeuPontoBackup" para o fluxo de backup local.
 */
const val LOG_TAG_BACKUP_NUVEM = "MeuPontoBackupNuvem"

/**
 * Mascara a parte local de um e-mail antes de ir para o log (ex: "th***@hotmail.com"),
 * evitando expor a conta completa do usuário em logs exportáveis.
 */
fun String?.paraLogSeguro(): String {
    if (this.isNullOrBlank()) return "-"
    val arroba = indexOf('@')
    if (arroba <= 0) return "***"
    val local = substring(0, arroba)
    val dominio = substring(arroba)
    val visivel = local.take(2)
    return "$visivel***$dominio"
}

/** [titulo] é o nome próprio do serviço: não se traduz (C-88). */
enum class BackupNuvemProviderId(val titulo: String) {
    GOOGLE_DRIVE(textoTecnico("Google Drive")),
    DROPBOX(textoTecnico("Dropbox")),
    ONEDRIVE(textoTecnico("OneDrive"))
}

interface BackupNuvemProvider {
    val providerId: BackupNuvemProviderId

    suspend fun uploadBackup(): Result<Unit>
    suspend fun downloadERestaurarBackup(fileId: String? = null): Result<Unit>
    suspend fun isUsuarioAutenticado(): Boolean
    suspend fun getContaConectada(): String?
    suspend fun testarConexao(): Result<Unit>
    suspend fun sincronizarFotos(): Result<Unit>
    suspend fun uploadImagem(
        relativePath: String,
        ano: Int? = null,
        mes: Int? = null
    ): Result<String>
    suspend fun listarBackupsNuvem(): Result<List<CloudFile>>
    suspend fun excluirBackupNuvem(fileId: String): Result<Unit>
    suspend fun excluirTodosBackupsNuvem(): Result<Unit>
    suspend fun desconectarConta(): Result<Unit>
}
