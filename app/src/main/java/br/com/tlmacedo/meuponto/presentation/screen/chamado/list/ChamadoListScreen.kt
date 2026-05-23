// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/chamado/list/ChamadoListScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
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
                Icon(imageVector = Icons.Default.Add, contentDescription = "Novo Chamado")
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Nenhum chamado aberto",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Toque no botão + para iniciar uma solicitação de suporte.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is ChamadoListUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        item {
                            ChamadoFilters(
                                filtros = uiState.filtros,
                                total = uiState.total,
                                totalFiltrado = uiState.totalFiltrado,
                                onBuscaChange = onBuscaChange,
                                onStatusFiltroChange = onStatusFiltroChange,
                                onPeriodoFiltroChange = onPeriodoFiltroChange,
                                onCategoriaFiltroChange = onCategoriaFiltroChange,
                                onPrioridadeFiltroChange = onPrioridadeFiltroChange,
                                onDataInicialChange = onDataInicialChange,
                                onDataFinalChange = onDataFinalChange,
                                onLimparFiltros = onLimparFiltros
                            )
                        }
                        if (uiState.chamados.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Nenhum chamado encontrado",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Ajuste os filtros para ampliar a busca.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(onClick = onLimparFiltros) {
                                        Text("Limpar filtros")
                                    }
                                }
                            }
                        }
                        items(uiState.chamados) { chamado ->
                            ChamadoListItem(chamado = chamado, onItemClick = onItemClick)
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
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChamadoFilters(
    filtros: ChamadoListFiltros,
    total: Int,
    totalFiltrado: Int,
    onBuscaChange: (String) -> Unit,
    onStatusFiltroChange: (ChamadoStatusFiltro) -> Unit,
    onPeriodoFiltroChange: (ChamadoPeriodoFiltro) -> Unit,
    onCategoriaFiltroChange: (CategoriaChamado?) -> Unit,
    onPrioridadeFiltroChange: (PrioridadeChamado?) -> Unit,
    onDataInicialChange: (LocalDate?) -> Unit,
    onDataFinalChange: (LocalDate?) -> Unit,
    onLimparFiltros: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = filtros.busca,
            onValueChange = onBuscaChange,
            label = { Text("Buscar chamado") },
            placeholder = { Text("ID, título ou descrição") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChipRow {
            ChamadoStatusFiltro.entries.forEach { filtro ->
                FilterChip(
                    selected = filtros.status == filtro,
                    onClick = { onStatusFiltroChange(filtro) },
                    label = { Text(filtro.label) }
                )
            }
        }

        FilterChipRow {
            ChamadoPeriodoFiltro.entries.forEach { filtro ->
                FilterChip(
                    selected = filtros.periodo == filtro,
                    onClick = { onPeriodoFiltroChange(filtro) },
                    label = { Text(filtro.label) }
                )
            }
        }

        if (filtros.periodo == ChamadoPeriodoFiltro.PERSONALIZADO) {
            DateRangeFields(
                dataInicial = filtros.dataInicial,
                dataFinal = filtros.dataFinal,
                onDataInicialChange = onDataInicialChange,
                onDataFinalChange = onDataFinalChange
            )
        }

        FilterChipRow {
            FilterChip(
                selected = filtros.categoria == null,
                onClick = { onCategoriaFiltroChange(null) },
                label = { Text("Todas categorias") }
            )
            CategoriaChamado.entries.forEach { categoria ->
                FilterChip(
                    selected = filtros.categoria == categoria,
                    onClick = { onCategoriaFiltroChange(categoria) },
                    label = { Text(categoria.label) }
                )
            }
        }

        FilterChipRow {
            FilterChip(
                selected = filtros.prioridade == null,
                onClick = { onPrioridadeFiltroChange(null) },
                label = { Text("Todas prioridades") }
            )
            PrioridadeChamado.entries.forEach { prioridade ->
                FilterChip(
                    selected = filtros.prioridade == prioridade,
                    onClick = { onPrioridadeFiltroChange(prioridade) },
                    label = { Text(prioridade.label) }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$totalFiltrado de $total chamado(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (filtros.possuiFiltrosAtivos) {
                TextButton(onClick = onLimparFiltros) {
                    Text("Limpar")
                }
            }
        }
    }
}

@Composable
private fun FilterChipRow(content: @Composable () -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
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
            modifier = Modifier.weight(1f)
        )
    }
}

private val INPUT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun parseDateOrNull(value: String): LocalDate? =
    try {
        if (value.isBlank()) null else LocalDate.parse(value, INPUT_DATE_FORMATTER)
    } catch (_: DateTimeParseException) {
        null
    }

@Preview(showBackground = true)
@Composable
fun ChamadoListContentPreview() {
    val chamados = listOf(
        Chamado(
            id = 1,
            identificador = "MP-2024-001",
            titulo = "Erro no backup",
            descricao = "O backup em nuvem não está funcionando.",
            categoria = CategoriaChamado.SUPORTE_TECNICO,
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
