// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistorySaldoInicialCache.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Cache do saldo inicial (banco de horas na véspera) por emprego e data de início do intervalo.
 *
 * O cálculo em si continua sendo o `calcularSaldoInicialDoPeriodo` do [HistorySaldoCalculador];
 * o cache só evita repeti-lo quando a janela de meses cresce ou o mesmo mês é pedido de novo.
 * Quem observa os dados chama [invalidar] sempre que algo que influi no saldo muda (ver
 * [HistoryCarga]). Regras de segurança: entradas de meses FUTUROS só valem no dia em que foram
 * calculadas (o cálculo usa a data de hoje), uma falha de cálculo nunca é gravada (devolve null) e um
 * cálculo iniciado antes de [invalidar] nunca grava o valor velho (geração conferida antes de gravar).
 */
internal class HistorySaldoInicialCache(
    private val saldoCalculador: HistorySaldoCalculador,
    private val hoje: () -> LocalDate = { LocalDate.now() }
) {
    private data class Entrada(val saldo: Int, val calculadoEm: LocalDate)

    private val saldos = ConcurrentHashMap<Pair<Long, LocalDate>, Entrada>()

    /** Incrementada por [invalidar]; um cálculo só grava se a geração não mudou desde o início. */
    private val geracao = AtomicLong()

    /** Saldo inicial da data, ou null quando o cálculo falhou (indisponível; nunca vira 0 nem é gravado). */
    suspend fun obter(empregoId: Long, dataInicio: LocalDate): Int? {
        val chave = empregoId to dataInicio
        val dia = hoje()
        saldos[chave]?.let { entrada ->
            val dependeDeHoje = dataInicio.isAfter(entrada.calculadoEm)
            if (!dependeDeHoje || entrada.calculadoEm == dia) return entrada.saldo
        }
        val geracaoInicial = geracao.get()
        val saldo = saldoCalculador.calcularSaldoInicialOuNull(empregoId, dataInicio)
        // O cálculo devolve null em falha real e relança o cancelamento; a conferência abaixo ainda
        // garante que uma carga cancelada (mesmo que a falha venha disfarçada) nunca grave.
        currentCoroutineContext().ensureActive()
        if (saldo == null) return null
        // Sincronizado com invalidar() para que a conferência e a gravação não percam a corrida.
        synchronized(saldos) {
            if (geracao.get() == geracaoInicial) saldos[chave] = Entrada(saldo, dia)
        }
        return saldo
    }

    fun invalidar() {
        synchronized(saldos) {
            geracao.incrementAndGet()
            saldos.clear()
        }
    }
}
