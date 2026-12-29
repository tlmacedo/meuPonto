package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.R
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
        val tom = preferenciasRepository.obterTomMensagensNotificacao()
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
                ?: applicationContext.getString(R.string.dom_notificacoes_servicos_apelido_padrao)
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
                            variaveis,
                            tom = tom
                        )
                    )
                    preferenciasRepository.definirDataUltimoAlertaSaldoPositivo(hojeStr)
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
