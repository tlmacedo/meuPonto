// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryExportador.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import java.time.LocalDate

/**
 * Gera o texto CSV do relatório do período visível (mês de RH ou ciclo do banco) no Histórico.
 */
internal class HistoryExportador(
    private val gerarResumoPeriodoUseCase: GerarResumoPeriodoUseCase,
    private val exportarRelatorioCsvUseCase: ExportarRelatorioCsvUseCase,
    private val ajusteSaldoRepository: AjusteSaldoRepository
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
        val mesRh = stateAtual.periodoResumoVisivel
        val dataInicio = mesRh.dataInicio
        val dataFim = mesRh.dataFim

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
            // Mesma fonte dos ajustes do relatório do mês de RH; sem emprego não há ajuste a buscar.
            val ajustesPorData = empregoIdAtual?.let { buscarAjustes(it, dataInicio, dataFim) }.orEmpty()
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
                dataFim,
                buscarAjustes(empregoId, dataInicio, dataFim)
            )
        }

        return exportarRelatorioCsvUseCase(resumoPeriodo)
    }

    /** Ajustes de saldo do período somados por dia (igual a ObterResumoPeriodoCompletoUseCase). */
    private suspend fun buscarAjustes(
        empregoId: Long,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): Map<LocalDate, Int> = ajusteSaldoRepository
        .buscarPorPeriodo(empregoId, dataInicio, dataFim)
        .groupBy { it.data }
        .mapValues { (_, ajustes) -> ajustes.sumOf { it.minutos } }
}
