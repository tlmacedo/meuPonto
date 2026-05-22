package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.workDataOf
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import br.com.tlmacedo.meuponto.worker.LembreteHoraComecaWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraIntervaloWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraIrCasaWorker
import br.com.tlmacedo.meuponto.worker.LembreteHoraRetornarWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Reagenda os lembretes do dia com base no horário **real** do último ponto registrado.
 *
 * Deve ser chamado após cada registro bem-sucedido de ponto **de hoje**.
 * Ao contrário de [AgendarLembretesUseCase] (que usa o horário ideal da configuração),
 * este caso de uso recalcula os horários previstos dinamicamente:
 *
 * - Após **entrada** (1 ponto): agenda lembrete de intervalo em `entrada_real + jornada_dia/2`.
 * - Após **saída almoço** (2 pontos): agenda lembrete de retorno em
 *   `saidaAlmoco_real + intervaloMinutos − antecedencia`.
 * - Após **volta almoço** (3 pontos): calcula tempo restante de trabalho e agenda
 *   lembrete de "hora de ir pra casa" em `voltaAlmoco_real + tempoRestante ± config`.
 * - Após **saída final** (≥4 pontos, par): cancela todos os lembretes pendentes.
 *
 * A jornada do dia é obtida via [ObterContextoJornadaDiaUseCase], que combina:
 *   - `HorarioDiaSemana.cargaHorariaMinutos` (carga específica do dia da semana)
 *   - `VersaoJornada.acrescimoMinutosDiasPontes` (acréscimo para dias ponte)
 *
 * O intervalo de almoço usa `VersaoJornada.intervaloMinimoAlmocoMinutos` (não o
 * valor genérico de `ConfiguracaoJornada`).
 *
 * @author Claude
 * @since 1.2.10
 */
class AgendarLembretesProximoEventoUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val pontoRepository: PontoRepository,
    private val empregoRepository: EmpregoRepository,
    private val obterContextoJornadaDia: ObterContextoJornadaDiaUseCase
) {

    private val workManager get() = WorkManager.getInstance(context)

    /**
     * @param empregoId ID do emprego. Se nulo, usa o emprego ativo das preferências.
     * @param dataHoraRegistrada Horário do ponto que acabou de ser salvo.
     */
    suspend operator fun invoke(
        empregoId: Long? = null,
        dataHoraRegistrada: LocalDateTime = LocalDateTime.now()
    ) {
        // Só reagenda para registros de hoje
        val data = dataHoraRegistrada.toLocalDate()
        if (data != LocalDate.now()) return

        if (!preferenciasRepository.isNotificacoesHabilitadas()) return

        val empId = empregoId
            ?: preferenciasRepository.obterEmpregoAtivoId()
            ?: empregoRepository.buscarAtivos().firstOrNull()?.id
            ?: return

        val config = preferenciasRepository.obterConfiguracaoNotificacoes()

        // Obtém contexto completo da jornada do dia:
        // inclui jornada do dia da semana (HorarioDiaSemana) + acréscimo dias ponte (VersaoJornada)
        val contexto = when (val resultado = obterContextoJornadaDia(empId, data)) {
            is ObterContextoJornadaDiaUseCase.Resultado.Sucesso -> resultado.contexto
            else -> {
                Timber.w("AgendarLembretesProximoEventoUseCase: contexto não encontrado para emprego=$empId data=$data — abortando reagendamento.")
                return
            }
        }

        val jornadaDoDiaMin = contexto.jornadaDoDiaMinutos.toLong()
        val intervaloMinimoMin = contexto.intervaloMinimoMinutos.toLong()

        val pontos = pontoRepository.buscarPorEmpregoEData(empId, data)

        try {
            when (pontos.size) {
                1 -> {
                    // Entrada registrada: cancela lembrete de entrada e agenda lembrete de intervalo
                    workManager.cancelUniqueWork(LembreteHoraComecaWorker.WORK_NAME)

                    if (config.horaIntervaloAtivo && jornadaDoDiaMin > 0) {
                        val entradaReal = pontos[0].dataHora.toLocalTime()
                        // Notifica quando o usuário está na metade da jornada do dia
                        val alvo = entradaReal.plusMinutes(jornadaDoDiaMin / 2)
                        val delay = calcularDelayMs(alvo)
                        if (delay > 0) {
                            agendarOneTime(
                                name = LembreteHoraIntervaloWorker.WORK_NAME,
                                worker = LembreteHoraIntervaloWorker::class.java,
                                delayMs = delay
                            )
                            Timber.d(
                                "Lembrete intervalo (re)agendado: " +
                                        "entrada=$entradaReal + ${jornadaDoDiaMin / 2}min (metade da jornada ${jornadaDoDiaMin}min) " +
                                        "→ alvo=$alvo (delay=${delay / 60_000}min)"
                            )
                        }
                    }
                }

                2 -> {
                    // Saída almoço registrada: cancela lembrete de intervalo e agenda lembrete de retorno
                    workManager.cancelUniqueWork(LembreteHoraIntervaloWorker.WORK_NAME)

                    if (config.horaRetornarAtivo) {
                        val saidaAlmocoReal = pontos[1].dataHora.toLocalTime()
                        val antecedencia = config.horaRetornarAntecedenciaMinutos.toLong()
                        // Previsão de retorno = hora real de saída + intervalo mínimo configurado na versão da jornada
                        val alvo = saidaAlmocoReal
                            .plusMinutes(intervaloMinimoMin)
                            .minusMinutes(if (antecedencia > 0) antecedencia else 0)
                        val delay = calcularDelayMs(alvo)
                        if (delay > 0) {
                            agendarOneTime(
                                name = LembreteHoraRetornarWorker.WORK_NAME,
                                worker = LembreteHoraRetornarWorker::class.java,
                                delayMs = delay
                            )
                            Timber.d(
                                "Lembrete retornar (re)agendado: " +
                                        "saidaAlmoco=$saidaAlmocoReal + ${intervaloMinimoMin}min − ${antecedencia}min " +
                                        "→ alvo=$alvo (delay=${delay / 60_000}min)"
                            )
                        }
                    }
                }

                3 -> {
                    // Volta almoço registrada: cancela lembrete de retorno e agenda "hora de ir pra casa"
                    workManager.cancelUniqueWork(LembreteHoraRetornarWorker.WORK_NAME)

                    if (config.horaIrCasaAtivo && jornadaDoDiaMin > 0) {
                        val entradaReal = pontos[0].dataHora.toLocalTime()
                        val saidaAlmocoReal = pontos[1].dataHora.toLocalTime()
                        val voltaAlmocoReal = pontos[2].dataHora.toLocalTime()

                        // Tempo trabalhado antes do intervalo (usando horário real registrado)
                        val tempoAntesIntervaloMin = Duration.between(entradaReal, saidaAlmocoReal)
                            .toMinutes()
                            .coerceAtLeast(0)

                        // Tempo restante de trabalho após o retorno
                        // Jornada do dia = HorarioDiaSemana.cargaHorariaMinutos + VersaoJornada.acrescimoMinutosDiasPontes
                        val tempoRestanteMin = (jornadaDoDiaMin - tempoAntesIntervaloMin)
                            .coerceAtLeast(0)

                        val previsaoSaida = voltaAlmocoReal.plusMinutes(tempoRestanteMin)

                        // Notificação ANTES (antecedência configurada)
                        val antecedencia = config.horaIrCasaAntecedenciaMinutos.toLong()
                        val alvoAntes = previsaoSaida
                            .minusMinutes(if (antecedencia > 0) antecedencia else 0)
                        val delayAntes = calcularDelayMs(alvoAntes)
                        if (delayAntes > 0) {
                            agendarOneTime(
                                name = LembreteHoraIrCasaWorker.WORK_NAME_ANTES,
                                worker = LembreteHoraIrCasaWorker::class.java,
                                delayMs = delayAntes,
                                inputData = workDataOf(LembreteHoraIrCasaWorker.KEY_ATRASADO to false)
                            )
                            Timber.d(
                                "Lembrete ir pra casa (antes) (re)agendado: " +
                                        "volta=$voltaAlmocoReal + ${tempoRestanteMin}min (jornada=${jornadaDoDiaMin}min, " +
                                        "acrescimoPontes=${contexto.acrescimoDiasPontesMinutos}min) " +
                                        "− ${antecedencia}min → alvo=$alvoAntes (delay=${delayAntes / 60_000}min)"
                            )
                        }

                        // Notificação DEPOIS (atraso configurado)
                        val atraso = config.horaIrCasaAtrasoMinutos
                        if (atraso > 0) {
                            val alvoDepois = previsaoSaida.plusMinutes(atraso.toLong())
                            val delayDepois = calcularDelayMs(alvoDepois)
                            if (delayDepois > 0) {
                                agendarOneTime(
                                    name = LembreteHoraIrCasaWorker.WORK_NAME_DEPOIS,
                                    worker = LembreteHoraIrCasaWorker::class.java,
                                    delayMs = delayDepois,
                                    inputData = workDataOf(LembreteHoraIrCasaWorker.KEY_ATRASADO to true)
                                )
                                Timber.d(
                                    "Lembrete ir pra casa (depois) (re)agendado: " +
                                            "alvo=$alvoDepois (delay=${delayDepois / 60_000}min)"
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Saída final ou múltiplos pontos extras: cancela todas as notificações pendentes
                    if (pontos.size % 2 == 0) {
                        workManager.cancelUniqueWork(LembreteHoraComecaWorker.WORK_NAME)
                        workManager.cancelUniqueWork(LembreteHoraIntervaloWorker.WORK_NAME)
                        workManager.cancelUniqueWork(LembreteHoraRetornarWorker.WORK_NAME)
                        workManager.cancelUniqueWork(LembreteHoraIrCasaWorker.WORK_NAME_ANTES)
                        workManager.cancelUniqueWork(LembreteHoraIrCasaWorker.WORK_NAME_DEPOIS)
                        Timber.d("Saída registrada: todos os lembretes do dia cancelados.")
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao reagendar lembretes após registro de ponto")
        }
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
        val alvoHoje = agora.toLocalDate().atTime(alvo)
        if (!alvoHoje.isAfter(agora)) return -1L
        return Duration.between(agora, alvoHoje).toMillis()
    }
}
