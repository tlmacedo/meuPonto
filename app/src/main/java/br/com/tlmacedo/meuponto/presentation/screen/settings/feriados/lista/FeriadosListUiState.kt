package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.lista

import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import java.time.LocalDate
import java.time.YearMonth

enum class OrdemData(val descricao: String, val emoji: String) {
    CRESCENTE("Mais próximos primeiro", "⬆️"),
    DECRESCENTE("Mais distantes primeiro", "⬇️")
}

data class FeriadosListUiState(
    val isLoading: Boolean = true,
    val feriados: List<Feriado> = emptyList(),
    val feriadosFiltrados: List<Feriado> = emptyList(),
    val diasHistorico: List<InfoDiaHistorico> = emptyList(),
    val filtroTipos: Set<TipoFeriado> = emptySet(),

    /*
     * A lista aceita múltiplos anos. O ano atual é selecionado por padrão
     * para que a abertura da tela tenha um recorte previsível.
     */
    val filtroAnos: Set<Int> = setOf(LocalDate.now().year),
    val anosDisponiveis: List<Int> = emptyList(),

    /*
     * O calendário permanece anual. Este estado é independente do filtro
     * múltiplo usado pela visualização em lista.
     */
    val anoCalendario: Int = LocalDate.now().year,
    val searchQuery: String = "",
    val ordemData: OrdemData = OrdemData.DECRESCENTE,
    val visualizacaoCalendario: Boolean = false,
    val mesVisualizacao: YearMonth = YearMonth.now(),
    val showImportDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val feriadoParaExcluir: Feriado? = null,
    val importacaoEmAndamento: Boolean = false,
    val mensagemSucesso: String? = null,
    val mensagemErro: String? = null,
    val empregoApelido: String? = null,
    val empregoLogo: String? = null
) {
    val feriadosAgrupados: Map<TipoFeriado, List<Feriado>> get() = feriadosFiltrados.groupBy { it.tipo }
    val totalFeriados: Int get() = feriados.size
    val totalFeriadosFiltrados: Int get() = feriadosFiltrados.size
    val temFiltrosAtivos: Boolean
        get() = filtroTipos.isNotEmpty() ||
                filtroAnos != setOf(LocalDate.now().year) ||
                searchQuery.isNotBlank()

    val quantidadeTiposSelecionados: Int
        get() = filtroTipos.size

    val quantidadeAnosSelecionados: Int
        get() = filtroAnos.size
}

sealed class FeriadosListEvent {
    data class OnSearchQueryChange(val query: String) : FeriadosListEvent()
    data class OnToggleTipo(val tipo: TipoFeriado) : FeriadosListEvent()
    data class OnAnoCalendarioChange(val ano: Int) : FeriadosListEvent()

    data class OnAplicarFiltros(
        val tipos: Set<TipoFeriado>,
        val anos: Set<Int>,
        val ordem: OrdemData
    ) : FeriadosListEvent()
    data object OnToggleOrdem : FeriadosListEvent()
    data object OnToggleVisualizacao : FeriadosListEvent()
    data class OnMesChange(val mes: YearMonth) : FeriadosListEvent()
    data object OnLimparFiltros : FeriadosListEvent()
    data object OnShowImportDialog : FeriadosListEvent()
    data object OnDismissImportDialog : FeriadosListEvent()
    data object OnImportarFeriados : FeriadosListEvent()
    data class OnShowDeleteDialog(val feriado: Feriado) : FeriadosListEvent()
    data object OnDismissDeleteDialog : FeriadosListEvent()
    data object OnConfirmarExclusao : FeriadosListEvent()
    data class OnToggleAtivo(val feriado: Feriado) : FeriadosListEvent()
    data object OnDismissMessage : FeriadosListEvent()
}
