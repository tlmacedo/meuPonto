// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistorySaldoCalculador.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import timber.log.Timber
import java.time.LocalDate

/**
 * Cálculo do saldo acumulado do banco de horas usado pelo Histórico.
 */
internal class HistorySaldoCalculador(
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase
) {

    /**
     * Fonte única para o saldo acumulado do banco de horas no Histórico.
     *
     * Usa [CalcularBancoHorasUseCase.calcularBancoHistoricoAteData] para garantir paridade
     * com o valor exibido na Home: acumulado desde o início do ciclo sem resets mensais.
     */
    private suspend fun calcularSaldoBancoRealAteData(
        empregoId: Long,
        data: LocalDate
    ): Int {
        return try {
            calcularBancoHorasUseCase.calcularBancoHistoricoAteData(empregoId, data)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao calcular banco real até $data")
            0
        }
    }

    suspend fun calcularSaldoInicialDoPeriodo(
        empregoId: Long,
        dataInicioPeriodo: LocalDate
    ): Int {
        val hoje = LocalDate.now()
        val dataReferencia =
            if (dataInicioPeriodo.isAfter(hoje)) hoje else dataInicioPeriodo.minusDays(1)

        if (dataReferencia.isBefore(LocalDate.of(2020, 1, 1))) return 0

        return calcularSaldoBancoRealAteData(
            empregoId = empregoId,
            data = dataReferencia
        )
    }
}
