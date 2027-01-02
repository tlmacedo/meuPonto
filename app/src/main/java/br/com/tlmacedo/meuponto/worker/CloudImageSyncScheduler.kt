package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CloudImageSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: PreferenciasGlobaisDataStore
) {
    suspend fun enqueueIfAutomaticBackupEnabled() {
        enfileirarSeHaBackup(ExistingWorkPolicy.KEEP)
    }

    /**
     * Troca a fila de fotos, que pode ter perdido o trabalho no agendador do sistema (P18, C-122). Só para a partida que
     * encontrou uma restauração: no uso normal, o `REPLACE` cortaria um envio em andamento.
     *
     * @return o pedido, ou nulo se não há backup ligado e nada foi trocado
     */
    suspend fun trocarFilaSeHaBackup(): Operation? = enfileirarSeHaBackup(ExistingWorkPolicy.REPLACE)

    private suspend fun enfileirarSeHaBackup(politica: ExistingWorkPolicy): Operation? {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        val algumBackupNuvemAtivo =
            prefs.backupNuvemAtivo || prefs.backupDropboxAtivo || prefs.backupOneDriveAtivo
        if (!prefs.backupAutomaticoAtivo && !algumBackupNuvemAtivo) return null
        return enfileirar(prefs.backupApenasWifi, politica)
    }

    fun enqueue(apenasWifi: Boolean) {
        enfileirar(apenasWifi, ExistingWorkPolicy.KEEP)
    }

    private fun enfileirar(apenasWifi: Boolean, politica: ExistingWorkPolicy): Operation {
        val networkType = if (apenasWifi) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request = OneTimeWorkRequestBuilder<CloudSyncQueueWorker>()
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(networkType)
                    .build()
            )
            .build()
        return WorkManager.getInstance(context)
            .enqueueUniqueWork(CloudSyncQueueWorker.WORK_NAME, politica, request)
    }
}
