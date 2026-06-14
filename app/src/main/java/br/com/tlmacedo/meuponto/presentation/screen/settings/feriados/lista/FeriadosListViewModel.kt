// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/feriados/lista/FeriadosListViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.lista

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia

import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.feriado.ImportarFeriadosNacionaisUseCase
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel da tela de listagem de feriados.
 *
 * @author Thiago
 * @since 3.0.0
 * @updated 5.3.0 - Suporte a múltiplos filtros de tipo e ordenação
 * @updated 12.1.1 - Adicionado suporte ao job metadata
 * @updated 12.2.0 - Adicionada visualização de calendário anual
 * @updated 1.2.20 - Filtro por múltiplos anos com ano atual como padrão
 */
@HiltViewModel
class FeriadosListViewModel @Inject constructor(
    private val feriadoRepository: FeriadoRepository,
    private val importarFeriadosUseCase: ImportarFeriadosNacionaisUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeriadosListUiState())
    val uiState: StateFlow<FeriadosListUiState> = _uiState.asStateFlow()

    init {
        carregarFeriados()
        carregarEmpregoAtivo()
    }

    fun onEvent(event: FeriadosListEvent) {
        when (event) {
            is FeriadosListEvent.OnSearchQueryChange -> {
                _uiState.update { it.copy(searchQuery = event.query) }
                aplicarFiltros()
            }

            is FeriadosListEvent.OnToggleTipo -> {
                _uiState.update { state ->
                    val novoSet = state.filtroTipos.toMutableSet()
                    if (event.tipo in novoSet) {
                        novoSet.remove(event.tipo)
                    } else {
                        novoSet.add(event.tipo)
                    }
                    state.copy(filtroTipos = novoSet)
                }
                aplicarFiltros()
            }

            is FeriadosListEvent.OnAnoCalendarioChange -> {
                /*
                 * A navegação do calendário não altera os anos escolhidos
                 * para a listagem.
                 */
                _uiState.update {
                    it.copy(
                        anoCalendario = event.ano,
                        mesVisualizacao = java.time.YearMonth.of(event.ano, 1)
                    )
                }
                atualizarDiasCalendario()
            }

            is FeriadosListEvent.OnAplicarFiltros -> {
                _uiState.update {
                    it.copy(
                        filtroTipos = event.tipos,
                        filtroAnos = event.anos.ifEmpty {
                            setOf(LocalDate.now().year)
                        },
                        ordemData = event.ordem
                    )
                }
                aplicarFiltros()
                atualizarDiasCalendario()
            }

            FeriadosListEvent.OnToggleOrdem -> {
                _uiState.update { state ->
                    val novaOrdem = when (state.ordemData) {
                        OrdemData.CRESCENTE -> OrdemData.DECRESCENTE
                        OrdemData.DECRESCENTE -> OrdemData.CRESCENTE
                    }
                    state.copy(ordemData = novaOrdem)
                }
                aplicarFiltros()
            }

            FeriadosListEvent.OnToggleVisualizacao -> {
                _uiState.update { it.copy(visualizacaoCalendario = !it.visualizacaoCalendario) }
                atualizarDiasCalendario()
            }

            is FeriadosListEvent.OnMesChange -> {
                _uiState.update { it.copy(mesVisualizacao = event.mes) }
            }

            FeriadosListEvent.OnLimparFiltros -> {
                _uiState.update {
                    it.copy(
                        filtroTipos = emptySet(),
                        filtroAnos = setOf(LocalDate.now().year),
                        searchQuery = "",
                        ordemData = OrdemData.DECRESCENTE
                    )
                }
                aplicarFiltros()
                atualizarDiasCalendario()
            }

            FeriadosListEvent.OnShowImportDialog -> {
                _uiState.update { it.copy(showImportDialog = true) }
            }

            FeriadosListEvent.OnDismissImportDialog -> {
                _uiState.update { it.copy(showImportDialog = false) }
            }

            FeriadosListEvent.OnImportarFeriados -> importarFeriados()
            is FeriadosListEvent.OnShowDeleteDialog -> {
                _uiState.update {
                    it.copy(
                        showDeleteDialog = true,
                        feriadoParaExcluir = event.feriado
                    )
                }
            }

            FeriadosListEvent.OnDismissDeleteDialog -> {
                _uiState.update {
                    it.copy(
                        showDeleteDialog = false,
                        feriadoParaExcluir = null
                    )
                }
            }

            FeriadosListEvent.OnConfirmarExclusao -> confirmarExclusao()
            is FeriadosListEvent.OnToggleAtivo -> toggleAtivo(event.feriado)
            FeriadosListEvent.OnDismissMessage -> {
                _uiState.update {
                    it.copy(
                        mensagemSucesso = null,
                        mensagemErro = null
                    )
                }
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collectLatest { emprego ->
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido,
                        empregoLogo = emprego?.logo
                    )
                }
            }
        }
    }

    private fun carregarFeriados() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                feriadoRepository.observarTodos().collect { feriados ->
                    val anos = extrairAnosDisponiveis(feriados)
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            feriados = feriados,
                            anosDisponiveis = anos
                        )
                    }
                    aplicarFiltros()
                    atualizarDiasCalendario()
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        mensagemErro = "Erro ao carregar feriados: ${e.message}"
                    )
                }
            }
        }
    }

    private fun extrairAnosDisponiveis(feriados: List<Feriado>): List<Int> {
        val anoAtual = LocalDate.now().year
        val anosDosFeriados = feriados.mapNotNull { it.anoReferencia }.toSet()
        val anosFuturos = setOf(anoAtual, anoAtual + 1)
        return (anosDosFeriados + anosFuturos).sorted()
    }

    private fun aplicarFiltros() {
        val state = _uiState.value
        var filtrados = state.feriados

        // Filtro por tipos (múltipla seleção)
        if (state.filtroTipos.isNotEmpty()) {
            filtrados = filtrados.filter { it.tipo in state.filtroTipos }
        }

        /*
         * Filtro por múltiplos anos:
         * - feriados anuais não possuem ano de referência e permanecem visíveis;
         * - feriados únicos aparecem quando pertencem a qualquer ano selecionado.
         */
        val anosSelecionados = state.filtroAnos.ifEmpty {
            setOf(LocalDate.now().year)
        }

        filtrados = filtrados.filter { feriado ->
            feriado.anoReferencia == null ||
                    feriado.anoReferencia in anosSelecionados
        }

        // Filtro por busca
        if (state.searchQuery.isNotBlank()) {
            val query = state.searchQuery.lowercase()
            filtrados = filtrados.filter { feriado ->
                feriado.nome.lowercase().contains(query) ||
                        feriado.observacao?.lowercase()?.contains(query) == true ||
                        feriado.uf?.lowercase()?.contains(query) == true ||
                        feriado.municipio?.lowercase()?.contains(query) == true
            }
        }

        // Ordenar por data conforme direção selecionada
        filtrados = when (state.ordemData) {
            OrdemData.CRESCENTE -> filtrados.sortedWith(
                compareBy<Feriado> {
                    it.calcularDataOrdenacao(state.filtroAnos) ?: LocalDate.MAX
                }
                    .thenBy { it.nome }
            )

            OrdemData.DECRESCENTE -> filtrados.sortedWith(
                compareByDescending<Feriado> {
                    it.calcularDataOrdenacao(state.filtroAnos) ?: LocalDate.MIN
                }
                    .thenBy { it.nome }
            )
        }

        _uiState.update { it.copy(feriadosFiltrados = filtrados) }
    }

    /**
     * Calcula a data usada na ordenação.
     *
     * Para feriados anuais, usa o menor ano selecionado como referência.
     * Feriados únicos preservam a data específica gravada.
     */
    private fun Feriado.calcularDataOrdenacao(
        anosFiltro: Set<Int>
    ): LocalDate? {
        return when (recorrencia) {
            RecorrenciaFeriado.ANUAL -> {
                val anoReferenciaOrdenacao = anosFiltro.minOrNull()
                    ?: LocalDate.now().year

                diaMes?.atYear(anoReferenciaOrdenacao)
            }

            RecorrenciaFeriado.UNICO -> dataEspecifica
        }
    }

    private fun importarFeriados() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    importacaoEmAndamento = true,
                    showImportDialog = false
                )
            }

            when (val resultado = importarFeriadosUseCase(forcarReimportacao = true)) {
                is ImportarFeriadosNacionaisUseCase.Resultado.Sucesso -> {
                    val mensagem = if (resultado.feriadosImportados > 0) {
                        "✅ ${resultado.feriadosImportados} feriados importados"
                    } else {
                        "ℹ️ Nenhum novo feriado para importar"
                    }
                    _uiState.update {
                        it.copy(
                            importacaoEmAndamento = false,
                            mensagemSucesso = mensagem
                        )
                    }
                }

                is ImportarFeriadosNacionaisUseCase.Resultado.Erro -> {
                    _uiState.update {
                        it.copy(
                            importacaoEmAndamento = false,
                            mensagemErro = "❌ ${resultado.mensagem}"
                        )
                    }
                }

                ImportarFeriadosNacionaisUseCase.Resultado.SemConexao -> {
                    _uiState.update {
                        it.copy(
                            importacaoEmAndamento = false,
                            mensagemErro = "📡 Sem conexão com a internet"
                        )
                    }
                }
            }
        }
    }

    private fun confirmarExclusao() {
        val feriado = _uiState.value.feriadoParaExcluir ?: return

        viewModelScope.launch {
            try {
                feriadoRepository.excluir(feriado)
                _uiState.update {
                    it.copy(
                        showDeleteDialog = false,
                        feriadoParaExcluir = null,
                        mensagemSucesso = "✅ ${feriado.nome} excluído"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        showDeleteDialog = false,
                        feriadoParaExcluir = null,
                        mensagemErro = "❌ Erro ao excluir: ${e.message}"
                    )
                }
            }
        }
    }

    private fun toggleAtivo(feriado: Feriado) {
        viewModelScope.launch {
            try {
                feriadoRepository.atualizar(feriado.copy(ativo = !feriado.ativo))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(mensagemErro = "❌ Erro ao atualizar: ${e.message}")
                }
            }
        }
    }

    private fun atualizarDiasCalendario() {
        val state = _uiState.value
        val feriados = state.feriados.filter { it.ativo }

        val ano = state.anoCalendario
        val dataInicioAno = LocalDate.of(ano, 1, 1)
        val dataFimAno = LocalDate.of(ano, 12, 31)

        val diasList = mutableListOf<InfoDiaHistorico>()
        var dataAtual = dataInicioAno
        while (dataAtual <= dataFimAno) {
            val feriadoDoDia = feriados.find { it.getDataParaAno(dataAtual.year) == dataAtual }

            diasList.add(
                InfoDiaHistorico(
                    resumoDia = ResumoDia(
                        data = dataAtual,
                        tipoAusencia = if (feriadoDoDia != null) TipoAusencia.Feriado.Oficial else null
                    ),
                    feriado = feriadoDoDia
                )
            )
            dataAtual = dataAtual.plusDays(1)
        }
        _uiState.update { it.copy(diasHistorico = diasList) }
    }

    fun getDiasCalendario(): List<InfoDiaHistorico> = _uiState.value.diasHistorico
}
