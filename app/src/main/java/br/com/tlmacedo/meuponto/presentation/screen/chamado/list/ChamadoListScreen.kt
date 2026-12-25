package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun ChamadoListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    onNavigateToCreate: () -> Unit,
    viewModel: ChamadoListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val syncDiagnostics by viewModel.syncDiagnostics.collectAsState()
    val pendentes by viewModel.pendentes.collectAsState()
    val searchActive by viewModel.searchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val (searchScrollIndex, searchScrollOffset) = viewModel.posicaoInicialBusca()
    var mostrarLimite by rememberSaveable { mutableStateOf(false) }
    val limiteAtingido = (uiState as? ChamadoListUiState.Success)
        ?.aguardandoValidacao
        ?.let { it >= 2 }
        ?: false

    if (mostrarLimite) {
        AlertDialog(
            onDismissRequest = { mostrarLimite = false },
            title = { Text("Valide seus chamados pendentes") },
            text = {
                Text(
                    "Você já tem 2 chamados aguardando sua validação. " +
                            "Teste as soluções e feche esses chamados antes de abrir outro."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarLimite = false
                        viewModel.mostrarAguardandoValidacao()
                    }
                ) { Text("Ver chamados aguardando validação") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarLimite = false }) { Text("Agora não") }
            }
        )
    }

    ChamadoListContent(
        uiState = uiState,
        isRefreshing = isRefreshing,
        syncDiagnostics = syncDiagnostics,
        pendentes = pendentes,
        searchActive = searchActive,
        searchQuery = searchQuery,
        searchScrollIndex = searchScrollIndex,
        searchScrollOffset = searchScrollOffset,
        endpointConfigurado = viewModel.endpointConfigurado(),
        onRefresh = viewModel::refresh,
        onBackClick = onNavigateBack,
        onItemClick = onNavigateToDetail,
        onAddClick = {
            if (limiteAtingido) mostrarLimite = true else onNavigateToCreate()
        },
        onOpenSearch = viewModel::abrirBusca,
        onSearchQueryChange = viewModel::alterarBusca,
        onCloseSearch = viewModel::fecharBusca,
        onSearchScrollPositionChange = viewModel::salvarPosicaoBusca,
        onStatusFiltroChange = viewModel::alterarStatusFiltro,
        onPeriodoFiltroChange = viewModel::alterarPeriodoFiltro,
        onCategoriaFiltroChange = viewModel::alterarCategoriaFiltro,
        onPrioridadeFiltroChange = viewModel::alterarPrioridadeFiltro,
        onDataInicialChange = viewModel::alterarDataInicial,
        onDataFinalChange = viewModel::alterarDataFinal,
        onOrdenacaoChange = viewModel::alterarOrdenacao,
        onLimparFiltros = viewModel::limparFiltros
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChamadoListContent(
    uiState: ChamadoListUiState,
    isRefreshing: Boolean,
    syncDiagnostics: ChamadoSyncDiagnostico = ChamadoSyncDiagnostico(null, "NUNCA", null, null),
    pendentes: Int = 0,
    searchActive: Boolean = false,
    searchQuery: String = "",
    searchScrollIndex: Int = 0,
    searchScrollOffset: Int = 0,
    endpointConfigurado: String = "",
    onRefresh: () -> Unit,
    onBackClick: () -> Unit,
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onCloseSearch: () -> Unit = {},
    onSearchScrollPositionChange: (Int, Int) -> Unit = { _, _ -> },
    onStatusFiltroChange: (Set<ChamadoStatusFiltro>) -> Unit = {},
    onPeriodoFiltroChange: (ChamadoPeriodoFiltro) -> Unit = {},
    onCategoriaFiltroChange: (Set<CategoriaChamado>) -> Unit = {},
    onPrioridadeFiltroChange: (Set<PrioridadeChamado>) -> Unit = {},
    onDataInicialChange: (LocalDate?) -> Unit = {},
    onDataFinalChange: (LocalDate?) -> Unit = {},
    onOrdenacaoChange: (OrdenacaoChamado) -> Unit = {},
    onLimparFiltros: () -> Unit = {}
) {
    val topBarState = rememberEmpregoTopBarState()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    val filtrosAtuais = when (uiState) {
        is ChamadoListUiState.Success -> uiState.filtros
        else -> ChamadoListFiltros()
    }

    BackHandler(enabled = searchActive) {
        onCloseSearch()
    }

    if (showFilters) {
        ChamadoFilterBottomSheet(
            filtros = filtrosAtuais,
            onDismiss = { showFilters = false },
            onApply = { filtrosAplicados ->
                onStatusFiltroChange(filtrosAplicados.status)
                onPeriodoFiltroChange(filtrosAplicados.periodo)
                onCategoriaFiltroChange(filtrosAplicados.categorias)
                onPrioridadeFiltroChange(filtrosAplicados.prioridades)
                onDataInicialChange(filtrosAplicados.dataInicial)
                onDataFinalChange(filtrosAplicados.dataFinal)
                onOrdenacaoChange(filtrosAplicados.ordenacao)
                showFilters = false
            },
            onClear = {
                onLimparFiltros()
                showFilters = false
            }
        )
    }

    ThemedScaffold(
        topBar = {
            AnimatedContent(
                targetState = searchActive,
                label = "chamado_search_topbar_transition",
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { searchEnabled ->
                if (searchEnabled) {
                    ChamadoSearchTopBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClose = onCloseSearch,
                    )
                } else {
                    MeuPontoTopBar(
                        title = "Suporte",
                        subtitle = topBarState.subtitle,
                        logo = topBarState.logo,
                        showBackButton = true,
                        onBackClick = onBackClick,
                        actions = {
                            IconButton(onClick = onOpenSearch) {
                                Icon(
                                    imageVector = IconesApp.Buscar,
                                    contentDescription = "Buscar chamados",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (!searchActive) {
                FloatingActionButton(
                    onClick = onAddClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(imageVector = IconesApp.Adicionar, contentDescription = "Novo chamado")
                }
            }
        }
    ) { paddingValues ->
        if (searchActive) {
            when (uiState) {
                is ChamadoListUiState.Success -> ChamadoSearchContent(
                    state = uiState,
                    query = searchQuery,
                    initialScrollIndex = searchScrollIndex,
                    initialScrollOffset = searchScrollOffset,
                    onQueryChange = onSearchQueryChange,
                    onItemClick = onItemClick,
                    onClearFilters = onLimparFiltros,
                    onScrollPositionChange = onSearchScrollPositionChange,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                )

                ChamadoListUiState.Empty -> if (searchQuery.isBlank()) {
                    ChamadoSearchStartState(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChamadoSearchEmptyState(
                            hasFilters = false,
                            onClearQuery = { onSearchQueryChange("") },
                            onClearFilters = onLimparFiltros,
                        )
                    }
                }

                ChamadoListUiState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }

                is ChamadoListUiState.Error -> SupportErrorState(
                    message = uiState.message,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                )
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (uiState) {
                    ChamadoListUiState.Loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }

                    ChamadoListUiState.Empty -> EmptySupportState(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        onAddClick = onAddClick,
                    )

                    is ChamadoListUiState.Success -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item {
                            SyncDiagnosticsPanel(
                                diagnostics = syncDiagnostics,
                                pending = pendentes,
                                endpoint = endpointConfigurado,
                            )
                        }
                        item {
                            SupportSearchAndFilterHeader(
                                filtros = uiState.filtros,
                                total = uiState.total,
                                totalFiltrado = uiState.totalFiltrado,
                                onOpenFilters = { showFilters = true }
                            )
                        }

                        if (uiState.chamados.isEmpty()) {
                            item {
                                NoFilteredSupportState(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 52.dp),
                                    onLimparFiltros = onLimparFiltros
                                )
                            }
                        } else {
                            items(items = uiState.chamados, key = { it.id }) { chamado ->
                                ChamadoListItem(chamado = chamado, onItemClick = onItemClick)
                            }
                        }
                    }

                    is ChamadoListUiState.Error -> SupportErrorState(
                        message = uiState.message,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

//@Preview(showBackground = true)
@Composable
fun ChamadoListContentPreview() {
    val chamados = listOf(
        Chamado(
            id = 1,
            identificador = "MP-2026-001",
            titulo = "Card Resumo do dia não mantém estado",
            descricao = "O card volta ao estado anterior após reabrir a tela.",
            categoria = CategoriaChamado.BUG,
            prioridade = PrioridadeChamado.ALTA,
            status = StatusChamado.ABERTO,
            usuarioEmail = "user@test.com",
            usuarioNome = "User Test",
            resposta = null,
            criadoEm = LocalDateTime.now(),
            atualizadoEm = LocalDateTime.now(),
            empregoId = null
        )
    )

    MeuPontoTheme {
        ChamadoListContent(
            uiState = ChamadoListUiState.Success(
                chamados = chamados,
                filtros = ChamadoListFiltros(),
                total = chamados.size,
                totalFiltrado = chamados.size
            ),
            isRefreshing = false,
            onRefresh = {},
            onBackClick = {},
            onItemClick = {},
            onAddClick = {}
        )
    }
}
