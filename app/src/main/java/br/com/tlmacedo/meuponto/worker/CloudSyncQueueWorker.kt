package br.com.tlmacedo.meuponto.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.database.dao.AusenciaDao
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoCloudSyncDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.database.entity.CloudSyncQueueEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoCloudSyncEntity
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import br.com.tlmacedo.meuponto.domain.texto.PtBrFixo
import br.com.tlmacedo.meuponto.domain.texto.Textos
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
    // Ponte temporária (C-88): o erro vai para a coluna ultimoErro, que segue em pt-BR até o plano dos gravados.
    @PtBrFixo private val textosPtBr: Textos,
    private val cloudSyncQueueDao: CloudSyncQueueDao,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val ausenciaDao: AusenciaDao,
    private val fotoCloudSyncDao: FotoCloudSyncDao,
    private val backupNuvemCoordinator: BackupNuvemCoordinator,
    private val sistemaNotificacaoService: SistemaNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pendentes = cloudSyncQueueDao.listarPendentes()
        Timber.i(
            "evento=cloud_sync_queue_inicio pendentes=%d tentativa=%d",
            pendentes.size,
            runAttemptCount
        )
        if (pendentes.isEmpty()) {
            Timber.i("evento=cloud_sync_queue_sem_pendencias")
            return Result.success()
        }

        runCatching { setForeground(criarForegroundInfo()) }
            .onFailure {
                Timber.w(
                    it,
                    "evento=cloud_sync_queue_foreground_falha tentativa=%d motivo=%s",
                    runAttemptCount,
                    it.message
                )
            }

        var falhas = 0
        for (item in pendentes) {
            try {
                processarItem(item)
                cloudSyncQueueDao.atualizar(item.copy(sincronizadoEm = LocalDateTime.now()))
                Timber.i(
                    "evento=cloud_sync_queue_item_processado tipo=%s id=%d tentativa=%d",
                    item.entityType,
                    item.entityId,
                    item.tentativas
                )
            } catch (e: Exception) {
                Timber.w(
                    e,
                    "evento=cloud_sync_queue_item_falha tipo=%s id=%d tentativa=%d motivo=%s",
                    item.entityType,
                    item.entityId,
                    item.tentativas + 1,
                    e.message
                )
                cloudSyncQueueDao.atualizar(
                    item.copy(
                        tentativas = item.tentativas + 1,
                        ultimoErro = textosPtBr.deFalha(e)?.take(255)
                    )
                )
                falhas++
            }
        }

        cloudSyncQueueDao.limparSincronizados()

        Timber.i(
            "evento=cloud_sync_queue_finalizado pendentes=%d falhas=%d resultado=%s",
            pendentes.size,
            falhas,
            if (falhas == 0) "success" else "retry"
        )
        return if (falhas == 0) Result.success() else Result.retry()
    }

    private suspend fun processarItem(item: CloudSyncQueueEntity) {
        val relativePath = item.payload?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Item sem caminho de imagem")
        val providers = backupNuvemCoordinator.providersAtivos()
        if (providers.isEmpty()) {
            Timber.i(
                "evento=cloud_sync_queue_sem_provider tipo=%s id=%d",
                item.entityType,
                item.entityId
            )
            return
        }

        val data = when (item.entityType) {
            ENTITY_FOTO_COMPROVANTE -> fotoComprovanteDao.buscarPorId(item.entityId)?.data
            ENTITY_AUSENCIA_IMAGEM -> ausenciaDao.buscarPorId(item.entityId)?.dataInicio
            else -> null
        }
        val ano = data?.year
        val mes = data?.monthValue

        var ultimoErro: Throwable? = null
        var cloudIdParaFlagGlobal: String? = null
        providers.forEach { provider ->
            val providerId = provider.providerId.name
            if (fotoCloudSyncDao.jaSincronizado(item.entityType, item.entityId, providerId)) {
                return@forEach
            }
            provider.uploadImagem(relativePath, ano, mes)
                .onSuccess { cloudId ->
                    cloudIdParaFlagGlobal = cloudId
                    fotoCloudSyncDao.marcarSincronizado(
                        FotoCloudSyncEntity(
                            entityType = item.entityType,
                            entityId = item.entityId,
                            provider = providerId,
                            cloudFileId = cloudId
                        )
                    )
                    Timber.i(
                        "evento=cloud_sync_queue_upload_sucesso provider=%s tipo=%s id=%d",
                        providerId,
                        item.entityType,
                        item.entityId
                    )
                }
                .onFailure { erro ->
                    ultimoErro = erro
                    Timber.w(
                        erro,
                        "evento=cloud_sync_queue_upload_falha provider=%s tipo=%s id=%d motivo=%s",
                        providerId,
                        item.entityType,
                        item.entityId,
                        erro.message
                    )
                }
        }

        val todosSincronizados = providers.all {
            fotoCloudSyncDao.jaSincronizado(item.entityType, item.entityId, it.providerId.name)
        }

        if (item.entityType == ENTITY_FOTO_COMPROVANTE && item.entityId > 0 && cloudIdParaFlagGlobal != null) {
            val now = Instant.now()
            fotoComprovanteDao.marcarComoSincronizado(
                id = item.entityId,
                sincronizadoEm = now,
                cloudFileId = cloudIdParaFlagGlobal,
                atualizadoEm = now
            )
        }

        if (!todosSincronizados) {
            throw ultimoErro
                ?: IllegalStateException("Nem todos os provedores sincronizaram a imagem")
        }
    }

    private fun criarForegroundInfo(): ForegroundInfo {
        val notification = sistemaNotificacaoService
            .criarNotificacaoBackupProgresso(applicationContext.getString(R.string.backup_nuvem_enviando_comprovantes))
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
