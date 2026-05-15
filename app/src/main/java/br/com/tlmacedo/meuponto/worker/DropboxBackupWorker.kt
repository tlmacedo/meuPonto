package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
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

    companion object {
        const val WORK_NAME = "DropboxBackupWorker"
    }
}
