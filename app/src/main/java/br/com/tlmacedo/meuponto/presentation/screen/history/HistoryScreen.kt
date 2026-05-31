// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.CalendarLegend
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.presentation.components.EmptyState
import br.com.tlmacedo.meuponto.presentation.components.HistoryShimmerItem
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.Cyan
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.Rose
import br.com.tlmacedo.meuponto.presentation.theme.Teal
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.helper.minutosParaDuracaoCompacta
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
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
        onToggleVisualizacao = viewModel::toggleVisualizacao,
        onLimparFiltros = viewModel::limparFiltros,
        onExportar = viewModel::exportarParaCsv,
        onTogglePeriodoSelection = viewModel::togglePeriodoSelection,
        onShowPeriodoSelector = viewModel::setShowPeriodoSelector,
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
    onToggleVisualizacao: () -> Unit,
    onLimparFiltros: () -> Unit,
    onExportar: () -> Unit,
    onTogglePeriodoSelection: (PeriodoHistorico) -> Unit,
    onShowPeriodoSelector: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    var showFabMenu by remember { mutableStateOf(false) }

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

    ThemedScaffold(
        showAdBanner = true,
        topBar = {
            MeuPontoTopBar(
                title = "Histórico",
                subtitle = (uiState.apelidoEmprego ?: uiState.nomeEmprego)?.uppercase(),
                logo = uiState.logoEmprego,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    IconButton(onClick = onToggleVisualizacao) {
                        Icon(
                            imageVector = if (uiState.visualizacaoCalendario) Icons.AutoMirrored.Filled.List else Icons.Default.ViewModule,
                            contentDescription = if (uiState.visualizacaoCalendario) "Ver Lista" else "Ver Calendário"
                        )
                    }
                    if (uiState.hasRegistros) {
                        IconButton(onClick = onExportar, enabled = !uiState.isExporting) {
                            if (uiState.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Exportar CSV"
                                )
                            }
                        }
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
                            onToggle = onToggleResumoExpandido,
                            onNavigateToGraficos = onNavigateToGraficos
                        )
                    }

                    item {
                        SecaoFiltros(
                            resumoPeriodo = uiState.resumoPeriodo,
                            filtrosAtivos = uiState.filtrosAtivos,
                            onFiltroClick = onFiltroSelecionado,
                            onLimparFiltros = onLimparFiltros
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
        title = { Text("Selecionar Períodos") },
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
            TextButton(onClick = onDismiss) { Text("Concluído") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecaoFiltros(
    resumoPeriodo: ResumoPeriodo,
    filtrosAtivos: Set<FiltroHistorico>,
    onFiltroClick: (FiltroHistorico) -> Unit,
    onLimparFiltros: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Detalhes (toque para filtrar)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (filtrosAtivos.isNotEmpty()) {
                Text(
                    text = "Limpar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onLimparFiltros() }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (resumoPeriodo.diasUteis > 0) {
                ResumoSecundarioChip(
                    emoji = "📅", label = "Úteis", valor = resumoPeriodo.diasUteis,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.UTEIS),
                    onClick = { onFiltroClick(FiltroHistorico.UTEIS) }
                )
            }
            if (resumoPeriodo.diasCompletos > 0) {
                ResumoSecundarioChip(
                    emoji = "✅", label = "Completos", valor = resumoPeriodo.diasCompletos,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.COMPLETOS),
                    onClick = { onFiltroClick(FiltroHistorico.COMPLETOS) }
                )
            }
            if (resumoPeriodo.temDiasFuturos) {
                ResumoSecundarioChip(
                    emoji = "🔮", label = "Futuros", valor = resumoPeriodo.diasFuturos,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.FUTUROS),
                    corFundo = PurpleFeriado.copy(alpha = 0.1f),
                    onClick = { onFiltroClick(FiltroHistorico.FUTUROS) }
                )
            }
            if (resumoPeriodo.diasIncompletos > 0) {
                ResumoSecundarioChip(
                    emoji = "🔄", label = "Incompletos", valor = resumoPeriodo.diasIncompletos,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.INCOMPLETOS),
                    onClick = { onFiltroClick(FiltroHistorico.INCOMPLETOS) }
                )
            }
            if (resumoPeriodo.diasDescanso > 0) {
                ResumoSecundarioChip(
                    emoji = "🛋️", label = "Folga semanal", valor = resumoPeriodo.diasDescanso,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.DESCANSO),
                    onClick = { onFiltroClick(FiltroHistorico.DESCANSO) }
                )
            }
            if (resumoPeriodo.diasFolgaDayOff > 0) {
                ResumoSecundarioChip(
                    emoji = "🎁", label = "Day-off", valor = resumoPeriodo.diasFolgaDayOff,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.DAY_OFF),
                    onClick = { onFiltroClick(FiltroHistorico.DAY_OFF) }
                )
            }
            if (resumoPeriodo.diasFeriado > 0) {
                ResumoSecundarioChip(
                    emoji = "🎉", label = "Feriados", valor = resumoPeriodo.diasFeriado,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.FERIADOS),
                    onClick = { onFiltroClick(FiltroHistorico.FERIADOS) }
                )
            }
            if (resumoPeriodo.diasFerias > 0) {
                ResumoSecundarioChip(
                    emoji = "🏖️", label = "Férias", valor = resumoPeriodo.diasFerias,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.FERIAS),
                    onClick = { onFiltroClick(FiltroHistorico.FERIAS) }
                )
            }
            if (resumoPeriodo.temDeclaracoes) {
                ResumoSecundarioChip(
                    emoji = "📄", label = "Declarações", valor = resumoPeriodo.quantidadeDeclaracoes,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.DECLARACOES),
                    onClick = { onFiltroClick(FiltroHistorico.DECLARACOES) }
                )
            }
            if (resumoPeriodo.temAtestados) {
                ResumoSecundarioChip(
                    emoji = "🏥", label = "Atestados", valor = resumoPeriodo.quantidadeAtestados,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.ATESTADOS),
                    onClick = { onFiltroClick(FiltroHistorico.ATESTADOS) }
                )
            }
            if (resumoPeriodo.diasFaltas > 0) {
                ResumoSecundarioChip(
                    emoji = "❌", label = "Faltas", valor = resumoPeriodo.diasFaltas,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.FALTAS),
                    corFundo = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    onClick = { onFiltroClick(FiltroHistorico.FALTAS) }
                )
            }
            if (resumoPeriodo.diasComProblemas > 0) {
                ResumoSecundarioChip(
                    emoji = "⚠️", label = "Problemas", valor = resumoPeriodo.diasComProblemas,
                    isSelected = filtrosAtivos.contains(FiltroHistorico.COM_PROBLEMAS),
                    corFundo = Amber.copy(alpha = 0.1f),
                    onClick = { onFiltroClick(FiltroHistorico.COM_PROBLEMAS) }
                )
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
    onToggle: () -> Unit,
    onNavigateToGraficos: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAusenciasDialog by remember { mutableStateOf(false) }
    var showDescansoDialog by remember { mutableStateOf(false) }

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
                Text(
                    text = if (isPeriodoFuturo) "Previsão do Período" else "Resumo do Período",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = if (isPeriodoFuturo) PurpleFeriado else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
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
                        SaldoCardInfo(
                            modifier = Modifier.weight(1f),
                            label = "SALDO INICIAL",
                            valor = saldoInicialPeriodo,
                            icon = Icons.Default.AccountBalanceWallet,
                            color = saldoColor(1)
                        )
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

            // Expandido
            AnimatedVisibility(
                visible = isExpandido,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(20.dp))

                    // Linha 1: Dias úteis | Trabalhado | % Meta
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 3
                    ) {
                        ResumoPrincipalItemV2(
                            label = "Dias úteis",
                            valor = "${resumoPeriodo.diasUteis}d",
                            sublabel = resumoPeriodo.totalHorasUteisMinutos.minutosParaDuracaoCompacta(),
                            icon = Icons.Default.CalendarMonth,
                            iconColor = Info,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(0.3f),
                            onClick = onNavigateToGraficos
                        )

                        ResumoPrincipalItemV2(
                            label = "Trabalhado",
                            valor = "${resumoPeriodo.diasTrabalhados}d",
                            sublabel = resumoPeriodo.totalMinutosTrabalhados.minutosParaDuracaoCompacta(),
                            icon = Icons.Default.Check,
                            iconColor = saldoColor(1),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(0.3f),
                            onClick = onNavigateToGraficos
                        )

                        ProgressoMeta(
                            progresso = resumoPeriodo.progressoMeta,
                            percentualTexto = resumoPeriodo.porcentagemMeta,
                            descricao = "Atingido",
                            realizado = resumoPeriodo.totalMinutosTrabalhados.minutosParaDuracaoCompacta(),
                            meta = resumoPeriodo.totalHorasUteisMinutos.minutosParaDuracaoCompacta(),
                            tipoInicial = TipoProgresso.CIRCULAR,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(0.3f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Linha 2: Saldo | Ausências | Descanso | Tolerâncias (Dinâmico para evitar amontoamento)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        maxItemsInEachRow = 4
                    ) {
                        val itemModifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.22f)
                        
                        ResumoSecundarioItem(
                            label = "Saldo",
                            valor = resumoPeriodo.saldoPeriodoMinutos.toLong()
                                .minutosParaSaldoFormatado(),
                            icon = Icons.AutoMirrored.Filled.CompareArrows,
                            color = saldoColor(resumoPeriodo.saldoPeriodoMinutos),
                            modifier = itemModifier
                        )
                        ResumoSecundarioItem(
                            label = "Ausências",
                            valor = resumoPeriodo.totalMinutosAusenciasTotal.minutosParaDuracaoCompacta(),
                            icon = Icons.Default.LocalHospital,
                            color = PurpleFeriado,
                            modifier = itemModifier,
                            onInfoClick = { showAusenciasDialog = true }
                        )
                        ResumoSecundarioItem(
                            label = "Descanso",
                            valor = "${resumoPeriodo.totalDiasDescanso}d",
                            icon = Icons.Default.BeachAccess,
                            color = Teal,
                            modifier = itemModifier,
                            onInfoClick = { showDescansoDialog = true }
                        )
                        ResumoSecundarioItem(
                            label = "Tolerâncias",
                            valor = resumoPeriodo.totalMinutosTolerancia.minutosParaDuracaoCompacta(),
                            icon = Icons.Default.HistoryToggleOff,
                            color = Amber,
                            modifier = itemModifier
                        )
                    }

                    if (!isPeriodoFuturo) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SaldoCardInfo(
                                modifier = Modifier.weight(1f),
                                label = "SALDO INICIAL",
                                valor = saldoInicialPeriodo,
                                icon = Icons.Default.AccountBalanceWallet,
                                color = saldoColor(1)
                            )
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
        }
    }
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
            Text("Detalhamento de Ausências", fontWeight = FontWeight.Bold)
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
            TextButton(onClick = onDismiss) { Text("Fechar") }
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
            Text("Detalhamento de Descanso", fontWeight = FontWeight.Bold)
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
            TextButton(onClick = onDismiss) { Text("Fechar") }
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
private fun SaldoCardInfo(
    label: String,
    valor: Int,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = valor.toLong().minutosParaSaldoFormatado(),
                style = MaterialTheme.typography.titleMedium,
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
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {

            // 🔵 Ícone premium
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .shadow(6.dp, CircleShape, clip = false)
                    .background(
                        brush = Brush.radialGradient(
                            listOf(
                                iconColor.copy(alpha = 0.25f),
                                iconColor.copy(alpha = 0.05f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .border(
                        0.5.dp,
                        iconColor.copy(alpha = 0.3f),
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
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )

            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 🔥 Badge principal
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(
                                iconColor.copy(alpha = 0.25f),
                                iconColor.copy(alpha = 0.10f)
                            )
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .border(
                        0.5.dp,
                        iconColor.copy(alpha = 0.3f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    sublabel,
                    color = iconColor,
                    fontSize = 9.sp,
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
                        fontSize = 8.sp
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
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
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
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Meta",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = realizado,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Feito",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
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
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.06f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = color.copy(alpha = 0.15f),
                    shape = CircleShape,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(icon, null, tint = color, modifier = Modifier.padding(3.dp))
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
                fontSize = 9.sp,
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else corFundo,
        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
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
            if (temFuturo) {
                Text("🔮", fontSize = 10.sp, modifier = Modifier.padding(start = 2.dp))
            }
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
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.weight(1f)) {
                    Text(infoDia.emoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            resumo.data.format(DateFormatters.DATA),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        infoDia.descricaoCurta?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = statusColor
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.Top) {
                    Column(horizontalAlignment = Alignment.End) {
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
                                    resumoCompleto.horasTrabalhadasMinutos.minutosParaDuracaoCompacta(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                            Text(
                                "${infoDia.intervalos.size} turno(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                "Sem registro",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    InconsistenciaBadge(pendenciaDia = infoDia.pendenciaDia)
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        if (isExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpandido) "Recolher" else "Expandir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpandido,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    val pendencia = infoDia.pendenciaDia
                    if (pendencia != null) {
                        InconsistenciasSection(pendencia)
                        Spacer(Modifier.height(8.dp))
                    } else if (resumo.listaInconsistencias.isNotEmpty()) {
                        InconsistenciasSectionLegacy(resumo.listaInconsistencias)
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
                    Text("📄", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Declarações (${declaracoes.size})",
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
    resumoCompleto: br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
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
    resumoCompleto: br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto,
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
