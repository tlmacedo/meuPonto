package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.data.local.datastore.update.AppUpdateDataStore
import br.com.tlmacedo.meuponto.data.update.AppUpdateChecker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class CheckAppUpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParameters: WorkerParameters,
    private val appUpdateChecker: AppUpdateChecker,
    private val appUpdateDataStore: AppUpdateDataStore
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result {
        return try {
            val resultado = appUpdateChecker.verificarAtualizacaoDisponivel()

            if (resultado.errorMessage != null) {
                Timber.w("Falha ao verificar atualização: ${resultado.errorMessage}")
                return Result.retry()
            }

            if (resultado.updateAvailable && resultado.availableVersionCode != null) {
                appUpdateDataStore.salvarAtualizacaoDisponivel(
                    versionCode = resultado.availableVersionCode,
                    versionName = resultado.availableVersionName
                )
                Timber.i("Atualização disponível detectada: ${resultado.availableVersionCode}")
            } else {
                appUpdateDataStore.salvarSemAtualizacaoDisponivel()
                Timber.d(
                    "Nenhuma atualização disponível. Remoto=${resultado.checkedVersionCode}/${resultado.checkedVersionName}"
                )
            }

            Result.success()
        } catch (erro: Exception) {
            Timber.w(erro, "Erro ao verificar atualização do app")
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "check_app_update_periodic"
    }
}
