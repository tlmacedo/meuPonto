package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.VariaveisMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.SelecionarMensagemNotificacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate

@HiltWorker
class AlertaJornadaESaldoWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val calcularSaldoDia: CalcularSaldoDiaUseCase,
    private val calcularBancoHoras: CalcularBancoHorasUseCase,
    private val obterContextoJornadaDia: ObterContextoJornadaDiaUseCase,
    private val selecionarMensagem: SelecionarMensagemNotificacaoUseCase,
    private val lembreteService: LembreteNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return Result.success()

        val empregoId = preferenciasRepository.obterEmpregoAtivoId()
            ?: empregoRepository.buscarAtivos().firstOrNull()?.id
            ?: return Result.success()

        val config = preferenciasRepository.obterConfiguracaoNotificacoes(empregoId)
        val hoje = LocalDate.now()
        val hojeStr = hoje.toString()

        return try {
            val contexto = when (val resultado = obterContextoJornadaDia(empregoId, hoje)) {
                is ObterContextoJornadaDiaUseCase.Resultado.Sucesso -> resultado.contexto
                else -> return Result.success()
            }
            val saldoDia = calcularSaldoDia(empregoId, hoje)
            val apelido = preferenciasRepository.obterApelidoUsuario()
                ?.takeIf { it.isNotBlank() }
                ?: "Tudo bem"
            val bancoOntem = calcularBancoHoras.calcular(empregoId, hoje.minusDays(1))
            val bancoHoje = calcularBancoHoras.calcular(empregoId, hoje)
            val variaveis = VariaveisMensagemNotificacao(
                nome = apelido,
                saldoDia = saldoDia.saldoFormatado,
                saldoBanco = bancoHoje.saldoFormatado,
                tempoTrabalhado = formatarDuracao(Duration.ofMinutes(saldoDia.trabalhadoMinutos)),
                limiteTurnoSemIntervalo = formatarMinutos(contexto.turnoMaximoMinutos),
                limiteJornadaDia = formatarMinutos(contexto.jornadaMaximaDiariaMinutos),
                empresaApelido = contexto.emprego.nomeExibicao
            )

            if (config.jornadaCompletaAtivo) {
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaJornadaCompleta()
                if (
                    ultimoAlerta != hojeStr &&
                    saldoDia.esperadoMinutos > 0 &&
                    saldoDia.trabalhadoMinutos >= saldoDia.esperadoMinutos
                ) {
                    lembreteService.notificarJornadaCompleta(
                        selecionarMensagem.selecionarAleatoria(
                            TipoNotificacaoPonto.JORNADA_COMPLETA,
                            variaveis
                        )
                    )
                    preferenciasRepository.definirDataUltimoAlertaJornadaCompleta(hojeStr)
                }
            }

            if (config.bancoHorasPositivoAtivo) {
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaSaldoPositivo()
                if (
                    ultimoAlerta != hojeStr &&
                    bancoOntem.saldoTotal.isNegative &&
                    !bancoHoje.saldoTotal.isNegative
                ) {
                    lembreteService.notificarBancoHorasPositivo(
                        selecionarMensagem.selecionarAleatoria(
                            TipoNotificacaoPonto.SALDO_POSITIVO,
                            variaveis
                        )
                    )
                    preferenciasRepository.definirDataUltimoAlertaSaldoPositivo(hojeStr)
                }
            }

            if (config.turnoMaximoExcedidoAtivo) {
                val limiteMinutos = contexto.turnoMaximoMinutos.toLong()
                val antecedencia = config.turnoMaximoAntecedenciaMinutos.toLong()
                val limiteComAntecedencia = limiteMinutos - antecedencia
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaTurnoMaximo()
                if (ultimoAlerta != hojeStr && saldoDia.trabalhadoMinutos >= limiteComAntecedencia) {
                    lembreteService.notificarTurnoMaximoExcedido(
                        minutosAntecedencia = antecedencia.toInt(),
                        mensagemRenderizada = selecionarMensagem.selecionarAleatoria(
                            TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
                            variaveis
                        )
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
                        minutosAntecedencia = antecedencia.toInt(),
                        mensagemRenderizada = selecionarMensagem.selecionarAleatoria(
                            TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA,
                            variaveis
                        )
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

    private fun formatarMinutos(minutos: Int): String =
        formatarDuracao(Duration.ofMinutes(minutos.toLong()))

    private fun formatarDuracao(duration: Duration): String {
        val total = duration.toMinutes()
        val abs = kotlin.math.abs(total)
        val horas = abs / 60
        val minutos = abs % 60
        val sinal = if (total < 0) "-" else ""
        return if (horas > 0) {
            "${sinal}${horas}h ${minutos.toString().padStart(2, '0')}min"
        } else {
            "${sinal}${minutos}min"
        }
    }
}
