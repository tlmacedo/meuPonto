package br.com.tlmacedo.medicaoc122

import android.app.Application
import android.content.Context
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AppMedicao : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        LinhaDoTempo.marcar("Application.attachBaseContext")
    }

    override fun onCreate() {
        LinhaDoTempo.marcar("Application.onCreate (antes do super)")
        super.onCreate()
        LinhaDoTempo.marcar("Application.onCreate (depois do super)")
    }
}
