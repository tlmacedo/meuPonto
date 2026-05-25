package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.time.LocalDate

@HiltWorker
class AlertaJornadaESaldoWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val calcularSaldoDia: CalcularSaldoDiaUseCase,
    private val obterContextoJornadaDia: ObterContextoJornadaDiaUseCase,
    private val lembreteService: LembreteNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return Result.success()

        val empregoId = preferenciasRepository.obterEmpregoAtivoId()
            ?: empregoRepository.buscarAtivos().firstOrNull()?.id
            ?: return Result.success()

        val config = preferenciasRepository.obterConfiguracaoNotificacoes()
        val hoje = LocalDate.now()
        val hojeStr = hoje.toString()

        return try {
            val contexto = when (val resultado = obterContextoJornadaDia(empregoId, hoje)) {
                is ObterContextoJornadaDiaUseCase.Resultado.Sucesso -> resultado.contexto
                else -> return Result.success()
            }
            val saldoDia = calcularSaldoDia(empregoId, hoje)

            if (config.turnoMaximoExcedidoAtivo) {
                val limiteMinutos = contexto.turnoMaximoMinutos.toLong()
                val antecedencia = config.turnoMaximoAntecedenciaMinutos.toLong()
                val limiteComAntecedencia = limiteMinutos - antecedencia
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaTurnoMaximo()
                if (ultimoAlerta != hojeStr && saldoDia.trabalhadoMinutos >= limiteComAntecedencia) {
                    lembreteService.notificarTurnoMaximoExcedido(
                        minutosAntecedencia = antecedencia.toInt()
                    )
                    preferenciasRepository.definirDataUltimoAlertaTurnoMaximo(hojeStr)
                }
            }

            if (config.jornadaMaximaExcedidaAtivo) {
                val limiteMinutos = contexto.jornadaMaximaDiariaMinutos.toLong()
                val antecedencia = config.jornadaMaximaAntecedenciaMinutos.toLong()
                val limiteComAntecedencia = limiteMinutos - antecedencia
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaJornadaMaxima()
                if (ultimoAlerta != hojeStr && saldoDia.trabalhadoMinutos >= limiteComAntecedencia) {
                    lembreteService.notificarJornadaMaximaExcedida(
                        minutosAntecedencia = antecedencia.toInt()
                    )
                    preferenciasRepository.definirDataUltimoAlertaJornadaMaxima(hojeStr)
                }
            }

            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Erro no AlertaJornadaESaldoWorker")
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "alerta_jornada_e_saldo_worker"
    }
}
