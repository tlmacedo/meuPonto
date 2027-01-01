package br.com.tlmacedo.medicaoc122

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class AppMedicao : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() {
            LinhaDoTempo.marcar("WorkManager lê a configuração")
            return Configuration.Builder()
                .setWorkerFactory(FabricaConformePortao { if (::workerFactory.isInitialized) workerFactory else null })
                .setMinimumLoggingLevel(android.util.Log.DEBUG) // mostra quem devolve trabalho ao sistema
                .build()
        }

    private var carregador: ClassLoader? = null

    override fun getClassLoader(): ClassLoader = carregador ?: super.getClassLoader()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        LinhaDoTempo.marcar("Application.attachBaseContext (applicationContext nulo=${base.applicationContext == null})")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) carregador = CarregadorQueCarimba(super.getClassLoader())
        Reinicio.aoNascer(base)
        Aplicacao.aplicar(base)
        Portao.decidir(base)
        // Duas notificações viram um grupo, e o toque no grupo abre outra tela: para medir o toque, só a do onCreate.
        if (!Portao.aberto && Controle.ler(base, "so_oncreate") == null) Aviso.notificar(base, 1, "attachBaseContext")
    }

    override fun onCreate() {
        carregador = null // os provedores já foram criados
        LinhaDoTempo.marcar("Application.onCreate (antes do super)")
        if (!Portao.aberto) {
            Aviso.notificar(this, 2, "onCreate sem super")
            LinhaDoTempo.marcar("Application.onCreate volta sem chamar super")
            return
        }
        super.onCreate()
        LinhaDoTempo.marcar("Application.onCreate (depois do super)")
        Reparo.aoPartir(this)
        RegraDaTela.aoPartir(this)
    }
}
