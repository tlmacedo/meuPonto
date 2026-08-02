package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agendamento único do backup automático (local + nuvem), consolidando a lógica antes
 * duplicada em BackupViewModel e OnboardingViewModel.
 *
 * O período (diário/semanal/mensal) e o horário-alvo são uma configuração global — vale
 * para todos os destinos automáticos ativos ao mesmo tempo. Como PeriodicWorkRequest não
 * corrige deriva de horário ao longo do tempo, o initialDelay até o próximo horário-alvo
 * é recalculado sempre que o agendamento é (re)feito (troca de período/horário, toggle
 * ligado, app aberto após alteração) — não há garantia de pontualidade exata, apenas de
 * "por volta do horário configurado", o que é suficiente para um backup.
 */
@Singleton
class BackupScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: PreferenciasGlobaisDataStore
) {
    /**
     * Calcula o atraso até a próxima ocorrência de [hora]:[minuto], respeitando [periodo].
     *
     * Se o horário-alvo de hoje já passou (ou é agora), soma o intervalo do período em
     * vez de agendar para daqui a poucos segundos — ex.: mudar o horário às 23:05 para
     * "23:00 diário" deve agendar para amanhã às 23:00, não para "já".
     */
    fun calcularInitialDelay(
        hora: Int,
        minuto: Int,
        periodo: BackupPeriodo,
        agora: LocalDateTime = LocalDateTime.now()
    ): Duration {
        val horarioAlvoHoje = agora.toLocalDate().atTime(LocalTime.of(hora, minuto))
        var proximaExecucao = horarioAlvoHoje
        if (!proximaExecucao.isAfter(agora)) {
            proximaExecucao = proximaExecucao.plusDays(periodo.intervaloDias.toLong())
        }
        return Duration.between(agora, proximaExecucao)
    }

    private fun networkType(apenasWifi: Boolean): NetworkType =
        if (apenasWifi) NetworkType.UNMETERED else NetworkType.CONNECTED

    suspend fun agendarBackupLocal() {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        val delay = calcularInitialDelay(prefs.backupHora, prefs.backupMinuto, prefs.backupPeriodo)
        val request = PeriodicWorkRequestBuilder<LocalBackupWorker>(
            prefs.backupPeriodo.intervaloDias.toLong(), TimeUnit.DAYS
        )
            .setInitialDelay(delay)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            LocalBackupWorker.WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request
        )
        Timber.tag("MeuPontoBackup").i(
            "agendamento_local periodo=%s delay=%s", prefs.backupPeriodo, delay
        )
    }

    fun cancelarBackupLocal() {
        WorkManager.getInstance(context).cancelUniqueWork(LocalBackupWorker.WORK_NAME)
        Timber.tag("MeuPontoBackup").i("agendamento_local_cancelado")
    }

    suspend fun agendarBackupNuvem() {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        val delay = calcularInitialDelay(prefs.backupHora, prefs.backupMinuto, prefs.backupPeriodo)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType(prefs.backupApenasWifi))
            .setRequiresBatteryNotLow(true).build()
        val request = PeriodicWorkRequestBuilder<GoogleDriveBackupWorker>(
            prefs.backupPeriodo.intervaloDias.toLong(), TimeUnit.DAYS
        )
            .setInitialDelay(delay)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            GoogleDriveBackupWorker.WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request
        )
        Timber.tag("MeuPontoBackup").i(
            "agendamento_google_drive periodo=%s delay=%s", prefs.backupPeriodo, delay
        )
    }

    fun cancelarBackupNuvem() {
        WorkManager.getInstance(context).cancelUniqueWork(GoogleDriveBackupWorker.WORK_NAME)
        Timber.tag("MeuPontoBackup").i("agendamento_google_drive_cancelado")
    }

    suspend fun agendarBackupDropbox() {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        val delay = calcularInitialDelay(prefs.backupHora, prefs.backupMinuto, prefs.backupPeriodo)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType(prefs.backupApenasWifi))
            .setRequiresBatteryNotLow(true).build()
        val request = PeriodicWorkRequestBuilder<DropboxBackupWorker>(
            prefs.backupPeriodo.intervaloDias.toLong(), TimeUnit.DAYS
        )
            .setInitialDelay(delay)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DropboxBackupWorker.WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request
        )
        Timber.tag("MeuPontoBackup").i(
            "agendamento_dropbox periodo=%s delay=%s", prefs.backupPeriodo, delay
        )
    }

    fun cancelarBackupDropbox() {
        WorkManager.getInstance(context).cancelUniqueWork(DropboxBackupWorker.WORK_NAME)
        Timber.tag("MeuPontoBackup").i("agendamento_dropbox_cancelado")
    }

    suspend fun agendarBackupOneDrive() {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        val delay = calcularInitialDelay(prefs.backupHora, prefs.backupMinuto, prefs.backupPeriodo)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType(prefs.backupApenasWifi))
            .setRequiresBatteryNotLow(true).build()
        val request = PeriodicWorkRequestBuilder<OneDriveBackupWorker>(
            prefs.backupPeriodo.intervaloDias.toLong(), TimeUnit.DAYS
        )
            .setInitialDelay(delay)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            OneDriveBackupWorker.WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request
        )
        Timber.tag("MeuPontoBackup").i(
            "agendamento_onedrive periodo=%s delay=%s", prefs.backupPeriodo, delay
        )
    }

    fun cancelarBackupOneDrive() {
        WorkManager.getInstance(context).cancelUniqueWork(OneDriveBackupWorker.WORK_NAME)
        Timber.tag("MeuPontoBackup").i("agendamento_onedrive_cancelado")
    }

    /**
     * Relê as preferências e reagenda (com o delay recalculado) todos os destinos que já
     * estiverem com o toggle automático ligado. Chamado quando o usuário muda período,
     * horário ou a preferência de Wi-Fi-only, e também na inicialização do app
     * ([br.com.tlmacedo.meuponto.MeuPontoApplication.agendarWorkers]) — o backup/restore
     * copia o arquivo de preferências (datastore/), mas o agendamento do WorkManager em
     * si NÃO faz parte do backup (mora no banco interno dele), então sem essa reconciliação
     * um restore com backup automático ligado manteria a preferência salva sem nenhum
     * Worker de fato agendado.
     */
    suspend fun reagendarTodosAtivos() {
        val prefs = preferencesDataStore.preferenciasGlobais.first()
        if (prefs.backupAutomaticoAtivo) agendarBackupLocal()
        if (prefs.backupNuvemAtivo) agendarBackupNuvem()
        if (prefs.backupDropboxAtivo) agendarBackupDropbox()
        if (prefs.backupOneDriveAtivo) agendarBackupOneDrive()
        Timber.tag("MeuPontoBackup").i(
            "reagendamento_reconciliado local=%s nuvem=%s dropbox=%s onedrive=%s",
            prefs.backupAutomaticoAtivo,
            prefs.backupNuvemAtivo,
            prefs.backupDropboxAtivo,
            prefs.backupOneDriveAtivo
        )
    }
}
