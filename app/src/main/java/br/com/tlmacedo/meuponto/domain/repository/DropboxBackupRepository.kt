package br.com.tlmacedo.meuponto.domain.repository

interface DropboxBackupRepository : BackupNuvemProvider {
    override val providerId: BackupNuvemProviderId
        get() = BackupNuvemProviderId.DROPBOX

    suspend fun trocarCodigoPorToken(code: String, codeVerifier: String): Result<Unit>
    suspend fun refreshTokenSeNecessario(): Result<Unit>
}
