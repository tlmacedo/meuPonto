package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Sincroniza o estado do backup na nuvem com o banco de dados local.
 * Garante que a data do último backup esteja correta mesmo após reinstalação.
 */
class SincronizarBackupNuvemUseCase @Inject constructor(
    private val googleDriveBackupRepository: GoogleDriveBackupRepository,
    private val preferencesDataStore: PreferenciasGlobaisDataStore
) {
    suspend operator fun invoke(): Result<Long> {
        if (!googleDriveBackupRepository.isUsuarioAutenticado()) return Result.success(0L)
        return googleDriveBackupRepository.listarBackupsNuvem().map { backups ->
            val ultimo = backups.maxOfOrNull { it.modifiedTime } ?: 0L
            if (ultimo > 0L) {
                val prefs = preferencesDataStore.preferenciasGlobais.first()
                preferencesDataStore.salvarBackup(
                    backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                    ultimoBackupNuvem = ultimo
                )
            }
            ultimo
        }
    }
}
