// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HistoryScreen(
    onNavigateToHistoricoCiclos: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit = {},
    onEditarFeriado: (Long) -> Unit = {},
    onEditarAusencia: (Long) -> Unit = {},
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
                        try {
                            compartilharCsv(
                                context = context,
                                evento = evento,
                                assunto = context.getString(
                                    R.string.historico_assunto_relatorio,
                                    viewModel.uiState.value.periodoResumoVisivel.descricaoFormatada(context.resources)
                                ),
                                onErro = { texto -> launch { snackbarHostState.showSnackbar(texto) } }
                            )
                        } finally {
                            // Mesmo se o compartilhamento falhar, o CSV pendente não pode ficar no estado.
                            viewModel.limparCsvExportado()
                        }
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
        onNavigateToHistoricoCiclos = onNavigateToHistoricoCiclos,
        onNavigateToDay = onNavigateToDay,
        onEditarFeriado = onEditarFeriado,
        onEditarAusencia = onEditarAusencia,
        onNovaAusencia = { onNovaAusenciaComData(it.toString()) },
        onNovoFeriado = { onNovoFeriadoComData(it.toString()) },
        onNavigateToGraficos = onNavigateToGraficos,
        onIrParaHoje = viewModel::irParaHoje,
        onIrParaDia = viewModel::irParaDia,
        onDefinirDiaVisivel = viewModel::definirDiaVisivel,
        onCarregarMesAnterior = viewModel::carregarMesAnterior,
        onCarregarProximoMes = viewModel::carregarProximoMes,
        onFiltroSelecionado = viewModel::alterarFiltro,
        onAbrirDia = viewModel::abrirDia,
        onFecharDia = viewModel::fecharDia,
        onSaveResumoPeriodoItems = viewModel::salvarResumoPeriodoConfiguracao,
        onToggleVisualizacao = viewModel::toggleVisualizacao,
        onLimparFiltros = viewModel::limparFiltros,
        onExportar = viewModel::exportarParaCsv,
        onImportarFeriados = viewModel::abrirDialogoImportacao,
        onConfirmarImportacao = viewModel::importarFeriadosNacionais,
        onFecharDialogoImportacao = viewModel::fecharDialogoImportacao,
        onAlternarFeriado = viewModel::alternarFeriadoAtivo,
        onCarregarMais = viewModel::carregarMaisComFiltro,
        onTentarDeNovo = viewModel::tentarDeNovo,
        onTentarResumoDeNovo = viewModel::tentarResumoDeNovo,
        onDefinirResumoCiclo = viewModel::definirResumoCiclo,
        onDismissDragTip = viewModel::dispensarDicaArrastarResumo,
        rolagemSolicitada = rolagem,
        snackbarHostState = snackbarHostState
    )
}

@Composable
fun HistoryContent(
    uiState: HistoryUiState,
    onNavigateToHistoricoCiclos: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit,
    onEditarFeriado: (Long) -> Unit,
    onEditarAusencia: (Long) -> Unit,
    onNovaAusencia: (LocalDate) -> Unit,
    onNovoFeriado: (LocalDate) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onIrParaHoje: () -> Unit,
    onDefinirDiaVisivel: (LocalDate) -> Unit,
    onCarregarMesAnterior: () -> Unit,
    onCarregarProximoMes: () -> Unit,
    onFiltroSelecionado: (FiltroHistorico) -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    onFecharDia: () -> Unit,
    onSaveResumoPeriodoItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onToggleVisualizacao: () -> Unit,
    onLimparFiltros: () -> Unit,
    onExportar: () -> Unit,
    onDismissDragTip: () -> Unit,
    modifier: Modifier = Modifier,
    onImportarFeriados: () -> Unit = {},
    onConfirmarImportacao: () -> Unit = {},
    onFecharDialogoImportacao: () -> Unit = {},
    onAlternarFeriado: (Feriado) -> Unit = {},
    onCarregarMais: () -> Unit = {},
    onTentarDeNovo: () -> Unit = {},
    onTentarResumoDeNovo: () -> Unit = {},
    onDefinirResumoCiclo: (ciclo: Boolean) -> Unit = {},
    /** Salta para o período anterior/seguinte (setas do cartão de resumo). */
    onIrParaDia: (LocalDate) -> Unit = {},
    rolagemSolicitada: RolagemSolicitada? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    /** Abre a folha de detalhes do resumo já na composição (capturas de tela). */
    detalhesResumoIniciais: Boolean = false,
    /** Começa com o rodapé "Carregar mais" da lista filtrada à vista (capturas de tela). */
    filtroEsgotadoInicial: Boolean = false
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
        onNavigateToHistoricoCiclos = onNavigateToHistoricoCiclos,
        onNavigateToDay = onNavigateToDay,
        onEditarFeriado = onEditarFeriado,
        onEditarAusencia = onEditarAusencia,
        onNovaAusencia = onNovaAusencia,
        onNovoFeriado = onNovoFeriado,
        onNavigateToGraficos = onNavigateToGraficos,
        onIrParaHoje = onIrParaHoje,
        onDefinirDiaVisivel = onDefinirDiaVisivel,
        onCarregarMesAnterior = onCarregarMesAnterior,
        onCarregarProximoMes = onCarregarProximoMes,
        onFiltroSelecionado = onFiltroSelecionado,
        onAbrirDia = onAbrirDia,
        onFecharDia = onFecharDia,
        onSaveResumoPeriodoItems = onSaveResumoPeriodoItems,
        onToggleVisualizacao = onToggleVisualizacao,
        onLimparFiltros = onLimparFiltros,
        onExportar = onExportar,
        onDismissDragTip = onDismissDragTip,
        onImportarFeriados = onImportarFeriados,
        onConfirmarImportacao = onConfirmarImportacao,
        onFecharDialogoImportacao = onFecharDialogoImportacao,
        onAlternarFeriado = onAlternarFeriado,
        onCarregarMais = onCarregarMais,
        onTentarDeNovo = onTentarDeNovo,
        onTentarResumoDeNovo = onTentarResumoDeNovo,
        onDefinirResumoCiclo = onDefinirResumoCiclo,
        onIrParaDia = onIrParaDia,
        modifier = modifier,
        rolagemSolicitada = rolagemSolicitada,
        snackbarHostState = snackbarHostState,
        detalhesResumoIniciais = detalhesResumoIniciais,
        filtroEsgotadoInicial = filtroEsgotadoInicial
    )
}

@Composable
private fun HistoryContentEfetivo(
    uiState: HistoryUiState,
    listaForcada: Boolean,
    onNavigateToHistoricoCiclos: () -> Unit,
    onNavigateToDay: (LocalDate) -> Unit,
    onEditarFeriado: (Long) -> Unit,
    onEditarAusencia: (Long) -> Unit,
    onNovaAusencia: (LocalDate) -> Unit,
    onNovoFeriado: (LocalDate) -> Unit,
    onNavigateToGraficos: () -> Unit,
    onIrParaHoje: () -> Unit,
    onDefinirDiaVisivel: (LocalDate) -> Unit,
    onCarregarMesAnterior: () -> Unit,
    onCarregarProximoMes: () -> Unit,
    onFiltroSelecionado: (FiltroHistorico) -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    onFecharDia: () -> Unit,
    onSaveResumoPeriodoItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onToggleVisualizacao: () -> Unit,
    onLimparFiltros: () -> Unit,
    onExportar: () -> Unit,
    onDismissDragTip: () -> Unit,
    onImportarFeriados: () -> Unit,
    onConfirmarImportacao: () -> Unit,
    onFecharDialogoImportacao: () -> Unit,
    onAlternarFeriado: (Feriado) -> Unit,
    onCarregarMais: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onTentarResumoDeNovo: () -> Unit,
    onDefinirResumoCiclo: (ciclo: Boolean) -> Unit,
    onIrParaDia: (LocalDate) -> Unit,
    modifier: Modifier,
    rolagemSolicitada: RolagemSolicitada?,
    snackbarHostState: SnackbarHostState,
    detalhesResumoIniciais: Boolean,
    filtroEsgotadoInicial: Boolean
) {
    val recursos = LocalContext.current.resources
    var showHistoryFilters by rememberSaveable { mutableStateOf(false) }
    var mostrarLegenda by rememberSaveable { mutableStateOf(false) }
    var detalhesResumoAbertos by rememberSaveable { mutableStateOf(detalhesResumoIniciais) }
    // A rolagem filtrada desistiu (limite de cargas sem novidade); volta a falso ao mudar o filtro ou
    // a cada "Carregar mais".
    var filtroEsgotado by remember(uiState.filtrosAtivos, uiState.geracaoCarregarMais) {
        mutableStateOf(filtroEsgotadoInicial)
    }

    val registrosFiltrados = remember(
        uiState.diasHistorico,
        uiState.filtrosAtivos
    ) {
        uiState.registrosFiltrados
    }

    // Um índice por data para toda a janela: os blocos de mês não refazem a busca a cada recomposição.
    val diasPorData = remember(uiState.diasHistorico) { uiState.diasHistorico.associateBy { it.data } }

    val quantidadeResultadosFiltrados = remember(registrosFiltrados) {
        registrosFiltrados.size
    }

    val listState = rememberLazyListState()

    val resumoEmDia = uiState.resumoEmDia
    val filterOptions = remember(uiState.resumoPeriodo, uiState.filtrosAtivos, resumoEmDia) {
        buildHistoryFilterOptions(uiState.resumoPeriodo, uiState.filtrosAtivos, comContagem = resumoEmDia)
    }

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
            intervaloMesRh = uiState.periodoResumoVisivel.rotuloIntervalo(recursos),
            nomePeriodo = uiState.nomeDoPeriodoEmFrase(recursos),
        )
    }

    if (detalhesResumoAbertos) {
        HistoryResumoDetalhesFolha(
            uiState = uiState,
            onSaveItems = onSaveResumoPeriodoItems,
            onNavigateToGraficos = onNavigateToGraficos,
            onDismissDragTip = onDismissDragTip,
            onTentarResumoDeNovo = onTentarResumoDeNovo,
            onFechar = { detalhesResumoAbertos = false }
        )
    }

    HistoryImportacaoFeriadosHost(uiState, onConfirmarImportacao, onFecharDialogoImportacao)

    HistoryPainelDiaHost(
        uiState = uiState,
        onFechar = onFecharDia,
        onNavigateToDay = onNavigateToDay,
        onEditarFeriado = onEditarFeriado,
        onEditarAusencia = onEditarAusencia
    )

    if (mostrarLegenda) HistoryLegendaSheet(onDismiss = { mostrarLegenda = false })

    // Fora do telefone há largura para "Hoje" e Calendário/Lista como ícones na barra.
    val atalhosNaBarra = !LocalAdaptiveInfo.current.isCompactWidth
    ThemedScaffold(
        showAdBanner = true,
        topBar = {
            HistoryBarraSuperior(
                uiState = uiState,
                onAbrirFiltros = { showHistoryFilters = true },
                mostrarFiltro = !uiState.semEmprego && (uiState.erroCarga == null || uiState.hasRegistros),
                atalhos = if (atalhosNaBarra) {
                    AtalhosBarraHistory(uiState.visualizacaoCalendario, listaForcada, onIrParaHoje, onToggleVisualizacao)
                } else {
                    null
                },
                overflowActions = acoesMenuHistory(
                    res = recursos,
                    visualizacaoCalendario = uiState.visualizacaoCalendario,
                    listaForcada = listaForcada,
                    hasRegistros = uiState.hasRegistros,
                    isExporting = uiState.isExporting,
                    onToggleVisualizacao = onToggleVisualizacao,
                    onIrParaHoje = onIrParaHoje,
                    onImportarFeriados = onImportarFeriados,
                    onExportar = onExportar,
                    onNavigateToGraficos = onNavigateToGraficos,
                    incluirAtalhos = !atalhosNaBarra,
                    onLegenda = { mostrarLegenda = true },
                    onHistoricoCiclos = onNavigateToHistoricoCiclos
                )
            )
        },
        floatingActionButton = {
            // Sem emprego ou com erro de carga não há onde lançar ausência/feriado: só a ação do estado.
            if (!uiState.semEmprego && (uiState.erroCarga == null || uiState.hasRegistros)) {
                HistoryFab { opcao ->
                    when (opcao) {
                        OpcaoFabHistory.NOVA_AUSENCIA -> onNovaAusencia(LocalDate.now())
                        OpcaoFabHistory.NOVO_FERIADO -> onNovoFeriado(LocalDate.now())
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        when {
            uiState.semEmprego -> HistoryEstadoSemEmprego(Modifier.padding(paddingValues))
            uiState.erroCarga != null && !uiState.hasRegistros -> HistoryEstadoErro(
                mensagem = uiState.erroCarga,
                onTentarDeNovo = onTentarDeNovo,
                modifier = Modifier.padding(paddingValues)
            )
            else -> HistoryCorpo(
                uiState = uiState,
                registrosFiltrados = registrosFiltrados,
                diasPorData = diasPorData,
                quantidadeResultadosFiltrados = quantidadeResultadosFiltrados,
                listState = listState,
                rolagemSolicitada = rolagemSolicitada,
                filtroEsgotado = filtroEsgotado,
                onFiltroEsgotado = { filtroEsgotado = true },
                onAbrirDetalhes = { detalhesResumoAbertos = true },
                onLimparFiltros = onLimparFiltros,
                onDefinirDiaVisivel = onDefinirDiaVisivel,
                onCarregarMesAnterior = onCarregarMesAnterior,
                onCarregarProximoMes = onCarregarProximoMes,
                onCarregarMais = onCarregarMais,
                onTentarDeNovo = onTentarDeNovo,
                onTentarResumoDeNovo = onTentarResumoDeNovo,
                onDefinirResumoCiclo = onDefinirResumoCiclo,
                onIrParaDia = onIrParaDia,
                onAbrirDia = onAbrirDia,
                onAlternarFeriado = onAlternarFeriado,
                onEditarFeriado = onEditarFeriado,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}
