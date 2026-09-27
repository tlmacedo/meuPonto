// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/calendario/CalendarioScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.calendario

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.components.CalendarLegend
import br.com.tlmacedo.meuponto.presentation.components.CalendarView
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.screen.history.FiltroHistorico
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components.ImportarFeriadosDialog
import br.com.tlmacedo.meuponto.util.DateFormatters
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.LocalDate

/**
 * Traduz as camadas selecionadas na tela unificada de Calendário para o
 * conjunto de [FiltroHistorico] que o [CalendarView] já sabe interpretar.
 */
private fun Set<CamadaCalendario>.paraFiltrosHistorico(): Set<FiltroHistorico> {
    if (contains(CamadaCalendario.TODOS)) return emptySet()
    val filtros = mutableSetOf<FiltroHistorico>()
    if (contains(CamadaCalendario.DIAS_LETIVOS)) filtros += FiltroHistorico.UTEIS
    if (contains(CamadaCalendario.FERIADOS)) filtros += FiltroHistorico.FERIADOS
    // "Ausências" mostra todo tipo de ausência, sem discriminar subtipo (spec)
    if (contains(CamadaCalendario.AUSENCIAS)) filtros += FiltroHistorico.QUALQUER_AUSENCIA
    return filtros
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDia: (LocalDate) -> Unit,
    onNovoFeriado: (LocalDate) -> Unit,
    onNovaAusencia: (LocalDate) -> Unit,
    onEditarFeriado: (Long) -> Unit,
    onEditarAusencia: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarioViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showFabMenu by remember { mutableStateOf(false) }
    var diaComEscolha by remember { mutableStateOf<LocalDate?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.mensagem) {
        uiState.mensagem?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparMensagem()
        }
    }

    if (uiState.mostrarDialogoImportacao || uiState.importacaoEmAndamento) {
        ImportarFeriadosDialog(
            isLoading = uiState.importacaoEmAndamento,
            onConfirmar = viewModel::importarFeriadosNacionais,
            onDismiss = viewModel::fecharDialogoImportacao
        )
    }

    val itensDoDia: (LocalDate) -> Pair<Feriado?, List<Ausencia>> = { data ->
        // Só feriados ativos contam no toque da grade (inativos não aparecem nela)
        val feriado = uiState.feriados.firstOrNull { it.ativo && it.getDataParaAno(data.year) == data }
        val ausenciasDoDia = uiState.ausencias.filter { data in it.dataInicio..it.dataFim }
        feriado to ausenciasDoDia
    }

    fun aoTocarNoDia(data: LocalDate) {
        val (feriado, ausenciasDoDia) = itensDoDia(data)
        val totalItens = (if (feriado != null) 1 else 0) + ausenciasDoDia.size
        when {
            totalItens == 0 -> onNavigateToDia(data)
            totalItens == 1 && feriado != null -> onEditarFeriado(feriado.id)
            totalItens == 1 -> onEditarAusencia(ausenciasDoDia.first().id)
            else -> diaComEscolha = data
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Calendário") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::abrirDialogoImportacao) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = "Importar feriados"
                        )
                    }
                    IconButton(onClick = { viewModel.alternarVisualizacao() }) {
                        Icon(
                            if (uiState.visualizacaoLista) Icons.Default.ViewModule else Icons.AutoMirrored.Filled.List,
                            contentDescription = if (uiState.visualizacaoLista) "Ver Calendário" else "Ver Lista"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = {
                        when {
                            uiState.camadasAtivas.contains(CamadaCalendario.FERIADOS) && uiState.fabCriaDiretamente ->
                                onNovoFeriado(LocalDate.now())
                            uiState.camadasAtivas.contains(CamadaCalendario.AUSENCIAS) && uiState.fabCriaDiretamente ->
                                onNovaAusencia(LocalDate.now())
                            else -> showFabMenu = true
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar")
                }
                DropdownMenu(expanded = showFabMenu, onDismissRequest = { showFabMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Novo Feriado") },
                        onClick = { showFabMenu = false; onNovoFeriado(LocalDate.now()) }
                    )
                    DropdownMenuItem(
                        text = { Text("Nova Ausência") },
                        onClick = { showFabMenu = false; onNovaAusencia(LocalDate.now()) }
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            AppFilterChipFlow(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                CamadaCalendario.entries.forEach { camada ->
                    AppFilterChip(
                        selected = camada in uiState.camadasAtivas,
                        label = camada.label,
                        onClick = { viewModel.alternarCamada(camada) }
                    )
                }
            }

            if (uiState.visualizacaoLista) {
                CalendarioModoLista(
                    uiState = uiState,
                    onEditarFeriado = onEditarFeriado,
                    onEditarAusencia = onEditarAusencia,
                    onToggleFeriadoAtivo = viewModel::toggleFeriadoAtivo
                )
            } else {
                CalendarioModoGrade(
                    uiState = uiState,
                    onCarregarMesAnterior = viewModel::carregarMesAnterior,
                    onCarregarProximoMes = viewModel::carregarProximoMes,
                    onDateClick = ::aoTocarNoDia
                )
            }
        }

        diaComEscolha?.let { data ->
            val (feriado, ausenciasDoDia) = itensDoDia(data)
            val itens = buildList {
                feriado?.let { add("Feriado: ${it.nome}" to { onEditarFeriado(it.id) }) }
                ausenciasDoDia.forEach { ausencia ->
                    add("${ausencia.tipoDescricao}: ${ausencia.formatarPeriodo()}" to { onEditarAusencia(ausencia.id) })
                }
            }
            ModalBottomSheet(
                onDismissRequest = { diaComEscolha = null },
                sheetState = rememberModalBottomSheetState()
            ) {
                Column {
                    itens.forEach { (label, onClick) ->
                        Text(
                            text = label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    diaComEscolha = null
                                    onClick()
                                }
                                .padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarioModoGrade(
    uiState: CalendarioUiState,
    onCarregarMesAnterior: () -> Unit,
    onCarregarProximoMes: () -> Unit,
    onDateClick: (LocalDate) -> Unit
) {
    val listState = rememberLazyListState()
    val carregarProximoMesAtual by rememberUpdatedState(onCarregarProximoMes)
    val noTopo by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    /*
     * Meses vão do mais antigo (topo) ao mais recente/futuro (fundo), igual ao
     * calendário do Histórico. Por isso os gatilhos de paginação são invertidos
     * em relação à ordem: chegar perto do fim da lista carrega meses seguintes
     * (lê apenas estado "vivo" do LazyListState — total de itens e último índice
     * visível — sem capturar o uiState da primeira composição), e chegar ao topo
     * carrega meses anteriores.
     */
    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val ultimoVisivel = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            total to (total > 0 && ultimoVisivel >= total - 2)
        }
            .distinctUntilChanged()
            .collect { (_, pertoDoFim) -> if (pertoDoFim) carregarProximoMesAtual() }
    }
    LaunchedEffect(noTopo) { if (noTopo) onCarregarMesAnterior() }

    val filtros = uiState.camadasAtivas.paraFiltrosHistorico()
    val mesFormatter = remember { DateFormatters.MES_ANO }

    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
        itemsIndexed(uiState.mesesCarregados, key = { _, mes -> mes.toString() }) { _, mes ->
            Text(
                text = mes.atDay(1).format(mesFormatter).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            CalendarView(
                yearMonth = mes,
                diasHistorico = uiState.diasHistorico,
                filtrosAtivos = filtros,
                showLegend = false,
                mostrarTipoFeriado = true,
                onDateClick = onDateClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(24.dp))
        }

        item {
            Spacer(Modifier.height(16.dp))
            CalendarLegend(mostrarTipoFeriado = true)
        }
    }
}
