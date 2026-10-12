// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/MeuPontoApplication.kt
package br.com.tlmacedo.meuponto

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaTestOverrideDataSource
import br.com.tlmacedo.meuponto.domain.service.AssinaturaSyncManager
import br.com.tlmacedo.meuponto.domain.service.MigracaoManager
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker
import br.com.tlmacedo.meuponto.util.logging.AppFileLoggingTree
import br.com.tlmacedo.meuponto.util.logging.CrashlyticsTree
import br.com.tlmacedo.meuponto.worker.AlertaJornadaESaldoWorker
import br.com.tlmacedo.meuponto.worker.BackupScheduler
import br.com.tlmacedo.meuponto.worker.CheckAppUpdateWorker
import br.com.tlmacedo.meuponto.worker.SincronizarMensagensWorker
import br.com.tlmacedo.meuponto.worker.TrashCleanupWorker
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Classe principal da aplicação MeuPonto.
 *
 * Implementa [Configuration.Provider] para integração entre Hilt e WorkManager,
 * permitindo injeção de dependências nos Workers via [HiltWorkerFactory].
 *
 * ## Correção aplicada (12.0.0):
 * Removido `kotlinx.coroutines.delay(1000)` que era usado como workaround
 * para aguardar inicialização do WorkManager. Como esta classe implementa
 * [Configuration.Provider], o WorkManager usa [workManagerConfiguration]
 * antes mesmo do [onCreate] ser chamado — o delay era desnecessário e frágil
 * (poderia falhar em dispositivos lentos ou ser removido em dispositivos rápidos
 * onde o delay seria maior que o necessário).
 *
 * @author Thiago
 * @since 1.0.0
 * @updated 11.0.0 - Adicionado suporte a WorkManager com Hilt
 * @updated 12.0.0 - Removido delay desnecessário no agendamento do TrashCleanupWorker
 */
@HiltAndroidApp
class MeuPontoApplication : Application(), Configuration.Provider, ImageLoaderFactory {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var migracaoManager: MigracaoManager

    @Inject
    lateinit var assinaturaSyncManager: AssinaturaSyncManager

    @Inject
    lateinit var agendarLembretesUseCase: AgendarLembretesUseCase

    @Inject
    lateinit var assinaturaTestOverrideDataSource: AssinaturaTestOverrideDataSource

    @Inject
    lateinit var chamadoSyncScheduler: br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler

    @Inject
    lateinit var backupScheduler: BackupScheduler

    /**
     * Escopo de coroutine vinculado ao ciclo de vida da aplicação.
     * Usa [SupervisorJob] para que falhas em uma coroutine não cancelem as demais.
     */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var assinaturaTestOverrideDataSourceProvider: (() -> AssinaturaTestOverrideDataSource?)? = null

    /**
     * Configuração do WorkManager com suporte a injeção de dependências via Hilt.
     *
     * Esta propriedade é acessada pelo WorkManager antes do [onCreate],
     * garantindo que [HiltWorkerFactory] esteja disponível quando qualquer
     * Worker for instanciado.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(
                if (BuildConfig.DEBUG) android.util.Log.DEBUG
                else android.util.Log.INFO
            )
            .build()

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024)
                    .build()
            }
            .allowHardware(true)
            .crossfade(true)
            .build()

    override fun onCreate() {
        super.onCreate()
        inicializarLogging()
        inicializarAdMob()
        executarMigracoes()
        agendarWorkers()
        inicializarSincronizacaoAssinatura()
        inicializarProviderDataSources()
    }

    private fun inicializarProviderDataSources() {
        assinaturaTestOverrideDataSourceProvider = {
            assinaturaTestOverrideDataSource
        }
    }

    /**
     * Inicializa o Timber com DebugTree em debug e CrashlyticsTree em release.
     */
    private fun inicializarLogging() {
        Timber.plant(AppFileLoggingTree(filesDir.resolve("logs")))
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(CrashlyticsTree())
        }
        Timber.d("MeuPonto Application iniciada")
    }


    /**
     * Inicializa o Google Mobile Ads SDK em background.
     *
     * Mantém a inicialização fora da main thread, seguindo a recomendação oficial
     * do SDK para reduzir risco de ANR no start do app.
     */
    private fun inicializarAdMob() {
        applicationScope.launch {
            try {
                MobileAds.initialize(this@MeuPontoApplication) {
                    Timber.d("AdMob inicializado")
                }
            } catch (erro: Exception) {
                Timber.w(erro, "Falha ao inicializar AdMob")
            }
        }
    }

    /**
     * Executa migrações de dados pendentes em background.
     * Falhas são capturadas e registradas sem propagar para o escopo principal.
     */
    private fun executarMigracoes() {
        applicationScope.launch {
            try {
                migracaoManager.executarMigracoesPendentes()
            } catch (e: Exception) {
                Timber.e(e, "Erro ao executar migrações pendentes")
            }
        }
    }

    /**
     * Agenda workers periódicos da aplicação.
     *
     * ## Correção (12.0.0):
     * O [kotlinx.coroutines.delay] de 1000ms foi removido. Como esta classe
     * implementa [Configuration.Provider], o WorkManager já está configurado
     * com [HiltWorkerFactory] antes do [onCreate] ser chamado.
     * O delay era um workaround desnecessário e frágil.
     */
    /**
     * Sincroniza o estado Premium no start do app e quando o app volta do background.
     *
     * A restauração é assíncrona e protegida por debounce no [AssinaturaSyncManager],
     * evitando chamadas repetidas ao Billing em rotações ou trocas rápidas de tela.
     */
    private fun inicializarSincronizacaoAssinatura() {
        assinaturaSyncManager.sincronizarAgora(
            motivo = "app_start",
            forcar = true
        )

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private var activitiesStarted = 0
            private var estavaEmBackground = true

            override fun onActivityStarted(activity: Activity) {
                if (activitiesStarted == 0 && estavaEmBackground) {
                    assinaturaSyncManager.sincronizarAgora(
                        motivo = "app_foreground"
                    )
                    chamadoSyncScheduler.agendarSyncImediato()
                }

                activitiesStarted++
                estavaEmBackground = false
            }

            override fun onActivityStopped(activity: Activity) {
                activitiesStarted = (activitiesStarted - 1).coerceAtLeast(0)
                if (activitiesStarted == 0) {
                    estavaEmBackground = true
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    private fun agendarWorkers() {
        applicationScope.launch {
            TrashCleanupWorker.schedule(this@MeuPontoApplication)
            agendarLembretesUseCase()
            chamadoSyncScheduler.agendarSyncImediato()
            // Retry periódico só permanece quando há operação local na outbox.
            chamadoSyncScheduler.ajustarAgendamentoPeriodico()

            /*
             * Reconcilia o WorkManager com as flags de backup automático (local/nuvem)
             * guardadas no DataStore. Necessário porque restaurar um backup ou reinstalar
             * o app só recria o arquivo de preferências (cópia de datastore/) — o
             * agendamento real do WorkManager mora no banco interno dele, que NÃO faz
             * parte do backup. Sem isso, um restore com "backup automático" ligado
             * ficava com a flag salva mas nenhum Worker de fato agendado, até o usuário
             * reabrir a tela de Backup e re-tocar no switch manualmente.
             */
            try {
                backupScheduler.reagendarTodosAtivos()
                Timber.d("agendarWorkers: agendamento de backup automático reconciliado com o DataStore")
            } catch (e: Exception) {
                Timber.e(e, "agendarWorkers: falha ao reconciliar agendamento de backup automático")
            }
        }
        val workManager = WorkManager.getInstance(this)
        workManager.enqueueUniquePeriodicWork(
            "widget_update_periodic",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WidgetUpdateWorker>(15, TimeUnit.MINUTES).build()
        )
        workManager.enqueueUniquePeriodicWork(
            AlertaJornadaESaldoWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<AlertaJornadaESaldoWorker>(15, TimeUnit.MINUTES).build()
        )

        val checkAppUpdateRequest = PeriodicWorkRequestBuilder<CheckAppUpdateWorker>(
            12,
            TimeUnit.HOURS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            CheckAppUpdateWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            checkAppUpdateRequest
        )

        val sincronizarMensagensRequest = PeriodicWorkRequestBuilder<SincronizarMensagensWorker>(
            24,
            TimeUnit.HOURS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            SincronizarMensagensWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            sincronizarMensagensRequest
        )
    }
}
