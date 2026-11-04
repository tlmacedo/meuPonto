// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryMarcaPeriodo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import java.time.LocalDate

/** Posição de um dia dentro do período do resumo (mês de RH ou ciclo do banco). */
enum class MarcaPeriodo { NENHUMA, DENTRO, PRIMEIRO, ULTIMO, PRIMEIRO_E_ULTIMO }

/**
 * Posição de [data] em [periodo]: [MarcaPeriodo.NENHUMA] se não há período ou o dia está fora dele;
 * [MarcaPeriodo.PRIMEIRO_E_ULTIMO] se o período tem um só dia; [MarcaPeriodo.PRIMEIRO] e
 * [MarcaPeriodo.ULTIMO] nas pontas; [MarcaPeriodo.DENTRO] nos demais dias.
 */
fun marcaDoDiaNoPeriodo(data: LocalDate, periodo: PeriodoHistorico?): MarcaPeriodo = when {
    periodo == null || !periodo.contem(data) -> MarcaPeriodo.NENHUMA
    periodo.dataInicio == periodo.dataFim -> MarcaPeriodo.PRIMEIRO_E_ULTIMO
    data == periodo.dataInicio -> MarcaPeriodo.PRIMEIRO
    data == periodo.dataFim -> MarcaPeriodo.ULTIMO
    else -> MarcaPeriodo.DENTRO
}
