package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.workDataOf
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterConfiguracaoJornadaUseCase
import br.com.tlmacedo.meuponto.worker.LembreteHoraComecaWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraIntervaloWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraIrCasaWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraRetornarWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class AgendarLembretesUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val obterConfiguracaoJornada: ObterConfiguracaoJornadaUseCase
) {
    private val workManager get() = WorkManager.getInstance(context)
    suspend operator fun invoke() {
        cancelarTodos()

        if (!preferenciasRepository.isNotificacoesHabilitadas()) return

        val config = preferenciasRepository.obterConfiguracaoNotificacoes()
        val jornada = obterConfiguracaoJornada().first()

        val horaEntrada = LocalTime.of(jornada.horaEntradaPadrao, jornada.minutoEntradaPadrao)
        val horaSaida = LocalTime.of(jornada.horaSaidaPadrao, jornada.minutoSaidaPadrao)
        val intervaloMinutos = jornada.intervaloMinimoMinutos.toLong()

        // Hora de começar
        if (config.horaComecaAtivo) {
            val antecedencia = config.horaComecaAntecedenciaMinutos.toLong()
            val alvo = horaEntrada.minusMinutes(if (antecedencia > 0) antecedencia else 0)
            val delay = calcularDelayMs(alvo)
            if (delay > 0) {
                agendarOneTime(
                    name = LembreteHoraComecaWorker.WORK_NAME,
                    worker = LembreteHoraComecaWorker::class.java,
                    delayMs = delay
                )
                Timber.d("Lembrete hora começar agendado em ${delay / 60_000} min")
            }
        }

        // Hora do intervalo (estimada: entrada + metade da carga horária)
        if (config.horaIntervaloAtivo) {
            val cargaMetade = jornada.cargaHorariaDiariaMinutos / 2L
            val alvo = horaEntrada.plusMinutes(cargaMetade)
            val delay = calcularDelayMs(alvo)
            if (delay > 0) {
                agendarOneTime(
                    name = LembreteHoraIntervaloWorker.WORK_NAME,
                    worker = LembreteHoraIntervaloWorker::class.java,
                    delayMs = delay
                )
            }
        }

        // Hora de retornar (estimada: início intervalo + duração intervalo - antecedência)
        if (config.horaRetornarAtivo) {
            val cargaMetade = jornada.cargaHorariaDiariaMinutos / 2L
            val antecedencia = config.horaRetornarAntecedenciaMinutos.toLong()
            val alvo = horaEntrada.plusMinutes(cargaMetade + intervaloMinutos)
                .minusMinutes(if (antecedencia > 0) antecedencia else 0)
            val delay = calcularDelayMs(alvo)
            if (delay > 0) {
                agendarOneTime(
                    name = LembreteHoraRetornarWorker.WORK_NAME,
                    worker = LembreteHoraRetornarWorker::class.java,
                    delayMs = delay
                )
            }
        }

        // Hora de ir para casa — antes
        if (config.horaIrCasaAtivo) {
            val antecedencia = config.horaIrCasaAntecedenciaMinutos.toLong()
            val alvo = horaSaida.minusMinutes(if (antecedencia > 0) antecedencia else 0)
            val delay = calcularDelayMs(alvo)
            if (delay > 0) {
                agendarOneTime(
                    name = LembreteHoraIrCasaWorker.WORK_NAME_ANTES,
                    worker = LembreteHoraIrCasaWorker::class.java,
                    delayMs = delay,
                    inputData = workDataOf(LembreteHoraIrCasaWorker.KEY_ATRASADO to false)
                )
            }

            // Hora de ir para casa — depois (atraso)
            val atraso = config.horaIrCasaAtrasoMinutos
            if (atraso > 0) {
                val alvoAtraso = horaSaida.plusMinutes(atraso.toLong())
                val delayAtraso = calcularDelayMs(alvoAtraso)
                if (delayAtraso > 0) {
                    agendarOneTime(
                        name = LembreteHoraIrCasaWorker.WORK_NAME_DEPOIS,
                        worker = LembreteHoraIrCasaWorker::class.java,
                        delayMs = delayAtraso,
                        inputData = workDataOf(LembreteHoraIrCasaWorker.KEY_ATRASADO to true)
                    )
                }
            }
        }
    }

    private fun cancelarTodos() {
        workManager.cancelUniqueWork(LembreteHoraComecaWorker.WORK_NAME)
        workManager.cancelUniqueWork(LembreteHoraIntervaloWorker.WORK_NAME)
        workManager.cancelUniqueWork(LembreteHoraRetornarWorker.WORK_NAME)
        workManager.cancelUniqueWork(LembreteHoraIrCasaWorker.WORK_NAME_ANTES)
        workManager.cancelUniqueWork(LembreteHoraIrCasaWorker.WORK_NAME_DEPOIS)
    }

    private fun agendarOneTime(
        name: String,
        worker: Class<out androidx.work.ListenableWorker>,
        delayMs: Long,
        inputData: androidx.work.Data = androidx.work.Data.EMPTY
    ) {
        val request = OneTimeWorkRequest.Builder(worker)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .build()
        workManager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
    }

    private fun calcularDelayMs(alvo: LocalTime): Long {
        val agora = LocalDateTime.now()
        var alvoHoje = agora.toLocalDate().atTime(alvo)
        if (!alvoHoje.isAfter(agora)) {
            alvoHoje = alvoHoje.plusDays(1)
        }
        return java.time.Duration.between(agora, alvoHoje).toMillis()
    }
}
