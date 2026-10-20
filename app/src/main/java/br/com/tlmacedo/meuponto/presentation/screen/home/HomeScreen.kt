// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.runtime.State
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PunchClock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.SincronizacaoStatus
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.MotionSpecs
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction
import br.com.tlmacedo.meuponto.presentation.components.rememberAnimacoesDesligadas
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.screen.camera.CameraCaptureScreen
import br.com.tlmacedo.meuponto.presentation.screen.home.search.HomeDaySearchViewModel
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.findActivity
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.screen.ferias.documentos.TextosDocumentosFerias
import br.com.tlmacedo.meuponto.util.foto.DocumentScannerWrapper
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

// CHM-20260808-DEC2531B: carrossel de dias da Home (HorizontalPager). Epoch fixo bem no passado
// e uma janela grande de páginas cobrem qualquer data plausível (~370 anos), evitando índices
// negativos na conversão dia<->página sem precisar de um pager "infinito" (Int.MAX_VALUE).
private val HOME_PAGER_EPOCH: LocalDate = LocalDate.of(2000, 1, 1)

// Espaçamento entre os cards da Home (TopBar -> card de data -> resumo -> demais cards).
// Próprio da Home — não usa o AdaptiveInfo.cardSpacing compartilhado com outras telas
// (Configurações, Backup etc.) porque aqui o pedido foi por um respiro bem mais compacto.
internal val HomeCardSpacing = 8.dp

// Espaçamento específico do card de data: TopBar -> card de data -> resumo. Menor que o
// HomeCardSpacing e aplicado simetricamente (mesmo valor para cima e para baixo do card),
// vindo de uma única fonte para não somar paddings diferentes de cada lado.
internal val HomeDateCardSpacing = 0.dp

/** Relógio de 1 segundo alinhado à virada do segundo; devolve State para só recompor quem lê. */
@Composable
internal fun rememberHoraAtualSegundoASegundo(): State<LocalTime> =
    produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(1_000 - (System.currentTimeMillis() % 1_000))
        }
    }

/**
 * Tela principal do aplicativo Meu Ponto.
 * Padronizada com separação entre Screen (Estado/Efeitos) e Content (Stateless UI).
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 12.1.0 - Refatoração Screen/Content e Integração OCR
 */

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    dataSelecionadaInicial: String? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onNavigateToHistorico: () -> Unit = {},
    onNavigateToConfiguracoes: () -> Unit = {},
    onNavigateToEditarPonto: (Long) -> Unit = {},
    onNavigateToNovoEmprego: () -> Unit = {},
    onNavigateToEditarEmprego: (Long) -> Unit = {},
    onNavigateToEditarJornada: (Long) -> Unit = {},
    onNavigateToHistoricoCiclos: () -> Unit = {},
    onNavigateToGraficos: (String) -> Unit = {},
    onNavigateToFotoVisualizacao: (Long) -> Unit = {},
    onNavigateToEditorImagemAusencia: (Long) -> Unit = {},
    onNavigateToEditarAusencia: (Long) -> Unit = {},
    onNavigateToFerias: (Long) -> Unit = {},
    onNavigateToNovaAusencia: (String) -> Unit = {},
    onNavigateToNovoFeriado: (String) -> Unit = {},
    onNavigateToEditarFeriado: (Long) -> Unit = {},
    onNavigateToPendencias: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val searchViewModel: HomeDaySearchViewModel = hiltViewModel()
    var fabMenuExpandido by rememberSaveable { mutableStateOf(false) }
    var exibirFabRegistroCompacto by rememberSaveable { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchActive by searchViewModel.searchActive.collectAsStateWithLifecycle()
    val searchQuery by searchViewModel.query.collectAsStateWithLifecycle()
    val searchContentState by searchViewModel.contentState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // ── Duplo toque no botão Voltar para sair ──────────────────────────────
    var backPressedOnce by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = searchActive) {
        fabMenuExpandido = false
        searchViewModel.closeSearch()
    }
    // CHM-20260808-DEC2531B: na Home, se o dia exibido não for hoje, o botão/gesto de voltar
    // volta para o dia atual em vez de sair da tela — só aqui, as demais telas mantêm o
    // comportamento padrão de navegação (onBack/back stack inalterados).
    BackHandler(enabled = !searchActive && !uiState.isHoje) {
        Timber.i(
            "evento=home_voltar_dia_atual func=BackHandler dataAnterior=%s",
            uiState.dataSelecionada
        )
        viewModel.onAction(HomeAction.IrParaHoje)
    }
    BackHandler(enabled = onBack == null && !searchActive && uiState.isHoje) {
        if (backPressedOnce) {
            context.findActivity()?.finish()
        } else {
            backPressedOnce = true
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Toque em voltar novamente para fechar o app")
            }
        }
    }
    LaunchedEffect(backPressedOnce) {
        if (backPressedOnce) {
            kotlinx.coroutines.delay(2_000)
            backPressedOnce = false
        }
    }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val scanResult =
                com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult.fromActivityResultIntent(
                    result.data
                )
            scanResult?.pages?.firstOrNull()?.imageUri?.let { uri ->
                viewModel.onAction(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.CAMERA))
            }
        }
    }

    val docScanner = remember { DocumentScannerWrapper(context) }

    // ══════════════════════════════════════════════════════════════════════
    // EFEITOS E EVENTOS
    // ══════════════════════════════════════════════════════════════════════

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner.lifecycle) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.onAction(HomeAction.RecarregarConfiguracaoEmprego)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is HomeUiEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(event.mensagem)
                }

                is HomeUiEvent.MostrarErro -> {
                    viewModel.onAction(HomeAction.SetErroInline(event.mensagem))
                }

                is HomeUiEvent.NavegarParaHistorico -> onNavigateToHistorico()
                is HomeUiEvent.NavegarParaConfiguracoes -> onNavigateToConfiguracoes()
                is HomeUiEvent.NavegarParaBackup -> onNavigateToBackup()
                is HomeUiEvent.NavegarParaEditarPonto -> onNavigateToEditarPonto(event.pontoId)
                is HomeUiEvent.EmpregoTrocado -> snackbarHostState.showSnackbar("Emprego ativo atualizado para: ${event.nomeEmprego}")
                is HomeUiEvent.NavegarParaNovoEmprego -> onNavigateToNovoEmprego()
                is HomeUiEvent.NavegarParaEditarEmprego -> onNavigateToEditarEmprego(event.empregoId)
                is HomeUiEvent.NavegarParaHistoricoCiclos -> onNavigateToHistoricoCiclos()
                is HomeUiEvent.NavegarParaGraficos -> onNavigateToGraficos(event.data)
                is HomeUiEvent.NavegarParaEditarJornada -> onNavigateToEditarJornada(event.empregoId)
                is HomeUiEvent.NavegarParaEditorImagemPonto -> onNavigateToFotoVisualizacao(event.pontoId)
                is HomeUiEvent.NavegarParaEditorImagemAusencia -> onNavigateToEditorImagemAusencia(
                    event.ausenciaId
                )

                is HomeUiEvent.NavegarParaFerias -> onNavigateToFerias(event.empregoId)
                is HomeUiEvent.NavegarParaEditarAusencia -> onNavigateToEditarAusencia(event.ausenciaId)
                is HomeUiEvent.NavegarParaNovaAusencia -> onNavigateToNovaAusencia(event.data)
                is HomeUiEvent.NavegarParaNovoFeriado -> onNavigateToNovoFeriado(event.data)
                is HomeUiEvent.NavegarParaEditarFeriado -> onNavigateToEditarFeriado(event.feriadoId)

                is HomeUiEvent.SolicitarPermissaoLocalizacao -> {
                    context.findActivity()?.let { activity ->
                        ActivityCompat.requestPermissions(
                            activity,
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ),
                            1001
                        )
                    }
                }

                is HomeUiEvent.SolicitarReview -> {
                    val manager = ReviewManagerFactory.create(context)
                    manager.requestReviewFlow().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            context.findActivity()?.let { activity ->
                                manager.launchReviewFlow(activity, task.result)
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(dataSelecionadaInicial) {
        if (dataSelecionadaInicial != null) {
            viewModel.onAction(HomeAction.SelecionarData(LocalDate.parse(dataSelecionadaInicial)))
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // UI COMPOSITION
    // ══════════════════════════════════════════════════════════════════════

    if (uiState.showCameraCapture) {
        CameraCaptureScreen(
            onImageCaptured = { uri ->
                viewModel.onAction(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.CAMERA))
                viewModel.onAction(HomeAction.FecharCameraCapture)
            },
            onBack = { viewModel.onAction(HomeAction.FecharCameraCapture) }
        )
    } else {
        HomeDialogs(
            uiState = uiState,
            onAction = viewModel::onAction,
            scannerLauncher = scannerLauncher,
            docScanner = docScanner
        )

        if (uiState.deveExibirPopupInconsistencia) {
            InconsistenciaBottomSheet(
                pendencia = uiState.inconsistenciaHoje!!,
                onDismiss = { viewModel.dismissarPopupInconsistencia() },
                onVerPendencias = {
                    viewModel.dismissarPopupInconsistencia()
                    onNavigateToPendencias()
                }
            )
        }

        // Painel: até 1200dp, então não estreita o telefone (a MainActivity já limita a 840dp).
        TelaAdaptativa(
            tipo = TipoConteudo.Painel,
            showAdBanner = true,
            floatingActionButton = {
                if (!searchActive) {
                    val fabDesligado = rememberAnimacoesDesligadas()
                    val fabRotacao by animateFloatAsState(
                        targetValue = if (fabMenuExpandido) 45f else 0f,
                        animationSpec = MotionSpecs.respeitando(fabDesligado, tween(durationMillis = 300)),
                        label = "fab_rotation"
                    )

                    if (fabMenuExpandido) {
                        BackHandler { fabMenuExpandido = false }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedVisibility(
                            visible = exibirFabRegistroCompacto &&
                                    uiState.podeRegistrarPonto &&
                                    !fabMenuExpandido,
                            // FAB compacto: fade + escala (spring rápido); sem movimento com "Remover animações"
                            enter = if (fabDesligado) EnterTransition.None else
                                fadeIn(MotionSpecs.rapido()) + scaleIn(MotionSpecs.rapido(), initialScale = 0.8f),
                            exit = if (fabDesligado) ExitTransition.None else
                                fadeOut(MotionSpecs.rapido()) + scaleOut(MotionSpecs.rapido(), targetScale = 0.8f)
                        ) {
                            SmallFloatingActionButton(
                                onClick = { viewModel.onAction(HomeAction.RegistrarPontoAgora) },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = FloatingActionButtonDefaults.smallShape,
                                elevation = FloatingActionButtonDefaults.elevation(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PunchClock,
                                    contentDescription = "Registrar ponto"
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = fabMenuExpandido,
                            // Speed dial (anterior à Onda): mesmos tweens, sem movimento com "Remover animações"
                            enter = if (fabDesligado) EnterTransition.None else
                                fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 },
                            exit = if (fabDesligado) ExitTransition.None else
                                fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SpeedDialItem(
                                    label = "Registrar ausência",
                                    icon = Icons.Default.NoteAlt,
                                    onClick = {
                                        fabMenuExpandido = false
                                        viewModel.onAction(HomeAction.AdicionarAusencia)
                                    }
                                )
                                SpeedDialItem(
                                    label = "Registrar feriado",
                                    icon = Icons.Default.Event,
                                    onClick = {
                                        fabMenuExpandido = false
                                        viewModel.onAction(HomeAction.AdicionarFeriado)
                                    }
                                )
                                SpeedDialItem(
                                    label = "Ajuste de saldo",
                                    icon = Icons.Default.SwapVert,
                                    onClick = {
                                        fabMenuExpandido = false
                                        viewModel.onAction(HomeAction.AbrirNovoAjusteSaldo)
                                    }
                                )
                            }
                        }

                        FloatingActionButton(
                            onClick = { fabMenuExpandido = !fabMenuExpandido },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = FloatingActionButtonDefaults.shape,
                            elevation = FloatingActionButtonDefaults.elevation()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = if (fabMenuExpandido) "Fechar menu" else "Adicionar",
                                modifier = Modifier.graphicsLayer { rotationZ = fabRotacao }
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
            topBar = {
                if (searchActive) {
                    HomeDaySearchTopBar(
                        query = searchQuery,
                        onQueryChange = searchViewModel::updateQuery,
                        onClose = searchViewModel::closeSearch
                    )
                } else {
                    // Resolver cores composable antes de montar a lista overflowActions
                    val syncPrimary = MaterialTheme.colorScheme.primary
                    val syncError = MaterialTheme.colorScheme.error
                    val syncVariant = MaterialTheme.colorScheme.onSurfaceVariant
                    val syncWarning = warningColor()
                    val (syncIcon, syncTint, syncDesc) = when (uiState.sincronizacaoStatus) {
                        is SincronizacaoStatus.Sincronizado -> Triple(
                            Icons.Outlined.CloudDone,
                            syncPrimary,
                            "Sincronizado"
                        )

                        is SincronizacaoStatus.Pendente -> Triple(
                            Icons.Outlined.CloudSync,
                            syncWarning,
                            "Sincronização pendente"
                        )

                        is SincronizacaoStatus.Erro -> Triple(
                            Icons.Outlined.CloudOff,
                            syncError,
                            "Erro de sincronização"
                        )

                        is SincronizacaoStatus.Desconhecido -> Triple(
                            Icons.Outlined.Cloud,
                            syncVariant,
                            "Status desconhecido"
                        )
                    }
                    MeuPontoTopBar(
                        title = "Meu Ponto",
                        subtitle = uiState.empregoAtivo?.apelido?.uppercase(),
                        logo = uiState.empregoAtivo?.logo,
                        showBackButton = onBack != null,
                        onBackClick = { onBack?.invoke() },
                        // ── Fixos: "Ir para hoje" e "Histórico" sempre visíveis ──────────
                        actions = {
                            IconButton(onClick = {
                                fabMenuExpandido = false
                                searchViewModel.openSearch()
                            }) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Pesquisar registros"
                                )
                            }
                            if (!uiState.isHoje) {
                                IconButton(onClick = { viewModel.onAction(HomeAction.IrParaHoje) }) {
                                    Icon(Icons.Default.Today, contentDescription = "Ir para hoje")
                                }
                            }
                            IconButton(onClick = { viewModel.onAction(HomeAction.NavegarParaHistorico) }) {
                                Icon(Icons.Default.History, contentDescription = "Histórico")
                            }
                        },
                        // ── Adaptativos: diretos quando há espaço, MoreVert quando apertado
                        overflowActions = listOf(
                            TopBarOverflowAction(
                                label = syncDesc,
                                icon = syncIcon,
                                tint = syncTint,
                                onClick = { viewModel.onAction(HomeAction.NavegarParaBackup) },
                            ),
                            // Acesso permanente ao Histórico de Ciclos do banco de horas:
                            // antes só era possível pelo link "Ver Histórico" dentro do card
                            // "Ciclo do Banco Encerrado", que só existe enquanto há pendência.
                            TopBarOverflowAction(
                                label = "Histórico de Ciclos",
                                icon = Icons.Default.EventRepeat,
                                onClick = { viewModel.onAction(HomeAction.NavegarParaHistoricoCiclos) },
                            ),
                            TopBarOverflowAction(
                                label = "Configurações",
                                icon = Icons.Default.Settings,
                                onClick = { viewModel.onAction(HomeAction.NavegarParaConfiguracoes) },
                            ),
                        ),
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (searchActive) {
                    HomeDaySearchContent(
                        query = searchQuery,
                        state = searchContentState,
                        onRetry = searchViewModel::retry,
                        onResultClick = { result ->
                            searchViewModel.closeSearch()
                            viewModel.onAction(
                                HomeAction.SelecionarDataEDestacarItem(
                                    data = result.data,
                                    itemKey = result.targetItemKey,
                                    pontoId = result.pontoId
                                )
                            )
                        },
                    )
                } else {
                    // CHM-20260808-DEC2531B: carrossel real de dias (HorizontalPager), só na Home.
                    // Cada página é um dia (epoch fixo + offset em dias). A página que coincide com
                    // uiState.dataSelecionada renderiza o HomeContent oficial (interativo); as
                    // páginas vizinhas mostram um preview leve (HomeDiaPreviewContent), sem disparar
                    // o carregamento pesado de carregarPontosDoDia()/carregarBancoHoras().
                    val uiStateAtual by rememberUpdatedState(uiState)
                    fun dataParaPagina(data: LocalDate): Int =
                        ChronoUnit.DAYS.between(HOME_PAGER_EPOCH, data).toInt()

                    fun paginaParaData(pagina: Int): LocalDate =
                        HOME_PAGER_EPOCH.plusDays(pagina.toLong())

                    // Entrada escalonada só no dia exibido ao abrir a Home: os dias trocados pelo
                    // pager (gesto ou salto) já chegam deslizando e não reanimam a lista.
                    var entradaPendente by rememberSaveable { mutableStateOf(true) }
                    val diaDaEntrada = remember { uiState.dataSelecionada }
                    LaunchedEffect(uiState.dataSelecionada) {
                        if (uiState.dataSelecionada != diaDaEntrada) entradaPendente = false
                    }

                    val pagerState = rememberPagerState(
                        initialPage = dataParaPagina(uiState.dataSelecionada)
                    ) { HOME_PAGER_PAGE_COUNT }

                    val animacoesDesligadas = rememberAnimacoesDesligadas()
                    // Id do salto programático (botão/calendário/busca) em andamento; 0 = nenhum.
                    // Enquanto != 0, o coletor de settledPage abaixo ignora as páginas por onde o salto
                    // passa, e o arrasto do pager fica desligado (userScrollEnabled) para que um toque
                    // nessa janela seja clique e não um gesto que pare o salto. Cada salto tem id
                    // próprio: o finally de um salto cancelado só limpa o estado se ainda for o dono,
                    // então não importa se o dispatcher retoma o salto antigo antes ou depois de
                    // iniciar o novo (elimina a dependência da ordem FIFO entre os dois).
                    val saltoProgramatico = remember { mutableIntStateOf(0) }
                    var ultimoIdSalto by remember { mutableIntStateOf(0) }

                    // Navegação disparada por botão/date picker/busca: leva o carrossel até o dia já
                    // oficialmente trocado. "Próximo"/"Anterior" (1 página) é instantâneo, como em
                    // master — o cabeçalho de data está dentro da página e um toque repetido precisa
                    // cair no "Próximo" da página nova, não em conteúdo em movimento. Saltos de 2+
                    // páginas animam (spring padrão; salto longo parte da vizinha do alvo para não
                    // varrer dezenas de páginas); com "Remover animações" tudo é instantâneo.
                    LaunchedEffect(uiState.dataSelecionada) {
                        val paginaAlvo = dataParaPagina(uiState.dataSelecionada)
                        // Também conta como fora do lugar a mesma página com deslocamento fracionário
                        // (salto cancelado no meio, ou PagerState restaurado no meio de um salto):
                        // sem isso o pager ficaria parado entre duas páginas até o usuário arrastar.
                        val foraDoLugar = pagerState.currentPage != paginaAlvo ||
                            pagerState.currentPageOffsetFraction != 0f
                        // Rolagem em curso sem salto nosso = arrasto do usuário: não interfere (quando
                        // assentar, o coletor abaixo confirma o dia). Salto nosso ainda vivo é substituído
                        // (o MutatorMutex do pager cancela o anterior).
                        val arrastoDoUsuario =
                            pagerState.isScrollInProgress && saltoProgramatico.intValue == 0
                        if (foraDoLugar && !arrastoDoUsuario) {
                            val idSalto = ++ultimoIdSalto
                            saltoProgramatico.intValue = idSalto
                            try {
                                val atual = pagerState.currentPage
                                if (deveAnimarSalto(atual, paginaAlvo, animacoesDesligadas)) {
                                    val partida = paginaDePartidaDoSalto(atual, paginaAlvo)
                                    if (partida != atual) pagerState.scrollToPage(partida)
                                    pagerState.animateScrollToPage(
                                        page = paginaAlvo,
                                        animationSpec = especTrocaDia(desligado = false)
                                    )
                                } else {
                                    // Δ ≤ 1 (inclui alinhar a própria página) ou animações desligadas
                                    pagerState.scrollToPage(paginaAlvo)
                                }
                            } finally {
                                // Sempre desliga ao terminar/cancelar, mas só se nenhum salto mais
                                // novo já tiver assumido: nunca vaza ligado nem apaga o do sucessor.
                                if (saltoProgramatico.intValue == idSalto) saltoProgramatico.intValue = 0
                            }
                        }
                    }

                    // Navegação disparada por swipe: quando o carrossel assenta em outra página,
                    // confirma a troca de dia (ou volta se estiver fora dos limites de navegação).
                    LaunchedEffect(pagerState) {
                        snapshotFlow { pagerState.settledPage }.collect { paginaAssentada ->
                            // Página intermediária de um salto programático: não é swipe, ignora.
                            // Quando o salto termina, o finally zera o id antes desta emissão (a
                            // notificação do snapshot é despachada depois), mas aí a página assentada
                            // já é a do dia selecionado e o if abaixo não faz nada. Dependência que
                            // resta da ordem do dispatcher: um salto cancelado por outro mais novo
                            // pode assentar numa página intermediária; o efeito novo é lançado na
                            // mesma composição, antes da notificação, e já religou o id ao emitir.
                            if (saltoProgramatico.intValue != 0) return@collect
                            val dataAlvo = paginaParaData(paginaAssentada)
                            val dataAtual = uiStateAtual.dataSelecionada
                            if (dataAlvo != dataAtual) {
                                val indoParaAnterior = dataAlvo.isBefore(dataAtual)
                                val podeNavegar = if (indoParaAnterior) {
                                    uiStateAtual.podeNavegarAnterior
                                } else {
                                    uiStateAtual.podeNavegarProximo
                                }
                                if (podeNavegar) {
                                    Timber.i(
                                        "evento=home_navegacao_swipe_pager func=onSettle dataAnterior=%s dataAlvo=%s",
                                        dataAtual,
                                        dataAlvo
                                    )
                                    viewModel.onAction(HomeAction.SelecionarData(dataAlvo))
                                } else {
                                    Timber.i(
                                        "evento=home_navegacao_swipe_pager_bloqueada func=onSettle dataAlvo=%s",
                                        dataAlvo
                                    )
                                    pagerState.animateScrollToPage(
                                        page = dataParaPagina(dataAtual),
                                        animationSpec = especTrocaDia(animacoesDesligadas)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        // Durante o salto programático o toque é clique, não arrasto (ver acima)
                        userScrollEnabled = saltoProgramatico.intValue == 0,
                        key = { it }
                    ) { pagina ->
                        val dataDaPagina = remember(pagina) { paginaParaData(pagina) }
                        if (dataDaPagina == uiState.dataSelecionada) {
                            if (uiState.isLoading && uiState.pontosHoje.isEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    CircularProgressIndicator()
                                }
                            } else {
                                HomeContent(
                                    uiState = uiState,
                                    onAction = viewModel::onAction,
                                    onNavigateToFotoVisualizacao = onNavigateToFotoVisualizacao,
                                    onRegistrarCompactoVisibilityChange = {
                                        exibirFabRegistroCompacto = it
                                    },
                                    // Comparação direta (e não só o flag) para o novo dia já
                                    // compor sem entrada no mesmo quadro em que a data muda.
                                    animarEntrada = entradaPendente &&
                                        uiState.dataSelecionada == diaDaEntrada,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    verificarDiaEspecialUseCase = viewModel.verificarDiaEspecialUseCase,
                                    ausenciaRepository = viewModel.ausenciaRepository,
                                    onNavigateToPendencias = onNavigateToPendencias
                                )
                            }
                        } else {
                            HomeDiaPreviewContent(
                                data = dataDaPagina,
                                carregarPreview = viewModel::carregarPreviaDia
                            )
                        }
                    }
                }

                // Scrim transparente: fecha o FAB menu ao tocar fora da área de ação
                if (fabMenuExpandido && !searchActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { fabMenuExpandido = false }
                            }
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeContent(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    onNavigateToFotoVisualizacao: (Long) -> Unit,
    onRegistrarCompactoVisibilityChange: (Boolean) -> Unit = {},
    animarEntrada: Boolean = false,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase?,
    ausenciaRepository: AusenciaRepository?,
    onNavigateToPendencias: () -> Unit,
) {
    val adaptive = LocalAdaptiveInfo.current
    // Em paisagem de telefone o resumo fixo ocuparia a tela inteira e esconderia a lista: aí ele rola junto.
    // Em dois painéis (tela larga) o resumo e o botão são sempre fixos (painel esquerdo).
    val resumoBotaoFixos = resumoEBotaoFixos(uiState.manterResumoBotaoRegistroFixos, adaptive)
    val listState = rememberLazyListState()
    val deveExibirFabRegistroCompacto by remember(
        resumoBotaoFixos,
        uiState.podeRegistrarPonto,
        listState
    ) {
        derivedStateOf {
            !resumoBotaoFixos &&
                    uiState.podeRegistrarPonto &&
                    (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 240)
        }
    }

    LaunchedEffect(deveExibirFabRegistroCompacto) {
        onRegistrarCompactoVisibilityChange(deveExibirFabRegistroCompacto)
    }
    uiState.ausenciaParaRemoverImagem?.let { ausencia ->
        ThemedAlertDialog(
            onDismissRequest = {
                onAction(HomeAction.CancelarRemocaoImagemAusencia)
            },
            title = {
                Text("Remover imagem do comprovante")
            },
            text = {
                Text("A imagem será removida desta ausência. Você pode anexar outra depois.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAction(HomeAction.ConfirmarRemocaoImagemAusencia(ausencia))
                    }
                ) {
                    Text("Remover imagem")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onAction(HomeAction.CancelarRemocaoImagemAusencia)
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    val possuiPontoAutoFilled = remember(uiState.pontosHoje) {
        uiState.pontosHoje.any { it.dataAutoFilled }
    }

    val inconsistencias = remember(uiState.inconsistenciasHome) {
        uiState.inconsistenciasHome
    }

    // Keys da LazyColumn, na mesma ordem/condições em que os itens são de fato emitidos
    // abaixo — usada só para localizar o índice do item a destacar após a busca.
    val itemKeysEmOrdem = remember(
        resumoBotaoFixos,
        uiState.feriasCountdown,
        uiState.feriadosDoDia,
        uiState.ausenciasDoDia,
        uiState.erro,
        inconsistencias,
        uiState.isFuturo,
        uiState.ajustesSaldoDoDia,
        uiState.pontosHoje,
        uiState.isLoading,
        uiState.intervalos,
        uiState.previsaoPontos
    ) {
        buildList {
            if (!resumoBotaoFixos) add("home_resumo_botao_rolavel")
            if (uiState.feriasCountdown != null) add("ferias_countdown")
            if (uiState.feriadosDoDia.isNotEmpty()) add("feriados")
            uiState.ausenciasDoDia.forEach { add("ausencia-${it.id}") }
            if (uiState.erro != null) add("erro_inline")
            if (inconsistencias.isNotEmpty() && !uiState.isFuturo) {
                inconsistencias.forEach { add("${it.first}_${it.second.inconsistencia.name}") }
            }
            if (uiState.ajustesSaldoDoDia.isNotEmpty()) add("eventos_saldo_dia")
            if (
                uiState.pontosHoje.isEmpty() &&
                uiState.ajustesSaldoDoDia.isEmpty() &&
                uiState.ausenciasDoDia.isEmpty() &&
                uiState.feriadosDoDia.isEmpty() &&
                !uiState.isLoading
            ) add("empty")
            uiState.intervalos.forEach { add("intervalo-${it.entrada.id}") }
            uiState.previsaoPontos?.proximosShifts?.forEach { add("previsao-${it.horaEntrada}") }
        }
    }

    val highlightedItemKey = rememberSearchTargetHighlight(uiState.itemKeyParaDestacar)

    LaunchedEffect(uiState.itemKeyParaDestacar, itemKeysEmOrdem) {
        val alvo = uiState.itemKeyParaDestacar ?: return@LaunchedEffect
        val index = itemKeysEmOrdem.indexOf(alvo)
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    LaunchedEffect(uiState.itemKeyParaDestacar) {
        if (uiState.itemKeyParaDestacar != null) {
            delay(2_200)
            onAction(HomeAction.LimparItemDestacado)
        }
    }

    uiState.ausenciaParaExcluir?.let { ausencia ->
        val rotuloExclusao = rotuloAcaoAusenciaHome(ausencia.tipo)

        ThemedAlertDialog(
            onDismissRequest = {
                onAction(HomeAction.CancelarExcluirAusencia)
            },
            title = {
                Text("Excluir $rotuloExclusao")
            },
            text = {
                if (ausencia.tipo == TipoAusencia.Ferias) {
                    // Férias: avisa quantos documentos anexados vão junto.
                    Text(TextosDocumentosFerias.confirmacaoExcluirFerias(uiState.documentosDaAusenciaParaExcluir))
                } else {
                    Text("Este registro de $rotuloExclusao será excluído permanentemente e não poderá ser recuperado.")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAction(HomeAction.ConfirmarExcluirAusencia(ausencia))
                    }
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onAction(HomeAction.CancelarExcluirAusencia)
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Área rolável: feriados, ausências e pontos
    val ultimoIntervaloAberto = remember(uiState.intervalos) {
        uiState.intervalos.lastOrNull { it.saida == null }
    }

    when (modoPainelHome(adaptive)) {
        ModoPainelHome.DoisPaineis -> HomeDoisPaineis(
            modifier = modifier,
            esquerda = {
                // O ThemedScaffold já aplica o padding lateral da tela: os painéis não o repetem.
                HomeCabecalhoData(
                    uiState = uiState,
                    onAction = onAction,
                    adaptive = adaptive,
                    possuiPontoAutoFilled = possuiPontoAutoFilled,
                    onNavigateToPendencias = onNavigateToPendencias,
                    paddingHorizontal = 0.dp
                )
                HomeResumoEAcaoFixa(
                    uiState = uiState,
                    onAction = onAction,
                    adaptive = adaptive,
                    animarEntrada = animarEntrada,
                    paddingHorizontal = 0.dp,
                    fixoPeloLayout = true
                )
            },
            direita = {
                // O estado vazio ("Nenhum registro para esta data") é um item da própria lista.
                Column(modifier = Modifier.fillMaxSize()) {
                    HomeListaDoDia(
                        uiState = uiState,
                        onAction = onAction,
                        adaptive = adaptive,
                        resumoBotaoFixos = resumoBotaoFixos,
                        listState = listState,
                        highlightedItemKey = highlightedItemKey,
                        inconsistencias = inconsistencias,
                        ultimoIntervaloAberto = ultimoIntervaloAberto,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        verificarDiaEspecialUseCase = verificarDiaEspecialUseCase,
                        ausenciaRepository = ausenciaRepository,
                        onNavigateToPendencias = onNavigateToPendencias,
                        animarEntrada = animarEntrada,
                        paddingHorizontal = 0.dp
                    )
                }
            }
        )

        ModoPainelHome.UmaColuna -> Column(
            modifier = modifier.fillMaxSize()
        ) {
            HomeCabecalhoData(
                uiState = uiState,
                onAction = onAction,
                adaptive = adaptive,
                possuiPontoAutoFilled = possuiPontoAutoFilled,
                onNavigateToPendencias = onNavigateToPendencias
            )

            // Apenas resumo e botão obedecem o modo fixo/desafixado
            if (resumoBotaoFixos) {
                HomeResumoEAcaoFixa(
                    uiState = uiState,
                    onAction = onAction,
                    adaptive = adaptive,
                    animarEntrada = animarEntrada
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            HomeListaDoDia(
                uiState = uiState,
                onAction = onAction,
                adaptive = adaptive,
                resumoBotaoFixos = resumoBotaoFixos,
                listState = listState,
                highlightedItemKey = highlightedItemKey,
                inconsistencias = inconsistencias,
                ultimoIntervaloAberto = ultimoIntervaloAberto,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                verificarDiaEspecialUseCase = verificarDiaEspecialUseCase,
                ausenciaRepository = ausenciaRepository,
                onNavigateToPendencias = onNavigateToPendencias,
                animarEntrada = animarEntrada
            )
        }
    }
}
