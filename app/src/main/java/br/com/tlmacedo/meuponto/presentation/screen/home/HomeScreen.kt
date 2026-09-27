// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import br.com.tlmacedo.meuponto.util.pluralizar
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.SincronizacaoStatus
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.FeriasCountdown
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.AusenciaBanner
import br.com.tlmacedo.meuponto.presentation.components.CicloBanner
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.EdicaoModal
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.presentation.components.ExclusaoModal
import br.com.tlmacedo.meuponto.presentation.components.FeriadoBanner
import br.com.tlmacedo.meuponto.presentation.components.FotoPontoModal
import br.com.tlmacedo.meuponto.presentation.components.IntervaloCard
import br.com.tlmacedo.meuponto.presentation.components.LocalizacaoModal
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.PrevisaoIntervaloCard
import br.com.tlmacedo.meuponto.presentation.components.ProximoPontoCard
import br.com.tlmacedo.meuponto.presentation.components.RegistrarPontoModal
import br.com.tlmacedo.meuponto.presentation.components.ResumoCard
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction
import br.com.tlmacedo.meuponto.presentation.components.foto.ComprovanteImagePicker
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.camera.CameraCaptureScreen
import br.com.tlmacedo.meuponto.presentation.screen.home.components.FechamentoCicloDialog
import br.com.tlmacedo.meuponto.presentation.screen.home.search.DiaSearchResult
import br.com.tlmacedo.meuponto.presentation.screen.home.search.HomeDaySearchContentState
import br.com.tlmacedo.meuponto.presentation.screen.home.search.HomeDaySearchViewModel
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.findActivity
import br.com.tlmacedo.meuponto.util.foto.DocumentScannerWrapper
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.minutosParaSaldoFormatado
import br.com.tlmacedo.meuponto.util.helper.toDatePickerMillis
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// CHM-20260808-DEC2531B: carrossel de dias da Home (HorizontalPager). Epoch fixo bem no passado
// e uma janela grande de páginas cobrem qualquer data plausível (~370 anos), evitando índices
// negativos na conversão dia<->página sem precisar de um pager "infinito" (Int.MAX_VALUE).
private val HOME_PAGER_EPOCH: LocalDate = LocalDate.of(2000, 1, 1)
private const val HOME_PAGER_PAGE_COUNT = 135_000

// Espaçamento entre os cards da Home (TopBar -> card de data -> resumo -> demais cards).
// Próprio da Home — não usa o AdaptiveInfo.cardSpacing compartilhado com outras telas
// (Configurações, Backup etc.) porque aqui o pedido foi por um respiro bem mais compacto.
private val HomeCardSpacing = 8.dp

// Espaçamento específico do card de data: TopBar -> card de data -> resumo. Menor que o
// HomeCardSpacing e aplicado simetricamente (mesmo valor para cima e para baixo do card),
// vindo de uma única fonte para não somar paddings diferentes de cada lado.
private val HomeDateCardSpacing = 0.dp

@Composable
private fun rememberHoraAtualSegundoASegundo(): LocalTime {
    var horaAtual by remember { mutableStateOf(LocalTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            horaAtual = LocalTime.now()
            delay(1_000)
        }
    }

    return horaAtual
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
private fun LocalTime.now(): LocalTime {
    var horaAtual by remember { mutableStateOf(LocalTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            horaAtual = LocalTime.now()
            delay(1_000)
        }
    }

    return horaAtual
}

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

        ThemedScaffold(
            showAdBanner = true,
            floatingActionButton = {
                if (!searchActive) {
                    val fabRotacao by animateFloatAsState(
                        targetValue = if (fabMenuExpandido) 45f else 0f,
                        animationSpec = tween(durationMillis = 300),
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
                            enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },
                            exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 2 }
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
                            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 },
                            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 }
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
            contentColor = MaterialTheme.colorScheme.onBackground,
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
        ) { paddingValues ->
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
                        modifier = Modifier.padding(paddingValues)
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

                    val pagerState = rememberPagerState(
                        initialPage = dataParaPagina(uiState.dataSelecionada)
                    ) { HOME_PAGER_PAGE_COUNT }

                    // Navegação disparada por botão/date picker/busca: pula a página instantaneamente
                    // (sem animação), só sincronizando o carrossel com o dia já oficialmente trocado.
                    LaunchedEffect(uiState.dataSelecionada) {
                        val paginaAlvo = dataParaPagina(uiState.dataSelecionada)
                        if (pagerState.currentPage != paginaAlvo && !pagerState.isScrollInProgress) {
                            pagerState.scrollToPage(paginaAlvo)
                        }
                    }

                    // Navegação disparada por swipe: quando o carrossel assenta em outra página,
                    // confirma a troca de dia (ou volta se estiver fora dos limites de navegação).
                    LaunchedEffect(pagerState) {
                        snapshotFlow { pagerState.settledPage }.collect { paginaAssentada ->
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
                                    pagerState.animateScrollToPage(dataParaPagina(dataAtual))
                                }
                            }
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        key = { it }
                    ) { pagina ->
                        val dataDaPagina = remember(pagina) { paginaParaData(pagina) }
                        if (dataDaPagina == uiState.dataSelecionada) {
                            if (uiState.isLoading && uiState.pontosHoje.isEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(paddingValues)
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
                                    modifier = Modifier.padding(paddingValues),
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
                                carregarPreview = viewModel::carregarPreviaDia,
                                modifier = Modifier.padding(paddingValues)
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

/**
 * CHM-20260808-DEC2531B: preview leve de um dia vizinho, exibido nas páginas adjacentes do
 * carrossel enquanto o usuário arrasta na Home. Não interativo (sem edição/registro de ponto) —
 * é só uma prévia; a página só vira o [HomeContent] completo depois que o gesto assenta e o dia
 * passa a ser oficialmente o [HomeUiState.dataSelecionada].
 */
@Composable
private fun HomeDiaPreviewContent(
    data: LocalDate,
    carregarPreview: suspend (LocalDate) -> DiaPreviewUiState,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    val preview by produceState(initialValue = DiaPreviewUiState(data = data), key1 = data) {
        value = carregarPreview(data)
    }
    val dataFormatada = remember(data) {
        data.format(DateTimeFormatter.ofPattern("EEEE, dd/MM", Locale.forLanguageTag("pt-BR")))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptive.screenHorizontalPadding, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dataFormatada.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        ThemedOutlinedSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when {
                    preview.carregando -> CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    preview.isFeriado -> Text("Feriado", style = MaterialTheme.typography.bodyLarge)
                    preview.tipoAusencia != null -> Text(
                        preview.tipoAusencia!!.descricao,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )

                    !preview.temPontos -> Text(
                        "Sem pontos registrados",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    else -> {
                        Text(
                            "Trabalhado: ${preview.horasTrabalhadasMinutos.minutosParaHoraMinuto()}",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Saldo: ${preview.saldoDiaMinutos.minutosParaSaldoFormatado()}",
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
private fun HomeDaySearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
    }

    ThemedOutlinedSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                    contentDescription = "Fechar pesquisa",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isBlank()) {
                                Text(
                                    text = "Pesquisar pontos, comentários e dias",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    }
                }
            )

            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpar pesquisa",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDaySearchContent(
    query: String,
    state: HomeDaySearchContentState,
    onRetry: () -> Unit,
    onResultClick: (DiaSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = adaptive.screenHorizontalPadding,
            vertical = adaptive.screenVerticalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(adaptive.cardSpacing)
    ) {
        when {
            state.isLoading -> item(key = "search-loading") {
                HomeDaySearchMessage(
                    title = "Preparando pesquisa",
                    description = "Lendo o histórico do emprego e verificando inconsistências.",
                    showProgress = true
                )
            }

            state.error != null -> item(key = "search-error") {
                HomeDaySearchMessage(
                    title = "Não foi possível pesquisar",
                    description = state.error,
                    actionLabel = "Tentar novamente",
                    onAction = onRetry
                )
            }

            query.isBlank() -> item(key = "search-start") {
                HomeDaySearchMessage(
                    title = "Pesquise nos registros por dia",
                    description = "Busque por data, horário, comentário, inconsistência, feriado ou ausência."
                )
            }

            state.results.isEmpty() -> item(key = "search-empty") {
                HomeDaySearchMessage(
                    title = "Nenhum resultado",
                    description = "Não encontrei registros para “${query.trim()}”. Tente uma palavra mais simples."
                )
            }

            else -> {
                item(key = "search-summary") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Resultados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${pluralizar(state.results.size, "resultado", "resultados")} para “${query.trim()}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(
                    items = state.results,
                    key = { it.id }
                ) { result ->
                    HomeDaySearchResultRow(result = result, onClick = { onResultClick(result) })
                }
            }
        }
    }
}

@Composable
private fun HomeDaySearchMessage(
    title: String,
    description: String,
    showProgress: Boolean = false,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    ThemedOutlinedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showProgress) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            } else {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            actionLabel?.let { label ->
                TextButton(onClick = onAction) { Text(label) }
            }
        }
    }
}

@Composable
private fun HomeDaySearchResultRow(
    result: DiaSearchResult,
    onClick: () -> Unit
) {
    ThemedOutlinedSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button),
        shape = RoundedCornerShape(20.dp),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = result.data.format(DateFormatters.DATA),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = result.origem?.let { "${result.category.label} • $it" }
                        ?: result.category.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = result.value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


@Composable
private fun FeriasCountdownHomeCard(
    countdown: FeriasCountdown,
    onClick: () -> Unit,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    ThemedOutlinedSurface(
        modifier = modifier
            .clickable(onClick = onClick, role = Role.Button)
            .animateContentSize(),
        shape = RoundedCornerShape(28.dp),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemedIconTile(
                icon = Icons.Default.Event,
                tint = MaterialTheme.colorScheme.primary,
                size = 54.dp,
                iconSize = 28.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = countdown.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = countdown.periodo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                countdown.detalhe?.let { detalhe ->
                    Text(
                        text = detalhe,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = if (countdown.diasRestantes == 1L) "1 dia" else "${countdown.diasRestantes} dias",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Opções das férias",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Editar férias") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditar()
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Excluir férias") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onExcluir()
                        }
                    )
                }
            }
        }
    }
}


private fun rotuloAcaoAusenciaHome(tipo: TipoAusencia): String =
    tipo.descricao.lowercase()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InconsistenciaBottomSheet(
    pendencia: PendenciaDia,
    onDismiss: () -> Unit,
    onVerPendencias: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titulo = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> "Ponto bloqueado hoje"
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> "Atenção no ponto de hoje"
        else -> "Informações do ponto"
    }
    val icone = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> Icons.Outlined.Error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> Icons.Outlined.Warning
        else -> Icons.Outlined.Info
    }
    val iconeTint = when (pendencia.status) {
        StatusDiaPonto.BLOQUEADO -> MaterialTheme.colorScheme.error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icone, contentDescription = null, tint = iconeTint)
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "${pluralizar(pendencia.inconsistencias.size, "inconsistência detectada", "inconsistências detectadas")} hoje",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val ordenadas = pendencia.inconsistencias.sortedBy { it.inconsistencia.severidade.ordinal }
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

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Fechar")
                }
                Button(
                    onClick = onVerPendencias,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ver Pendências")
                }
            }
        }
    }
}

/**
 * Componente interno para gerenciar todos os diálogos e modais da Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeDialogs(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    scannerLauncher: ActivityResultLauncher<IntentSenderRequest>,
    docScanner: DocumentScannerWrapper
) {
    LocalContext.current
    // 1. Date Picker
    if (uiState.showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.dataSelecionada.toDatePickerMillis()
        )
        ThemedDatePickerDialog(
            state = datePickerState,
            onConfirm = {
                datePickerState.selectedDateMillis?.let {
                    onAction(HomeAction.SelecionarData(it.toLocalDateFromDatePicker()))
                }
                onAction(HomeAction.FecharDatePicker)
            },
            onDismiss = { onAction(HomeAction.FecharDatePicker) }
        )
    }

    // 2. Fechamento de Ciclo
    if (uiState.showFechamentoCicloDialog) {
        (uiState.estadoCiclo as? EstadoCiclo.Pendente)?.let { estadoPendente ->
            FechamentoCicloDialog(
                estadoCiclo = estadoPendente,
                onConfirmar = {
                    onAction(
                        HomeAction.ConfirmarFechamentoCiclo(
                            estadoPendente.ciclo.saldoAtualMinutos.toLong(),
                            "Fechamento de ciclo"
                        )
                    )
                },
                onCancelar = { onAction(HomeAction.FecharDialogFechamentoCiclo) }
            )
        }
    }

    // 3. Image Picker ( Launcher Helper )
    ComprovanteImagePicker(
        showSourceDialog = uiState.showFotoSourceDialog,
        onDismissSourceDialog = { onAction(HomeAction.FecharFotoSourceDialog) },
        cameraUri = uiState.cameraUri,
        onCameraResult = { success, origem -> if (success) onAction(HomeAction.ConfirmarFotoCamera) },
        onGalleryResult = { uri, origem ->
            uri?.let {
                onAction(
                    HomeAction.SelecionarFotoComprovante(
                        it,
                        origem
                    )
                )
            }
        },
        onPermissionDenied = { onAction(HomeAction.MostrarMensagem(it)) },
        onLaunchCustomCamera = { onAction(HomeAction.AbrirCameraCapture) },
        docScanner = docScanner,
        scannerLauncher = scannerLauncher
    )

    // 4. Modais de Ponto
    uiState.edicaoModal?.let { modal ->
        EdicaoModal(
            ponto = modal.ponto,
            tipoDescricao = modal.tipoDescricao,
            isSaving = modal.isSaving,
            nsrHabilitado = uiState.nsrHabilitado,
            tipoNsr = uiState.tipoNsr,
            fotoHabilitada = uiState.fotoHabilitada,
            fotoUri = modal.fotoUri,
            fotoPathAbsoluto = modal.fotoPathAbsoluto,
            fotoRemovida = modal.fotoRemovida,
            isProcessingOcr = modal.isProcessingOcr,
            onCapturarFoto = { onAction(HomeAction.AbrirFotoSourceDialog) },
            onRemoverFoto = { onAction(HomeAction.RemoverFotoEdicaoModal) },
            onReprocessarOcr = { onAction(HomeAction.ReprocessarOcrEdicaoModal) },
            onConfirmar = { h, n, m, d, o ->
                onAction(
                    HomeAction.SalvarEdicaoModal(
                        modal.ponto.id, h, n, m, d, o
                    )
                )
            },
            onDismiss = { onAction(HomeAction.FecharEdicaoModal) }
        )
    }

    uiState.exclusaoModal?.let { modal ->
        ExclusaoModal(
            ponto = modal.ponto, tipoDescricao = modal.tipoDescricao, isDeleting = modal.isDeleting,
            onConfirmar = {
                onAction(
                    HomeAction.ConfirmarExclusaoModal(
                        modal.ponto.id,
                        "Removido pelo usuário"
                    )
                )
            },
            onDismiss = { onAction(HomeAction.FecharExclusaoModal) }
        )
    }

    uiState.localizacaoModal?.let { modal ->
        LocalizacaoModal(
            ponto = modal.ponto,
            tipoDescricao = modal.tipoDescricao,
            onDismiss = { onAction(HomeAction.FecharLocalizacaoModal) })
    }

    uiState.fotoModal?.let { modal ->
        val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
        val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
        FotoPontoModal(
            tipoDescricao = "Comprovante - ${modal.tipoDescricao}",
            subtitulo = "${modal.ponto.hora.format(timeFormatter)} • ${modal.ponto.dataHora.format(dateFormatter)}",
            fotoPath = modal.fotoPath,
            onDismiss = { onAction(HomeAction.FecharFotoModal) },
            onSalvarFoto = { path -> onAction(HomeAction.SalvarFotoModal(modal.ponto.id, path)) })
    }

    uiState.ausenciaParaVisualizarAnexo?.let { ausencia ->
        val path = uiState.ausenciaAnexoPathResolvido
        if (!path.isNullOrBlank()) {
            FotoPontoModal(
                tipoDescricao = ausencia.tipoDescricaoCompleta,
                fotoPath = path,
                onDismiss = { onAction(HomeAction.FecharVisualizacaoAnexoAusencia) },
                onSalvarFoto = { novoPath ->
                    onAction(
                        HomeAction.SalvarImagemEditadaAusencia(
                            ausenciaId = ausencia.id,
                            path = novoPath
                        )
                    )
                }
            )
        }
    }

    // Vibração curta de confirmação quando o registro é salvo e o modal fecha.
    val haptic = LocalHapticFeedback.current
    val modalAberto = uiState.registrarPontoModal != null
    val salvandoRegistro = uiState.registrarPontoModal?.isSaving == true
    var registroEmSalvamento by remember { mutableStateOf(false) }
    LaunchedEffect(modalAberto, salvandoRegistro) {
        when {
            salvandoRegistro -> registroEmSalvamento = true
            !modalAberto && registroEmSalvamento -> {
                registroEmSalvamento = false
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            modalAberto -> registroEmSalvamento = false
        }
    }

    uiState.registrarPontoModal?.let { modal ->
        RegistrarPontoModal(
            state = modal,
            proximoTipo = uiState.proximoTipo,
            nsrHabilitado = uiState.nsrHabilitado,
            tipoNsr = uiState.tipoNsr,
            fotoHabilitada = uiState.fotoHabilitada,
            fotoObrigatoria = uiState.fotoObrigatoria,
            ocrHabilitado = uiState.configuracaoEmprego?.fotoRegistrarPontoOcr == true,
            configLocalizacaoHabilitada = uiState.localizacaoHabilitada,
            comentarioHabilitado = uiState.configuracaoEmprego?.comentarioHabilitado == true,
            comentarioObrigatorio = modal.isObservacaoObrigatoria,
            onNsrChange = { onAction(HomeAction.AtualizarNsrRegistroModal(it)) },
            onObservacaoChange = { onAction(HomeAction.AtualizarObservacaoRegistroModal(it)) },
            onCapturarFoto = { onAction(HomeAction.AbrirFotoSourceDialog) },
            onRemoverFoto = { onAction(HomeAction.AtualizarFotoRegistroModal(null)) },
            onReprocessarOcr = { onAction(HomeAction.ReprocessarOcrRegistroModal) },
            onCapturarLocalizacao = { onAction(HomeAction.CapturarLocalizacaoRegistroModal) },
            onAbrirTimePicker = { onAction(HomeAction.AbrirTimePickerRegistroModal) },
            onFecharTimePicker = { onAction(HomeAction.FecharTimePickerRegistroModal) },
            onHoraSelecionada = { onAction(HomeAction.AtualizarHoraRegistroModal(it)) },
            onDiaSeguinteChange = { onAction(HomeAction.DefinirDiaSeguinteRegistroModal(it)) },
            onConfirmar = { onAction(HomeAction.ConfirmarRegistroPontoModal) },
            onDismiss = { onAction(HomeAction.FecharRegistrarPontoModal) }
        )
    }

    // Criação de novo ajuste de saldo a partir do Resumo do Dia
    if (uiState.mostrarDialogNovoAjusteSaldo) {
        NovoAjusteSaldoDialog(uiState = uiState, onAction = onAction)
    }
}


@Composable
private fun JustificativaInfoCard(
    tituloPendencia: String,
    informacoesPendencia: String?,
    justificativa: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    /*
     * Estado intencionalmente local e não saveable:
     * sempre inicia colapsado quando o card é recriado.
     */
    val expandidoState = remember(
        tituloPendencia,
        informacoesPendencia,
        justificativa
    ) {
        mutableStateOf(false)
    }

    val expandido = expandidoState.value
    val animacaoCardSpec = tween<IntSize>(
        durationMillis = 260,
        easing = FastOutSlowInEasing
    )
    val animacaoAlphaSpec = tween<Float>(
        durationMillis = 180,
        easing = FastOutSlowInEasing
    )
    val rotacaoSeta = animateFloatAsState(
        targetValue = if (expandido) 180f else 0f,
        animationSpec = tween(
            durationMillis = 220,
            easing = FastOutSlowInEasing
        ),
        label = "justificativaInfoCardArrowRotation"
    )

    val avisoCores = MaterialTheme.appColors
    val corAmarelaFundo = avisoCores.warningContainer
    val corAmarelaBorda = avisoCores.warningAccent
    val corAmarelaBloco = avisoCores.warningBlock
    val corTextoEscuro = avisoCores.onWarningBlock
    val corTextoClaro = avisoCores.onWarningContainer
    val corTextoSuave = avisoCores.onWarningContainerVariant
    val motivoCompacto = informacoesPendencia
        ?.takeIf { it.isNotBlank() }
        ?: "Pendência justificada neste dia."

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = corAmarelaFundo
        ),
        border = BorderStroke(1.25.dp, corAmarelaBorda),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = animacaoCardSpec
                )
                .clickable(role = Role.Button) { expandidoState.value = !expandido }
                .padding(
                    horizontal = 14.dp,
                    vertical = if (expandido) 14.dp else 10.dp
                ),
            verticalArrangement = Arrangement.spacedBy(
                if (expandido) 10.dp else 6.dp
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = corAmarelaBorda
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Pendência justificada",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = corTextoClaro,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!expandido) {
                        Text(
                            text = tituloPendencia,
                            style = MaterialTheme.typography.bodySmall,
                            color = corTextoClaro,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Toque para recolher",
                            style = MaterialTheme.typography.bodySmall,
                            color = corTextoSuave,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { expandidoState.value = !expandido }
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (expandido) {
                            "Recolher detalhes"
                        } else {
                            "Expandir detalhes"
                        },
                        tint = corAmarelaBorda,
                        modifier = Modifier.rotate(rotacaoSeta.value)
                    )
                }
            }

            if (!expandido) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = motivoCompacto,
                        style = MaterialTheme.typography.bodySmall,
                        color = corTextoSuave,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!justificativa.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = corAmarelaBloco,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = corAmarelaBorda,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Justificada",
                                style = MaterialTheme.typography.labelSmall,
                                color = corTextoEscuro,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expandido,
                enter = fadeIn(
                    animationSpec = animacaoAlphaSpec
                ) + expandVertically(
                    animationSpec = animacaoCardSpec
                ),
                exit = fadeOut(
                    animationSpec = animacaoAlphaSpec
                ) + shrinkVertically(
                    animationSpec = animacaoCardSpec
                )
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Pendência",
                            style = MaterialTheme.typography.labelLarge,
                            color = corAmarelaBorda,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tituloPendencia,
                            style = MaterialTheme.typography.bodyMedium,
                            color = corTextoClaro
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Motivo",
                            style = MaterialTheme.typography.labelLarge,
                            color = corAmarelaBorda,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = motivoCompacto,
                            style = MaterialTheme.typography.bodySmall,
                            color = corTextoClaro
                        )
                    }

                    justificativa
                        ?.takeIf { it.isNotBlank() }
                        ?.let { textoJustificativa ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Justificativa",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = corAmarelaBorda,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = corAmarelaBloco,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = corAmarelaBorda,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = textoJustificativa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = corTextoEscuro
                                    )
                                }
                            }
                        }

                    Text(
                        text = "Abrir Pendências",
                        style = MaterialTheme.typography.labelLarge,
                        color = corAmarelaBorda,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(role = Role.Button) { onClick() }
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
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase?,
    ausenciaRepository: AusenciaRepository?,
    onNavigateToPendencias: () -> Unit,
) {
    val adaptive = LocalAdaptiveInfo.current
    // Em paisagem de telefone o resumo fixo ocuparia a tela inteira e esconderia a lista: aí ele rola junto.
    val resumoBotaoFixos = uiState.manterResumoBotaoRegistroFixos && !adaptive.isCompactHeight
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
                Text("Este registro de $rotuloExclusao será excluído permanentemente e não poderá ser recuperado.")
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

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        CicloBanner(
            estadoCiclo = uiState.estadoCiclo,
            onFecharCiclo = { onAction(HomeAction.AbrirDialogFechamentoCiclo) },
            onVerHistorico = { onAction(HomeAction.NavegarParaHistoricoCiclos) },
            onVerGraficos = { onAction(HomeAction.NavegarParaGraficosDoCiclo) }
        )

        // Data do dia sempre fixa abaixo da TopBar
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = adaptive.screenHorizontalPadding,
                    top = HomeDateCardSpacing,
                    end = adaptive.screenHorizontalPadding,
                    bottom = HomeDateCardSpacing
                )
        ) {
            ThemedOutlinedSurface(
                modifier = Modifier.fillMaxWidth(),
                accentColor = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onAction(HomeAction.DiaAnterior) },
                        enabled = uiState.podeNavegarAnterior,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBackIos,
                            contentDescription = "Anterior",
                            modifier = Modifier.size(18.dp),
                            tint = if (uiState.podeNavegarAnterior) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            }
                        )
                    }

                    TextButton(
                        onClick = { onAction(HomeAction.AbrirDatePicker) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                        )
                        Spacer(Modifier.width(5.dp))

                        Text(
                            text = uiState.dataFormatada,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 2.dp),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (possuiPontoAutoFilled) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Extraído do comprovante",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { onAction(HomeAction.ProximoDia) },
                        enabled = uiState.podeNavegarProximo,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Próximo",
                            modifier = Modifier.size(18.dp),
                            tint = if (uiState.podeNavegarProximo) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(0.3f)
                            }
                        )
                    }
                }
            }
        }

        uiState.justificativaInfoHome?.let { (detectada, justificativa) ->
            JustificativaInfoCard(
                tituloPendencia = detectada.inconsistencia.descricao,
                informacoesPendencia = detectada.detalhes,
                justificativa = justificativa,
                onClick = onNavigateToPendencias,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = adaptive.screenHorizontalPadding,
                        top = 8.dp,
                        end = adaptive.screenHorizontalPadding,
                        bottom = 0.dp
                    )
            )
        }

        // Apenas resumo e botão obedecem o modo fixo/desafixado
        if (resumoBotaoFixos) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = adaptive.screenHorizontalPadding,
                        top = 8.dp,
                        end = adaptive.screenHorizontalPadding,
                        bottom = 3.dp
                    )
            ) {
                ResumoCard(
                    resumoDia = uiState.resumoDia,
                    bancoHoras = uiState.bancoHoras,
                    horaAtual = rememberHoraAtualSegundoASegundo(),
                    versaoJornada = uiState.versaoJornadaAtual,
                    horasTrabalhadasCalculadasMinutos = uiState.horasTrabalhadasDiaVisualMinutos,
                    tempoAbonadoMinutos = uiState.resumoDiaCompleto?.tempoAbonadoMinutos ?: 0,
                    saldoDiaCalculadoMinutos = uiState.saldoDiaVisualMinutos,
                    bancoHorasCalculadoMinutos = uiState.bancoHorasVisualMinutos,
                    isResumoDiaCalculando = uiState.isResumoDiaCalculando,
                    isBancoHorasCalculando = uiState.isBancoHorasCalculando,
                    classificacaoDia = uiState.classificacaoResumoDia,
                    estilo = uiState.estiloResumoDia,
                    onToggleExpandido = {
                        onAction(HomeAction.DefinirEstiloResumoDia(uiState.estiloResumoDia.proximo()))
                    },
                    isResumoBotaoRegistroFixo = uiState.manterResumoBotaoRegistroFixos,
                    onToggleResumoBotaoRegistroFixo = {
                        onAction(
                            HomeAction.DefinirResumoBotaoRegistroFixos(
                                !uiState.manterResumoBotaoRegistroFixos
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                ProximoPontoCard(
                    uiState.proximoTipo,
                    rememberHoraAtualSegundoASegundo(),
                    {
                        when {
                            uiState.isHoje || uiState.isPassado -> onAction(HomeAction.RegistrarPontoAgora)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = uiState.podeRegistrarPonto
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        // Área rolável: feriados, ausências e pontos
        val ultimoIntervaloAberto = remember(uiState.intervalos) {
            uiState.intervalos.lastOrNull { it.saida == null }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = adaptive.screenHorizontalPadding,
                // Sem espaço extra aqui: o gap até o card de resumo já vem do bottom do
                // card de data (HomeDateCardSpacing), não some com este top.
                top = 0.dp,
                end = adaptive.screenHorizontalPadding,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(HomeCardSpacing)
        ) {
            if (!resumoBotaoFixos) {
                item(key = "home_resumo_botao_rolavel") {
                    val resumo: @Composable (Modifier) -> Unit = { m ->
                        ResumoCard(
                            resumoDia = uiState.resumoDia,
                            bancoHoras = uiState.bancoHoras,
                            horaAtual = rememberHoraAtualSegundoASegundo(),
                            versaoJornada = uiState.versaoJornadaAtual,
                            horasTrabalhadasCalculadasMinutos = uiState.horasTrabalhadasDiaVisualMinutos,
                            tempoAbonadoMinutos = uiState.resumoDiaCompleto?.tempoAbonadoMinutos
                                ?: 0,
                            saldoDiaCalculadoMinutos = uiState.saldoDiaVisualMinutos,
                            bancoHorasCalculadoMinutos = uiState.bancoHorasVisualMinutos,
                            isResumoDiaCalculando = uiState.isResumoDiaCalculando,
                            isBancoHorasCalculando = uiState.isBancoHorasCalculando,
                            classificacaoDia = uiState.classificacaoResumoDia,
                            estilo = uiState.estiloResumoDia,
                            onToggleExpandido = {
                                onAction(HomeAction.DefinirEstiloResumoDia(uiState.estiloResumoDia.proximo()))
                            },
                            isResumoBotaoRegistroFixo = uiState.manterResumoBotaoRegistroFixos,
                            onToggleResumoBotaoRegistroFixo = {
                                onAction(
                                    HomeAction.DefinirResumoBotaoRegistroFixos(
                                        !uiState.manterResumoBotaoRegistroFixos
                                    )
                                )
                            },
                            modifier = m
                        )
                    }
                    val botaoRegistro: @Composable (Modifier) -> Unit = { m ->
                        ProximoPontoCard(
                            uiState.proximoTipo,
                            rememberHoraAtualSegundoASegundo(),
                            {
                                when {
                                    uiState.isHoje || uiState.isPassado -> onAction(HomeAction.RegistrarPontoAgora)
                                }
                            },
                            modifier = m,
                            habilitado = uiState.podeRegistrarPonto
                        )
                    }
                    if (adaptive.isCompactHeight && adaptive.screenWidthDp >= 560) {
                        // Paisagem: resumo e botão de bater ponto lado a lado, o botão fica visível sem rolar.
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            resumo(Modifier.weight(1f))
                            botaoRegistro(Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            resumo(Modifier.fillMaxWidth())
                            botaoRegistro(Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            uiState.feriasCountdown?.let { countdown ->
                item(key = "ferias_countdown") {
                    FeriasCountdownHomeCard(
                        countdown = countdown,
                        onClick = {
                            onAction(HomeAction.EditarAusencia(countdown.ausencia))
                        },
                        onEditar = {
                            onAction(HomeAction.EditarAusencia(countdown.ausencia))
                        },
                        onExcluir = {
                            onAction(HomeAction.SolicitarExcluirAusencia(countdown.ausencia))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (uiState.feriadosDoDia.isNotEmpty()) {
                item(key = "feriados") {
                    FeriadoBanner(
                        feriados = uiState.feriadosDoDia,
                        onEditar = { feriado ->
                            onAction(HomeAction.EditarFeriado(feriado))
                        },
                        onExcluir = { feriado ->
                            onAction(HomeAction.ExcluirFeriado(feriado))
                        },
                        modifier = Modifier.searchTargetHighlight(
                            highlightedItemKey == "feriados",
                            MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            items(
                items = uiState.ausenciasDoDia,
                key = { ausencia -> "ausencia-${ausencia.id}" }
            ) { ausencia ->
                AusenciaBanner(
                    ausencia = ausencia,
                    metadataFerias = if (ausencia.tipo == TipoAusencia.Ferias) {
                        uiState.metadataFerias
                    } else {
                        null
                    },
                    minutosAlemJornada = if (ausencia.tipo == TipoAusencia.Declaracao) {
                        uiState.resumoDiaCompleto?.minutosAbonadoAlemJornada ?: 0
                    } else {
                        0
                    },
                    verificarDiaEspecialUseCase = verificarDiaEspecialUseCase,
                    ausenciaRepository = ausenciaRepository,
                    modifier = Modifier
                        .fillMaxWidth()
                        .searchTargetHighlight(
                            highlightedItemKey == "ausencia-${ausencia.id}",
                            MaterialTheme.colorScheme.primary
                        ),
                    onVerAnexo = {
                        onAction(HomeAction.VerAnexoAusencia(ausencia))
                    },
                    onEditarImagem = {
                        onAction(HomeAction.EditarImagemAusencia(ausencia))
                    },
                    onAdicionarImagemCamera = {
                        onAction(HomeAction.AdicionarImagemAusenciaCamera(ausencia))
                    },
                    onAdicionarImagemGaleria = {
                        onAction(HomeAction.AdicionarImagemAusenciaGaleria(ausencia))
                    },
                    onRemoverImagem = {
                        onAction(HomeAction.SolicitarRemocaoImagemAusencia(ausencia))
                    },
                    onEditar = {
                        onAction(HomeAction.EditarAusencia(ausencia))
                    },
                    onExcluir = {
                        onAction(HomeAction.SolicitarExcluirAusencia(ausencia))
                    }
                )
            }

            // Alerta de erro inline (dismissável — vem de MostrarErro)
            uiState.erro?.let { erro ->
                item(key = "erro_inline") {
                    AlertaInlineCard(
                        tipo = TipoAlertaInline.BLOQUEANTE,
                        mensagem = erro,
                        onDismiss = { onAction(HomeAction.LimparErro) }
                    )
                }
            }

            // Inconsistências (do dia e de outros dias)
            if (inconsistencias.isNotEmpty() && !uiState.isFuturo) {
                items(
                    items = inconsistencias,
                    key = { "${it.first}_${it.second.inconsistencia.name}" }
                ) { (data, detectada) ->
                    val isOutroDia = data != uiState.dataSelecionada
                    val titulo = if (isOutroDia) {
                        "${detectada.inconsistencia.descricao} (${data.format(DateFormatters.DATA)})"
                    } else {
                        detectada.inconsistencia.descricao
                    }

                    val tipo = when {
                        detectada.isBloqueante -> TipoAlertaInline.BLOQUEANTE
                        detectada.isPendente -> TipoAlertaInline.PENDENTE
                        else -> TipoAlertaInline.INFO
                    }

                    AlertaInlineCard(
                        tipo = tipo,
                        titulo = titulo,
                        mensagem = detectada.detalhes ?: "",
                        modifier = Modifier.searchTargetHighlight(
                            highlightedItemKey == "${data}_${detectada.inconsistencia.name}",
                            MaterialTheme.colorScheme.primary
                        ),
                        onClick = if (isOutroDia) {
                            /*
                             * Inconsistência exibida em dia posterior:
                             * primeiro leva o usuário para o dia real da
                             * inconsistência. Ao clicar nela no próprio dia,
                             * o fluxo de correção/justificativa é aberto.
                             */
                            { onAction(HomeAction.SelecionarData(data)) }
                        } else {
                            /*
                             * Inconsistência do próprio dia selecionado:
                             * reutiliza a tela de Pendências, que já possui
                             * visualização e justificativa/correção.
                             */
                            { onNavigateToPendencias() }
                        }
                    )
                }
            }

            if (uiState.ajustesSaldoDoDia.isNotEmpty()) {
                item(key = "eventos_saldo_dia") {
                    EventosSaldoDiaCard(
                        eventos = uiState.ajustesSaldoDoDia,
                        onEditarConfirm = { evento, horas, minutos ->
                            onAction(HomeAction.EditarAjusteSaldo(evento, horas, minutos))
                        },
                        onExcluirConfirm = { evento ->
                            onAction(HomeAction.ExcluirAjusteSaldo(evento))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .searchTargetHighlight(
                                highlightedItemKey == "eventos_saldo_dia",
                                MaterialTheme.colorScheme.primary
                            )
                    )
                }
            }

            if (
                uiState.pontosHoje.isEmpty() &&
                uiState.ajustesSaldoDoDia.isEmpty() &&
                uiState.ausenciasDoDia.isEmpty() &&
                uiState.feriadosDoDia.isEmpty() &&
                !uiState.isLoading
            ) {
                item(key = "empty") {
                    ThemedOutlinedSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            ThemedIconTile(
                                icon = Icons.Default.History,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                size = 72.dp,
                                iconSize = 34.dp
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = "Nenhum registro para esta data",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            items(
                items = uiState.intervalos,
                key = { intervalo -> "intervalo-${intervalo.entrada.id}" }
            ) { intervalo ->
                val isPrimeiroIntervalo = intervalo == uiState.intervalos.firstOrNull()
                val isUltimoIntervalo = intervalo == uiState.intervalos.lastOrNull()
                val existePrevisaoDepois =
                    uiState.previsaoPontos?.proximosShifts?.isNotEmpty() == true
                val numeroTurno = uiState.intervalos.indexOf(intervalo) + 1

                IntervaloCard(
                    intervalo = intervalo,
                    modifier = Modifier.searchTargetHighlight(
                        highlightedItemKey == "intervalo-${intervalo.entrada.id}",
                        MaterialTheme.colorScheme.primary
                    ),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    mostrarContadorTempoReal = uiState.isHoje,
                    mostrarNsr = uiState.nsrHabilitado,
                    horaPrevisaoSaida = if (intervalo == ultimoIntervaloAberto) {
                        uiState.previsaoPontos?.saidaShiftAtual
                    } else null,
                    dataHoraInicioIntervalo = if (
                        isUltimoIntervalo &&
                        uiState.deveExibirCardIntervaloAberto
                    ) {
                        uiState.dataHoraInicioIntervaloParaCard
                    } else null,
                    isPrimeiroDaTimeline = isPrimeiroIntervalo,
                    isUltimoDaTimeline = isUltimoIntervalo && !existePrevisaoDepois,
                    estilo = EstiloVisualizacaoTurno.fromKey(uiState.estiloVisualizacaoTurno),
                    numeroTurno = numeroTurno,
                    onEditar = { ponto -> onAction(HomeAction.AbrirEdicaoModal(ponto)) },
                    onExcluir = { ponto -> onAction(HomeAction.AbrirExclusaoModal(ponto)) },
                    onVerFoto = { ponto -> onAction(HomeAction.AbrirFotoModal(ponto)) },
                    onVerLocalizacao = { ponto ->
                        onAction(HomeAction.AbrirLocalizacaoModal(ponto))
                    }
                )
            }

            uiState.previsaoPontos?.proximosShifts?.let { shifts ->
                items(
                    items = shifts,
                    key = { shift -> "previsao-${shift.horaEntrada}" }
                ) { shift ->
                    val numeroTurnoPrevisto = uiState.intervalos.size + shifts.indexOf(shift) + 1

                    PrevisaoIntervaloCard(
                        previsaoShift = shift,
                        modifier = Modifier.fillMaxWidth(),
                        estilo = EstiloVisualizacaoTurno.fromKey(uiState.estiloVisualizacaoTurno),
                        numeroTurno = numeroTurnoPrevisto
                    )
                }
            }
        }
    }
}

/**
 * Dialog de criação de um novo ajuste de saldo para a data selecionada na Home.
 *
 * Reaproveita a mesma validação de negócio de [br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase]
 * (não duplicada aqui); a data e o tipo (sempre MANUAL) já vêm fixos, então o formulário
 * expõe apenas Crédito/Débito, horas/minutos e justificativa — mais simples que o
 * AjusteFormDialog usado na tela de gestão de ajustes do emprego.
 */
@Composable
private fun NovoAjusteSaldoDialog(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = { onAction(HomeAction.FecharNovoAjusteSaldo) },
        title = { Text("Ajuste de Saldo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.novoAjusteIsCredito,
                        onClick = { onAction(HomeAction.AlterarNovoAjusteIsCredito(true)) },
                        label = { Text("+ Crédito") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !uiState.novoAjusteIsCredito,
                        onClick = { onAction(HomeAction.AlterarNovoAjusteIsCredito(false)) },
                        label = { Text("− Débito") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Horas", style = MaterialTheme.typography.labelSmall)
                        NumberPicker(
                            value = uiState.novoAjusteHoras,
                            onValueChange = { onAction(HomeAction.AlterarNovoAjusteHoras(it)) },
                            range = 0..4,
                            modifier = Modifier.width(72.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(":", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Minutos", style = MaterialTheme.typography.labelSmall)
                        NumberPicker(
                            value = uiState.novoAjusteMinutos,
                            onValueChange = { onAction(HomeAction.AlterarNovoAjusteMinutos(it)) },
                            range = 0..59,
                            modifier = Modifier.width(72.dp)
                        )
                    }
                }

                CleanOutlinedTextField(
                    value = uiState.novoAjusteJustificativa,
                    onValueChange = { onAction(HomeAction.AlterarNovoAjusteJustificativa(it)) },
                    label = "Justificativa",
                    placeholder = "Mínimo 10 caracteres",
                    supportingText = { Text("${uiState.novoAjusteJustificativa.length}/500") },
                    isError = uiState.novoAjusteErro != null,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                uiState.novoAjusteErro?.let { erro ->
                    Text(
                        text = erro,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAction(HomeAction.SalvarNovoAjusteSaldo) },
                enabled = uiState.podeSalvarNovoAjusteSaldo
            ) {
                if (uiState.novoAjusteSalvando) {
                    CircularProgressIndicator(modifier = Modifier.padding(horizontal = 8.dp))
                } else {
                    Text("Salvar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(HomeAction.FecharNovoAjusteSaldo) }) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun SpeedDialItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ThemedOutlinedSurface(shape = RoundedCornerShape(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = FloatingActionButtonDefaults.smallShape,
            elevation = FloatingActionButtonDefaults.elevation(4.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EventosSaldoDiaCard(
    eventos: List<AjusteSaldo>,
    onEditarConfirm: (AjusteSaldo, Int, Int) -> Unit,
    onExcluirConfirm: (AjusteSaldo) -> Unit,
    modifier: Modifier = Modifier
) {
    var eventoEmEdicao by remember { mutableStateOf<AjusteSaldo?>(null) }
    var eventoParaExcluir by remember { mutableStateOf<AjusteSaldo?>(null) }
    var eventoParaDetalhes by remember { mutableStateOf<AjusteSaldo?>(null) }

    eventoEmEdicao?.let { evento ->
        val minutosAbsolutos = if (evento.minutos < 0) -evento.minutos else evento.minutos

        TimePickerDialog(
            titulo = "Editar ${evento.tipo.descricao}",
            horasIniciais = minutosAbsolutos / 60,
            minutosIniciais = minutosAbsolutos % 60,
            maxHoras = 999,
            onConfirmDuration = { horas, minutos ->
                onEditarConfirm(evento, horas, minutos)
                eventoEmEdicao = null
            },
            onDismiss = { eventoEmEdicao = null }
        )
    }

    eventoParaExcluir?.let { evento ->
        AlertDialog(
            onDismissRequest = { eventoParaExcluir = null },
            title = {
                Text(
                    text = "Excluir ${evento.tipo.descricao}?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Esse evento será removido do banco de horas e o saldo será recalculado."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onExcluirConfirm(evento)
                        eventoParaExcluir = null
                    }
                ) {
                    Text(
                        text = "Excluir",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { eventoParaExcluir = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    eventoParaDetalhes?.let { evento ->
        AlertDialog(
            onDismissRequest = { eventoParaDetalhes = null },
            title = {
                Text(
                    text = evento.tipo.descricao,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Data: ${evento.dataFormatada}")

                    Text(
                        text = if (evento.tipo.name == "ZERAR_BANCO_AUTOMATICO") {
                            "Efeito: reinicia o cálculo do banco de horas a partir desta data."
                        } else {
                            "Valor: ${evento.minutosFormatadosExtenso}"
                        }
                    )

                    if (evento.justificativa.isNotBlank()) {
                        Text("Justificativa: ${evento.justificativa}")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { eventoParaDetalhes = null }) {
                    Text("Entendi")
                }
            }
        )
    }

    androidx.compose.material3.Surface(
        modifier = modifier.padding(vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eventos de saldo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Ajustes que alteraram o banco de horas nesta data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
            )

            eventos.forEach { evento ->
                EventoSaldoDiaLinha(
                    evento = evento,
                    onVerDetalhesClick = { eventoParaDetalhes = evento },
                    onEditarClick = { eventoEmEdicao = evento },
                    onExcluirClick = { eventoParaExcluir = evento }
                )
            }
        }
    }
}

@Composable
private fun EventoSaldoDiaLinha(
    evento: AjusteSaldo,
    onVerDetalhesClick: () -> Unit,
    onEditarClick: () -> Unit,
    onExcluirClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val isZeramentoAutomatico = evento.tipo.name == "ZERAR_BANCO_AUTOMATICO"
    val isMarcadorZeramento = evento.tipo.name.startsWith("ZERAR_BANCO")
    val permiteEditarExcluir = !isZeramentoAutomatico
    val valorColor = when {
        isMarcadorZeramento -> MaterialTheme.colorScheme.onSurfaceVariant
        evento.minutos > 0 -> MaterialTheme.colorScheme.primary
        evento.minutos < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val valorTexto = if (isMarcadorZeramento) "Reinício" else evento.minutosFormatadosExtenso

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = evento.tipo.emoji,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 2.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = evento.tipo.descricao,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = valorTexto,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Black,
                    color = valorColor
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Mais opções",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (isZeramentoAutomatico) {
                            DropdownMenuItem(
                                text = { Text("Ver detalhes") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onVerDetalhesClick()
                                }
                            )
                        }

                        if (permiteEditarExcluir) {
                            DropdownMenuItem(
                                text = { Text("Editar") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditarClick()
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Excluir",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExcluirClick()
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = evento.dataFormatada,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (evento.justificativa.isNotBlank()) {
                Text(
                    text = evento.justificativa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
