package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import androidx.work.WorkManager
import br.com.tlmacedo.meuponto.domain.service.LembreteWorkCanceller
import br.com.tlmacedo.meuponto.worker.LembreteHoraComecaWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraIntervaloWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraIrCasaWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraRetornarWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LembreteWorkCancellerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : LembreteWorkCanceller {
    override fun cancelarWorkersLegados() {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(LembreteHoraComecaWorker.WORK_NAME)
        workManager.cancelUniqueWork(LembreteHoraIntervaloWorker.WORK_NAME)
        workManager.cancelUniqueWork(LembreteHoraRetornarWorker.WORK_NAME)
        workManager.cancelUniqueWork(LembreteHoraIrCasaWorker.WORK_NAME_ANTES)
        workManager.cancelUniqueWork(LembreteHoraIrCasaWorker.WORK_NAME_DEPOIS)
    }
}
