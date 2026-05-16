package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.entity.CloudSyncQueueEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

@HiltWorker
class CloudSyncQueueWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val cloudSyncQueueDao: CloudSyncQueueDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pendentes = cloudSyncQueueDao.listarPendentes()
        if (pendentes.isEmpty()) return Result.success()

        var falhas = 0
        for (item in pendentes) {
            try {
                processarItem(item)
                cloudSyncQueueDao.atualizar(item.copy(sincronizadoEm = LocalDateTime.now()))
            } catch (e: Exception) {
                Timber.w(e, "CloudSyncQueue: falha ao processar ${item.entityType}#${item.entityId}")
                cloudSyncQueueDao.atualizar(
                    item.copy(
                        tentativas = item.tentativas + 1,
                        ultimoErro = e.message?.take(255)
                    )
                )
                falhas++
            }
        }

        cloudSyncQueueDao.limparSincronizados()

        return if (falhas == 0) Result.success() else Result.retry()
    }

    private fun processarItem(item: CloudSyncQueueEntity) {
        // Fase atual: log + marca como processado. Integração real com API/backup na fase posterior.
        Timber.d("CloudSyncQueue: processando ${item.entityType}#${item.entityId} op=${item.operation}")
    }

    companion object {
        const val WORK_NAME = "cloud_sync_queue_worker"

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<CloudSyncQueueWorker>()
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
