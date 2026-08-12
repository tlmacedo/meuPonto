// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/banco/RecalcularSaldosFechamentosBancoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import timber.log.Timber
import javax.inject.Inject

/**
 * Corrige retroativamente o saldo salvo em [FechamentoPeriodo.saldoAnteriorMinutos] de
 * fechamentos de banco de horas já existentes, recalculando cada período com o motor
 * único de cálculo (CalcularBancoHorasUseCase.calcularParaPeriodo).
 *
 * Necessário porque, antes de CHM-20260811-FC61133A, GerenciarCicloBancoHorasUseCase e
 * InicializarCiclosRetroativosUseCase gravavam esse saldo usando um motor mais simples
 * (que ignorava feriados/ausências e somava saldo anterior em duplicidade), divergindo
 * do valor exibido no card da Home. Seguro por natureza: esse campo é só exibido
 * (Histórico/relatórios), nunca é insumo do cálculo de saldo corrente.
 *
 * @author Thiago
 * @since 8.1.0
 */
class RecalcularSaldosFechamentosBancoUseCase @Inject constructor(
    private val fechamentoRepository: FechamentoPeriodoRepository,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) {
    suspend operator fun invoke(empregoId: Long) {
        val fechamentos = fechamentoRepository.buscarFechamentosBancoHoras(empregoId)

        var corrigidos = 0
        for (fechamento in fechamentos) {
            val saldoRecalculado = calcularBancoHorasUseCase.calcularParaPeriodo(
                empregoId = empregoId,
                dataInicio = fechamento.dataInicioPeriodo,
                dataFim = fechamento.dataFimPeriodo
            ).bancoHoras.saldoTotalMinutos

            if (saldoRecalculado != fechamento.saldoAnteriorMinutos) {
                fechamentoRepository.atualizar(
                    fechamento.copy(saldoAnteriorMinutos = saldoRecalculado)
                )
                corrigidos++
            }
        }

        Timber.d(
            "evento=recalculo_saldos_fechamento_banco empregoId=$empregoId " +
                    "total=${fechamentos.size} corrigidos=$corrigidos"
        )
    }
}
