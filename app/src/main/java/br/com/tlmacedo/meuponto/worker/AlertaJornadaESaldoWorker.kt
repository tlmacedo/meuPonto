package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterConfiguracaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoMensalUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.LocalDate
import java.time.YearMonth

@HiltWorker
class AlertaJornadaESaldoWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val calcularSaldoDia: CalcularSaldoDiaUseCase,
    private val calcularSaldoMensal: CalcularSaldoMensalUseCase,
    private val calcularBancoHoras: CalcularBancoHorasUseCase,
    private val obterConfiguracaoJornada: ObterConfiguracaoJornadaUseCase,
    private val lembreteService: LembreteNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!preferenciasRepository.isNotificacoesHabilitadas()) return Result.success()

        val empregoId = preferenciasRepository.obterEmpregoAtivoId()
            ?: empregoRepository.buscarAtivos().firstOrNull()?.id
            ?: return Result.success()

        val config = preferenciasRepository.obterConfiguracaoNotificacoes()
        val jornada = obterConfiguracaoJornada().first()
        val hoje = LocalDate.now()
        val hojeStr = hoje.toString()

        return try {
            val saldoDia = calcularSaldoDia(empregoId, hoje)

            // Alerta: turno máximo excedido
            if (config.turnoMaximoExcedidoAtivo) {
                val limiteMinutos = jornada.jornadaMaximaDiariaMinutos.toLong()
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

            // Alerta: jornada máxima excedida
            if (config.jornadaMaximaExcedidaAtivo) {
                val limiteMinutos = jornada.jornadaMaximaDiariaMinutos.toLong()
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

            // Alerta: saldo mensal positivo
            if (config.saldoMensalPositivoAtivo) {
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaSaldoMensal()
                if (ultimoAlerta != hojeStr) {
                    val saldoMensal = calcularSaldoMensal(empregoId, YearMonth.now())
                    if (saldoMensal.saldoMinutos > 0) {
                        lembreteService.notificarSaldoMensalPositivo()
                        preferenciasRepository.definirDataUltimoAlertaSaldoMensal(hojeStr)
                    }
                }
            }

            // Alerta: banco de horas positivo
            if (config.bancoHorasPositivoAtivo) {
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaBancoHoras()
                if (ultimoAlerta != hojeStr) {
                    val banco = calcularBancoHoras(empregoId, hoje).first()
                    if (banco.positivo) {
                        lembreteService.notificarBancoHorasPositivo()
                        preferenciasRepository.definirDataUltimoAlertaBancoHoras(hojeStr)
                    }
                }
            }

            // Alerta: meta semanal cumprida
            if (config.metaSemanalAtivo) {
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaMetaSemanal()
                if (ultimoAlerta != hojeStr) {
                    val cargaSemanalMinutos = jornada.cargaHorariaSemanalMinutos.toLong()
                    val saldoMes = calcularSaldoMensal(empregoId, YearMonth.now())
                    if (saldoMes.trabalhadoMinutos >= cargaSemanalMinutos) {
                        lembreteService.notificarMetaSemanal()
                        preferenciasRepository.definirDataUltimoAlertaMetaSemanal(hojeStr)
                    }
                }
            }

            // Alerta: meta mensal cumprida
            if (config.metaMensalAtivo) {
                val ultimoAlerta = preferenciasRepository.obterDataUltimoAlertaMetaMensal()
                if (ultimoAlerta != hojeStr) {
                    val saldoMes = calcularSaldoMensal(empregoId, YearMonth.now())
                    if (saldoMes.trabalhadoMinutos >= saldoMes.esperadoMinutos && saldoMes.esperadoMinutos > 0) {
                        lembreteService.notificarMetaMensal()
                        preferenciasRepository.definirDataUltimoAlertaMetaMensal(hojeStr)
                    }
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
