package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.BackupNuvemProvider
import br.com.tlmacedo.meuponto.domain.repository.BackupNuvemProviderId
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupNuvemCoordinator @Inject constructor(
    private val googleDrive: GoogleDriveBackupRepository,
    private val dropbox: DropboxBackupRepository,
    private val oneDrive: OneDriveBackupRepository,
    private val preferencesDataStore: PreferenciasGlobaisDataStore
) {
    fun provider(id: BackupNuvemProviderId): BackupNuvemProvider = when (id) {
        BackupNuvemProviderId.GOOGLE_DRIVE -> googleDrive
        BackupNuvemProviderId.DROPBOX -> dropbox
        BackupNuvemProviderId.ONEDRIVE -> oneDrive
    }

    suspend fun providersAtivos(): List<BackupNuvemProvider> {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        return buildList {
            if (prefs.backupNuvemAtivo && googleDrive.isUsuarioAutenticado()) add(googleDrive)
            if (prefs.backupDropboxAtivo && dropbox.isUsuarioAutenticado()) add(dropbox)
            if (prefs.backupOneDriveAtivo && oneDrive.isUsuarioAutenticado()) add(oneDrive)
        }
    }

    suspend fun uploadBackup(id: BackupNuvemProviderId): Result<Unit> =
        provider(id).uploadBackup()

    suspend fun listarBackups(id: BackupNuvemProviderId): Result<List<CloudFile>> =
        provider(id).listarBackupsNuvem()

    suspend fun restaurarBackup(id: BackupNuvemProviderId, fileId: String): Result<Unit> =
        provider(id).downloadERestaurarBackup(fileId)

    suspend fun excluirBackup(id: BackupNuvemProviderId, fileId: String): Result<Unit> =
        provider(id).excluirBackupNuvem(fileId)

    suspend fun excluirTodosBackups(id: BackupNuvemProviderId): Result<Unit> =
        provider(id).excluirTodosBackupsNuvem()

    suspend fun desconectar(id: BackupNuvemProviderId): Result<Unit> =
        provider(id).desconectarConta()
}
