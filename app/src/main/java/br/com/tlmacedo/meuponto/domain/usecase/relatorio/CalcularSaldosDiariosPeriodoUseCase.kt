// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/relatorio/CalcularSaldosDiariosPeriodoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import java.time.LocalDate
import javax.inject.Inject

/**
 * Calcula o saldo de banco de horas "histórico" dia a dia para uma lista de resumos
 * de período (ex: os dias de um ciclo ou de um mês RH).
 *
 * Delega para [CalcularBancoHorasUseCase.calcularSerieBancoHistoricoNoIntervalo], a mesma
 * fonte de cálculo usada pelo "Resumo do Dia" da Home — o saldo de cada dia bate exatamente
 * com o que a Home mostra em "Banco" para aquele dia, respeitando eventos de zeramento de
 * ciclo (o saldo não herda o acumulado do ciclo anterior).
 *
 * Extraído de GraficosViewModel.calcularSaldosAcumuladosPorDia para ser reutilizado
 * também pelo Histórico de Ciclos (dia de saldo mais negativo/positivo do ciclo).
 *
 * @author Thiago
 * @since 8.1.0
 * @updated 8.2.0 - CHM-20260811-FC61133A: passou a usar calcularSerieBancoHistoricoNoIntervalo
 *   em vez de acumular a partir de calcularAteData, que não respeitava marcadores de
 *   zeramento de ciclo e herdava saldo do ciclo anterior no primeiro dia do ciclo novo.
 */
class CalcularSaldosDiariosPeriodoUseCase @Inject constructor(
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) {
    suspend operator fun invoke(
        empregoId: Long,
        dias: List<ResumoDiaCompleto>
    ): Map<LocalDate, Int> {
        if (dias.isEmpty()) return emptyMap()

        val hoje = LocalDate.now()
        val diasValidos = dias
            .filter { !it.data.isAfter(hoje) }
            .sortedBy { it.data }

        if (diasValidos.isEmpty()) return emptyMap()

        return calcularBancoHorasUseCase.calcularSerieBancoHistoricoNoIntervalo(
            empregoId = empregoId,
            dataInicioIntervalo = diasValidos.first().data,
            dataFimIntervalo = diasValidos.last().data
        )
    }
}
