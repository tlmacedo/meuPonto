// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/MeuPontoApplication.kt
package br.com.tlmacedo.meuponto

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.UserManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import br.com.tlmacedo.meuponto.data.local.datastore.AssinaturaTestOverrideDataSource
import br.com.tlmacedo.meuponto.data.local.restauracao.DiscoDoSistema
import br.com.tlmacedo.meuponto.data.local.restauracao.FabricaConformePortao
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao
import br.com.tlmacedo.meuponto.data.local.restauracao.PortaoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.ResultadoDaPartida
import br.com.tlmacedo.meuponto.data.local.restauracao.TAG_DA_PARTIDA
import br.com.tlmacedo.meuponto.data.local.restauracao.VERSAO_DO_BANCO
import br.com.tlmacedo.meuponto.data.local.restauracao.aplicarRestauracaoPendente
import br.com.tlmacedo.meuponto.data.local.restauracao.conferirBancoNovo
import br.com.tlmacedo.meuponto.data.local.restauracao.decidirErroInesperado
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.domain.service.AssinaturaSyncManager
import br.com.tlmacedo.meuponto.domain.service.MigracaoManager
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.presentation.bloqueio.ControleDeBloqueio
import br.com.tlmacedo.meuponto.util.logging.AppFileLoggingTree
import br.com.tlmacedo.meuponto.util.logging.CrashlyticsTree
import br.com.tlmacedo.meuponto.worker.AgendadorTarefasApp
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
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
    lateinit var assinaturaTestOverrideDataSource: AssinaturaTestOverrideDataSource

    @Inject
    lateinit var chamadoSyncScheduler: br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler

    @Inject
    lateinit var agendadorTarefas: AgendadorTarefasApp

    @Inject
    lateinit var marcadorExclusao: MarcadorExclusaoConta

    @Inject
    lateinit var controleDeBloqueio: ControleDeBloqueio

    /**
     * Escopo de coroutine vinculado ao ciclo de vida da aplicação.
     * Usa [SupervisorJob] para que falhas em uma coroutine não cancelem as demais.
     */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var assinaturaTestOverrideDataSourceProvider: (() -> AssinaturaTestOverrideDataSource?)? = null

    /**
     * Configuração do WorkManager com suporte a injeção de dependências via Hilt.
     *
     * O WorkManager lê esta propriedade uma vez por processo, às vezes antes da injeção, e com o portão fechado ela nunca
     * acontece. Por isso não lê [workerFactory]: a [FabricaConformePortao] decide ao criar cada tarefa (C-122).
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(
                FabricaConformePortao(
                    portao = { PortaoDaPartida.estado },
                    fabricaDoHilt = { if (::workerFactory.isInitialized) workerFactory else null }
                )
            )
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

    /**
     * Aplica a restauração local pendente e decide o portão antes de qualquer outra coisa (C-122, spec §7.1). Não pode ser
     * em [onCreate]: os provedores das bibliotecas rodam antes dele e já gravam em `files/datastore`.
     *
     * Aqui não há Hilt, Timber nem `applicationContext`.
     */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        try {
            if (base.getSystemService(UserManager::class.java).isUserUnlocked) {
                PortaoDaPartida.decidir(aplicarRestauracao(base))
            } else {
                PortaoDaPartida.aguardarDesbloqueio()
            }
        } catch (e: Throwable) {
            // Derrubar o processo impediria a próxima tentativa. Sem a pasta da restauração o app abre: quem nunca restaurou
            // não pode ficar de fora por um erro passageiro. Com ela, ou sem dar para saber, o portão fecha: os dados podem
            // estar pela metade.
            PortaoDaPartida.decidir(decidirErroInesperado(e) { pastaDeTrabalho(base) })
        }
        // O motivo fica na memória do processo e no log do sistema; nenhum arquivo de registro.
        if (!PortaoDaPartida.aberto) Log.w(TAG_DA_PARTIDA, textoTecnico("partida com o portão fechado: ${PortaoDaPartida.estado}"))
    }

    /**
     * Só o caminho da pasta de trabalho, porque montar os outros pode ter sido o que falhou. Lança com o aparelho ainda
     * bloqueado, ou se não der para saber: os arquivos não estão acessíveis, e não achar a pasta não provaria nada.
     */
    private fun pastaDeTrabalho(base: Context): File {
        check(base.getSystemService(UserManager::class.java).isUserUnlocked)
        return PastasRestauracao.trabalhoEm(base.noBackupFilesDir)
    }

    private fun aplicarRestauracao(base: Context): ResultadoDaPartida = aplicarRestauracaoPendente(
        PastasRestauracao.de(base), BuildConfig.VERSION_CODE, VERSAO_DO_BANCO, DiscoDoSistema()
    ) { conferirBancoNovo(base, VERSAO_DO_BANCO) }

    /**
     * Com o portão fechado volta antes de `super.onCreate()`, que é onde o Hilt injeta: montar o grafo já grava
     * preferências, e nada do app pode rodar sobre dados pela metade (C-122, spec §8.2). O método da classe base do
     * Android é vazio.
     */
    @SuppressLint("MissingSuperCall")
    override fun onCreate() {
        if (!PortaoDaPartida.aberto) return
        super.onCreate()
        inicializarLogging()
        acompanharSegundoPlano()
        acompanharTelaApagada()
        inicializarAdMob()
        executarMigracoes()
        agendarWorkers()
        inicializarSincronizacaoAssinatura()
        inicializarProviderDataSources()
    }

    /**
     * C-100: o bloqueio automático conta o tempo do app inteiro fora da tela, não o de cada Activity
     * (trocar entre a tela principal e a de bloqueio não é sair). O `ON_STOP` do processo chega cerca
     * de 700 ms depois de a última Activity parar. Os dois avisos chegam na thread principal.
     *
     * P18 (C-122): a primeira tela de cada processo também repara as periódicas que perderam o trabalho no agendador do
     * sistema. Só aqui, e não na partida: sem tela, o processo pode ter nascido da própria tarefa, e o reparo a perderia.
     */
    private fun acompanharSegundoPlano() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                // Uma vez por processo: este aviso vem a cada volta ao app. Só na memória e só na thread principal.
                private var reparoPedido = false

                override fun onStart(owner: LifecycleOwner) {
                    controleDeBloqueio.aoVoltarAoPrimeiroPlano()
                    if (reparoPedido) return
                    reparoPedido = true
                    applicationScope.launch {
                        // Não é o atraso retirado na 12.0.0. Na instalação nova, o reparo logo depois do primeiro
                        // agendamento interrompe a primeira execução da tarefa e pode perdê-la (medido, spec §8.6).
                        delay(ESPERA_DO_REPARO)
                        // Lido depois da espera: a exclusão de conta pode começar durante ela, e cancela as tarefas.
                        if (!marcadorExclusao.existe()) agendadorTarefas.repararPeriodicas()
                    }
                }

                override fun onStop(owner: LifecycleOwner) = controleDeBloqueio.aoIrParaSegundoPlano()
            }
        )
    }

    /**
     * C-112: tela apagada com o app fora tira a tolerância de quem saiu para câmera, seletor ou login.
     * `ACTION_SCREEN_OFF` só chega a receptor registrado em código; vive enquanto o processo viver.
     */
    private fun acompanharTelaApagada() {
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = controleDeBloqueio.aoApagarATela()
        }
        ContextCompat.registerReceiver(
            this, receptor, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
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
                    // Com exclusão de conta pendente, o sync registraria o aparelho de novo.
                    if (!marcadorExclusao.existe()) chamadoSyncScheduler.agendarSyncImediato()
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

    /** Agenda as tarefas permanentes do app em background (ver [AgendadorTarefasApp]). */
    private fun agendarWorkers() {
        // Com exclusão de conta pendente, não agenda backup nem sync: a retomada repõe o que couber.
        val dadosPreservados = !marcadorExclusao.existe()
        applicationScope.launch { agendadorTarefas.agendar(dadosPreservados = dadosPreservados) }
    }

    private companion object {
        /** Da primeira tela do processo ao reparo das periódicas, em ms. Ver [acompanharSegundoPlano]. */
        const val ESPERA_DO_REPARO = 10_000L
    }
}
