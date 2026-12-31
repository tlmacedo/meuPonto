package br.com.tlmacedo.medicaoc122

import android.app.Activity
import android.app.AppComponentFactory
import android.app.Application
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.startup.Initializer

/** Carimba a criação de cada componente, inclusive os provedores das bibliotecas (API 28+). */
@RequiresApi(Build.VERSION_CODES.P)
class FabricaDeComponentes : AppComponentFactory() {

    override fun instantiateApplication(cl: ClassLoader, className: String): Application {
        LinhaDoTempo.marcar("cria Application")
        return super.instantiateApplication(cl, className)
    }

    override fun instantiateProvider(cl: ClassLoader, className: String): ContentProvider {
        LinhaDoTempo.marcar("cria provedor $className")
        return super.instantiateProvider(cl, className)
    }

    override fun instantiateActivity(cl: ClassLoader, className: String, intent: Intent?): Activity {
        LinhaDoTempo.marcar("cria tela $className")
        return super.instantiateActivity(cl, className, intent)
    }

    override fun instantiateReceiver(cl: ClassLoader, className: String, intent: Intent?): BroadcastReceiver {
        LinhaDoTempo.marcar("cria receptor $className")
        return super.instantiateReceiver(cl, className, intent)
    }

    override fun instantiateService(cl: ClassLoader, className: String, intent: Intent?): Service {
        LinhaDoTempo.marcar("cria serviço $className")
        return super.instantiateService(cl, className, intent)
    }
}

/** Provedor com `initOrder` maior que o de qualquer biblioteca: é o primeiro a rodar. */
class ProvedorMedicao : ContentProvider() {

    override fun attachInfo(context: Context?, info: android.content.pm.ProviderInfo?) {
        LinhaDoTempo.marcar("ProvedorMedicao.attachInfo")
        super.attachInfo(context, info)
    }

    override fun onCreate(): Boolean {
        LinhaDoTempo.marcar("ProvedorMedicao.onCreate")
        return true
    }

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}

/** `initOrder` menor que o de qualquer biblioteca: cerca as delas entre ele e o [ProvedorMedicao]. */
class ProvedorFinal : ContentProvider() {
    override fun onCreate(): Boolean {
        LinhaDoTempo.marcar("ProvedorFinal.onCreate")
        return true
    }

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}

/**
 * API 26 e 27 não têm `AppComponentFactory`, mas o sistema cria cada provedor com `application.classLoader.loadClass(nome)`.
 * Este carregador só carimba o pedido e repassa: mostra a ordem real, inclusive a das bibliotecas. Só para medir.
 */
class CarregadorQueCarimba(private val original: ClassLoader) : ClassLoader(original) {
    override fun loadClass(name: String): Class<*> {
        LinhaDoTempo.marcar("sistema carrega $name")
        return original.loadClass(name)
    }
}

/** Carimba o momento em que o androidx.startup executa os inicializadores. */
class InicializadorMedicao : Initializer<Unit> {
    override fun create(context: Context) = LinhaDoTempo.marcar("androidx.startup executa inicializador")
    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
