// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCicloResumo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.usecase.banco.periodoDoCicloBanco

/** Período a que o resumo do cabeçalho do Histórico se refere. */
enum class ModoResumo { MES_RH, CICLO }

/**
 * Marca de [PeriodoHistorico.diaInicioFechamento] para um ciclo do banco: nunca é um dia de fechamento
 * de RH válido (1..28), então o rótulo sai sempre como intervalo `dd/MM a dd/MM` e um ciclo nunca é
 * confundido com o mês de RH de mesmas datas.
 */
const val DIA_FECHAMENTO_CICLO: Int = 0

/**
 * Ciclo do banco que contém o [HistoryUiState.diaVisivel], ou null quando o resumo deve seguir o mês
 * de RH: preferência "Mês de RH" (a escolha lembrada nunca é apagada), emprego sem banco ou sem ciclo
 * resolvido para o dia.
 */
private fun HistoryUiState.cicloVisivel(): PeriodoHistorico? {
    if (!resumoPorCiclo || !bancoHorasHabilitado) return null
    val ciclo = versaoCiclo?.let { periodoDoCicloBanco(diaVisivel, it) } ?: return null
    return PeriodoHistorico(ciclo.dataInicio, ciclo.dataFim, DIA_FECHAMENTO_CICLO)
}

/** Modo realmente em uso: "Ciclo" só vale com a preferência ligada e um ciclo resolvido; senão, "Mês de RH". */
val HistoryUiState.modoResumoEfetivo: ModoResumo
    get() = if (cicloVisivel() != null) ModoResumo.CICLO else ModoResumo.MES_RH

/** Período do resumo do cabeçalho e da exportação: o ciclo do banco ou o mês de RH que contém o dia visível. */
val HistoryUiState.periodoResumoVisivel: PeriodoHistorico
    get() = cicloVisivel() ?: mesRhVisivel

/** Verdadeiro quando [HistoryUiState.resumoPeriodo] já é o do período à vista (o cabeçalho pode mostrar os números). */
val HistoryUiState.resumoEmDia: Boolean
    get() = periodoDoResumo == periodoResumoVisivel
