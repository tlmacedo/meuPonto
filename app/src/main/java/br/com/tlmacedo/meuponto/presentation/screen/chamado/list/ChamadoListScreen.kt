package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoSyncDiagnostico
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.util.UserDateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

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
                                    imageVector = Icons.Outlined.Search,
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
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Novo chamado")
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

@Composable
private fun ChamadoSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
    }

    ThemedOutlinedSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                focusManager.clearFocus()
                onClose()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Fechar busca",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isBlank()) {
                                Text(
                                    text = "Buscar em seus chamados",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        }
                    }
                },
            )

            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Limpar busca",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChamadoSearchContent(
    state: ChamadoListUiState.Success,
    query: String,
    initialScrollIndex: Int,
    initialScrollOffset: Int,
    onQueryChange: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onScrollPositionChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (query.isBlank()) {
        ChamadoSearchStartState(modifier)
        return
    }

    val listState = rememberLazyListState(initialScrollIndex, initialScrollOffset)
    var previousQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (previousQuery != query) {
            previousQuery = query
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) -> onScrollPositionChange(index, offset) }
    }

    val grupos = state.resultadosBusca.groupBy { it.chamado.status }
        .toSortedMap(compareBy { it.ordinal })

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "search-summary") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (state.resultadosBusca.size == 1) {
                        "1 chamado encontrado"
                    } else {
                        "${state.resultadosBusca.size} chamados encontrados"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Pesquisa em ${state.totalFiltrado} ${pluralChamado(state.totalFiltrado)} disponíveis após os filtros.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.resultadosBusca.isEmpty()) {
            item(key = "search-empty") {
                ChamadoSearchEmptyState(
                    hasFilters = state.filtros.possuiFiltrosAtivos,
                    onClearQuery = { onQueryChange("") },
                    onClearFilters = onClearFilters,
                )
            }
        } else {
            grupos.forEach { (status, resultados) ->
                item(key = "status-${status.name}") {
                    Text(
                        text = "${status.label} · ${resultados.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
                items(resultados, key = { "search-${it.chamado.id}" }) { resultado ->
                    ChamadoSearchResultCard(resultado, onItemClick)
                }
            }
        }
    }
}

@Composable
private fun ChamadoSearchStartState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(38.dp),
        )
        Text(
            text = "Digite para buscar em seus chamados",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Pesquise por código, título, descrição, resposta, histórico, anexo, versão ou status.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ChamadoSearchResultCard(
    resultado: ChamadoSearchResult,
    onItemClick: (Long) -> Unit,
) {
    val chamado = resultado.chamado
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onItemClick(chamado.id) },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = chamado.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = chamado.codigoPublico ?: chamado.identificador,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${chamado.categoria.label} · ${chamado.prioridade.label} · Atualizado em ${
                    UserDateTimeFormatter.formatDateTime(
                        chamado.atualizadoEm
                    )
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Encontrado em: ${resultado.camposEncontrados.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChamadoSearchEmptyState(
    hasFilters: Boolean,
    onClearQuery: () -> Unit,
    onClearFilters: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Nenhum chamado encontrado", fontWeight = FontWeight.Bold)
        Text(
            text = if (hasFilters) "Não houve resultado nos filtros atuais." else "Tente usar outros termos.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onClearQuery) { Text("Limpar busca") }
        if (hasFilters) TextButton(onClick = onClearFilters) { Text("Limpar filtros") }
    }
}

@Composable
private fun SupportErrorState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Ops! Algo deu errado",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SupportSearchAndFilterHeader(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int,
    onOpenFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenFilters,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                )
            ) {
                Text(
                    text = formatarResumoFiltrosChamado(filtros),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            OutlinedIconButton(
                onClick = onOpenFilters,
                modifier = Modifier.size(56.dp),
                colors = IconButtonDefaults.outlinedIconButtonColors(
                    containerColor = if (filtros.possuiFiltrosAtivos) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (filtros.possuiFiltrosAtivos) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (filtros.possuiFiltrosAtivos) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.56f)
                    }
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Abrir filtros"
                )
            }
        }

        Text(
            text = formatarResumoChamados(totalFiltrado = totalFiltrado, total = total),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ActiveSupportFiltersInfo(
            filtros = filtros,
            total = total,
            totalFiltrado = totalFiltrado
        )
    }
}

@Composable
private fun SyncDiagnosticsPanel(
    diagnostics: ChamadoSyncDiagnostico,
    pending: Int,
    endpoint: String,
) {
    val (label, color) = when (diagnostics.resultado) {
        "ONLINE" -> "Sincronizado" to MaterialTheme.colorScheme.primary
        "OFFLINE" -> "Offline" to MaterialTheme.colorScheme.tertiary
        else -> (if (pending > 0) "Pendente" else "Sem pendências") to MaterialTheme.colorScheme.tertiary
    }
    val mostrarDetalhes = pending > 0 || diagnostics.ultimoErro != null || diagnostics.resultado == "OFFLINE"
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sincronização: $label", fontWeight = FontWeight.Bold, color = color)
                Text(pluralizar(pending, "pendente", "pendentes"), style = MaterialTheme.typography.labelMedium)
            }
            if (mostrarDetalhes) {
            Text(
                "Servidor: ${endpoint.ifBlank { "não configurado" }}",
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            diagnostics.ultimaTentativa?.let {
                Text(
                    "Última tentativa: ${UserDateTimeFormatter.formatRemote(it)}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            diagnostics.ultimoErro?.let {
                Text(
                    "Erro: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            }
        }
    }
}


@Composable
private fun ActiveSupportFiltersInfo(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int
) {
    return
}


@Composable
private fun ChamadoFilterBottomSheet(
    filtros: ChamadoListFiltros,
    onDismiss: () -> Unit,
    onApply: (ChamadoListFiltros) -> Unit,
    onClear: () -> Unit
) {
    var draft by remember(filtros) { mutableStateOf(filtros) }

    AppFilterBottomSheet(
        title = "Filtros",
        subtitle = "Refine a lista de chamados sem sair da tela.",
        clearEnabled = draft.podeLimpar,
        onDismissRequest = onDismiss,
        onClear = onClear,
        onApply = { onApply(draft) }
    ) {
        AppFilterSection(
            title = "Ordenar por",
            subtitle = "Escolha sempre um campo e uma direção."
        ) {
            AppFilterChipFlow {
                OrdenacaoCampoChamado.entries.forEach { campo ->
                    AppFilterChip(
                        selected = draft.ordenacao.campo == campo,
                        label = campo.label,
                        onClick = {
                            draft = draft.copy(
                                ordenacao = draft.ordenacao.comCampo(campo)
                            )
                        }
                    )
                }
            }

            AppFilterChipFlow {
                OrdenacaoDirecaoChamado.entries.forEach { direcao ->
                    AppFilterChip(
                        selected = draft.ordenacao.direcao == direcao,
                        label = direcao.label,
                        onClick = {
                            draft = draft.copy(
                                ordenacao = draft.ordenacao.comDirecao(direcao)
                            )
                        }
                    )
                }
            }
        }

        AppFilterSection(
            title = "Status",
            subtitle = "Selecione um ou mais status."
        ) {
            AppFilterChipFlow {
                ChamadoStatusFiltro.entries.forEach { filtro ->
                    AppFilterChip(
                        selected = draft.status.contains(filtro),
                        label = filtro.label,
                        onClick = {
                            draft = draft.copy(
                                status = alternarStatusChamadoFiltro(draft.status, filtro)
                            )
                        }
                    )
                }
            }
        }

        AppFilterSection(title = "Período") {
            AppFilterChipFlow {
                ChamadoPeriodoFiltro.entries.forEach { filtro ->
                    AppFilterChip(
                        selected = draft.periodo == filtro,
                        label = filtro.label,
                        onClick = { draft = draft.copy(periodo = filtro) }
                    )
                }
            }

            if (draft.periodo == ChamadoPeriodoFiltro.PERSONALIZADO) {
                DateRangeFields(
                    dataInicial = draft.dataInicial,
                    dataFinal = draft.dataFinal,
                    onDataInicialChange = { data ->
                        draft = draft.copy(
                            dataInicial = data,
                            periodo = ChamadoPeriodoFiltro.PERSONALIZADO
                        )
                    },
                    onDataFinalChange = { data ->
                        draft = draft.copy(
                            dataFinal = data,
                            periodo = ChamadoPeriodoFiltro.PERSONALIZADO
                        )
                    }
                )
            }
        }

        AppFilterSection(
            title = "Categoria",
            subtitle = "Selecione uma ou mais categorias."
        ) {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draft.categorias.isEmpty(),
                    label = "Todas categorias",
                    onClick = { draft = draft.copy(categorias = emptySet()) }
                )

                CategoriaChamado.entries.forEach { categoria ->
                    AppFilterChip(
                        selected = draft.categorias.contains(categoria),
                        label = categoria.label,
                        onClick = {
                            draft = draft.copy(
                                categorias = alternarCategoriaChamadoFiltro(
                                    draft.categorias,
                                    categoria
                                )
                            )
                        }
                    )
                }
            }
        }

        AppFilterSection(
            title = "Prioridade",
            subtitle = "Selecione uma ou mais prioridades."
        ) {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draft.prioridades.isEmpty(),
                    label = "Todas prioridades",
                    onClick = { draft = draft.copy(prioridades = emptySet()) }
                )

                PrioridadeChamado.entries.forEach { prioridade ->
                    AppFilterChip(
                        selected = draft.prioridades.contains(prioridade),
                        label = prioridade.label,
                        onClick = {
                            draft = draft.copy(
                                prioridades = alternarPrioridadeChamadoFiltro(
                                    draft.prioridades,
                                    prioridade
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}


@Composable
private fun DateRangeFields(
    dataInicial: LocalDate?,
    dataFinal: LocalDate?,
    onDataInicialChange: (LocalDate?) -> Unit,
    onDataFinalChange: (LocalDate?) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChamadoDatePickerField(
            label = "Inicial",
            value = dataInicial,
            onValueChange = onDataInicialChange,
            modifier = Modifier.weight(1f)
        )

        ChamadoDatePickerField(
            label = "Final",
            value = dataFinal,
            onValueChange = onDataFinalChange,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChamadoDatePickerField(
    label: String,
    value: LocalDate?,
    onValueChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = value?.toEpochMillisChamadoFilter()
    )

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onValueChange(datePickerState.selectedDateMillis?.toLocalDateChamadoFilter())
                        showPicker = false
                    }
                ) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    /*
     * O campo inteiro abre o calendário, evitando depender de toque no texto
     * ou em um ícone pequeno dentro do campo.
     */
    Surface(
        modifier = modifier
            .height(64.dp)
            .clickable(role = Role.Button) { showPicker = true },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.74f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = value?.format(INPUT_DATE_FORMATTER) ?: "Selecionar data",
                style = MaterialTheme.typography.bodyLarge,
                color = if (value == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun LocalDate.toEpochMillisChamadoFilter(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateChamadoFilter(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()


@Composable
private fun EmptySupportState(
    modifier: Modifier = Modifier,
    onAddClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier
                    .padding(18.dp)
                    .size(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Nenhum chamado aberto",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Quando precisar reportar um bug, enviar sugestão ou anexar um diagnóstico, comece por aqui.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.clickable(onClick = onAddClick, role = Role.Button)
        ) {
            Text(
                text = "Abrir chamado",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun NoFilteredSupportState(
    modifier: Modifier = Modifier,
    onLimparFiltros: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Nenhum chamado encontrado",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Ajuste os filtros para ampliar a busca.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onLimparFiltros) {
            Text("Limpar filtros")
        }
    }
}

/**
 * Formata o contador da lista de chamados sem usar o padrão "chamado(s)".
 *
 * Manter essa regra isolada facilita testes unitários e evita regressões visuais
 * em telas com filtros aplicados.
 */
internal fun formatarResumoChamados(totalFiltrado: Int, total: Int): String {
    return "$totalFiltrado de $total ${pluralChamado(total)}"
}


/**
 * Resume os filtros aplicados na listagem de chamados.
 *
 * A tela mantém apenas o modal como ponto de edição dos filtros. Este texto
 * funciona como leitura rápida do estado atual, evitando duplicidade entre
 * combo de status e modal completo.
 */

internal fun formatarResumoFiltrosChamado(filtros: ChamadoListFiltros): String {
    val partes = mutableListOf<String>()

    val statusNormalizado = normalizarStatusChamadoFiltro(filtros.status)
    if (!statusNormalizado.contains(ChamadoStatusFiltro.TODOS)) {
        partes += if (statusNormalizado.size == 1) {
            statusNormalizado.first().label
        } else {
            "Status: ${statusNormalizado.size}"
        }
    }

    if (filtros.periodo != ChamadoPeriodoFiltro.TODOS) {
        partes += when (filtros.periodo) {
            ChamadoPeriodoFiltro.PERSONALIZADO -> {
                val inicial = filtros.dataInicial?.format(INPUT_DATE_FORMATTER)
                val final = filtros.dataFinal?.format(INPUT_DATE_FORMATTER)

                when {
                    inicial != null && final != null -> "$inicial–$final"
                    inicial != null -> "Desde $inicial"
                    final != null -> "Até $final"
                    else -> "Personalizado"
                }
            }

            else -> filtros.periodo.label
        }
    }

    if (filtros.categorias.isNotEmpty()) {
        partes += if (filtros.categorias.size == 1) {
            filtros.categorias.first().label
        } else {
            "Cat.: ${filtros.categorias.size}"
        }
    }

    if (filtros.prioridades.isNotEmpty()) {
        partes += if (filtros.prioridades.size == 1) {
            filtros.prioridades.first().label
        } else {
            "Prio.: ${filtros.prioridades.size}"
        }
    }

    if (filtros.ordenacao != OrdenacaoChamado.CRIACAO_DESC) {
        partes += "Ordem: ${filtros.ordenacao.campo.label} • ${filtros.ordenacao.direcao.label}"
    }

    return if (partes.isEmpty()) {
        "Sem filtros ativos"
    } else {
        partes.joinToString(separator = " • ")
    }
}


/**
 * Formata a mensagem do card de filtros ativos com singular/plural correto.
 */
internal fun formatarMensagemFiltrosAtivos(total: Int, totalFiltrado: Int): String {
    val ocultos = (total - totalFiltrado).coerceAtLeast(0)

    return if (ocultos > 0) {
        "$ocultos ${pluralChamado(ocultos)} ${pluralOculto(ocultos)} pelos filtros aplicados."
    } else {
        "Filtros aplicados. Todos os chamados continuam visíveis."
    }
}

private fun pluralChamado(quantidade: Int): String {
    return if (quantidade == 1) "chamado" else "chamados"
}

private fun pluralOculto(quantidade: Int): String {
    return if (quantidade == 1) "oculto" else "ocultos"
}

private val INPUT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun parseDateOrNull(value: String): LocalDate? =
    try {
        if (value.isBlank()) null else LocalDate.parse(value, INPUT_DATE_FORMATTER)
    } catch (_: DateTimeParseException) {
        null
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
