// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCicloResumo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.usecase.banco.PeriodoCicloBanco
import br.com.tlmacedo.meuponto.domain.usecase.banco.periodoDoCicloBanco
import java.time.LocalDate

/** Período a que o resumo do cabeçalho do Histórico se refere. */
enum class ModoResumo { MES_RH, CICLO }

/**
 * Marca de [PeriodoHistorico.diaInicioFechamento] para um ciclo do banco: nunca é um dia de fechamento
 * de RH válido (1..28), então o rótulo sai sempre como intervalo (`dd/MM/yy a dd/MM/yy`) e um ciclo nunca é
 * confundido com o mês de RH de mesmas datas.
 *
 * Atenção: [PeriodoHistorico.periodoAnterior] e [PeriodoHistorico.proximoPeriodo] falham num período
 * de ciclo (não navegam entre ciclos); para outro ciclo, use [periodoDoCicloBanco] com um dia dentro dele.
 */
const val DIA_FECHAMENTO_CICLO: Int = 0

/**
 * Ciclo do banco que contém o [HistoryUiState.diaVisivel], ou null quando o resumo deve seguir o mês
 * de RH: preferência "Mês de RH" (a escolha lembrada nunca é apagada), emprego sem banco ou sem ciclo
 * resolvido para o dia.
 */
private fun HistoryUiState.cicloVisivel(): PeriodoHistorico? {
    if (!resumoPorCiclo || !bancoHorasHabilitado) return null
    return versaoCiclo?.let { memoCicloVisivel.obter(diaVisivel, it) }
}

/**
 * Guarda o último ciclo calculado: [periodoDoCicloBanco] anda ciclo a ciclo desde o início do banco
 * (milhares de passos em ciclos de dias ou semanas antigos) e o período é lido a cada recomposição.
 * Vale enquanto a versão for igual e o dia cair dentro do ciclo guardado, então rolar o calendário
 * dentro do mesmo ciclo não recalcula e devolve sempre o mesmo objeto. Resultado nulo não é guardado
 * (os casos sem ciclo saem logo no início do cálculo).
 */
internal class MemoCicloVisivel(
    private val calcular: (LocalDate, VersaoJornada) -> PeriodoCicloBanco? = ::periodoDoCicloBanco
) {
    private class Entrada(val versao: VersaoJornada, val periodo: PeriodoHistorico)

    @Volatile
    private var ultima: Entrada? = null

    fun obter(dia: LocalDate, versao: VersaoJornada): PeriodoHistorico? {
        val guardada = ultima
        if (guardada != null && guardada.versao == versao &&
            !dia.isBefore(guardada.periodo.dataInicio) && !dia.isAfter(guardada.periodo.dataFim)
        ) {
            return guardada.periodo
        }
        val ciclo = calcular(dia, versao) ?: return null
        val periodo = PeriodoHistorico(ciclo.dataInicio, ciclo.dataFim, DIA_FECHAMENTO_CICLO)
        ultima = Entrada(versao, periodo)
        return periodo
    }
}

private val memoCicloVisivel = MemoCicloVisivel()

/** Modo realmente em uso: "Ciclo" só vale com a preferência ligada e um ciclo resolvido; senão, "Mês de RH". */
val HistoryUiState.modoResumoEfetivo: ModoResumo
    get() = if (cicloVisivel() != null) ModoResumo.CICLO else ModoResumo.MES_RH

/** Período do resumo do cabeçalho e da exportação: o ciclo do banco ou o mês de RH que contém o dia visível. */
val HistoryUiState.periodoResumoVisivel: PeriodoHistorico
    get() = cicloVisivel() ?: mesRhVisivel

/** Verdadeiro quando [HistoryUiState.resumoPeriodo] já é o do período à vista (o cabeçalho pode mostrar os números). */
val HistoryUiState.resumoEmDia: Boolean
    get() = periodoDoResumo == periodoResumoVisivel

/**
 * Guarda vários ciclos já calculados para o calendário (C-22): ele pergunta o período de cada dia visível para
 * marcar o início e o fim de cada ciclo, e o [MemoCicloVisivel] (que guarda só o último) recalcularia a cada
 * troca de ciclo ao rolar. Aqui um dia dentro de qualquer ciclo guardado devolve o mesmo objeto, sem recalcular.
 * Resultado nulo não é guardado. Uso só na composição (thread principal); a lista é limitada a [LIMITE] ciclos.
 */
internal class MemoPeriodosDoModo(
    private val calcular: (LocalDate, VersaoJornada) -> PeriodoCicloBanco? = ::periodoDoCicloBanco
) {
    private class Entrada(val versao: VersaoJornada, val periodo: PeriodoHistorico)

    private val guardados = ArrayDeque<Entrada>()

    @Synchronized
    fun obter(dia: LocalDate, versao: VersaoJornada): PeriodoHistorico? {
        guardados.firstOrNull { it.versao == versao && !dia.isBefore(it.periodo.dataInicio) && !dia.isAfter(it.periodo.dataFim) }
            ?.let { return it.periodo }
        val ciclo = calcular(dia, versao) ?: return null
        val periodo = PeriodoHistorico(ciclo.dataInicio, ciclo.dataFim, DIA_FECHAMENTO_CICLO)
        guardados.addFirst(Entrada(versao, periodo))
        while (guardados.size > LIMITE) guardados.removeLast()
        return periodo
    }

    private companion object {
        const val LIMITE = 32
    }
}

/**
 * Período do modo em uso (ciclo do banco ou mês de RH) que contém [dia], para qualquer dia (não só o visível).
 * Mesmas regras de [periodoResumoVisivel]: ciclo só com a preferência ligada, banco habilitado e ciclo resolvido;
 * senão, o mês de RH do emprego. Base da moldura de início e fim do calendário (C-22).
 */
internal fun HistoryUiState.periodoDoDiaNoModo(dia: LocalDate, memo: MemoPeriodosDoModo): PeriodoHistorico {
    val ciclo = if (resumoPorCiclo && bancoHorasHabilitado) versaoCiclo?.let { memo.obter(dia, it) } else null
    return ciclo ?: mesRhDoDia(dia, diaInicioFechamento)
}

/** Memo único do calendário: guarda os ciclos de todos os meses visíveis (ver [MemoPeriodosDoModo]). */
internal val memoPeriodosDoCalendario = MemoPeriodosDoModo()
