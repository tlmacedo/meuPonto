// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryExportador.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import java.time.LocalDate

/**
 * Gera o texto CSV do relatório do mês de RH visível no Histórico.
 */
internal class HistoryExportador(
    private val gerarResumoPeriodoUseCase: GerarResumoPeriodoUseCase,
    private val exportarRelatorioCsvUseCase: ExportarRelatorioCsvUseCase
) {

    /**
     * Devolve o CSV do mês de RH visível, ou null quando faltam dias carregados
     * e não há emprego atual para consultar o resumo.
     */
    suspend fun gerarCsv(
        stateAtual: HistoryUiState,
        empregoIdAtual: Long?,
        diasDoMesRh: List<InfoDiaHistorico> = emptyList()
    ): String? {
        val mesRh = stateAtual.mesRhVisivel
        val dataInicio = mesRh.dataInicio
        val dataFim = mesRh.dataFim

        val ajustesPorData = emptyMap<LocalDate, Int>()

        // Dias da janela e do passe do mês de RH (que cobre o mês inteiro mesmo além da janela).
        val resumosDoPeriodo = (stateAtual.diasHistorico + diasDoMesRh)
            .distinctBy { it.data }
            .asSequence()
            .filter { info ->
                info.data >= dataInicio && info.data <= dataFim
            }
            .map { it.resumoCompleto }
            .sortedBy { it.data }
            .toList()

        // Só usa os dias já carregados se cobrirem o mês de RH inteiro; senão consulta o caso de uso.
        val janelaCobreMes = resumosDoPeriodo.size.toLong() == mesRh.totalDias.toLong()

        val resumoPeriodo = if (janelaCobreMes) {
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
