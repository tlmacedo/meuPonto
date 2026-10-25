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
 * Quem lê os dados reativos chama [invalidar] sempre que o conteúdo relevante muda (ponto, ausência,
 * feriado ou ajuste), pois qualquer um deles pode alterar o saldo dos meses seguintes.
 */
internal class HistorySaldoInicialCache(
    private val saldoCalculador: HistorySaldoCalculador
) {
    private val saldos = ConcurrentHashMap<Pair<Long, LocalDate>, Int>()

    suspend fun obter(empregoId: Long, dataInicio: LocalDate): Int {
        val chave = empregoId to dataInicio
        saldos[chave]?.let { return it }
        val saldo = saldoCalculador.calcularSaldoInicialDoPeriodo(empregoId, dataInicio)
        // O cálculo engole exceções (inclusive o cancelamento) e devolve 0: uma carga cancelada
        // nunca pode gravar esse valor no cache.
        currentCoroutineContext().ensureActive()
        saldos[chave] = saldo
        return saldo
    }

    fun invalidar() = saldos.clear()
}
