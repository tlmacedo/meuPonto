// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PunchClock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.SincronizacaoStatus
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.AusenciaBanner
import br.com.tlmacedo.meuponto.presentation.components.CicloBanner
import br.com.tlmacedo.meuponto.presentation.components.EdicaoModal
import br.com.tlmacedo.meuponto.presentation.components.ExclusaoModal
import br.com.tlmacedo.meuponto.presentation.components.FeriadoBanner
import br.com.tlmacedo.meuponto.presentation.components.FotoPontoModal
import br.com.tlmacedo.meuponto.presentation.components.IntervaloCard
import br.com.tlmacedo.meuponto.presentation.components.LocalizacaoModal
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.PrevisaoIntervaloCard
import br.com.tlmacedo.meuponto.presentation.components.ProximoPontoCard
import br.com.tlmacedo.meuponto.presentation.components.RegistrarPontoModal
import br.com.tlmacedo.meuponto.presentation.components.ResumoCard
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
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import br.com.tlmacedo.meuponto.util.findActivity
import br.com.tlmacedo.meuponto.util.foto.DocumentScannerWrapper
import br.com.tlmacedo.meuponto.util.helper.toDatePickerMillis
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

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
    onNavigateToFotoVisualizacao: (Long) -> Unit = {},
    onNavigateToEditorImagemAusencia: (Long) -> Unit = {},
    onNavigateToEditarAusencia: (Long) -> Unit = {},
    onNavigateToNovaAusencia: (String) -> Unit = {},
    onNavigateToNovoFeriado: (String) -> Unit = {},
    onNavigateToPendencias: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    var fabMenuExpandido by rememberSaveable { mutableStateOf(false) }
    var exibirFabRegistroCompacto by rememberSaveable { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // ── Duplo toque no botão Voltar para sair ──────────────────────────────
    var backPressedOnce by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = onBack == null) {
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
                is HomeUiEvent.NavegarParaEditarJornada -> onNavigateToEditarJornada(event.empregoId)
                is HomeUiEvent.NavegarParaEditorImagemPonto -> onNavigateToFotoVisualizacao(event.pontoId)
                is HomeUiEvent.NavegarParaEditorImagemAusencia -> onNavigateToEditorImagemAusencia(
                    event.ausenciaId
                )

                is HomeUiEvent.NavegarParaEditarAusencia -> onNavigateToEditarAusencia(event.ausenciaId)
                is HomeUiEvent.NavegarParaNovaAusencia -> onNavigateToNovaAusencia(event.data)
                is HomeUiEvent.NavegarParaNovoFeriado -> onNavigateToNovoFeriado(event.data)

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
            },
            modifier = Modifier.fillMaxSize(),
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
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
                                label = if (uiState.manterResumoBotaoRegistroFixos) {
                                    "Desafixar resumo e botão"
                                } else {
                                    "Fixar resumo e botão"
                                },
                                icon = Icons.Default.PushPin,
                                onClick = {
                                    viewModel.onAction(
                                        HomeAction.DefinirResumoBotaoRegistroFixos(
                                            !uiState.manterResumoBotaoRegistroFixos
                                        )
                                    )
                                },
                            ),
                            TopBarOverflowAction(
                                label = syncDesc,
                                icon = syncIcon,
                                tint = syncTint,
                                onClick = { viewModel.onAction(HomeAction.NavegarParaBackup) },
                            ),
                            TopBarOverflowAction(
                                label = "Configurações",
                                icon = Icons.Default.Settings,
                                onClick = { viewModel.onAction(HomeAction.NavegarParaConfiguracoes) },
                            ),
                        ),
                    )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize()) {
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
                        onRegistrarCompactoVisibilityChange = { exibirFabRegistroCompacto = it },
                        modifier = Modifier.padding(paddingValues),
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        verificarDiaEspecialUseCase = viewModel.verificarDiaEspecialUseCase,
                        ausenciaRepository = viewModel.ausenciaRepository
                    )
                }

                // Scrim transparente: fecha o FAB menu ao tocar fora da área de ação
                if (fabMenuExpandido) {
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
                text = "${pendencia.inconsistencias.size} inconsistência(s) detectada(s) hoje",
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
                onDismiss = { onAction(HomeAction.FecharVisualizacaoAnexoAusencia) }
            )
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
            onConfirmar = { onAction(HomeAction.ConfirmarRegistroPontoModal) },
            onDismiss = { onAction(HomeAction.FecharRegistrarPontoModal) }
        )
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
) {
    val adaptive = LocalAdaptiveInfo.current
    val listState = rememberLazyListState()
    val deveExibirFabRegistroCompacto by remember(
        uiState.manterResumoBotaoRegistroFixos,
        uiState.podeRegistrarPonto,
        listState
    ) {
        derivedStateOf {
            !uiState.manterResumoBotaoRegistroFixos &&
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

    val inconsistencias = remember(uiState.listaInconsistenciasVisual) {
        uiState.listaInconsistenciasVisual
    }

    val tipoAlertaInconsistencia = remember(uiState.resumoDia.status) {
        when (uiState.resumoDia.status) {
            StatusDiaResumo.FALTA -> TipoAlertaInline.BLOQUEANTE
            StatusDiaResumo.PENDENTE_JUSTIFICATIVA -> TipoAlertaInline.PENDENTE
            StatusDiaResumo.NEGATIVO -> TipoAlertaInline.ATENCAO
            else -> TipoAlertaInline.ATENCAO
        }
    }

    uiState.ausenciaParaExcluir?.let { ausencia ->
        ThemedAlertDialog(
            onDismissRequest = {
                onAction(HomeAction.CancelarExcluirAusencia)
            },
            title = {
                Text("Excluir ausência")
            },
            text = {
                Text("Esta ausência será excluída permanentemente e não poderá ser recuperada.")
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
            uiState.estadoCiclo,
            { onAction(HomeAction.AbrirDialogFechamentoCiclo) },
            { onAction(HomeAction.NavegarParaHistoricoCiclos) }
        )

        // Área fixa opcional: data + resumo + botão principal de registro.
        if (uiState.manterResumoBotaoRegistroFixos) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = adaptive.screenHorizontalPadding,
                        vertical = if (adaptive.isShortHeight) 2.dp else 4.dp
                    )
            ) {
            ThemedOutlinedSurface(
                modifier = Modifier.fillMaxWidth(),
                accentColor = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onAction(HomeAction.DiaAnterior) },
                        enabled = uiState.podeNavegaAnterior
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBackIos,
                            contentDescription = "Anterior",
                            modifier = Modifier.size(20.dp),
                            tint = if (uiState.podeNavegaAnterior) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(0.3f)
                            }
                        )
                    }

                    TextButton(
                        onClick = { onAction(HomeAction.AbrirDatePicker) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarToday, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))

                        Text(
                            uiState.dataFormatada,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = if (adaptive.isLargeFont) 2 else 1
                        )

                        if (possuiPontoAutoFilled) {
                            Spacer(modifier = Modifier.width(4.dp))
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
                        enabled = uiState.podeNavegarProximo
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Próximo",
                            modifier = Modifier.size(20.dp),
                            tint = if (uiState.podeNavegarProximo) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(0.3f)
                            }
                        )
                    }
                }
            }

            ResumoCard(
                resumoDia = uiState.resumoDia,
                bancoHoras = uiState.bancoHoras,
                horaAtual = rememberHoraAtualSegundoASegundo(),
                versaoJornada = uiState.versaoJornadaAtual,
                horasTrabalhadasCalculadasMinutos = uiState.horasTrabalhadasDiaVisualMinutos,
                tempoAbonadoMinutos = uiState.resumoDiaCompleto?.tempoAbonadoMinutos ?: 0,
                saldoDiaCalculadoMinutos = uiState.saldoDiaVisualMinutos,
                bancoHorasCalculadoMinutos = uiState.bancoHorasVisualMinutos,
                classificacaoDia = uiState.classificacaoResumoDia,
                isExpandido = uiState.resumoDiaExpandido,
                onToggleExpandido = {
                    onAction(HomeAction.DefinirResumoDiaExpandido(!uiState.resumoDiaExpandido))
                },
                modifier = Modifier.fillMaxWidth()
            )
            ProximoPontoCard(
                uiState.proximoTipo,
                uiState.horaAtual,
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
                top = 4.dp,
                end = adaptive.screenHorizontalPadding,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(adaptive.cardSpacing)
        ) {
            if (!uiState.manterResumoBotaoRegistroFixos) {
                item(key = "home_header_operacional_rolavel") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ThemedOutlinedSurface(
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onAction(HomeAction.DiaAnterior) },
                                    enabled = uiState.podeNavegaAnterior
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBackIos,
                                        contentDescription = "Anterior",
                                        modifier = Modifier.size(20.dp),
                                        tint = if (uiState.podeNavegaAnterior) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(0.3f)
                                        }
                                    )
                                }

                                TextButton(
                                    onClick = { onAction(HomeAction.AbrirDatePicker) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CalendarToday, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))

                                    Text(
                                        uiState.dataFormatada,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = if (adaptive.isLargeFont) 2 else 1
                                    )

                                    if (possuiPontoAutoFilled) {
                                        Spacer(modifier = Modifier.width(4.dp))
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
                                    enabled = uiState.podeNavegarProximo
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForwardIos,
                                        contentDescription = "Próximo",
                                        modifier = Modifier.size(20.dp),
                                        tint = if (uiState.podeNavegarProximo) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(0.3f)
                                        }
                                    )
                                }
                            }
                        }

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
                            classificacaoDia = uiState.classificacaoResumoDia,
                            isExpandido = uiState.resumoDiaExpandido,
                            onToggleExpandido = {
                                onAction(HomeAction.DefinirResumoDiaExpandido(!uiState.resumoDiaExpandido))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        ProximoPontoCard(
                            uiState.proximoTipo,
                            uiState.horaAtual,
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
            }

            if (uiState.feriadosDoDia.isNotEmpty()) {
                item(key = "feriados") {
                    FeriadoBanner(uiState.feriadosDoDia)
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
                    modifier = Modifier.fillMaxWidth(),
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

            // Inconsistências do dia (persistentes — derivadas do resumoDia)
            if (inconsistencias.isNotEmpty() && !uiState.isFuturo) {
                items(
                    items = inconsistencias,
                    key = { msg -> "inconsistencia_$msg" }
                ) { msg ->
                    AlertaInlineCard(
                        tipo = tipoAlertaInconsistencia,
                        mensagem = msg
                    )
                }
            }

            if (
                uiState.pontosHoje.isEmpty() &&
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

                IntervaloCard(
                    intervalo = intervalo,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    mostrarContadorTempoReal = uiState.isHoje,
                    mostrarNsr = uiState.nsrHabilitado,
                    horaPrevisaoSaida = if (intervalo == ultimoIntervaloAberto) {
                        uiState.previsaoPontos?.saidaShiftAtual
                    } else null,
                    dataHoraInicioIntervalo = if (isUltimoIntervalo) {
                        uiState.dataHoraInicioIntervaloParaCard
                    } else null,
                    isPrimeiroDaTimeline = isPrimeiroIntervalo,
                    isUltimoDaTimeline = isUltimoIntervalo && !existePrevisaoDepois,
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
                    PrevisaoIntervaloCard(
                        previsaoShift = shift,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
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
        ThemedOutlinedSurface(shape = RoundedCornerShape(10.dp)) {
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
