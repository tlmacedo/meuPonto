package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class OneDriveBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val oneDriveBackupRepository: OneDriveBackupRepository,
    private val sistemaNotificacaoService: SistemaNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Timber.i(
            "evento=onedrive_backup_worker_inicio tentativa=%d",
            runAttemptCount
        )
        return try {
            if (!oneDriveBackupRepository.isUsuarioAutenticado()) {
                sistemaNotificacaoService.notificarErroBackup("Backup OneDrive cancelado: não autenticado.")
                return Result.failure()
            }

            oneDriveBackupRepository.sincronizarFotos()

            oneDriveBackupRepository.uploadBackup().fold(
                onSuccess = {
                    Timber.d("Backup OneDrive concluído com sucesso")
                    Result.success()
                },
                onFailure = { e ->
                    Timber.e(e, "Erro no backup OneDrive (tentativa: $runAttemptCount)")
                    val msg = e.message ?: "Erro desconhecido"
                    if (msg.contains("401") || msg.contains("unauthorized", ignoreCase = true)) {
                        return@fold Result.failure()
                    }
                    if (runAttemptCount >= 2) {
                        sistemaNotificacaoService.notificarErroBackup("Falha no backup OneDrive: $msg")
                    }
                    if (runAttemptCount < 3) Result.retry() else Result.failure()
                }
            )
        } catch (e: Exception) {
            Timber.e(
                e,
                "evento=onedrive_backup_worker_falha_critica tentativa=%d motivo=%s",
                runAttemptCount,
                e.message
            )
            if (runAttemptCount >= 2) {
                sistemaNotificacaoService.notificarErroBackup("Falha crítica no backup OneDrive: ${e.message}")
            }
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "OneDriveBackupWorker"
    }
}
