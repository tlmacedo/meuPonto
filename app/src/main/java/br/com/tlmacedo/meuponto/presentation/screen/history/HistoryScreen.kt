// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

//import androidx.compose.ui.layout.positionInParent
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.CalendarLegend
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.presentation.components.EmptyState
import br.com.tlmacedo.meuponto.presentation.components.HistoryShimmerItem
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSummaryCard
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.Cyan
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.Rose
import br.com.tlmacedo.meuponto.presentation.theme.Teal
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyStaggeredGridState
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.material.icons.outlined.Warning as WarningIcon

@Composable
fun HistoryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit = {},
    onNovaAusenciaComData: (String) -> Unit = {},
    onNovoFeriadoComData: (String) -> Unit = {},
    onNavigateToGraficos: () -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparErro()
        }
    }

    LaunchedEffect(uiState.csvParaExportar) {
        uiState.csvParaExportar?.let { csv ->
            val fileName = "meuponto_relatorio_${
                uiState.periodoSelecionado.descricaoCurta.replace("/", "_")
            }.csv"
            val file = File(context.cacheDir, fileName)
            file.writeText(csv)

            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Relatório de Ponto - ${uiState.periodoSelecionado.descricaoFormatada}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Relatório"))
            viewModel.limparCsvExportado()
        }
    }

    HistoryContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToDay = onNavigateToDay,
        onNovaAusencia = { onNovaAusenciaComData(it.toString()) },
        onNovoFeriado = { onNovoFeriadoComData(it.toString()) },
        onNavigateToGraficos = onNavigateToGraficos,
        onPeriodoAnterior = viewModel::periodoAnterior,
        onProximoPeriodo = viewModel::proximoPeriodo,
        onIrParaAtual = viewModel::irParaPeriodoAtual,
        onFiltroSelecionado = viewModel::alterarFiltro,
        onToggleDiaExpandido = viewModel::toggleDiaExpandido,
        onToggleResumoExpandido = viewModel::toggleResumoExpandido,
        onSaveResumoPeriodoItems = viewModel::salvarResumoPeriodoConfiguracao,
        onToggleVisualizacao = viewModel::toggleVisualizacao,
        onLimparFiltros = viewModel::limparFiltros,
        onExportar = viewModel::exportarParaCsv,
        onTogglePeriodoSelection = viewModel::togglePeriodoSelection,
        onShowPeriodoSelector = viewModel::setShowPeriodoSelector,
        onDismissDragTip = viewModel::dispensarDicaArrastarResumo,
        snackbarHostState = snackbarHostState
    )
}

@Composable
fun HistoryContent(
    uiState: HistoryUiState,
    onNavigateBack: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit,
    onNovaAusencia: (LocalDate) -> Unit,
    onNovoFeriado: (LocalDate) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onPeriodoAnterior: () -> Unit,
    onProximoPeriodo: () -> Unit,
    onIrParaAtual: () -> Unit,
    onFiltroSelecionado: (FiltroHistorico) -> Unit,
    onToggleDiaExpandido: (LocalDate) -> Unit,
    onToggleResumoExpandido: () -> Unit,
    onSaveResumoPeriodoItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onToggleVisualizacao: () -> Unit,
    onLimparFiltros: () -> Unit,
    onExportar: () -> Unit,
    onTogglePeriodoSelection: (PeriodoHistorico) -> Unit,
    onShowPeriodoSelector: (Boolean) -> Unit,
    onDismissDragTip: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    var showFabMenu by remember { mutableStateOf(false) }
    var showHistoryFilters by rememberSaveable { mutableStateOf(false) }

    val registrosFiltrados = remember(
        uiState.diasHistorico,
        uiState.visualizacaoCalendario,
        uiState.periodosSelecionados,
        uiState.filtrosAtivos
    ) {
        uiState.registrosFiltrados
    }

    val quantidadeResultadosFiltrados = remember(registrosFiltrados) {
        registrosFiltrados.size
    }

    val temPeriodoFuturoSelecionado = remember(uiState.periodosSelecionados) {
        uiState.periodosSelecionados.any { it.isFuturo }
    }

    val mesFormatter = remember { DateFormatters.MES_ANO }
    val filterOptions = buildHistoryFilterOptions(uiState.resumoPeriodo, uiState.filtrosAtivos)

    if (showHistoryFilters) {
        HistoryFilterBottomSheet(
            filtrosAtivos = uiState.filtrosAtivos,
            options = filterOptions,
            onDismiss = { showHistoryFilters = false },
            onApply = { novosFiltros ->
                sincronizarFiltrosHistorico(
                    filtrosAtuais = uiState.filtrosAtivos,
                    filtrosDesejados = novosFiltros,
                    onToggleFiltro = onFiltroSelecionado,
                    onLimparFiltros = onLimparFiltros,
                )
                showHistoryFilters = false
            },
            onClear = {
                onLimparFiltros()
                showHistoryFilters = false
            },
        )
    }

    ThemedScaffold(
        showAdBanner = true,
        topBar = {
            MeuPontoTopBar(
                title = "Histórico",
                subtitle = (uiState.apelidoEmprego ?: uiState.nomeEmprego)?.uppercase(),
                logo = uiState.logoEmprego,
                showBackButton = true,
                onBackClick = onNavigateBack,
                overflowActions = buildList {
                    add(
                        TopBarOverflowAction(
                            label = if (uiState.visualizacaoCalendario) "Ver Lista" else "Ver Calendário",
                            icon = if (uiState.visualizacaoCalendario) Icons.AutoMirrored.Filled.List else Icons.Default.ViewModule,
                            onClick = onToggleVisualizacao
                        )
                    )
                    if (uiState.hasRegistros) {
                        add(
                            TopBarOverflowAction(
                                label = "Exportar CSV",
                                icon = Icons.Default.Share,
                                onClick = onExportar,
                                enabled = !uiState.isExporting
                            )
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(onClick = { showFabMenu = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar")
                }
                DropdownMenu(
                    expanded = showFabMenu,
                    onDismissRequest = { showFabMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Nova Ausência") },
                        onClick = {
                            showFabMenu = false
                            onNovaAusencia(LocalDate.now())
                        },
                        leadingIcon = { Icon(Icons.Default.History, null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Novo Feriado") },
                        onClick = {
                            showFabMenu = false
                            onNovoFeriado(LocalDate.now())
                        },
                        leadingIcon = { Icon(Icons.Default.Today, null) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            MonthNavigator(
                periodoDescricao = uiState.periodoDescricao,
                podeIrProximo = uiState.podeIrProximoPeriodo,
                onPeriodoAnterior = onPeriodoAnterior,
                onProximoPeriodo = onProximoPeriodo,
                onIrParaAtual = onIrParaAtual,
                onShowSelector = { onShowPeriodoSelector(true) }
            )

            val uniqueMonths = remember(uiState.periodosSelecionados) {
                uiState.periodosSelecionados.flatMap { periodo ->
                    val start = YearMonth.from(periodo.dataInicio)
                    val end = YearMonth.from(periodo.dataFim)
                    var current = start
                    val months = mutableListOf<YearMonth>()
                    while (!current.isAfter(end)) {
                        months.add(current)
                        current = current.plusMonths(1)
                    }
                    months
                }.distinct().sorted()
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (uiState.hasRegistros && !uiState.isLoading) {
                    item {
                        ResumoMes(
                            resumoPeriodo = uiState.resumoPeriodo,
                            saldoInicialPeriodo = uiState.saldoInicialPeriodo,
                            saldoAcumuladoTotal = uiState.saldoAcumuladoTotal,
                            isPeriodoFuturo = temPeriodoFuturoSelecionado,
                            isExpandido = uiState.resumoExpandido,
                            itensVisiveis = uiState.resumoPeriodoItensVisiveis,
                            ordemItens = uiState.resumoPeriodoOrdemItens,
                            showDragTip = uiState.showResumoDragTip,
                            onToggle = onToggleResumoExpandido,
                            onSaveItems = onSaveResumoPeriodoItems,
                            onNavigateToGraficos = onNavigateToGraficos,
                            onDismissDragTip = onDismissDragTip
                        )
                    }

                    item {
                        SecaoFiltros(
                            resumoPeriodo = uiState.resumoPeriodo,
                            filtrosAtivos = uiState.filtrosAtivos,
                            onFiltroClick = onFiltroSelecionado,
                            onLimparFiltros = onLimparFiltros,
                            onAbrirFiltros = { showHistoryFilters = true },
                            options = filterOptions,
                        )
                    }
                }

                if (uiState.filtrosAtivos.isNotEmpty()) {
                    item {
                        FiltroAtivoIndicator(
                            filtros = uiState.filtrosAtivos,
                            quantidadeResultados = quantidadeResultadosFiltrados,
                            onLimparFiltro = onLimparFiltros
                        )
                    }
                }

                when {
                    uiState.isLoading -> {
                        items(5) {
                            HistoryShimmerItem()
                        }
                    }

                    uiState.visualizacaoCalendario -> {
                        items(
                            items = uniqueMonths,
                            key = { yearMonth -> yearMonth.toString() }
                        ) { yearMonth ->
                            val title = yearMonth.atDay(1).format(mesFormatter)
                                .replaceFirstChar { it.uppercase() }

                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )

                            CalendarView(
                                yearMonth = yearMonth,
                                diasHistorico = uiState.diasHistorico,
                                periodosAtivos = uiState.periodosSelecionados,
                                filtrosAtivos = uiState.filtrosAtivos,
                                showLegend = false,
                                onDateClick = { date -> onNavigateToDay(date) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )

                            Spacer(Modifier.height(24.dp))
                        }

                        item {
                            Spacer(Modifier.height(16.dp))
                            CalendarLegend()
                        }
                    }

                    registrosFiltrados.isEmpty() -> {
                        item {
                            EmptyState(
                                title = if (uiState.filtrosAtivos.isNotEmpty()) "Nenhum resultado" else "Sem registros",
                                message = if (uiState.filtrosAtivos.isNotEmpty()) "Não há dias com os filtros selecionados" else "Nenhum ponto registrado neste período",
                                icon = Icons.Outlined.CalendarMonth
                            )
                        }
                    }

                    else -> {
                        items(
                            items = registrosFiltrados,
                            key = { it.data.toString() }
                        ) { infoDia ->
                            DiaCard(
                                infoDia = infoDia,
                                isExpandido = uiState.diasExpandidos.contains(infoDia.data),
                                saldoBancoAcumulado = uiState.saldoAcumuladoAte(infoDia.data),
                                onToggleExpansao = { onToggleDiaExpandido(infoDia.data) },
                                onNavigateToDay = { onNavigateToDay(infoDia.data) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showPeriodoSelector) {
        PeriodoSelectorDialog(
            periodos = uiState.periodosDisponiveis,
            selecionados = uiState.periodosSelecionados,
            onToggle = onTogglePeriodoSelection,
            onDismiss = { onShowPeriodoSelector(false) }
        )
    }
}

@Composable
private fun PeriodoSelectorDialog(
    periodos: List<PeriodoHistorico>,
    selecionados: List<PeriodoHistorico>,
    onToggle: (PeriodoHistorico) -> Unit,
    onDismiss: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Selecionar períodos para análise") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(
                    max = if (adaptive.isShortHeight || adaptive.isVeryLargeFont) 280.dp else 400.dp
                )
            ) {
                items(
                    items = periodos,
                    key = { periodo -> "${periodo.dataInicio}_${periodo.dataFim}_${periodo.descricaoFormatada}" }
                ) { periodo ->
                    val isSelected = selecionados.contains(periodo)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(periodo) }
                            .padding(vertical = 8.dp)
                    ) {
                        Checkbox(checked = isSelected, onCheckedChange = { onToggle(periodo) })
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = periodo.descricaoFormatada,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Aplicar filtros") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecaoFiltros(
    resumoPeriodo: ResumoPeriodo,
    filtrosAtivos: Set<FiltroHistorico>,
    onFiltroClick: (FiltroHistorico) -> Unit,
    onLimparFiltros: () -> Unit,
    onAbrirFiltros: () -> Unit,
    options: List<HistoryFilterOption>,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HistoryFilterSummaryCard(
                filtrosAtivos = filtrosAtivos,
                options = options,
                onAbrirFiltros = onAbrirFiltros,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HistoryFilterSummaryCard(
    filtrosAtivos: Set<FiltroHistorico>,
    options: List<HistoryFilterOption>,
    onAbrirFiltros: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtrosSelecionados = options.filter { it.isSelected && it.filtro != FiltroHistorico.TODOS }
    val filtrosDescricao = when {
        filtrosSelecionados.isEmpty() -> "Refine a lista por status, ausências e exceções."
        filtrosSelecionados.size == 1 -> filtrosSelecionados.first().label
        else -> "${filtrosSelecionados.first().label} + ${filtrosSelecionados.size - 1} filtro(s)"
    }

    AppFilterSummaryCard(
        title = if (filtrosSelecionados.isEmpty()) "Filtros do histórico" else "Filtros ativos",
        description = filtrosDescricao,
        activeFiltersCount = filtrosAtivos.size,
        onOpenFilters = onAbrirFiltros,
        modifier = modifier
    )
}

@Composable
private fun HistoryFilterBottomSheet(
    filtrosAtivos: Set<FiltroHistorico>,
    options: List<HistoryFilterOption>,
    onDismiss: () -> Unit,
    onApply: (Set<FiltroHistorico>) -> Unit,
    onClear: () -> Unit,
) {
    var draft by remember(filtrosAtivos) { mutableStateOf(filtrosAtivos) }

    AppFilterBottomSheet(
        title = "Filtros do histórico",
        subtitle = "Refine os dias por status, ausências e exceções.",
        clearEnabled = draft.isNotEmpty(),
        onDismissRequest = onDismiss,
        onClear = onClear,
        onApply = { onApply(draft) }
    ) {
        historyFilterSections.forEach { section ->
            val sectionOptions = options.filter { it.section == section }
            if (sectionOptions.isEmpty()) return@forEach

            AppFilterSection(title = section.title) {
                AppFilterChipFlow {
                    sectionOptions.forEach { option ->
                        AppFilterChip(
                            selected = if (option.filtro == FiltroHistorico.TODOS) {
                                draft.isEmpty()
                            } else {
                                option.filtro in draft
                            },
                            label = option.sheetLabel,
                            onClick = {
                                draft = when (option.filtro) {
                                    FiltroHistorico.TODOS -> emptySet()
                                    else -> if (option.filtro in draft) {
                                        draft - option.filtro
                                    } else {
                                        draft + option.filtro
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FiltroAtivoIndicator(
    filtros: Set<FiltroHistorico>,
    quantidadeResultados: Int,
    onLimparFiltro: () -> Unit
) {
    ThemedOutlinedSurface(
        accentColor = MaterialTheme.colorScheme.primary,
        selected = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onLimparFiltro() },
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (filtros.size == 1) "Filtro: ${filtros.first().descricao}" else "${filtros.size} filtros ativos",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary
                ) {
                    Text(
                        text = quantidadeResultados.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )

                }
            }
        }
    }
}

@Composable
private fun MonthNavigator(
    periodoDescricao: String,
    podeIrProximo: Boolean,
    onPeriodoAnterior: () -> Unit,
    onProximoPeriodo: () -> Unit,
    onIrParaAtual: () -> Unit,
    onShowSelector: () -> Unit
) {
    ThemedOutlinedSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = onPeriodoAnterior,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(8.dp)
                    )
                    .size(40.dp)
            ) {
                Icon(Icons.Default.ChevronLeft, "Anterior")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onShowSelector() }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Default.CalendarMonth,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = periodoDescricao,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    Icons.Default.ArrowDropDown,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onProximoPeriodo,
                enabled = podeIrProximo,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(8.dp)
                    )
                    .size(40.dp)
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    "Próximo",
                    tint = if (podeIrProximo) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResumoMes(
    resumoPeriodo: ResumoPeriodo,
    saldoInicialPeriodo: Int,
    saldoAcumuladoTotal: Int,
    isPeriodoFuturo: Boolean,
    isExpandido: Boolean,
    itensVisiveis: Set<ResumoPeriodoCardItem>,
    ordemItens: List<ResumoPeriodoCardItem>,
    showDragTip: Boolean,
    onToggle: () -> Unit,
    onSaveItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onDismissDragTip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAusenciasDialog by remember { mutableStateOf(false) }
    var showDescansoDialog by remember { mutableStateOf(false) }
    var showConfigResumoDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    if (showHelpDialog) {
        ThemedAlertDialog(
            onDismissRequest = { showHelpDialog = false },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Entendido")
                }
            },
            icon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, null) },
            title = { Text("Personalizar Resumo") },
            text = {
                Text(
                    "Você pode personalizar quais informações aparecem no resumo clicando no ícone de engrenagem.\n\n" +
                            "Além disso, pode pressionar e arrastar os cards para reorganizá-los na ordem que preferir!"
                )
            }
        )
    }

    if (showAusenciasDialog) {
        AusenciasDetalheDialog(
            resumoPeriodo = resumoPeriodo,
            onDismiss = { showAusenciasDialog = false })
    }
    if (showDescansoDialog) {
        DescansoDetalheDialog(
            resumoPeriodo = resumoPeriodo,
            onDismiss = { showDescansoDialog = false })
    }
    if (showConfigResumoDialog) {
        ResumoPeriodoConfigDialog(
            itensSelecionados = itensVisiveis,
            ordemSelecionada = ordemItens,
            onSaveItems = onSaveItems,
            onDismiss = { showConfigResumoDialog = false }
        )
    }

    val ordemNormalizada = remember(ordemItens) {
        ordemItens.distinct().toMutableList().apply {
            ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
        }.toList()
    }
    val itensVisiveisOrdenados = remember(itensVisiveis, ordemNormalizada) {
        ordemNormalizada.filter { it in itensVisiveis }
    }
    val itensPrincipais = remember(itensVisiveisOrdenados) {
        itensVisiveisOrdenados.filter {
            it == ResumoPeriodoCardItem.DIAS_UTEIS ||
                    it == ResumoPeriodoCardItem.TRABALHADO ||
                    it == ResumoPeriodoCardItem.META
        }
    }
    val itensSecundarios = remember(itensVisiveisOrdenados) {
        itensVisiveisOrdenados.filter {
            it == ResumoPeriodoCardItem.SALDO ||
                    it == ResumoPeriodoCardItem.AUSENCIAS ||
                    it == ResumoPeriodoCardItem.DESCANSO ||
                    it == ResumoPeriodoCardItem.TOLERANCIAS
        }
    }
    val itensSaldo = remember(itensVisiveisOrdenados) {
        itensVisiveisOrdenados.filter {
            it == ResumoPeriodoCardItem.SALDO_INICIAL ||
                    it == ResumoPeriodoCardItem.BANCO_HORAS
        }
    }

    ThemedOutlinedSurface(
        accentColor = if (isPeriodoFuturo) PurpleFeriado else MaterialTheme.colorScheme.primary,
        onClick = onToggle,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isPeriodoFuturo) "Previsão do Período" else "Resumo do Período",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = if (isPeriodoFuturo) PurpleFeriado else MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier
                            .size(32.dp)
                            .padding(start = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Ajuda",
                            tint = if (isPeriodoFuturo) PurpleFeriado.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showConfigResumoDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Personalizar resumo"
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = CircleShape,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${resumoPeriodo.totalDiasPeriodo} dias",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Icon(
                        imageVector = if (isExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpandido) "Recolher" else "Expandir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            // Colapsado: mostra saldo inicial + banco de horas
            AnimatedVisibility(
                visible = !isExpandido && !isPeriodoFuturo,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (ResumoPeriodoCardItem.SALDO_INICIAL in itensSaldo) {
                            SaldoCardInfo(
                                modifier = Modifier.weight(1f),
                                label = "SALDO INICIAL",
                                valor = saldoInicialPeriodo,
                                icon = Icons.Default.AccountBalanceWallet,
                                color = saldoColor(1)
                            )
                        }
                        if (ResumoPeriodoCardItem.BANCO_HORAS in itensSaldo) {
                            SaldoCardInfo(
                                modifier = Modifier.weight(1f),
                                label = "BANCO DE HORAS",
                                valor = saldoAcumuladoTotal,
                                icon = Icons.Default.AccountBalance,
                                color = saldoColor(saldoAcumuladoTotal)
                            )
                        }
                    }
                }
            }

            // Expandido
            AnimatedVisibility(
                visible = isExpandido,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    if (showDragTip) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AlertaInlineCard(
                            tipo = TipoAlertaInline.INFO,
                            titulo = "Dica de personalização",
                            mensagem = "Pressione e arraste os cards para reorganizá-los como preferir!",
                            onDismiss = onDismissDragTip
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val itensExpandido = itensVisiveisOrdenados.filterNot { item ->
                        isPeriodoFuturo && (item == ResumoPeriodoCardItem.SALDO_INICIAL || item == ResumoPeriodoCardItem.BANCO_HORAS)
                    }
                    ResumoPeriodoMasonryGrid(
                        itens = itensExpandido,
                        itensVisiveis = itensVisiveis,
                        ordemGlobalBase = ordemNormalizada,
                        onPersistOrder = { novaOrdemGlobal ->
                            onSaveItems(itensVisiveis, novaOrdemGlobal)
                        },
                        cardContent = { item, modifierCard ->
                            when (item) {
                                ResumoPeriodoCardItem.DIAS_UTEIS -> {
                                    ResumoPrincipalItemV2(
                                        label = "Dias úteis",
                                        valor = "${resumoPeriodo.diasUteis}d",
                                        sublabel = resumoPeriodo.totalHorasUteisMinutos.minutosParaDuracaoCompacta(),
                                        icon = Icons.Default.CalendarMonth,
                                        iconColor = Info,
                                        modifier = modifierCard,
                                        onClick = onNavigateToGraficos
                                    )
                                }

                                ResumoPeriodoCardItem.TRABALHADO -> {
                                    ResumoPrincipalItemV2(
                                        label = "Trabalhado",
                                        valor = "${resumoPeriodo.diasTrabalhados}d",
                                        sublabel = resumoPeriodo.totalMinutosTrabalhados.minutosParaDuracaoCompacta(),
                                        icon = Icons.Default.Check,
                                        iconColor = saldoColor(1),
                                        modifier = modifierCard,
                                        onClick = onNavigateToGraficos
                                    )
                                }

                                ResumoPeriodoCardItem.META -> {
                                    ProgressoMeta(
                                        progresso = resumoPeriodo.progressoMeta,
                                        percentualTexto = resumoPeriodo.porcentagemMeta,
                                        descricao = "Atingido",
                                        realizado = resumoPeriodo.totalMinutosTrabalhados.minutosParaDuracaoCompacta(),
                                        meta = resumoPeriodo.totalHorasUteisMinutos.minutosParaDuracaoCompacta(),
                                        tipoInicial = TipoProgresso.CIRCULAR,
                                        modifier = modifierCard
                                    )
                                }

                                ResumoPeriodoCardItem.SALDO -> {
                                    ResumoSecundarioItem(
                                        label = "Saldo",
                                        valor = resumoPeriodo.saldoPeriodoMinutos.toLong()
                                            .minutosParaSaldoFormatado(),
                                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                                        color = saldoColor(resumoPeriodo.saldoPeriodoMinutos),
                                        modifier = modifierCard
                                    )
                                }

                                ResumoPeriodoCardItem.AUSENCIAS -> {
                                    ResumoSecundarioItem(
                                        label = "Ausências",
                                        valor = resumoPeriodo.totalMinutosAusenciasTotal.minutosParaDuracaoCompacta(),
                                        icon = Icons.Default.LocalHospital,
                                        color = PurpleFeriado,
                                        modifier = modifierCard,
                                        onInfoClick = { showAusenciasDialog = true }
                                    )
                                }

                                ResumoPeriodoCardItem.DESCANSO -> {
                                    ResumoSecundarioItem(
                                        label = "Descanso",
                                        valor = "${resumoPeriodo.totalDiasDescanso}d",
                                        icon = Icons.Default.BeachAccess,
                                        color = Teal,
                                        modifier = modifierCard,
                                        onInfoClick = { showDescansoDialog = true }
                                    )
                                }

                                ResumoPeriodoCardItem.TOLERANCIAS -> {
                                    ResumoSecundarioItem(
                                        label = "Tolerâncias",
                                        valor = resumoPeriodo.totalMinutosTolerancia.minutosParaDuracaoCompacta(),
                                        icon = Icons.Default.HistoryToggleOff,
                                        color = Amber,
                                        modifier = modifierCard
                                    )
                                }

                                ResumoPeriodoCardItem.SALDO_INICIAL -> {
                                    SaldoCardInfo(
                                        modifier = modifierCard,
                                        label = "SALDO INICIAL",
                                        valor = saldoInicialPeriodo,
                                        icon = Icons.Default.AccountBalanceWallet,
                                        color = saldoColor(1)
                                    )
                                }

                                ResumoPeriodoCardItem.BANCO_HORAS -> {
                                    SaldoCardInfo(
                                        modifier = modifierCard,
                                        label = "BANCO DE HORAS",
                                        valor = saldoAcumuladoTotal,
                                        icon = Icons.Default.AccountBalance,
                                        color = saldoColor(saldoAcumuladoTotal)
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumoPeriodoMasonryGrid(
    itens: List<ResumoPeriodoCardItem>,
    itensVisiveis: Set<ResumoPeriodoCardItem>,
    ordemGlobalBase: List<ResumoPeriodoCardItem>,
    onPersistOrder: (List<ResumoPeriodoCardItem>) -> Unit,
    cardContent: @Composable (ResumoPeriodoCardItem, Modifier) -> Unit
) {
    val itensOrdenadosBase = remember(itens, itensVisiveis, ordemGlobalBase) {
        val base = itens.ifEmpty { ordemGlobalBase }
        base
            .distinct()
            .filter { it in itensVisiveis }
    }

    if (itensOrdenadosBase.isEmpty()) return

    val unidadeAltura = 52.dp
    val espacamento = 8.dp
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var itensOrdenados by remember(itensOrdenadosBase) { mutableStateOf(itensOrdenadosBase) }
    val lazyGridState = rememberLazyStaggeredGridState()

    LaunchedEffect(itensOrdenadosBase) {
        itensOrdenados = itensOrdenadosBase
    }

    fun moverItemNaOrdemLocal(origemIndex: Int, destinoIndex: Int) {
        if (origemIndex == destinoIndex) return
        val ordemVisivelAtual = itensOrdenados.toMutableList()
        if (origemIndex !in ordemVisivelAtual.indices) return
        val removido = ordemVisivelAtual.removeAt(origemIndex)
        val indiceAjustado = destinoIndex.coerceIn(0, ordemVisivelAtual.size)
        ordemVisivelAtual.add(indiceAjustado, removido)
        itensOrdenados = ordemVisivelAtual
    }

    fun persistirOrdemAtual() {
        val ordemGlobalFinal = mergeVisibleOrderIntoGlobal(
            baseOrder = ordemGlobalBase
                .distinct()
                .toMutableList()
                .apply {
                    ResumoPeriodoCardItem.entries.forEach { item ->
                        if (!contains(item)) add(item)
                    }
                },
            visibleSet = itensVisiveis,
            visibleOrdered = itensOrdenados
        )
        onPersistOrder(ordemGlobalFinal)
    }

    val reorderableState = rememberReorderableLazyStaggeredGridState(
        lazyStaggeredGridState = lazyGridState,
        scrollThresholdPadding = PaddingValues(vertical = 48.dp),
        onMove = { from, to ->
            moverItemNaOrdemLocal(from.index, to.index)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
    )

    val alturaGrid = remember(itensOrdenados, unidadeAltura, espacamento, density) {
        with(density) {
            val unidadePx = unidadeAltura.roundToPx()
            val espacamentoPx = espacamento.roundToPx()
            val alturasColunas = IntArray(2)

            itensOrdenados.forEach { item ->
                val span = item.resumoPeriodoRowSpan().coerceIn(1, 3)
                val alturaCard = unidadePx * span + espacamentoPx * (span - 1)
                val coluna = if (alturasColunas[0] <= alturasColunas[1]) 0 else 1
                alturasColunas[coluna] += alturaCard + espacamentoPx
            }

            val alturaTotalPx = (alturasColunas.maxOrNull() ?: 0)
                .let { if (it > 0) it - espacamentoPx else unidadePx }
                .coerceAtLeast(unidadePx)

            alturaTotalPx.toDp()
        }
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        state = lazyGridState,
        modifier = Modifier
            .fillMaxWidth()
            .height(alturaGrid),
        userScrollEnabled = false,
        verticalItemSpacing = espacamento,
        horizontalArrangement = Arrangement.spacedBy(espacamento),
    ) {
        items(
            items = itensOrdenados,
            key = { item -> item.name },
        ) { item ->
            ReorderableItem(
                state = reorderableState,
                key = item.name,
            ) { isDragging ->
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.035f else 1f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 540f),
                    label = "dragScale_${item.name}"
                )
                val interactionSource = remember { MutableInteractionSource() }
                val alturaCard = unidadeAltura * item.resumoPeriodoRowSpan() +
                        espacamento * (item.resumoPeriodoRowSpan() - 1)
                val handleModifier = Modifier.draggableHandle(
                    enabled = true,
                    interactionSource = interactionSource,
                    onDragStarted = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDragStopped = {
                        persistirOrdemAtual()
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )

                Box(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .height(alturaCard)
                        .zIndex(if (isDragging) 2f else 0f)
                        .shadow(
                            elevation = if (isDragging) 14.dp else 0.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        )
                        .scale(scale)
                ) {
                    cardContent(
                        item,
                        Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = {},
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .then(handleModifier)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Arrastar card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDragging) 0.9f else 0.42f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun ResumoPeriodoCardItem.resumoPeriodoRowSpan(): Int = when (this) {
    ResumoPeriodoCardItem.META,
    ResumoPeriodoCardItem.DIAS_UTEIS,
    ResumoPeriodoCardItem.TRABALHADO -> 3

    ResumoPeriodoCardItem.DESCANSO,
    ResumoPeriodoCardItem.AUSENCIAS,
    ResumoPeriodoCardItem.TOLERANCIAS,
    ResumoPeriodoCardItem.SALDO -> 2

    ResumoPeriodoCardItem.BANCO_HORAS,
    ResumoPeriodoCardItem.SALDO_INICIAL -> 1
}

private fun mergeVisibleOrderIntoGlobal(
    baseOrder: List<ResumoPeriodoCardItem>,
    visibleSet: Set<ResumoPeriodoCardItem>,
    visibleOrdered: List<ResumoPeriodoCardItem>
): List<ResumoPeriodoCardItem> {
    val queue = ArrayDeque(visibleOrdered)
    return baseOrder.map { item ->
        if (item in visibleSet) queue.removeFirstOrNull() ?: item else item
    }
}

private enum class HistoryFilterSection(val title: String) {
    PRINCIPAIS("Visão geral"),
    AUSENCIAS("Ausências e exceções"),
    ESPECIAIS("Especiais")
}

private data class HistoryFilterOption(
    val filtro: FiltroHistorico,
    val label: String,
    val emoji: String,
    val count: Int,
    val isSelected: Boolean,
    val section: HistoryFilterSection,
    val backgroundColor: Color? = null,
) {
    val sheetLabel: String
        get() = if (count > 0) "$emoji $label • $count" else "$emoji $label"
}

private val historyFilterSections = listOf(
    HistoryFilterSection.PRINCIPAIS,
    HistoryFilterSection.AUSENCIAS,
    HistoryFilterSection.ESPECIAIS,
)

@Composable
private fun buildHistoryFilterOptions(
    resumoPeriodo: ResumoPeriodo,
    filtrosAtivos: Set<FiltroHistorico>,
): List<HistoryFilterOption> = listOf(
    HistoryFilterOption(
        filtro = FiltroHistorico.TODOS,
        label = "Todos",
        emoji = "✨",
        count = resumoPeriodo.totalDiasPeriodo,
        isSelected = filtrosAtivos.isEmpty(),
        section = HistoryFilterSection.PRINCIPAIS,
    ),
    HistoryFilterOption(
        FiltroHistorico.UTEIS,
        "Úteis",
        "📅",
        resumoPeriodo.diasUteis,
        FiltroHistorico.UTEIS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.COMPLETOS,
        "Completos",
        "✅",
        resumoPeriodo.diasCompletos,
        FiltroHistorico.COMPLETOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.INCOMPLETOS,
        "Incompletos",
        "🔄",
        resumoPeriodo.diasIncompletos,
        FiltroHistorico.INCOMPLETOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.COM_PROBLEMAS,
        label = "Ajustes pendentes",
        emoji = "⚠️",
        count = resumoPeriodo.diasComProblemas,
        isSelected = FiltroHistorico.COM_PROBLEMAS in filtrosAtivos,
        section = HistoryFilterSection.PRINCIPAIS,
        backgroundColor = Amber.copy(alpha = 0.1f),
    ),
    HistoryFilterOption(
        FiltroHistorico.DECLARACOES,
        "Declarações",
        "📄",
        resumoPeriodo.quantidadeDeclaracoes,
        FiltroHistorico.DECLARACOES in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.ATESTADOS,
        "Atestados",
        "🏥",
        resumoPeriodo.quantidadeAtestados,
        FiltroHistorico.ATESTADOS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.FALTAS,
        label = "Faltas",
        emoji = "❌",
        count = resumoPeriodo.diasFaltas,
        isSelected = FiltroHistorico.FALTAS in filtrosAtivos,
        section = HistoryFilterSection.AUSENCIAS,
        backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
    ),
    HistoryFilterOption(
        FiltroHistorico.FERIAS,
        "Férias",
        "🏖️",
        resumoPeriodo.diasFerias,
        FiltroHistorico.FERIAS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.FERIADOS,
        "Feriados",
        "🎉",
        resumoPeriodo.diasFeriado,
        FiltroHistorico.FERIADOS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.FOLGAS,
        "Folgas",
        "😴",
        resumoPeriodo.diasFolga,
        FiltroHistorico.FOLGAS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.DESCANSO,
        "Folga semanal",
        "🛋️",
        resumoPeriodo.diasDescanso,
        FiltroHistorico.DESCANSO in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.DAY_OFF,
        "Day-off",
        "🎁",
        resumoPeriodo.diasFolgaDayOff,
        FiltroHistorico.DAY_OFF in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.FUTUROS,
        label = "Futuros",
        emoji = "🔮",
        count = resumoPeriodo.diasFuturos,
        isSelected = FiltroHistorico.FUTUROS in filtrosAtivos,
        section = HistoryFilterSection.ESPECIAIS,
        backgroundColor = PurpleFeriado.copy(alpha = 0.1f),
    )
)

private fun sincronizarFiltrosHistorico(
    filtrosAtuais: Set<FiltroHistorico>,
    filtrosDesejados: Set<FiltroHistorico>,
    onToggleFiltro: (FiltroHistorico) -> Unit,
    onLimparFiltros: () -> Unit,
) {
    if (filtrosDesejados.isEmpty()) {
        onLimparFiltros()
        return
    }

    val diferencas =
        (filtrosAtuais union filtrosDesejados) - (filtrosAtuais intersect filtrosDesejados)
    diferencas.forEach(onToggleFiltro)
}

@Composable
private fun AusenciasDetalheDialog(
    resumoPeriodo: ResumoPeriodo,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Default.LocalHospital, null, tint = PurpleFeriado)
        },
        title = {
            Text("Resumo de ausências", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (resumoPeriodo.quantidadeDeclaracoes > 0) {
                    DetalheDialogLinha(
                        emoji = "📄",
                        label = "Declarações",
                        quantidade = "${resumoPeriodo.quantidadeDeclaracoes}",
                        valor = resumoPeriodo.totalMinutosDeclaracoes.minutosParaDuracaoCompacta(),
                        color = Info
                    )
                }
                if (resumoPeriodo.diasAtestado > 0) {
                    DetalheDialogLinha(
                        emoji = "🏥",
                        label = "Atestados",
                        quantidade = "${resumoPeriodo.diasAtestado}d",
                        valor = resumoPeriodo.totalMinutosAtestado.minutosParaDuracaoCompacta(),
                        color = Rose
                    )
                }
                if (resumoPeriodo.diasFolgaDayOff > 0) {
                    DetalheDialogLinha(
                        emoji = "🎁",
                        label = "Day off",
                        quantidade = "${resumoPeriodo.diasFolgaDayOff}d",
                        valor = resumoPeriodo.totalMinutosDayOff.minutosParaDuracaoCompacta(),
                        color = Amber
                    )
                }
                if (resumoPeriodo.diasFaltaJustificada > 0) {
                    DetalheDialogLinha(
                        emoji = "📝",
                        label = "Falta justificada",
                        quantidade = "${resumoPeriodo.diasFaltaJustificada}d",
                        valor = resumoPeriodo.totalMinutosFaltaJustificada.minutosParaDuracaoCompacta(),
                        color = saldoColor(1)
                    )
                }
                if (resumoPeriodo.totalMinutosAusenciasTotal == 0) {
                    Text(
                        "Nenhuma ausência abonada no período.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Entendi") }
        }
    )
}

@Composable
private fun DescansoDetalheDialog(
    resumoPeriodo: ResumoPeriodo,
    onDismiss: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Default.BeachAccess, null, tint = Teal)
        },
        title = {
            Text("Resumo de descanso", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (resumoPeriodo.diasFerias > 0) {
                    DetalheDialogLinha(
                        emoji = "🏖️",
                        label = "Férias",
                        quantidade = "${resumoPeriodo.diasFerias}d",
                        valor = null,
                        color = Cyan
                    )
                }
                if (resumoPeriodo.diasFeriado > 0) {
                    DetalheDialogLinha(
                        emoji = "🎉",
                        label = "Feriados",
                        quantidade = "${resumoPeriodo.diasFeriado}d",
                        valor = null,
                        color = PurpleFeriado
                    )
                }
                if (resumoPeriodo.diasDescanso > 0) {
                    DetalheDialogLinha(
                        emoji = "🛋️",
                        label = "Folgas semanais",
                        quantidade = "${resumoPeriodo.diasDescanso}d",
                        valor = null,
                        color = Teal
                    )
                }
                if (resumoPeriodo.totalDiasDescanso == 0) {
                    Text(
                        "Nenhum dia de descanso no período.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Entendi") }
        }
    )
}

@Composable
private fun DetalheDialogLinha(
    emoji: String,
    label: String,
    quantidade: String,
    valor: String?,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(emoji, fontSize = 16.sp)
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                quantidade,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            valor?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun EventosSaldoBancoCard(
    eventos: List<AjusteSaldo>,
    modifier: Modifier = Modifier
) {
    val eventosVisiveis = eventos.take(5)
    val restantes = eventos.size - eventosVisiveis.size

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eventos de saldo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ajustes que alteraram o banco de horas neste período.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))

            eventosVisiveis.forEach { evento ->
                EventoSaldoLinha(evento = evento)
            }

            if (restantes > 0) {
                Text(
                    text = "+$restantes evento(s) de saldo no período",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EventoSaldoLinha(
    evento: AjusteSaldo,
    modifier: Modifier = Modifier
) {
    val isMarcadorZeramento = evento.tipo.name.startsWith("ZERAR_BANCO")
    val valorColor = if (isMarcadorZeramento) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        saldoColor(evento.minutos)
    }
    val valorTexto = if (isMarcadorZeramento) {
        "Reinício"
    } else {
        evento.minutos.toLong().minutosParaSaldoFormatado()
    }
    val justificativa = evento.justificativa
        .replace("\n", " ")
        .trim()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = evento.tipo.emoji,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 1.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = evento.tipo.descricao,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = valorTexto,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Black,
                    color = valorColor
                )
            }

            Text(
                text = evento.data.format(DateFormatters.DATA_CURTA),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (justificativa.isNotBlank()) {
                Text(
                    text = justificativa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SaldoCardInfo(
    label: String,
    valor: Int,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val isLightPremium = theme.themeKey == "light_premium"
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isLightPremium) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isLightPremium) premium.cardBorder.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (adaptive.isCompactWidth) 0.65f else 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = valor.toLong().minutosParaSaldoFormatado(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = saldoColor(valor)
            )
        }
    }
}

@Composable
private fun ResumoPrincipalItemV2(
    label: String,
    valor: String,
    sublabel: String,
    sublabel2: String? = null,
    sublabel3: String? = null,
    icon: ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val isLightPremium = theme.themeKey == "light_premium"
    val surfaceModifier = if (onClick != null) {
        modifier
            .defaultMinSize(0.dp, DEFAULT_MIN_SIZE)
            .clickable { onClick() }
    } else {
        modifier
            .defaultMinSize(0.dp, DEFAULT_MIN_SIZE)
    }

    Surface(
        modifier = surfaceModifier,
        shape = RoundedCornerShape(16.dp),
        color = if (isLightPremium) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isLightPremium) 3.dp else 1.dp,
        border = BorderStroke(
            1.dp,
            if (isLightPremium) premium.cardBorder.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (adaptive.isCompactWidth) 0.65f else 0.5f)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        brush = Brush.radialGradient(
                            listOf(
                                iconColor.copy(alpha = 0.18f),
                                iconColor.copy(alpha = 0.08f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .border(
                        0.8.dp,
                        iconColor.copy(alpha = 0.26f),
                        CircleShape
                    )
            ) {
                Icon(
                    icon,
                    null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                valor,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black
            )

            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .background(
                        color = iconColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .border(
                        0.8.dp,
                        iconColor.copy(alpha = 0.24f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    sublabel,
                    color = iconColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            sublabel2?.let {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .background(
                            color = iconColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        it,
                        color = iconColor,
                        fontSize = 9.sp
                    )
                }
            }

            sublabel3?.let {
                Text(
                    it,
                    color = iconColor,
                    fontSize = 8.sp
                )
            }
        }
    }
}

enum class TipoProgresso {
    LINEAR,
    CIRCULAR
}

private val DEFAULT_MIN_SIZE = 140.dp

@Composable
fun ProgressoMeta(
    progresso: Float,
    percentualTexto: String,
    descricao: String,
    realizado: String,
    meta: String,
    tipoInicial: TipoProgresso = TipoProgresso.LINEAR,
    modifier: Modifier = Modifier,
) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val isLightPremium = theme.themeKey == "light_premium"

    var tipo by remember { mutableStateOf(tipoInicial) }
    var larguraPx by remember { mutableStateOf(0f) }

    val density = LocalDensity.current

    val haptic = LocalHapticFeedback.current

    val animatedProgress by animateFloatAsState(
        targetValue = progresso.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "progressAnim"
    )

    // 🎨 Cor dinâmica
    val cor = when {
        progresso >= 1f -> saldoColor(1)
        progresso < 0.5f -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = DEFAULT_MIN_SIZE),
        shape = RoundedCornerShape(16.dp),
        color = if (isLightPremium) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isLightPremium) 3.dp else 1.dp,
        border = BorderStroke(
            1.dp,
            if (isLightPremium) premium.cardBorder.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (adaptive.isCompactWidth) 0.65f else 0.5f)
        )
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {

            // 🔥 ANIMAÇÃO ENTRE MODOS
            AnimatedContent(
                targetState = tipo,
                transitionSpec = {
                    fadeIn(tween(300)) + scaleIn(initialScale = 0.92f) togetherWith
                            fadeOut(tween(200)) + scaleOut(targetScale = 1.05f)
                },
                label = "tipoAnim"
            ) { currentTipo ->

                when (currentTipo) {

                    TipoProgresso.LINEAR -> {

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Spacer(Modifier.height(15.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(35.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        tipo = TipoProgresso.CIRCULAR
                                    }
                                    .onGloballyPositioned {
                                        larguraPx = it.size.width.toFloat()
                                    }
                            ) {

                                // 🔵 Barra
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(cor.copy(alpha = 0.08f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedProgress)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        cor.copy(alpha = 0.9f),
                                                        cor.copy(alpha = 0.5f)
                                                    )
                                                )
                                            )
                                    )
                                }

                                // 🔥 Tooltip
                                if (larguraPx > 0f) {

                                    val posX = larguraPx * animatedProgress
                                    val tooltipWidthPx = with(density) { 60.dp.toPx() }

                                    val safeOffsetPx = when {
                                        animatedProgress < 0.1f -> 0f
                                        animatedProgress > 0.9f -> larguraPx - tooltipWidthPx
                                        else -> posX - (tooltipWidthPx / 2)
                                    }

                                    val safeOffset = with(density) { safeOffsetPx.toDp() }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .offset(x = safeOffset, y = (-18).dp)
                                    ) {

                                        Box(
                                            modifier = Modifier
                                                .shadow(4.dp, RoundedCornerShape(6.dp))
                                                .background(
                                                    color = cor,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                percentualTexto,
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(
                                                    color = cor,
                                                    shape = RoundedCornerShape(1.dp)
                                                )
                                                .rotate(45f)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                        }
                    }

                    TipoProgresso.CIRCULAR -> {

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(55.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tipo = TipoProgresso.LINEAR
                                }
                        ) {
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                strokeWidth = 6.dp,
                                color = cor,
                                trackColor = cor.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxSize(),
                            )

                            Text(
                                percentualTexto,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = cor
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                descricao,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Meta",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }

            Spacer(Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Feito",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = realizado,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun ResumoSecundarioItem(
    label: String,
    valor: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onInfoClick: (() -> Unit)? = null
) {
    val adaptive = LocalAdaptiveInfo.current
    val theme = LocalAppThemeController.current
    val premium = LocalPremiumTokens.current
    val isLightPremium = theme.themeKey == "light_premium"
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isLightPremium) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isLightPremium) premium.cardBorder.copy(alpha = 0.58f)
            else color.copy(alpha = if (adaptive.isCompactWidth) 0.42f else 0.34f)
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = color.copy(alpha = 0.15f),
                    shape = CircleShape,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(icon, null, tint = color, modifier = Modifier.padding(4.dp))
                }
                if (onInfoClick != null) {
                    Spacer(Modifier.width(2.dp))
                    IconButton(
                        onClick = onInfoClick,
                        modifier = Modifier.size(18.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Detalhes de $label",
                            tint = color.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                valor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ResumoSecundarioChip(
    emoji: String,
    label: String,
    valor: Int,
    isSelected: Boolean,
    temFuturo: Boolean = false,
    corFundo: Color = MaterialTheme.colorScheme.surfaceVariant,
    onClick: () -> Unit
) {
    val theme = LocalAppThemeController.current
    val isLightPremium = theme.themeKey == "light_premium"
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
        else if (isLightPremium) MaterialTheme.colorScheme.surfaceVariant
        else corFundo,
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isLightPremium) 0.7f else 0.45f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(emoji, fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Text(
                "$valor",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (temFuturo) Text("🔮", fontSize = 10.sp, modifier = Modifier.padding(start = 2.dp))
            Spacer(Modifier.width(2.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ResumoPeriodoConfigDialog(
    itensSelecionados: Set<ResumoPeriodoCardItem>,
    ordemSelecionada: List<ResumoPeriodoCardItem>,
    onSaveItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val ordemInicial = remember(ordemSelecionada) {
        ordemSelecionada.distinct().toMutableList().apply {
            ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
        }.toList()
    }
    var itensRascunho by rememberSaveable(
        itensSelecionados,
        stateSaver = listSaver(
            save = { set -> set.map { it.name } },
            restore = { saved ->
                saved.mapNotNull { name -> ResumoPeriodoCardItem.entries.firstOrNull { it.name == name } }
                    .toSet()
            }
        )
    ) { mutableStateOf(itensSelecionados) }
    var ordemRascunho by rememberSaveable(
        ordemInicial,
        stateSaver = listSaver(
            save = { lista -> lista.map { it.name } },
            restore = { saved ->
                saved.mapNotNull { name ->
                    ResumoPeriodoCardItem.entries.firstOrNull { it.name == name }
                }.distinct().toMutableList().apply {
                    ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
                }.toList()
            }
        )
    ) { mutableStateOf(ordemInicial) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var dragAccumulatedY by remember { mutableStateOf(0f) }

    fun toggleItem(item: ResumoPeriodoCardItem) {
        itensRascunho = if (item in itensRascunho) {
            if (itensRascunho.size == 1) itensRascunho else itensRascunho - item
        } else {
            itensRascunho + item
        }
    }

    fun moveItem(from: Int, to: Int) {
        if (from == to || from !in ordemRascunho.indices || to !in ordemRascunho.indices) return
        val mutable = ordemRascunho.toMutableList()
        val moved = mutable.removeAt(from)
        mutable.add(to, moved)
        ordemRascunho = mutable
    }

    val presetSelecionado = ResumoPeriodoPreset.entries.firstOrNull { it.itens == itensRascunho }
    val isPersonalizado = presetSelecionado == null
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Personalizar resumo do período") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "As alterações só serão aplicadas ao tocar em Concluir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoPeriodoPreset.entries.forEach { preset ->
                        AssistChip(
                            onClick = { itensRascunho = preset.itens },
                            label = { Text(preset.titulo) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (presetSelecionado == preset) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                        )
                    }
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = { Text("Personalizado") },
                        colors = AssistChipDefaults.assistChipColors(
                            disabledContainerColor = if (isPersonalizado) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            disabledLabelColor = if (isPersonalizado) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    )
                }

                LazyColumn(
                    modifier = Modifier.heightIn(
                        max = if (adaptive.isShortHeight || adaptive.isVeryLargeFont) 300.dp else 420.dp
                    )
                ) {
                    itemsIndexed(ordemRascunho, key = { _, item -> item.name }) { index, item ->
                        val selecionado = item in itensRascunho
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { toggleItem(item) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selecionado,
                                onCheckedChange = { toggleItem(item) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.titulo,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Arrastar ${item.titulo}",
                                tint = if (dragIndex == index) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .pointerInput(ordemRascunho, index) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                dragIndex = index
                                                dragAccumulatedY = 0f
                                            },
                                            onDragCancel = {
                                                dragIndex = null
                                                dragAccumulatedY = 0f
                                            },
                                            onDragEnd = {
                                                dragIndex = null
                                                dragAccumulatedY = 0f
                                            }
                                        ) { change, dragAmount ->
                                            val current =
                                                dragIndex ?: return@detectDragGesturesAfterLongPress
                                            dragAccumulatedY += dragAmount.y
                                            val threshold = 36.dp.toPx()
                                            when {
                                                dragAccumulatedY >= threshold && current < ordemRascunho.lastIndex -> {
                                                    moveItem(current, current + 1)
                                                    dragIndex = current + 1
                                                    dragAccumulatedY = 0f
                                                }

                                                dragAccumulatedY <= -threshold && current > 0 -> {
                                                    moveItem(current, current - 1)
                                                    dragIndex = current - 1
                                                    dragAccumulatedY = 0f
                                                }
                                            }
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSaveItems(itensRascunho, ordemRascunho)
                    onDismiss()
                }
            ) { Text("Concluir") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ResumoPrincipalItem(
    label: String,
    valor: String,
    sublabel: String?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emoji: String? = null,
    cor: Color = MaterialTheme.colorScheme.onSurface
) {
    @Suppress("DEPRECATION")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(icon, null, tint = cor, modifier = Modifier.size(20.dp))
        } else if (emoji != null) {
            Text(emoji, fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            valor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = cor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
        sublabel?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontSize = 10.sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiaCard(
    infoDia: InfoDiaHistorico,
    isExpandido: Boolean,
    saldoBancoAcumulado: Int?,
    onToggleExpansao: () -> Unit,
    onNavigateToDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resumoCompleto = infoDia.resumoCompleto
    val resumo = resumoCompleto.resumoDia
    val statusColor = getStatusColor(resumo.status)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onToggleExpansao() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val adaptive = LocalAdaptiveInfo.current
            val ladoEsquerdo: @Composable (Modifier) -> Unit = { mod ->
                Row(verticalAlignment = Alignment.Top, modifier = mod) {
                    Text(infoDia.emoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            resumo.data.format(DateFormatters.DATA),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            buildString {
                                append(
                                    resumo.data.dayOfWeek.getDisplayName(
                                        TextStyle.FULL,
                                        Locale.forLanguageTag("pt-BR")
                                    ).replaceFirstChar { it.uppercase() })
                                if (infoDia.pontos.isNotEmpty()) {
                                    append(" (${resumo.jornadaPrevistaMinutos.minutosParaDuracaoCompacta()})")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        infoDia.descricaoCurta?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            val ladoDireito: @Composable (Alignment.Horizontal) -> Unit = { alinhamento ->
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        horizontalAlignment = alinhamento,
                        modifier = Modifier.widthIn(max = 160.dp)
                    ) {
                        if (infoDia.pontos.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (infoDia.isAutoFilled) {
                                    Icon(
                                        imageVector = Icons.Default.HistoryToggleOff,
                                        contentDescription = "Ponto automático",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    /*
                                     * Quando há declaração/ausência abonada no dia,
                                     * o total exibido no cabeçalho deve refletir o
                                     * total computado para a jornada.
                                     */
                                    if (infoDia.temDeclaracaoAbonada) {
                                        infoDia.totalComputadoHistoricoMinutos.minutosParaDuracaoCompacta()
                                    } else {
                                        resumoCompleto.horasTrabalhadasMinutos.minutosParaDuracaoCompacta()
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                if (infoDia.temDeclaracaoAbonada) {
                                    infoDia.labelComAusenciaParcial
                                } else {
                                    "${infoDia.intervalos.size} turno(s)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            val textoSemRegistro = textoHistoricoSemRegistro(infoDia)
                            if (textoSemRegistro.isNotBlank()) {
                                Text(
                                    textoSemRegistro,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    InconsistenciaBadge(pendenciaDia = pendenciaHistorico(infoDia))
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        if (isExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpandido) "Recolher" else "Expandir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (adaptive.isLargeFont) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ladoEsquerdo(Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    ladoDireito(Alignment.Start)
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ladoEsquerdo(Modifier.weight(1f))
                    ladoDireito(Alignment.End)
                }
            }

            AnimatedVisibility(
                visible = isExpandido,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    val pendencia = pendenciaHistorico(infoDia)
                    val inconsistenciasLegado = inconsistenciasLegadoHistorico(infoDia)
                    if (pendencia != null) {
                        InconsistenciasSection(pendencia)
                        Spacer(Modifier.height(8.dp))
                    } else if (inconsistenciasLegado.isNotEmpty()) {
                        InconsistenciasSectionLegacy(inconsistenciasLegado)
                        Spacer(Modifier.height(8.dp))
                    }
                    infoDia.feriado?.let { FeriadoInfoSection(it); Spacer(Modifier.height(8.dp)) }
                    infoDia.ausenciaPrincipal?.let {
                        AusenciaInfoSection(it); Spacer(
                        Modifier.height(
                            8.dp
                        )
                    )
                    }
                    if (infoDia.declaracoes.isNotEmpty()) {
                        DeclaracoesSection(
                            declaracoes = infoDia.declaracoes,
                            minutosAlemJornada = resumoCompleto.minutosAbonadoAlemJornada
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (infoDia.intervalos.isNotEmpty()) TurnosSection(infoDia.intervalos)
                    if (infoDia.temIntervalo) {
                        Spacer(Modifier.height(8.dp))
                        IntervaloSection(resumoCompleto)
                    }
                    if (infoDia.jornadaCompleta || resumo.isJornadaZerada || infoDia.isSemJornada) {
                        Spacer(Modifier.height(8.dp)); SaldosSection(
                            resumoCompleto,
                            saldoBancoAcumulado
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        onClick = onNavigateToDay,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Ver detalhes do dia",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun textoHistoricoSemRegistro(infoDia: InfoDiaHistorico): String {
    /*
     * Regras visuais do Histórico:
     * - futuro sem registro não mostra nada;
     * - descanso/folga semanal já passado aparece como descanso semanal;
     * - demais dias sem ponto continuam como sem registro.
     */
    return when {
        infoDia.resumoCompleto.isFuturo -> ""
        infoDia.isFolgaSemanal -> "Descanso semanal"
        else -> "Sem registro"
    }
}

private fun pendenciaHistorico(infoDia: InfoDiaHistorico): PendenciaDia? {
    val pendencia = infoDia.pendenciaDia ?: return null
    if (!infoDia.jornadaCompletaComAbono) return pendencia

    /*
     * Quando Declaração ou Abono completa a jornada, inconsistências de batida
     * incompleta no restante do dia deixam de ser pendência útil no Histórico.
     */
    val filtradas = pendencia.inconsistencias.filterNot {
        inconsistenciaCobertaPorAusenciaParcial(it.inconsistencia.descricao)
    }

    return if (filtradas.isEmpty()) {
        null
    } else {
        pendencia.copy(inconsistencias = filtradas)
    }
}

private fun inconsistenciasLegadoHistorico(infoDia: InfoDiaHistorico): List<String> {
    val inconsistencias = infoDia.resumoDia.listaInconsistencias
    if (!infoDia.jornadaCompletaComAbono) return inconsistencias

    return inconsistencias.filterNot(::inconsistenciaCobertaPorAusenciaParcial)
}

private fun inconsistenciaCobertaPorAusenciaParcial(descricao: String): Boolean {
    val normalizada = descricao.trim().lowercase()

    return normalizada == "retorno do intervalo ausente." ||
            normalizada == "retorno do intervalo ausente" ||
            normalizada == "saída ausente." ||
            normalizada == "saída ausente" ||
            normalizada == "saida ausente." ||
            normalizada == "saida ausente" ||
            normalizada == "jornada incompleta"
}


@Composable
private fun InconsistenciaBadge(pendenciaDia: PendenciaDia?) {
    if (pendenciaDia == null) return
    val (icon, tint) = when (pendenciaDia.status) {
        StatusDiaPonto.BLOQUEADO -> Icons.Outlined.Error to MaterialTheme.colorScheme.error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> Icons.Outlined.WarningIcon to warningColor()
        StatusDiaPonto.INFO -> Icons.Outlined.Info to Info
        else -> return
    }
    Icon(
        imageVector = icon,
        contentDescription = "Inconsistência: ${pendenciaDia.status.name}",
        tint = tint,
        modifier = Modifier.size(14.dp)
    )
}

@Composable
private fun InconsistenciasSection(pendencia: PendenciaDia) {
    val ordenadas = pendencia.inconsistencias.sortedBy { it.inconsistencia.severidade.ordinal }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ordenadas.forEach { detectada ->
            val tipo = when {
                detectada.isBloqueante -> TipoAlertaInline.BLOQUEANTE
                detectada.isPendente -> TipoAlertaInline.PENDENTE
                else -> TipoAlertaInline.INFO
            }
            AlertaInlineCard(
                tipo = tipo,
                titulo = detectada.inconsistencia.descricao,
                mensagem = detectada.detalhes ?: ""
            )
        }
    }
}

@Composable
private fun InconsistenciasSectionLegacy(inconsistencias: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                RoundedCornerShape(8.dp)
            )
            .padding(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Atenção: Inconsistências",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(4.dp))
        inconsistencias.forEach { erro ->
            Text(
                "• $erro",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun FeriadoInfoSection(feriado: Feriado) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PurpleFeriado.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
            Text("🎉", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    feriado.nome,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PurpleFeriado
                )
                Text(
                    feriado.tipo.descricao,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AusenciaInfoSection(ausencia: Ausencia) {
    val corFundo = when (ausencia.tipo) {
        TipoAusencia.Ferias -> Cyan.copy(alpha = 0.1f)
        TipoAusencia.Atestado -> Rose.copy(alpha = 0.1f)
        TipoAusencia.Falta.Justificada -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        TipoAusencia.DayOff -> Amber.copy(alpha = 0.1f)
        TipoAusencia.Falta.Injustificada -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val emoji = when (ausencia.tipo) {
        TipoAusencia.Ferias -> "🏖️"
        TipoAusencia.Atestado -> "🏥"
        TipoAusencia.Falta.Justificada -> "📝"
        TipoAusencia.DayOff -> if (ausencia.tipoFolga == TipoFolga.DAY_OFF) "🎁" else "😴"
        TipoAusencia.Falta.Injustificada -> "❌"
        else -> "📄"
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = corFundo,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    ausencia.tipoDescricaoCompleta,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                ausencia.observacao?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(ausencia.tipo.impactoResumido, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DeclaracoesSection(
    declaracoes: List<Ausencia>,
    minutosAlemJornada: Int = 0
) {
    val timeFormatter = remember { DateFormatters.HORA }
    val temAbono = declaracoes.any { it.tipo == TipoAusencia.Abono }
    val temDeclaracao = declaracoes.any { it.tipo == TipoAusencia.Declaracao }
    val titulo = when {
        temAbono && !temDeclaracao -> "Abonos (${declaracoes.size})"
        temDeclaracao && !temAbono -> "Declarações (${declaracoes.size})"
        else -> "Declarações/Abonos (${declaracoes.size})"
    }
    val icone = if (temAbono && !temDeclaracao) "🧾" else "📄"

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(icone, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        titulo,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (minutosAlemJornada > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            "+${minutosAlemJornada.minutosParaDuracaoCompacta()} Além da jornada",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = saldoColor(1),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            declaracoes.forEachIndexed { index, decl ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        decl.observacao?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        decl.horaInicio?.let { inicio ->
                            Text(
                                "⏰ ${inicio.format(timeFormatter)} - ${
                                    decl.horaFimDeclaracao?.format(
                                        timeFormatter
                                    ) ?: ""
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "+${decl.duracaoAbonoMinutos?.minutosParaDuracaoCompacta() ?: "0min"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = saldoColor(1)
                        )
                        Text(
                            "abono",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < declaracoes.lastIndex) HorizontalDivider(
                    modifier = Modifier.padding(
                        vertical = 4.dp
                    ), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun TurnosSection(intervalos: List<IntervaloPonto>) {
    val timeFormatter = remember { DateFormatters.HORA }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            intervalos.forEachIndexed { index, intervalo ->
                val horaEntrada = intervalo.horaEntradaConsiderada?.toLocalTime()
                    ?: intervalo.entrada.horaConsiderada
                val hourStr = "${horaEntrada.format(timeFormatter)} - ${
                    intervalo.saida?.horaConsiderada?.format(timeFormatter) ?: "..."
                }"
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Turno ${index + 1}: $hourStr", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "→ ${intervalo.formatarDuracaoCompacta()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (intervalo.aberto) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                }
                if (index < intervalos.lastIndex) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun IntervaloSection(
    resumoCompleto: ResumoDiaCompleto
) {
    val resumo = resumoCompleto.resumoDia

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Intervalo real", style = MaterialTheme.typography.bodySmall)
                Text(
                    resumo.minutosIntervaloReal.minutosParaDuracaoCompacta(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (resumo.minutosIntervaloReal != resumo.minutosIntervaloConsiderado) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Intervalo considerado", style = MaterialTheme.typography.bodySmall)
                    Text(
                        resumo.minutosIntervaloConsiderado.minutosParaDuracaoCompacta(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (resumo.temToleranciaIntervaloAplicada) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tolerância aplicada", style = MaterialTheme.typography.bodySmall)
                    Text(
                        (resumo.minutosIntervaloReal - resumo.minutosIntervaloConsiderado)
                            .coerceAtLeast(0)
                            .minutosParaDuracaoCompacta(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = warningColor()
                    )
                }
            }
        }
    }
}

@Composable
private fun SaldosSection(
    resumoCompleto: ResumoDiaCompleto,
    saldoBancoAcumulado: Int? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Saldo do dia", style = MaterialTheme.typography.bodySmall)
                Text(
                    resumoCompleto.saldoDiaFormatado,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = saldoColor(resumoCompleto.saldoDiaMinutos)
                )
            }
            if (saldoBancoAcumulado != null) {
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Banco de horas", style = MaterialTheme.typography.bodySmall)
                    Text(
                        saldoBancoAcumulado.toLong().minutosParaSaldoFormatado(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = saldoColor(saldoBancoAcumulado)
                    )
                }
            }
        }
    }
}

@Composable
private fun getStatusColor(status: StatusDiaResumo): Color {
    return when (status) {
        StatusDiaResumo.SEM_REGISTRO -> MaterialTheme.colorScheme.onSurfaceVariant

        StatusDiaResumo.FOLGA,
        StatusDiaResumo.DESCANSO -> PurpleFeriado

        StatusDiaResumo.ABONADO -> Info

        StatusDiaResumo.FALTA -> MaterialTheme.colorScheme.error

        StatusDiaResumo.POSITIVO -> saldoColor(1)

        StatusDiaResumo.NEGATIVO -> warningColor()

        StatusDiaResumo.NEUTRO -> MaterialTheme.colorScheme.onSurfaceVariant

        StatusDiaResumo.COMPLETO,
        StatusDiaResumo.INCOMPLETO,
        StatusDiaResumo.EM_ANDAMENTO,
        StatusDiaResumo.FUTURO,
        StatusDiaResumo.COM_INFORMACOES,
        StatusDiaResumo.PENDENTE_JUSTIFICATIVA,
        StatusDiaResumo.BLOQUEADO,
        StatusDiaResumo.DESCANSO_TRABALHADO -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
