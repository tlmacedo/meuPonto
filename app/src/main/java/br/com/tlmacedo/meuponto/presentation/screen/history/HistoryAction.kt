// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryAction.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import java.time.LocalDate

/**
 * Ações do usuário na tela de Histórico, encaminhadas por [HistoryViewModel.onAction].
 */
sealed interface HistoryAction {
    data class AlterarFiltro(val filtro: FiltroHistorico) : HistoryAction
    data object LimparFiltros : HistoryAction
    data class AbrirDia(val data: LocalDate) : HistoryAction
    data object FecharDia : HistoryAction
    data object ToggleResumoExpandido : HistoryAction
    data object ToggleVisualizacao : HistoryAction
    data class SalvarResumoConfig(
        val itens: Set<ResumoPeriodoCardItem>,
        val ordem: List<ResumoPeriodoCardItem>
    ) : HistoryAction
    data object DispensarDicaArrastar : HistoryAction
    data object Exportar : HistoryAction
    data object IrParaHoje : HistoryAction
    data class IrParaMes(val ano: Int, val mes: Int) : HistoryAction
    data object ImportarFeriados : HistoryAction
    data object ConfirmarImportacaoFeriados : HistoryAction
    data object FecharDialogoImportacao : HistoryAction
    data class AlternarFeriadoAtivo(val feriado: Feriado) : HistoryAction
    data object CarregarMais : HistoryAction
    data object TentarDeNovo : HistoryAction
    /** "Tentar de novo" do resumo do mês de RH (cabeçalho e folha de detalhes). */
    data object TentarResumoDeNovo : HistoryAction
}
