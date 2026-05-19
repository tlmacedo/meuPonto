package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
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
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        val algumBackupNuvemAtivo =
            prefs.backupNuvemAtivo || prefs.backupDropboxAtivo || prefs.backupOneDriveAtivo
        if (!prefs.backupAutomaticoAtivo && !algumBackupNuvemAtivo) return
        enqueue(prefs.backupApenasWifi)
    }

    fun enqueue(apenasWifi: Boolean) {
        val networkType = if (apenasWifi) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request = OneTimeWorkRequestBuilder<CloudSyncQueueWorker>()
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(networkType)
                    .build()
            )
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(CloudSyncQueueWorker.WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }
}
