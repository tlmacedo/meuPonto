// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.com.tlmacedo.meuponto.presentation.components.EmptyState
import br.com.tlmacedo.meuponto.presentation.components.HistoryShimmerItem
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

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

    val lifecycleOwner = LocalLifecycleOwner.current
    var rolagem by remember { mutableStateOf<RolagemSolicitada?>(null) }
    var proximoPedidoRolagem by remember { mutableLongStateOf(0L) }

    // Coleta só com a tela visível (STARTED); o snackbar roda em coroutine própria para não
    // atrasar o compartilhamento do CSV enquanto a mensagem está na tela.
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.uiEvent.collect { evento ->
                when (evento) {
                    is HistoryUiEvent.MostrarMensagem -> launch {
                        snackbarHostState.showSnackbar(evento.texto)
                        viewModel.limparErro()
                    }

                    is HistoryUiEvent.CompartilharCsv -> {
                        compartilharCsv(
                            context = context,
                            evento = evento,
                            assunto = "Relatório de Ponto - " +
                                viewModel.uiState.value.mesRhVisivel.descricaoFormatada
                        )
                        viewModel.limparCsvExportado()
                    }

                    is HistoryUiEvent.RolarParaData ->
                        rolagem = RolagemSolicitada(evento.data, ++proximoPedidoRolagem)
                }
            }
        }
    }

    // Ao abrir e ao trocar entre calendário e lista, volta para o dia à vista (hoje na abertura).
    LaunchedEffect(uiState.visualizacaoCalendario) {
        rolagem = RolagemSolicitada(viewModel.uiState.value.diaVisivel, ++proximoPedidoRolagem)
    }

    HistoryContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToDay = onNavigateToDay,
        onNovaAusencia = { onNovaAusenciaComData(it.toString()) },
        onNovoFeriado = { onNovoFeriadoComData(it.toString()) },
        onNavigateToGraficos = onNavigateToGraficos,
        onIrParaHoje = viewModel::irParaHoje,
        onDefinirDiaVisivel = viewModel::definirDiaVisivel,
        onCarregarMesAnterior = viewModel::carregarMesAnterior,
        onCarregarProximoMes = viewModel::carregarProximoMes,
        onFiltroSelecionado = viewModel::alterarFiltro,
        onToggleDiaExpandido = viewModel::toggleDiaExpandido,
        onToggleResumoExpandido = viewModel::toggleResumoExpandido,
        onSaveResumoPeriodoItems = viewModel::salvarResumoPeriodoConfiguracao,
        onToggleVisualizacao = viewModel::toggleVisualizacao,
        onLimparFiltros = viewModel::limparFiltros,
        onExportar = viewModel::exportarParaCsv,
        onDismissDragTip = viewModel::dispensarDicaArrastarResumo,
        rolagemSolicitada = rolagem,
        snackbarHostState = snackbarHostState
    )
}

/** Grava o CSV no cache e abre o compartilhamento do sistema. */
private fun compartilharCsv(context: Context, evento: HistoryUiEvent.CompartilharCsv, assunto: String) {
    val file = File(context.cacheDir, evento.nomeArquivo)
    file.writeText(evento.csv)

    val uri: Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, assunto)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Relatório"))
}

@Composable
fun HistoryContent(
    uiState: HistoryUiState,
    onNavigateBack: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit,
    onNovaAusencia: (LocalDate) -> Unit,
    onNovoFeriado: (LocalDate) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onIrParaHoje: () -> Unit,
    onDefinirDiaVisivel: (LocalDate) -> Unit,
    onCarregarMesAnterior: () -> Unit,
    onCarregarProximoMes: () -> Unit,
    onFiltroSelecionado: (FiltroHistorico) -> Unit,
    onToggleDiaExpandido: (LocalDate) -> Unit,
    onToggleResumoExpandido: () -> Unit,
    onSaveResumoPeriodoItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onToggleVisualizacao: () -> Unit,
    onLimparFiltros: () -> Unit,
    onExportar: () -> Unit,
    onDismissDragTip: () -> Unit,
    modifier: Modifier = Modifier,
    rolagemSolicitada: RolagemSolicitada? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    // Fonte muito grande ou tela estreita: mostra a Lista sem gravar a preferência salva.
    val configuracao = LocalConfiguration.current
    val listaForcada = deveForcarLista(configuracao.fontScale, configuracao.screenWidthDp)
    val estado = if (listaForcada) {
        uiState.copy(visualizacaoCalendario = false)
    } else {
        uiState
    }
    HistoryContentEfetivo(
        uiState = estado,
        listaForcada = listaForcada,
        onNavigateBack = onNavigateBack,
        onNavigateToDay = onNavigateToDay,
        onNovaAusencia = onNovaAusencia,
        onNovoFeriado = onNovoFeriado,
        onNavigateToGraficos = onNavigateToGraficos,
        onIrParaHoje = onIrParaHoje,
        onDefinirDiaVisivel = onDefinirDiaVisivel,
        onCarregarMesAnterior = onCarregarMesAnterior,
        onCarregarProximoMes = onCarregarProximoMes,
        onFiltroSelecionado = onFiltroSelecionado,
        onToggleDiaExpandido = onToggleDiaExpandido,
        onToggleResumoExpandido = onToggleResumoExpandido,
        onSaveResumoPeriodoItems = onSaveResumoPeriodoItems,
        onToggleVisualizacao = onToggleVisualizacao,
        onLimparFiltros = onLimparFiltros,
        onExportar = onExportar,
        onDismissDragTip = onDismissDragTip,
        modifier = modifier,
        rolagemSolicitada = rolagemSolicitada,
        snackbarHostState = snackbarHostState
    )
}

@Composable
private fun HistoryContentEfetivo(
    uiState: HistoryUiState,
    listaForcada: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit,
    onNovaAusencia: (LocalDate) -> Unit,
    onNovoFeriado: (LocalDate) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onIrParaHoje: () -> Unit,
    onDefinirDiaVisivel: (LocalDate) -> Unit,
    onCarregarMesAnterior: () -> Unit,
    onCarregarProximoMes: () -> Unit,
    onFiltroSelecionado: (FiltroHistorico) -> Unit,
    onToggleDiaExpandido: (LocalDate) -> Unit,
    onToggleResumoExpandido: () -> Unit,
    onSaveResumoPeriodoItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onToggleVisualizacao: () -> Unit,
    onLimparFiltros: () -> Unit,
    onExportar: () -> Unit,
    onDismissDragTip: () -> Unit,
    modifier: Modifier,
    rolagemSolicitada: RolagemSolicitada?,
    snackbarHostState: SnackbarHostState
) {
    var showFabMenu by remember { mutableStateOf(false) }
    var showHistoryFilters by rememberSaveable { mutableStateOf(false) }

    val registrosFiltrados = remember(
        uiState.diasHistorico,
        uiState.filtrosAtivos
    ) {
        uiState.registrosFiltrados
    }

    val quantidadeResultadosFiltrados = remember(registrosFiltrados) {
        registrosFiltrados.size
    }

    val listState = rememberLazyListState()
    val mostrarResumo = uiState.hasRegistros && !uiState.isLoading
    // Itens fixos antes dos dias: resumo e filtros (quando há registros) e o indicador de filtro.
    val itensAntesDosDias = (if (mostrarResumo) 2 else 0) + (if (uiState.filtrosAtivos.isNotEmpty()) 1 else 0)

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
                        if (listaForcada) {
                            // Lista forçada pela fonte/largura: o calendário não está disponível e
                            // o item não toca na preferência salva.
                            TopBarOverflowAction(
                                label = "Calendário indisponível com fonte grande",
                                icon = Icons.Default.ViewModule,
                                onClick = {},
                                enabled = false
                            )
                        } else {
                            TopBarOverflowAction(
                                label = if (uiState.visualizacaoCalendario) "Ver Lista" else "Ver Calendário",
                                icon = if (uiState.visualizacaoCalendario) Icons.AutoMirrored.Filled.List else Icons.Default.ViewModule,
                                onClick = onToggleVisualizacao
                            )
                        }
                    )
                    add(
                        TopBarOverflowAction(
                            label = "Ir para hoje",
                            icon = Icons.Default.Today,
                            onClick = onIrParaHoje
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
                FloatingActionButton(
                    onClick = { showFabMenu = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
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
            if (uiState.visualizacaoCalendario) {
                EfeitosRolagemContinua(
                    listState = listState,
                    chaveMaisAntiga = uiState.mesMaisAntigoCarregado.toString(),
                    chaveMaisRecente = uiState.mesMaisRecenteCarregado.toString(),
                    onDefinirDiaVisivel = onDefinirDiaVisivel,
                    onCarregarMesAnterior = onCarregarMesAnterior,
                    onCarregarProximoMes = onCarregarProximoMes
                )
            } else {
                // Na lista os dias vão do mais recente (topo) ao mais antigo (fim).
                EfeitosRolagemContinua(
                    listState = listState,
                    chaveMaisAntiga = registrosFiltrados.lastOrNull()?.data?.toString(),
                    chaveMaisRecente = registrosFiltrados.firstOrNull()?.data?.toString(),
                    maisAntigoNoTopo = false,
                    onDefinirDiaVisivel = onDefinirDiaVisivel,
                    onCarregarMesAnterior = onCarregarMesAnterior,
                    onCarregarProximoMes = onCarregarProximoMes
                )
            }

            EfeitoRolagemSolicitada(
                listState = listState,
                rolagem = rolagemSolicitada,
                listaPronta = mostrarResumo && !uiState.isLoading
            ) { data ->
                if (uiState.visualizacaoCalendario) {
                    val posicao = uiState.mesesCarregados.indexOf(YearMonth.from(data))
                    if (posicao < 0) -1 else itensAntesDosDias + posicao
                } else {
                    // Lista em ordem decrescente: o primeiro dia que não é posterior a [data].
                    val posicao = registrosFiltrados.indexOfFirst { !it.data.isAfter(data) }
                    if (posicao < 0) -1 else itensAntesDosDias + posicao
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (mostrarResumo) {
                    item {
                        ResumoMes(
                            resumoPeriodo = uiState.resumoPeriodo,
                            saldoInicialPeriodo = uiState.saldoInicialPeriodo,
                            saldoAcumuladoTotal = uiState.saldoAcumuladoTotal,
                            isPeriodoFuturo = uiState.mesRhVisivel.isFuturo,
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

                    uiState.visualizacaoCalendario ->
                        itensCalendarioContinuo(uiState, onDateClick = onNavigateToDay)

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
}
