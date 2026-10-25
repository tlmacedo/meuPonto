// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryExportador.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import java.time.LocalDate

/**
 * Gera o texto CSV do relatório do período selecionado no Histórico.
 */
internal class HistoryExportador(
    private val gerarResumoPeriodoUseCase: GerarResumoPeriodoUseCase,
    private val exportarRelatorioCsvUseCase: ExportarRelatorioCsvUseCase
) {

    /**
     * Devolve o CSV do período, ou null quando não há período selecionado
     * ou emprego atual para consultar o resumo.
     */
    suspend fun gerarCsv(stateAtual: HistoryUiState, empregoIdAtual: Long?): String? {
        val periodos = stateAtual.periodosSelecionados
        if (periodos.isEmpty()) return null

        val dataInicio = periodos.minOf { it.dataInicio }
        val dataFim = periodos.maxOf { it.dataFim }

        val ajustesPorData = emptyMap<LocalDate, Int>()

        val resumosDoPeriodo = stateAtual.diasHistorico
            .asSequence()
            .filter { info ->
                info.data >= dataInicio && info.data <= dataFim
            }
            .map { it.resumoCompleto }
            .sortedBy { it.data }
            .toList()

        val resumoPeriodo = if (resumosDoPeriodo.isNotEmpty()) {
            GerarResumoPeriodoUseCase.calcular(
                dataInicio = dataInicio,
                dataFim = dataFim,
                resumos = resumosDoPeriodo,
                ajustes = ajustesPorData
            )
        } else {
            val empregoId = empregoIdAtual ?: return null
            gerarResumoPeriodoUseCase(
                empregoId,
                dataInicio,
                dataFim
            )
        }

        return exportarRelatorioCsvUseCase(resumoPeriodo)
    }
}
