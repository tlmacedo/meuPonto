// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/VerificarCicloPendenteUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * UseCase para verificar se há ciclo de banco de horas pendente de fechamento.
 *
 * Um ciclo está pendente quando:
 * - Existe um FechamentoPeriodo de banco de horas ainda não reconhecido pelo usuário
 *   (mesmo que o fechamento automático já tenha rodado e avançado o ciclo em segundo
 *   plano — o card só some quando o usuário clica em "Fechar Ciclo"); OU
 * - dataAtual > dataFimCiclo e ainda não existe nenhum FechamentoPeriodo para o ciclo
 *   (caso raro: ciclo vencido antes do primeiro fechamento automático rodar).
 *
 * @author Thiago
 * @since 6.2.0
 * @updated 8.0.0 - Migrado para usar VersaoJornadaRepository
 * @updated 8.1.0 - CHM-20260811-FC61133A: passa a checar reconhecimento manual do
 *   usuário, em vez de depender só da data de fim do ciclo (que o fechamento
 *   automático já avança em segundo plano).
 */
class VerificarCicloPendenteUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val fechamentoPeriodoRepository: FechamentoPeriodoRepository,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) {

    /**
     * Verifica se há ciclo pendente de fechamento.
     *
     * @param empregoId ID do emprego
     * @param dataAtual Data de referência (default: hoje)
     * @return Resultado da verificação
     */
    suspend operator fun invoke(
        empregoId: Long,
        dataAtual: LocalDate = LocalDate.now()
    ): Resultado {
        val versaoJornada = versaoJornadaRepository.buscarVigente(empregoId)
            ?: return Resultado.SemVersaoJornada

        if (!versaoJornada.temBancoHoras) {
            return Resultado.BancoNaoHabilitado
        }

        val naoReconhecido =
            fechamentoPeriodoRepository.buscarUltimoFechamentoNaoReconhecido(empregoId)
        if (naoReconhecido != null) {
            // Recalcula o saldo com o motor único de cálculo em vez de usar o valor salvo:
            // garante que o card mostre o saldo correto mesmo antes do recálculo retroativo
            // (RecalcularSaldosFechamentosBancoUseCase) rodar para fechamentos antigos.
            val resultado = calcularBancoHorasUseCase.calcularParaPeriodo(
                empregoId = empregoId,
                dataInicio = naoReconhecido.dataInicioPeriodo,
                dataFim = naoReconhecido.dataFimPeriodo
            )

            return Resultado.CicloPendente(
                ciclo = CicloBancoHoras(
                    dataInicio = naoReconhecido.dataInicioPeriodo,
                    dataFim = naoReconhecido.dataFimPeriodo,
                    saldoAtualMinutos = resultado.bancoHoras.saldoTotalMinutos,
                    fechamento = naoReconhecido,
                    isCicloAtual = false
                ),
                diasAposVencimento = maxOf(
                    1,
                    ChronoUnit.DAYS.between(naoReconhecido.dataFimPeriodo, dataAtual).toInt()
                )
            )
        }

        val dataInicioCiclo = versaoJornada.dataInicioCicloBancoAtual
            ?: return Resultado.CicloNaoConfigurado

        val dataFimCiclo = versaoJornada.calcularDataFimCicloAtual()
            ?: return Resultado.CicloNaoConfigurado

        val diasParaFim = ChronoUnit.DAYS.between(dataAtual, dataFimCiclo).toInt()

        return when {
            // Ciclo já encerrou - precisa fechar
            dataAtual.isAfter(dataFimCiclo) -> {
                val resultado = calcularBancoHorasUseCase.calcularParaPeriodo(
                    empregoId = empregoId,
                    dataInicio = dataInicioCiclo,
                    dataFim = dataFimCiclo
                )

                Resultado.CicloPendente(
                    ciclo = CicloBancoHoras(
                        dataInicio = dataInicioCiclo,
                        dataFim = dataFimCiclo,
                        saldoAtualMinutos = resultado.bancoHoras.saldoTotalMinutos,
                        isCicloAtual = false
                    ),
                    diasAposVencimento = -diasParaFim
                )
            }

            // Ciclo próximo do fim - aviso
            diasParaFim <= versaoJornada.diasUteisLembreteFechamento -> {
                val resultado = calcularBancoHorasUseCase.calcularParaPeriodo(
                    empregoId = empregoId,
                    dataInicio = dataInicioCiclo,
                    dataFim = dataAtual
                )

                Resultado.CicloProximoDoFim(
                    ciclo = CicloBancoHoras(
                        dataInicio = dataInicioCiclo,
                        dataFim = dataFimCiclo,
                        saldoAtualMinutos = resultado.bancoHoras.saldoTotalMinutos,
                        isCicloAtual = true
                    ),
                    diasRestantes = diasParaFim
                )
            }

            // Ciclo normal - sem pendências
            else -> {
                val resultado = calcularBancoHorasUseCase.calcularParaPeriodo(
                    empregoId = empregoId,
                    dataInicio = dataInicioCiclo,
                    dataFim = dataAtual
                )

                Resultado.CicloEmAndamento(
                    ciclo = CicloBancoHoras(
                        dataInicio = dataInicioCiclo,
                        dataFim = dataFimCiclo,
                        saldoAtualMinutos = resultado.bancoHoras.saldoTotalMinutos,
                        isCicloAtual = true
                    ),
                    diasRestantes = diasParaFim
                )
            }
        }
    }

    sealed class Resultado {
        data class CicloPendente(
            val ciclo: CicloBancoHoras,
            val diasAposVencimento: Int
        ) : Resultado() {
            val texto: TextoDominio
                get() = if (diasAposVencimento == 1) {
                    TextoBancoHoras.CICLO_ENCERROU_ONTEM.texto()
                } else {
                    TextoBancoHoras.CICLO_ENCERROU_HA_DIAS.texto(diasAposVencimento)
                }
        }

        data class CicloProximoDoFim(
            val ciclo: CicloBancoHoras,
            val diasRestantes: Int
        ) : Resultado() {
            val texto: TextoDominio
                get() = when (diasRestantes) {
                    0 -> TextoBancoHoras.CICLO_ENCERRA_HOJE.texto()
                    1 -> TextoBancoHoras.CICLO_ENCERRA_AMANHA.texto()
                    else -> TextoBancoHoras.CICLO_ENCERRA_EM_DIAS.texto(diasRestantes)
                }
        }

        data class CicloEmAndamento(
            val ciclo: CicloBancoHoras,
            val diasRestantes: Int
        ) : Resultado()

        data object SemVersaoJornada : Resultado()
        data object BancoNaoHabilitado : Resultado()
        data object CicloNaoConfigurado : Resultado()
    }
}
