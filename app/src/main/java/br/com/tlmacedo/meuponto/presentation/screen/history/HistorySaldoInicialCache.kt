// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistorySaldoInicialCache.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * Cache do saldo inicial (banco de horas na véspera) por emprego e data de início do intervalo.
 *
 * O cálculo em si continua sendo o `calcularSaldoInicialDoPeriodo` do [HistorySaldoCalculador];
 * o cache só evita repeti-lo quando a janela de meses cresce ou o mesmo mês é pedido de novo.
 * Quem observa os dados chama [invalidar] sempre que algo que influi no saldo muda (ver
 * [HistoryCarga]). Regras de segurança: entradas de meses FUTUROS só valem no dia em que foram
 * calculadas (o cálculo usa a data de hoje), e uma falha de cálculo nunca é gravada.
 */
internal class HistorySaldoInicialCache(
    private val saldoCalculador: HistorySaldoCalculador,
    private val hoje: () -> LocalDate = { LocalDate.now() }
) {
    private data class Entrada(val saldo: Int, val calculadoEm: LocalDate)

    private val saldos = ConcurrentHashMap<Pair<Long, LocalDate>, Entrada>()

    suspend fun obter(empregoId: Long, dataInicio: LocalDate): Int {
        val chave = empregoId to dataInicio
        val dia = hoje()
        saldos[chave]?.let { entrada ->
            val dependeDeHoje = dataInicio.isAfter(entrada.calculadoEm)
            if (!dependeDeHoje || entrada.calculadoEm == dia) return entrada.saldo
        }
        val saldo = saldoCalculador.calcularSaldoInicialOuNull(empregoId, dataInicio)
        // O cálculo engole exceções (inclusive o cancelamento): uma carga cancelada nunca grava.
        currentCoroutineContext().ensureActive()
        if (saldo == null) return 0
        saldos[chave] = Entrada(saldo, dia)
        return saldo
    }

    fun invalidar() = saldos.clear()
}
