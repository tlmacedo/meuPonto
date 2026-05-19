package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.database.entity.CloudSyncQueueEntity
import br.com.tlmacedo.meuponto.domain.usecase.backup.BackupNuvemCoordinator
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.time.Instant
import java.time.LocalDateTime

@HiltWorker
class CloudSyncQueueWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val cloudSyncQueueDao: CloudSyncQueueDao,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val backupNuvemCoordinator: BackupNuvemCoordinator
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

    private suspend fun processarItem(item: CloudSyncQueueEntity) {
        val relativePath = item.payload?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Item sem caminho de imagem")
        val providers = backupNuvemCoordinator.providersAtivos()
        if (providers.isEmpty()) {
            Timber.d("CloudSyncQueue: nenhum provedor ativo para $relativePath")
            return
        }

        var ultimoErro: Throwable? = null
        var primeiroCloudId: String? = null
        providers.forEach { provider ->
            provider.uploadImagem(relativePath)
                .onSuccess { cloudId ->
                    if (primeiroCloudId == null) primeiroCloudId = cloudId
                    Timber.d("CloudSyncQueue: imagem enviada para ${provider.providerId}: $relativePath")
                }
                .onFailure { erro ->
                    ultimoErro = erro
                    Timber.w(
                        erro,
                        "CloudSyncQueue: falha em ${provider.providerId} para $relativePath"
                    )
                }
        }

        val cloudId = primeiroCloudId
            ?: throw (ultimoErro ?: IllegalStateException("Nenhum provedor sincronizou a imagem"))
        if (item.entityType == ENTITY_FOTO_COMPROVANTE && item.entityId > 0) {
            val now = Instant.now()
            fotoComprovanteDao.marcarComoSincronizado(
                id = item.entityId,
                sincronizadoEm = now,
                cloudFileId = cloudId,
                atualizadoEm = now
            )
        }
    }

    companion object {
        const val WORK_NAME = "cloud_sync_queue_worker"
        const val ENTITY_FOTO_COMPROVANTE = "FOTO_COMPROVANTE"
        const val ENTITY_AUSENCIA_IMAGEM = "AUSENCIA_IMAGEM"
        const val OP_UPLOAD_IMAGEM = "UPLOAD_IMAGEM"

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<CloudSyncQueueWorker>()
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
