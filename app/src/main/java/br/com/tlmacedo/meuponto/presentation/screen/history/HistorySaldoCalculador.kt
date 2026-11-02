// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistorySaldoCalculador.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDate

/**
 * Cálculo do saldo acumulado do banco de horas usado pelo Histórico.
 */
internal class HistorySaldoCalculador(
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val hoje: () -> LocalDate = { LocalDate.now() }
) {

    /**
     * Fonte única para o saldo acumulado do banco de horas no Histórico.
     *
     * Usa [CalcularBancoHorasUseCase.calcularBancoHistoricoAteData] para garantir paridade
     * com o valor exibido na Home: acumulado desde o início do ciclo sem resets mensais.
     * Devolve null quando o cálculo falha (a falha fica distinguível de um saldo zero).
     */
    private suspend fun calcularSaldoBancoRealAteData(
        empregoId: Long,
        data: LocalDate
    ): Int? {
        return try {
            calcularBancoHorasUseCase.calcularBancoHistoricoAteData(empregoId, data)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Erro ao calcular banco real até $data")
            null
        }
    }

    /** Como [calcularSaldoInicialDoPeriodo], mas devolve null quando o cálculo falhou. */
    suspend fun calcularSaldoInicialOuNull(
        empregoId: Long,
        dataInicioPeriodo: LocalDate
    ): Int? {
        val hoje = hoje()
        val dataReferencia =
            if (dataInicioPeriodo.isAfter(hoje)) hoje else dataInicioPeriodo.minusDays(1)

        if (dataReferencia.isBefore(LocalDate.of(2020, 1, 1))) return 0

        return calcularSaldoBancoRealAteData(empregoId = empregoId, data = dataReferencia)
    }

    /** Falha no cálculo vira 0, como sempre foi para os chamadores existentes. */
    suspend fun calcularSaldoInicialDoPeriodo(
        empregoId: Long,
        dataInicioPeriodo: LocalDate
    ): Int = calcularSaldoInicialOuNull(empregoId, dataInicioPeriodo) ?: 0
}
