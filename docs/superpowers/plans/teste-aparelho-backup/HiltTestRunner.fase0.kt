package br.com.tlmacedo.meuponto

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.test.runner.AndroidJUnitRunner
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dagger.hilt.android.testing.HiltTestApplication

/**
 * Runner dos testes instrumentados do :app (referenciado em `testInstrumentationRunner`).
 *
 * Troca a [MeuPontoApplication] pela [HiltTestApplication], então nada do `onCreate` do app
 * (agendamentos, sincronizações) roda durante os testes.
 *
 * O manifesto desliga o inicializador automático do WorkManager (o app o configura no próprio
 * `Application`). Sem isso, se o JobScheduler entregar um trabalho pendente do app enquanto o
 * teste roda, o processo cai. Aqui o WorkManager é iniciado com uma fábrica que NÃO executa o
 * código real dos workers: todo trabalho entregue durante o teste só é adiado (`retry`), para que
 * nenhum backup, envio à nuvem ou sincronização rode em paralelo com o teste e nada se perca.
 */
class HiltTestRunner : AndroidJUnitRunner() {

    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, HiltTestApplication::class.java.name, context)

    override fun callApplicationOnCreate(app: Application) {
        runCatching {
            WorkManager.initialize(
                app,
                Configuration.Builder().setWorkerFactory(FabricaQueAdia).build()
            )
        }.onFailure { Log.w(TAG, "WorkManager já iniciado ou indisponível", it) }
        super.callApplicationOnCreate(app)
    }

    /** Cria sempre um [TrabalhoAdiado], qualquer que seja o worker pedido. */
    private object FabricaQueAdia : WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters
        ): ListenableWorker {
            Log.i(TAG, "Trabalho adiado durante teste instrumentado: $workerClassName")
            return TrabalhoAdiado(appContext, workerParameters)
        }
    }

    /** Não faz nada e pede nova tentativa: o trabalho real roda depois, no app normal. */
    private class TrabalhoAdiado(context: Context, params: WorkerParameters) : Worker(context, params) {
        override fun doWork(): Result = Result.retry()
    }

    private companion object {
        const val TAG = "HiltTestRunner"
    }
}
