package br.com.tlmacedo.meuponto.domain.repository

/**
 * Interface para operações de backup e restauração no Google Drive, no mesmo padrão
 * REST+PKCE usado por Dropbox/OneDrive (ver [DropboxBackupRepository]/[OneDriveBackupRepository]).
 */
interface GoogleDriveBackupRepository : BackupNuvemProvider {
    override val providerId: BackupNuvemProviderId
        get() = BackupNuvemProviderId.GOOGLE_DRIVE

    suspend fun trocarCodigoPorToken(code: String, codeVerifier: String): Result<Unit>
    suspend fun refreshTokenSeNecessario(): Result<Unit>
}

/**
 * Representa um arquivo simplificado na nuvem.
 */
data class CloudFile(
    val id: String,
    val name: String,
    val size: Long,
    val modifiedTime: Long,
    val mimeType: String
)
