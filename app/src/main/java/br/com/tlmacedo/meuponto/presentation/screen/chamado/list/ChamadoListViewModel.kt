package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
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
import dagger.hilt.android.qualifiers.ApplicationContext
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
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChamadoListUiState>(ChamadoListUiState.Loading)
    val uiState: StateFlow<ChamadoListUiState> = _uiState.asStateFlow()


    private val filtros = MutableStateFlow(
        if (savedStateHandle.get<Boolean>("aguardandoValidacao") == true) {
            ChamadoListFiltros(status = setOf(ChamadoStatusFiltro.AGUARDANDO_TESTE))
        } else {
            ChamadoListFiltros()
        }
    )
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
            val resultadosBusca = pesquisarChamados(filtrados, historicosPorChamado, query) { textos.de(it.texto()) }

            if (chamados.isEmpty()) {
                ChamadoListUiState.Empty
            } else {
                ChamadoListUiState.Success(
                    chamados = filtrados,
                    resultadosBusca = resultadosBusca,
                    filtros = filtrosAtuais,
                    total = chamados.size,
                    totalFiltrado = filtrados.size,
                    aguardandoValidacao = chamados.count {
                        it.status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO
                    },
                )
            }
        }
            .onStart { if (!_isRefreshing.value) _uiState.value = ChamadoListUiState.Loading }
            .catch { e ->
                Timber.e(e, "Erro ao carregar chamados")
                // Só a FalhaDominio é resolvida; as demais seguem com localizedMessage, como antes.
                val causa = (e as? FalhaDominio)?.let(textos::deFalha) ?: e.localizedMessage
                _uiState.value = ChamadoListUiState.Error(context.resources.getString(R.string.chamado_erro_carregar_lista, causa))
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

    fun alterarStatusFiltro(value: Set<ChamadoStatusFiltro>) {
        filtros.update { it.copy(status = normalizarStatusChamadoFiltro(value)) }
    }

    fun alterarPeriodoFiltro(value: ChamadoPeriodoFiltro) {
        filtros.update { it.copy(periodo = value) }
    }

    fun alterarCategoriaFiltro(value: Set<CategoriaChamado>) {
        filtros.update { it.copy(categorias = normalizarCategoriasChamadoFiltro(value)) }
    }

    fun alterarPrioridadeFiltro(value: Set<PrioridadeChamado>) {
        filtros.update { it.copy(prioridades = normalizarPrioridadesChamadoFiltro(value)) }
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

    fun mostrarAguardandoValidacao() {
        fecharBusca()
        filtros.value = ChamadoListFiltros(
            status = setOf(ChamadoStatusFiltro.AGUARDANDO_TESTE)
        )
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
        val totalFiltrado: Int,
        val aguardandoValidacao: Int = 0,
    ) : ChamadoListUiState()

    data class Error(val message: String) : ChamadoListUiState()
}
data class ChamadoListFiltros(
    val status: Set<ChamadoStatusFiltro> = setOf(ChamadoStatusFiltro.TODOS),
    val periodo: ChamadoPeriodoFiltro = ChamadoPeriodoFiltro.TODOS,
    val categorias: Set<CategoriaChamado> = emptySet(),
    val prioridades: Set<PrioridadeChamado> = emptySet(),
    val dataInicial: LocalDate? = null,
    val dataFinal: LocalDate? = null,
    /*
     * Ordenação é obrigatória. A lista sempre precisa ter um campo e uma direção,
     * mesmo quando todos os outros filtros estão limpos.
     */
    val ordenacao: OrdenacaoChamado = OrdenacaoChamado.CRIACAO_DESC
) {
    val possuiFiltrosAtivos: Boolean
        get() = !status.contains(ChamadoStatusFiltro.TODOS) ||
                periodo != ChamadoPeriodoFiltro.TODOS ||
                categorias.isNotEmpty() ||
                prioridades.isNotEmpty() ||
                dataInicial != null ||
                dataFinal != null

    val podeLimpar: Boolean
        get() = possuiFiltrosAtivos || ordenacao != OrdenacaoChamado.CRIACAO_DESC
}

enum class OrdenacaoChamado(@StringRes val labelRes: Int) {
    ATUALIZACAO_DESC(R.string.chamado_ordenacao_atualizacao_desc),
    ATUALIZACAO_ASC(R.string.chamado_ordenacao_atualizacao_asc),
    CRIACAO_DESC(R.string.chamado_ordenacao_criacao_desc),
    CRIACAO_ASC(R.string.chamado_ordenacao_criacao_asc),
}

enum class OrdenacaoCampoChamado(@StringRes val labelRes: Int) {
    CRIACAO(R.string.chamado_campo_criacao),
    ATUALIZACAO(R.string.chamado_campo_atualizacao)
}

enum class OrdenacaoDirecaoChamado(@StringRes val labelRes: Int) {
    CRESCENTE(R.string.chamado_direcao_crescente),
    DECRESCENTE(R.string.chamado_direcao_decrescente)
}

val OrdenacaoChamado.campo: OrdenacaoCampoChamado
    get() = when (this) {
        OrdenacaoChamado.CRIACAO_ASC,
        OrdenacaoChamado.CRIACAO_DESC -> OrdenacaoCampoChamado.CRIACAO

        OrdenacaoChamado.ATUALIZACAO_ASC,
        OrdenacaoChamado.ATUALIZACAO_DESC -> OrdenacaoCampoChamado.ATUALIZACAO
    }

val OrdenacaoChamado.direcao: OrdenacaoDirecaoChamado
    get() = when (this) {
        OrdenacaoChamado.CRIACAO_ASC,
        OrdenacaoChamado.ATUALIZACAO_ASC -> OrdenacaoDirecaoChamado.CRESCENTE

        OrdenacaoChamado.CRIACAO_DESC,
        OrdenacaoChamado.ATUALIZACAO_DESC -> OrdenacaoDirecaoChamado.DECRESCENTE
    }

fun OrdenacaoChamado.comCampo(campo: OrdenacaoCampoChamado): OrdenacaoChamado =
    when (campo to direcao) {
        OrdenacaoCampoChamado.CRIACAO to OrdenacaoDirecaoChamado.CRESCENTE -> OrdenacaoChamado.CRIACAO_ASC
        OrdenacaoCampoChamado.CRIACAO to OrdenacaoDirecaoChamado.DECRESCENTE -> OrdenacaoChamado.CRIACAO_DESC
        OrdenacaoCampoChamado.ATUALIZACAO to OrdenacaoDirecaoChamado.CRESCENTE -> OrdenacaoChamado.ATUALIZACAO_ASC
        else -> OrdenacaoChamado.ATUALIZACAO_DESC
    }

fun OrdenacaoChamado.comDirecao(direcao: OrdenacaoDirecaoChamado): OrdenacaoChamado =
    when (campo to direcao) {
        OrdenacaoCampoChamado.CRIACAO to OrdenacaoDirecaoChamado.CRESCENTE -> OrdenacaoChamado.CRIACAO_ASC
        OrdenacaoCampoChamado.CRIACAO to OrdenacaoDirecaoChamado.DECRESCENTE -> OrdenacaoChamado.CRIACAO_DESC
        OrdenacaoCampoChamado.ATUALIZACAO to OrdenacaoDirecaoChamado.CRESCENTE -> OrdenacaoChamado.ATUALIZACAO_ASC
        else -> OrdenacaoChamado.ATUALIZACAO_DESC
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

enum class ChamadoStatusFiltro(@StringRes val labelRes: Int) {
    TODOS(R.string.chamado_filtro_status_todos),
    ABERTOS(R.string.chamado_filtro_status_abertos),
    AGUARDANDO_USUARIO(R.string.chamado_filtro_status_aguardando_usuario),
    RESPONDIDOS(R.string.chamado_filtro_status_respondidos),
    AGUARDANDO_VERSAO(R.string.chamado_filtro_status_aguardando_versao),
    AGUARDANDO_TESTE(R.string.chamado_filtro_status_aguardando_teste),
    REABERTOS(R.string.chamado_filtro_status_reabertos),
    FECHADOS(R.string.chamado_filtro_status_fechados),
    CANCELADOS(R.string.chamado_filtro_status_cancelados)
}

enum class ChamadoPeriodoFiltro(@StringRes val labelRes: Int) {
    TODOS(R.string.chamado_periodo_todos),
    ULTIMOS_7_DIAS(R.string.chamado_periodo_7_dias),
    ULTIMOS_30_DIAS(R.string.chamado_periodo_30_dias),
    PERSONALIZADO(R.string.chamado_personalizado)
}

internal fun alternarStatusChamadoFiltro(
    atual: Set<ChamadoStatusFiltro>,
    filtro: ChamadoStatusFiltro
): Set<ChamadoStatusFiltro> {
    if (filtro == ChamadoStatusFiltro.TODOS) return setOf(ChamadoStatusFiltro.TODOS)

    val base = if (atual.contains(ChamadoStatusFiltro.TODOS)) emptySet() else atual
    val novo = if (base.contains(filtro)) base - filtro else base + filtro
    return normalizarStatusChamadoFiltro(novo)
}

internal fun normalizarStatusChamadoFiltro(value: Set<ChamadoStatusFiltro>): Set<ChamadoStatusFiltro> {
    val especificos = ChamadoStatusFiltro.entries.filter { it != ChamadoStatusFiltro.TODOS }.toSet()
    val selecionados = value.filter { it != ChamadoStatusFiltro.TODOS }.toSet()

    return when {
        value.contains(ChamadoStatusFiltro.TODOS) -> setOf(ChamadoStatusFiltro.TODOS)
        selecionados.isEmpty() -> setOf(ChamadoStatusFiltro.TODOS)
        selecionados.containsAll(especificos) -> setOf(ChamadoStatusFiltro.TODOS)
        else -> selecionados
    }
}

internal fun alternarCategoriaChamadoFiltro(
    atual: Set<CategoriaChamado>,
    categoria: CategoriaChamado
): Set<CategoriaChamado> {
    val novo = if (atual.contains(categoria)) atual - categoria else atual + categoria
    return normalizarCategoriasChamadoFiltro(novo)
}

internal fun normalizarCategoriasChamadoFiltro(value: Set<CategoriaChamado>): Set<CategoriaChamado> {
    val todas = CategoriaChamado.entries.toSet()
    return if (value.containsAll(todas)) emptySet() else value
}

internal fun alternarPrioridadeChamadoFiltro(
    atual: Set<PrioridadeChamado>,
    prioridade: PrioridadeChamado
): Set<PrioridadeChamado> {
    val novo = if (atual.contains(prioridade)) atual - prioridade else atual + prioridade
    return normalizarPrioridadesChamadoFiltro(novo)
}

internal fun normalizarPrioridadesChamadoFiltro(value: Set<PrioridadeChamado>): Set<PrioridadeChamado> {
    val todas = PrioridadeChamado.entries.toSet()
    return if (value.containsAll(todas)) emptySet() else value
}

private fun Chamado.matchesStatusFiltro(filtro: ChamadoStatusFiltro): Boolean =
    when (filtro) {
        ChamadoStatusFiltro.TODOS -> true
        ChamadoStatusFiltro.ABERTOS -> status in setOf(
            StatusChamado.ABERTO,
            StatusChamado.PACOTE_EXPORTADO,
            StatusChamado.ENVIADO_PARA_EQUIPE
        )

        ChamadoStatusFiltro.AGUARDANDO_USUARIO ->
            status == StatusChamado.AGUARDANDO_USUARIO

        ChamadoStatusFiltro.RESPONDIDOS ->
            status == StatusChamado.RESPONDIDO_PELO_USUARIO

        ChamadoStatusFiltro.AGUARDANDO_VERSAO ->
            status == StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO

        ChamadoStatusFiltro.AGUARDANDO_TESTE ->
            status == StatusChamado.AGUARDANDO_VALIDACAO_USUARIO

        ChamadoStatusFiltro.REABERTOS ->
            status == StatusChamado.REABERTO

        ChamadoStatusFiltro.FECHADOS ->
            status == StatusChamado.RESOLVIDO

        ChamadoStatusFiltro.CANCELADOS ->
            status == StatusChamado.CANCELADO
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

    val statusNormalizado = normalizarStatusChamadoFiltro(filtros.status)

    return chamados.filter { chamado ->
        val data = chamado.criadoEm.toLocalDate()

        val matchesStatus =
            statusNormalizado.contains(ChamadoStatusFiltro.TODOS) ||
                    statusNormalizado.any { chamado.matchesStatusFiltro(it) }

        val matchesPeriodoInicial = periodoInicial == null || !data.isBefore(periodoInicial)
        val matchesPeriodoFinal = periodoFinal == null || !data.isAfter(periodoFinal)
        val matchesCategoria =
            filtros.categorias.isEmpty() || chamado.categoria in filtros.categorias
        val matchesPrioridade =
            filtros.prioridades.isEmpty() || chamado.prioridade in filtros.prioridades

        matchesStatus &&
                matchesPeriodoInicial &&
                matchesPeriodoFinal &&
                matchesCategoria &&
                matchesPrioridade
    }
}
