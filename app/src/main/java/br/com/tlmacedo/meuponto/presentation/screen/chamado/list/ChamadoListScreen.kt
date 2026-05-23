package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import java.time.LocalDate
import java.time.LocalDateTime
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

    ChamadoListContent(
        uiState = uiState,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        onBackClick = onNavigateBack,
        onItemClick = onNavigateToDetail,
        onAddClick = onNavigateToCreate,
        onBuscaChange = viewModel::alterarBusca,
        onStatusFiltroChange = viewModel::alterarStatusFiltro,
        onPeriodoFiltroChange = viewModel::alterarPeriodoFiltro,
        onCategoriaFiltroChange = viewModel::alterarCategoriaFiltro,
        onPrioridadeFiltroChange = viewModel::alterarPrioridadeFiltro,
        onDataInicialChange = viewModel::alterarDataInicial,
        onDataFinalChange = viewModel::alterarDataFinal,
        onLimparFiltros = viewModel::limparFiltros
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChamadoListContent(
    uiState: ChamadoListUiState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onBackClick: () -> Unit,
    onItemClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onBuscaChange: (String) -> Unit = {},
    onStatusFiltroChange: (ChamadoStatusFiltro) -> Unit = {},
    onPeriodoFiltroChange: (ChamadoPeriodoFiltro) -> Unit = {},
    onCategoriaFiltroChange: (CategoriaChamado?) -> Unit = {},
    onPrioridadeFiltroChange: (PrioridadeChamado?) -> Unit = {},
    onDataInicialChange: (LocalDate?) -> Unit = {},
    onDataFinalChange: (LocalDate?) -> Unit = {},
    onLimparFiltros: () -> Unit = {}
) {
    val topBarState = rememberEmpregoTopBarState()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    val filtrosAtuais = when (uiState) {
        is ChamadoListUiState.Success -> uiState.filtros
        else -> ChamadoListFiltros()
    }

    if (showFilters) {
        ChamadoFilterBottomSheet(
            filtros = filtrosAtuais,
            onDismiss = { showFilters = false },
            onApply = { filtrosAplicados ->
                onStatusFiltroChange(filtrosAplicados.status)
                onPeriodoFiltroChange(filtrosAplicados.periodo)
                onCategoriaFiltroChange(filtrosAplicados.categoria)
                onPrioridadeFiltroChange(filtrosAplicados.prioridade)
                onDataInicialChange(filtrosAplicados.dataInicial)
                onDataFinalChange(filtrosAplicados.dataFinal)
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
            MeuPontoTopBar(
                title = "Suporte",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onBackClick
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Novo chamado")
            }
        }
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState) {
                ChamadoListUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                ChamadoListUiState.Empty -> {
                    EmptySupportState(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        onAddClick = onAddClick
                    )
                }

                is ChamadoListUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item {
                            SupportSearchAndFilterHeader(
                                filtros = uiState.filtros,
                                total = uiState.total,
                                totalFiltrado = uiState.totalFiltrado,
                                onBuscaChange = onBuscaChange,
                                onStatusFiltroChange = onStatusFiltroChange,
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
                            items(
                                items = uiState.chamados,
                                key = { it.id }
                            ) { chamado ->
                                ChamadoListItem(chamado = chamado, onItemClick = onItemClick)
                            }
                        }
                    }
                }

                is ChamadoListUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Ops! Algo deu errado",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.message,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportSearchAndFilterHeader(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int,
    onBuscaChange: (String) -> Unit,
    onStatusFiltroChange: (ChamadoStatusFiltro) -> Unit,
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
            OutlinedTextField(
                value = filtros.busca,
                onValueChange = onBuscaChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                placeholder = {
                    Text("Buscar chamado")
                },
                shape = RoundedCornerShape(18.dp)
            )

            QuickStatusFilterButton(
                status = filtros.status,
                onStatusFiltroChange = onStatusFiltroChange
            )

            OutlinedIconButton(
                onClick = onOpenFilters,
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
                    contentDescription = "Filtros avançados"
                )
            }
        }

        Text(
            text = "$totalFiltrado de $total chamado(s)",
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
private fun ActiveSupportFiltersInfo(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int
) {
    if (!filtros.possuiFiltrosAtivos) return

    val ocultos = (total - totalFiltrado).coerceAtLeast(0)
    val mensagem = if (ocultos > 0) {
        "$ocultos chamado(s) oculto(s) pelos filtros aplicados."
    } else {
        "Filtros aplicados. Todos os chamados continuam visíveis."
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Filtros ativos",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = mensagem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
            }
        }
    }
}

@Composable
private fun QuickStatusFilterButton(
    status: ChamadoStatusFiltro,
    onStatusFiltroChange: (ChamadoStatusFiltro) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.widthIn(min = 98.dp)
        ) {
            Text(
                text = status.label,
                maxLines = 1
            )
            Spacer(modifier = Modifier.size(6.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            ChamadoStatusFiltro.entries.forEach { filtro ->
                DropdownMenuItem(
                    text = { Text(filtro.label) },
                    onClick = {
                        expanded = false
                        onStatusFiltroChange(filtro)
                    }
                )
            }
        }
    }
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
        clearEnabled = draft.possuiFiltrosAtivos,
        onDismissRequest = onDismiss,
        onClear = onClear,
        onApply = { onApply(draft) }
    ) {
        AppFilterSection(title = "Status") {
            AppFilterChipFlow {
                ChamadoStatusFiltro.entries.forEach { filtro ->
                    AppFilterChip(
                        selected = draft.status == filtro,
                        label = filtro.label,
                        onClick = { draft = draft.copy(status = filtro) }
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

        AppFilterSection(title = "Categoria") {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draft.categoria == null,
                    label = "Todas categorias",
                    onClick = { draft = draft.copy(categoria = null) }
                )

                CategoriaChamado.entries.forEach { categoria ->
                    AppFilterChip(
                        selected = draft.categoria == categoria,
                        label = categoria.label,
                        onClick = { draft = draft.copy(categoria = categoria) }
                    )
                }
            }
        }

        AppFilterSection(title = "Prioridade") {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draft.prioridade == null,
                    label = "Todas prioridades",
                    onClick = { draft = draft.copy(prioridade = null) }
                )

                PrioridadeChamado.entries.forEach { prioridade ->
                    AppFilterChip(
                        selected = draft.prioridade == prioridade,
                        label = prioridade.label,
                        onClick = { draft = draft.copy(prioridade = prioridade) }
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
    var dataInicialTexto by remember(dataInicial) {
        mutableStateOf(dataInicial?.format(INPUT_DATE_FORMATTER).orEmpty())
    }
    var dataFinalTexto by remember(dataFinal) {
        mutableStateOf(dataFinal?.format(INPUT_DATE_FORMATTER).orEmpty())
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = dataInicialTexto,
            onValueChange = { value ->
                dataInicialTexto = value
                onDataInicialChange(parseDateOrNull(value))
            },
            label = { Text("Inicial") },
            placeholder = { Text("dd/MM/aaaa") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = dataFinalTexto,
            onValueChange = { value ->
                dataFinalTexto = value
                onDataFinalChange(parseDateOrNull(value))
            },
            label = { Text("Final") },
            placeholder = { Text("dd/MM/aaaa") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f)
        )
    }
}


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
            shape = RoundedCornerShape(24.dp),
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
            modifier = Modifier.clickable(onClick = onAddClick)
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
