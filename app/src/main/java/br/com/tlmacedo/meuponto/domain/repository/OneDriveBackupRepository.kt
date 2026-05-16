package br.com.tlmacedo.meuponto.domain.repository

interface OneDriveBackupRepository {
    suspend fun uploadBackup(): Result<Unit>
    suspend fun downloadERestaurarBackup(fileId: String? = null): Result<Unit>
    suspend fun isUsuarioAutenticado(): Boolean
    suspend fun getContaConectada(): String?
    suspend fun testarConexao(): Result<Unit>
    suspend fun sincronizarFotos(): Result<Unit>
    suspend fun listarBackupsNuvem(): Result<List<CloudFile>>
    suspend fun excluirBackupNuvem(fileId: String): Result<Unit>
    suspend fun excluirTodosBackupsNuvem(): Result<Unit>
    suspend fun desconectarConta(): Result<Unit>
    suspend fun trocarCodigoPorToken(code: String, codeVerifier: String): Result<Unit>
    suspend fun refreshTokenSeNecessario(): Result<Unit>
}
