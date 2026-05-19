package br.com.tlmacedo.meuponto.domain.repository

interface OneDriveBackupRepository : BackupNuvemProvider {
    override val providerId: BackupNuvemProviderId
        get() = BackupNuvemProviderId.ONEDRIVE

    suspend fun trocarCodigoPorToken(code: String, codeVerifier: String): Result<Unit>
    suspend fun refreshTokenSeNecessario(): Result<Unit>
}
