package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class ChamadoListViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val chamadoRepository: ChamadoRepository,
    private val chamadoSyncRepository: ChamadoSyncRepository,
    private val chamadoSyncScheduler: ChamadoSyncScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChamadoListUiState>(ChamadoListUiState.Loading)
    val uiState: StateFlow<ChamadoListUiState> = _uiState.asStateFlow()


    private val filtros = MutableStateFlow(ChamadoListFiltros())
    val searchActive: StateFlow<Boolean> = savedStateHandle.getStateFlow(SEARCH_ACTIVE_KEY, false)
    val searchQuery: StateFlow<String> = savedStateHandle.getStateFlow(SEARCH_QUERY_KEY, "")

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    val syncDiagnostics: StateFlow<ChamadoSyncDiagnostico> =
        chamadoSyncRepository.observarDiagnostico()
    private val _pendentes = MutableStateFlow(0)
    val pendentes: StateFlow<Int> = _pendentes.asStateFlow()
    private var loadJob: Job? = null

    init {
        loadChamados()
        chamadoSyncRepository.observarPendentes()
            .onEach { _pendentes.value = it }
            .launchIn(viewModelScope)
        // Sync imediato ao abrir a tela: novidades do suporte descem sem o
        // usuário precisar esperar o polling periódico.
        chamadoSyncScheduler.agendarSyncImediato()
    }

    fun endpointConfigurado(): String =
        syncDiagnostics.value.baseUrl
            ?: BuildConfig.CHAMADO_API_BASE_URL.split(',').firstOrNull()?.trim().orEmpty()

    /**
     * Pull-to-refresh: executa o ciclo de sync de fato e mantém o indicador
     * visível só enquanto ele roda. (Agendar via WorkManager e desligar o flag
     * no mesmo frame deixava o indicador preso no meio da animação.)
     */
    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                chamadoSyncRepository.executarBootstrapSeNecessario()
                // Reconciliação completa: espelha análise/versão de correção dos
                // chamados abertos antes de decidir o que confirmar/enviar.
                chamadoSyncRepository.executarResyncCompletoSeNecessario()
                chamadoSyncRepository.enfileirarConfirmacoesDeVersaoInstalada()
                chamadoSyncRepository.processarOutbox()
                val eventos = chamadoSyncRepository.sincronizarEventos()
                    .onFailure { Timber.w(it, "Falha ao sincronizar eventos no pull-to-refresh") }

                // Eventos podem ter trazido a versão de correção: confirma já.
                if (eventos.getOrNull().orEmpty().isNotEmpty() &&
                    chamadoSyncRepository.enfileirarConfirmacoesDeVersaoInstalada() > 0
                ) {
                    chamadoSyncRepository.processarOutbox()
                }
            } catch (e: Exception) {
                Timber.w(e, "Falha no pull-to-refresh de chamados")
            } finally {
                // A lista atualiza sozinha via observarTodos (Flow do Room).
                _isRefreshing.value = false
            }
        }
    }

    fun loadChamados() {
        loadJob?.cancel()
        loadJob = combine(
            chamadoRepository.observarTodos(),
            chamadoRepository.observarTodoHistorico(),
            filtros,
            searchQuery,
        ) { chamados, historico, filtrosAtuais, query ->
            val chamadosOrdenados = ordenarChamados(chamados, filtrosAtuais.ordenacao)
            val filtrados = filtrarChamados(chamadosOrdenados, filtrosAtuais)
            val historicosPorChamado = historico.groupBy { it.chamadoId }
            val resultadosBusca = pesquisarChamados(filtrados, historicosPorChamado, query)

            if (chamados.isEmpty()) {
                ChamadoListUiState.Empty
            } else {
                ChamadoListUiState.Success(
                    chamados = filtrados,
                    resultadosBusca = resultadosBusca,
                    filtros = filtrosAtuais,
                    total = chamados.size,
                    totalFiltrado = filtrados.size,
                )
            }
        }
            .onStart { if (!_isRefreshing.value) _uiState.value = ChamadoListUiState.Loading }
            .catch { e ->
                Timber.e(e, "Erro ao carregar chamados")
                _uiState.value =
                    ChamadoListUiState.Error("Erro ao carregar chamados: ${e.localizedMessage}")
            }
            .onEach { state ->
                _uiState.value = state
            }
            .launchIn(viewModelScope)
    }

    fun alterarBusca(value: String) {
        savedStateHandle[SEARCH_QUERY_KEY] = value
    }

    fun abrirBusca() {
        savedStateHandle[SEARCH_ACTIVE_KEY] = true
    }

    fun fecharBusca() {
        savedStateHandle[SEARCH_ACTIVE_KEY] = false
        savedStateHandle[SEARCH_QUERY_KEY] = ""
        savedStateHandle[SEARCH_SCROLL_INDEX_KEY] = 0
        savedStateHandle[SEARCH_SCROLL_OFFSET_KEY] = 0
    }

    fun posicaoInicialBusca(): Pair<Int, Int> =
        (savedStateHandle[SEARCH_SCROLL_INDEX_KEY] ?: 0) to
                (savedStateHandle[SEARCH_SCROLL_OFFSET_KEY] ?: 0)

    fun salvarPosicaoBusca(index: Int, offset: Int) {
        savedStateHandle[SEARCH_SCROLL_INDEX_KEY] = index
        savedStateHandle[SEARCH_SCROLL_OFFSET_KEY] = offset
    }

    fun alterarStatusFiltro(value: ChamadoStatusFiltro) {
        filtros.update { it.copy(status = value) }
    }

    fun alterarPeriodoFiltro(value: ChamadoPeriodoFiltro) {
        filtros.update { it.copy(periodo = value) }
    }

    fun alterarCategoriaFiltro(value: CategoriaChamado?) {
        filtros.update { it.copy(categoria = value) }
    }

    fun alterarPrioridadeFiltro(value: PrioridadeChamado?) {
        filtros.update { it.copy(prioridade = value) }
    }

    fun alterarOrdenacao(value: OrdenacaoChamado) {
        filtros.update { it.copy(ordenacao = value) }
    }

    fun alterarDataInicial(value: LocalDate?) {
        filtros.update {
            it.copy(
                dataInicial = value,
                periodo = ChamadoPeriodoFiltro.PERSONALIZADO
            )
        }
    }

    fun alterarDataFinal(value: LocalDate?) {
        filtros.update { it.copy(dataFinal = value, periodo = ChamadoPeriodoFiltro.PERSONALIZADO) }
    }

    fun limparFiltros() {
        filtros.value = ChamadoListFiltros()
    }

    private companion object {
        const val SEARCH_ACTIVE_KEY = "chamado_search_active"
        const val SEARCH_QUERY_KEY = "chamado_search_query"
        const val SEARCH_SCROLL_INDEX_KEY = "chamado_search_scroll_index"
        const val SEARCH_SCROLL_OFFSET_KEY = "chamado_search_scroll_offset"
    }
}

sealed class ChamadoListUiState {
    object Loading : ChamadoListUiState()
    object Empty : ChamadoListUiState()
    data class Success(
        val chamados: List<Chamado>,
        val resultadosBusca: List<ChamadoSearchResult> = emptyList(),
        val filtros: ChamadoListFiltros,
        val total: Int,
        val totalFiltrado: Int
    ) : ChamadoListUiState()

    data class Error(val message: String) : ChamadoListUiState()
}

data class ChamadoListFiltros(
    val status: ChamadoStatusFiltro = ChamadoStatusFiltro.TODOS,
    val periodo: ChamadoPeriodoFiltro = ChamadoPeriodoFiltro.TODOS,
    val categoria: CategoriaChamado? = null,
    val prioridade: PrioridadeChamado? = null,
    val dataInicial: LocalDate? = null,
    val dataFinal: LocalDate? = null,
    /** Preferência de visualização, não conta como filtro ativo (ver [possuiFiltrosAtivos]). */
    val ordenacao: OrdenacaoChamado = OrdenacaoChamado.ATUALIZACAO_DESC
) {
    val possuiFiltrosAtivos: Boolean
        get() = status != ChamadoStatusFiltro.TODOS ||
                periodo != ChamadoPeriodoFiltro.TODOS ||
                categoria != null ||
                prioridade != null ||
                dataInicial != null ||
                dataFinal != null

}

/** Critério de ordenação da lista de chamados (mesmo padrão de `OrdenacaoLixeira`). */
enum class OrdenacaoChamado(val label: String) {
    ATUALIZACAO_DESC("Última atualização (mais recente)"),
    ATUALIZACAO_ASC("Última atualização (mais antiga)"),
    CRIACAO_DESC("Criação (mais recente)"),
    CRIACAO_ASC("Criação (mais antiga)"),
}

fun ordenarChamados(chamados: List<Chamado>, ordenacao: OrdenacaoChamado): List<Chamado> =
    when (ordenacao) {
        OrdenacaoChamado.ATUALIZACAO_DESC -> chamados.sortedWith(
            compareByDescending<Chamado> { it.atualizadoEm }.thenByDescending { it.criadoEm }
        )

        OrdenacaoChamado.ATUALIZACAO_ASC -> chamados.sortedWith(
            compareBy<Chamado> { it.atualizadoEm }.thenBy { it.criadoEm }
        )

        OrdenacaoChamado.CRIACAO_DESC -> chamados.sortedByDescending { it.criadoEm }
        OrdenacaoChamado.CRIACAO_ASC -> chamados.sortedBy { it.criadoEm }
    }

enum class ChamadoStatusFiltro(val label: String) {
    TODOS("Todos"),
    ABERTOS("Abertos"),
    AGUARDANDO_USUARIO("Aguardando usuário"),
    RESPONDIDOS("Respondidos"),
    AGUARDANDO_VERSAO("Aguardando versão"),
    AGUARDANDO_TESTE("Aguardando teste"),
    REABERTOS("Reabertos"),
    FECHADOS("Fechados"),
    CANCELADOS("Cancelados")
}

enum class ChamadoPeriodoFiltro(val label: String) {
    TODOS("Todas as datas"),
    ULTIMOS_7_DIAS("7 dias"),
    ULTIMOS_30_DIAS("30 dias"),
    PERSONALIZADO("Personalizado")
}

fun filtrarChamados(
    chamados: List<Chamado>,
    filtros: ChamadoListFiltros,
    agora: LocalDateTime = LocalDateTime.now()
): List<Chamado> {
    val hoje = agora.toLocalDate()
    val periodoInicial = when (filtros.periodo) {
        ChamadoPeriodoFiltro.TODOS -> null
        ChamadoPeriodoFiltro.ULTIMOS_7_DIAS -> hoje.minusDays(7)
        ChamadoPeriodoFiltro.ULTIMOS_30_DIAS -> hoje.minusDays(30)
        ChamadoPeriodoFiltro.PERSONALIZADO -> filtros.dataInicial
    }
    val periodoFinal = when (filtros.periodo) {
        ChamadoPeriodoFiltro.PERSONALIZADO -> filtros.dataFinal
        else -> null
    }

    return chamados.filter { chamado ->
        val data = chamado.criadoEm.toLocalDate()
        val matchesStatus = when (filtros.status) {
            ChamadoStatusFiltro.TODOS -> true
            ChamadoStatusFiltro.ABERTOS -> chamado.status in setOf(
                StatusChamado.ABERTO,
                StatusChamado.PACOTE_EXPORTADO,
                StatusChamado.ENVIADO_PARA_EQUIPE
            )

            ChamadoStatusFiltro.AGUARDANDO_USUARIO ->
                chamado.status == StatusChamado.AGUARDANDO_USUARIO

            ChamadoStatusFiltro.RESPONDIDOS ->
                chamado.status == StatusChamado.RESPONDIDO_PELO_USUARIO

            ChamadoStatusFiltro.AGUARDANDO_VERSAO ->
                chamado.status == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO

            ChamadoStatusFiltro.AGUARDANDO_TESTE ->
                chamado.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO

            ChamadoStatusFiltro.REABERTOS ->
                chamado.status == StatusChamado.REABERTO

            ChamadoStatusFiltro.FECHADOS ->
                chamado.status == StatusChamado.RESOLVIDO

            ChamadoStatusFiltro.CANCELADOS ->
                chamado.status == StatusChamado.CANCELADO
        }
        val matchesPeriodoInicial = periodoInicial == null || !data.isBefore(periodoInicial)
        val matchesPeriodoFinal = periodoFinal == null || !data.isAfter(periodoFinal)

        matchesStatus &&
                matchesPeriodoInicial &&
                matchesPeriodoFinal &&
                (filtros.categoria == null || chamado.categoria == filtros.categoria) &&
                (filtros.prioridade == null || chamado.prioridade == filtros.prioridade)
    }
}
