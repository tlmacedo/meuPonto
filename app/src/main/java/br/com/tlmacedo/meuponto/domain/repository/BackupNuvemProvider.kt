package br.com.tlmacedo.meuponto.domain.repository

enum class BackupNuvemProviderId(val titulo: String) {
    GOOGLE_DRIVE("Google Drive"),
    DROPBOX("Dropbox"),
    ONEDRIVE("OneDrive")
}

interface BackupNuvemProvider {
    val providerId: BackupNuvemProviderId

    suspend fun uploadBackup(): Result<Unit>
    suspend fun downloadERestaurarBackup(fileId: String? = null): Result<Unit>
    suspend fun isUsuarioAutenticado(): Boolean
    suspend fun getContaConectada(): String?
    suspend fun testarConexao(): Result<Unit>
    suspend fun sincronizarFotos(): Result<Unit>
    suspend fun uploadImagem(relativePath: String): Result<String>
    suspend fun listarBackupsNuvem(): Result<List<CloudFile>>
    suspend fun excluirBackupNuvem(fileId: String): Result<Unit>
    suspend fun excluirTodosBackupsNuvem(): Result<Unit>
    suspend fun desconectarConta(): Result<Unit>
}
