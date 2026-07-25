package br.com.tlmacedo.meuponto.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class DropboxBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val dropboxBackupRepository: DropboxBackupRepository,
    private val sistemaNotificacaoService: SistemaNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Timber.d("Iniciando DropboxBackupWorker")
        runCatching { setForeground(criarForegroundInfo()) }
            .onFailure {
                Timber.w(
                    it,
                    "Não foi possível promover DropboxBackupWorker a foreground"
                )
            }
        return try {
            if (!dropboxBackupRepository.isUsuarioAutenticado()) {
                sistemaNotificacaoService.notificarErroBackup("Backup Dropbox cancelado: não autenticado.")
                return Result.failure()
            }

            dropboxBackupRepository.sincronizarFotos()

            dropboxBackupRepository.uploadBackup().fold(
                onSuccess = {
                    Timber.d("Backup Dropbox concluído com sucesso")
                    Result.success()
                },
                onFailure = { e ->
                    Timber.e(e, "Erro no backup Dropbox (tentativa: $runAttemptCount)")
                    val msg = e.message ?: "Erro desconhecido"
                    if (msg.contains("401") || msg.contains("unauthorized", ignoreCase = true)) {
                        return@fold Result.failure()
                    }
                    if (runAttemptCount >= 2) {
                        sistemaNotificacaoService.notificarErroBackup("Falha no backup Dropbox: $msg")
                    }
                    if (runAttemptCount < 3) Result.retry() else Result.failure()
                }
            )
        } catch (e: Exception) {
            Timber.e(e, "Falha crítica no DropboxBackupWorker")
            if (runAttemptCount >= 2) {
                sistemaNotificacaoService.notificarErroBackup("Falha crítica no backup Dropbox: ${e.message}")
            }
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private fun criarForegroundInfo(): ForegroundInfo {
        val notification = sistemaNotificacaoService
            .criarNotificacaoBackupProgresso("Enviando backup para o Dropbox…")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                SistemaNotificacaoService.NOTIFICATION_ID_BACKUP_PROGRESSO,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(SistemaNotificacaoService.NOTIFICATION_ID_BACKUP_PROGRESSO, notification)
        }
    }

    companion object {
        const val WORK_NAME = "DropboxBackupWorker"
        const val WORK_NAME_MANUAL = "DropboxBackupWorker_manual"
    }
}
