package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.util.ajustarUltimaSaida
import br.com.tlmacedo.meuponto.domain.util.calcularCargaMinutos
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.CicloBancoSlider
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.OutlinedDatePicker
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.UnitStepperSlider
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.safeDialogBounds
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.presentation.util.reiniciarAplicativoAposRestauracao
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter


private const val TOTAL_PAGES = 10
private val FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm")

private fun formatarMinutos(minutos: Int): String {
    if (minutos == 0) return "0 min"
    val h = minutos / 60
    val m = minutos % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}min"
        h > 0 -> "${h}h"
        else -> "${m}min"
    }
}

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val premiumTheme = if (isSystemInDarkTheme()) "dark_premium" else "light_premium"
    MeuPontoTheme(
        temaForcado = premiumTheme,
        dynamicColor = false
    ) {
        OnboardingContent(
            onFinish = onFinish,
            viewModel = viewModel
        )
    }
}

@Composable
private fun OnboardingContent(
    onFinish: () -> Unit,
    viewModel: OnboardingViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val pagerState = rememberPagerState(pageCount = { TOTAL_PAGES })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val mainViewModel: MainViewModel = hiltViewModel(context as FragmentActivity)
    var dropboxCodeVerifier by remember { mutableStateOf("") }
    var oneDriveCodeVerifier by remember { mutableStateOf("") }
    var googleDriveCodeVerifier by remember { mutableStateOf("") }

    val importarBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(viewModel::importarBackupLocal)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        scope.launch { pagerState.animateScrollToPage(9) }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is OnboardingEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                is OnboardingEvent.SolicitarAutenticacaoGoogleDrive -> {
                    googleDriveCodeVerifier = evento.codeVerifier
                    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(evento.authUrl))
                }

                is OnboardingEvent.SolicitarAutenticacaoDropbox -> {
                    dropboxCodeVerifier = evento.codeVerifier
                    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(evento.authUrl))
                }

                is OnboardingEvent.SolicitarAutenticacaoOneDrive -> {
                    oneDriveCodeVerifier = evento.codeVerifier
                    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(evento.authUrl))
                }

                OnboardingEvent.ReiniciarAppAposImportacaoBackup -> {
                    context.reiniciarAplicativoAposRestauracao()
                }
            }
        }
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.oauthDeepLink.collectLatest { uri ->
            val code = uri.getQueryParameter("code")
            when {
                uri.host == "dropbox-auth" -> viewModel.onDropboxAuthResult(
                    code,
                    dropboxCodeVerifier
                )

                uri.host == "onedrive-auth" -> viewModel.onOneDriveAuthResult(
                    code,
                    oneDriveCodeVerifier
                )

                uri.path == "/oauth2redirect" -> viewModel.onGoogleDriveAuthResult(
                    code,
                    googleDriveCodeVerifier
                )
            }
        }
    }

    LaunchedEffect(uiState.isConcluido) {
        if (uiState.isConcluido) onFinish()
    }

    val currentPage = pagerState.currentPage
    ThemedScaffold(
        topBar = {
            AnimatedVisibility(
                visible = currentPage == 0,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OnboardingImportBackupTopButton(
                        isImportando = uiState.isImportandoBackup,
                        onImportarBackup = {
                            importarBackupLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/octet-stream",
                                    "application/x-sqlite3",
                                    "application/vnd.sqlite3",
                                    "*/*"
                                )
                            )
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = currentPage > 0,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OnboardingProgressHeader(
                    currentPage = currentPage,
                    totalPages = TOTAL_PAGES,
                    onBack = { scope.launch { pagerState.animateScrollToPage(currentPage - 1) } }
                )

            }
        },
        bottomBar = {
            OnboardingBottomBar(
                currentPage = currentPage,
                totalPages = TOTAL_PAGES,
                canContinue = when (currentPage) {
                    1 -> uiState.nomeUsuario.isNotBlank()
                    2 -> uiState.nomeEmprego.isNotBlank()
                    5 -> uiState.horarios.any { it.ativo }
                    9 -> uiState.consentimentoLgpdAceito
                    else -> true
                },
                onNext = {
                    when (currentPage) {
                        in 0..7 -> scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                        8 -> {
                            val perms = mutableListOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                perms.add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            permissionLauncher.launch(perms.toTypedArray())
                        }

                        9 -> viewModel.concluirOnboarding()
                    }
                },
                onBack = { scope.launch { pagerState.animateScrollToPage(currentPage - 1) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            userScrollEnabled = false
        ) { page ->
            when (page) {
                0 -> WelcomePage()

                1 -> UserProfilePage(
                    uiState,
                    viewModel::onNomeUsuarioChange,
                    viewModel::onApelidoUsuarioChange,
                    viewModel::onEmailUsuarioChange,
                    viewModel::usarNomeDetectado,
                    viewModel::detectarUsuarioDispositivo
                )

                2 -> JobSetupPage(
                    uiState,
                    viewModel::onNomeEmpregoChange,
                    viewModel::onApelidoEmpregoChange,
                    viewModel::onEnderecoEmpregoChange,
                    viewModel::onLogoEmpregoChange,
                    viewModel::onDataAdmissaoChange,
                    viewModel::onDataTerminoTrabalhoChange
                )

                3 -> CargaHorariaPage(
                    uiState,
                    viewModel::onCargaHorariaDiariaChange,
                    viewModel::onAcrescimoDiasPontesChange,
                    viewModel::onJornadaMaximaDiariaChange,
                    viewModel::onTurnoMaximoChange
                )

                4 -> IntervalosToleranciasPage(
                    uiState,
                    viewModel::onIntervaloMinimoAlmocoChange,
                    viewModel::onIntervaloMinimoDescansoChange,
                    viewModel::onIntervaloMinimoInterjornadaChange,
                    viewModel::onToleranciaRetornoIntervaloChange
                )

                5 -> VigenciaHorariosPage(
                    uiState,
                    viewModel::onVersaoDescricaoChange,
                    viewModel::onDataInicioVersaoChange,
                    viewModel::onDataFimVersaoChange,
                    viewModel::onHorarioDiaChange,
                    viewModel::onHorarioDiaToggle
                )

                6 -> FechamentoBancoPage(
                    uiState,
                    viewModel::onDiaFechamentoRHChange,
                    viewModel::onPrimeiroDiaSemanaChange,
                    viewModel::onZerarSaldoPeriodoRHChange,
                    viewModel::onOcultarSaldoTotalChange,
                    viewModel::onBancoHorasHabilitadoChange,
                    viewModel::onProgressoCicloBancoChange,
                    viewModel::onDataInicioCicloBancoChange,
                    viewModel::onHabilitarSugestaoAjusteChange,
                    viewModel::onSaldoInicialHorasChange,
                    viewModel::onSaldoInicialMinutosChange,
                    viewModel::onSaldoInicialIsCreditoChange
                )

                7 -> OpcoesRegistroPage(
                    uiState,
                    viewModel::onNsrHabilitadoChange,
                    viewModel::onTipoNsrChange,
                    viewModel::onLocalizacaoHabilitadaChange,
                    viewModel::onLocalizacaoAutomaticaChange,
                    viewModel::onRaioGeofencingChange,
                    viewModel::onFotoHabilitadaChange,
                    viewModel::onFotoObrigatoriaChange,
                    viewModel::onComentarioHabilitadoChange,
                    viewModel::onExigeJustificativaChange
                )

                8 -> CloudSyncPage(
                    uiState,
                    viewModel::onBackupNuvemHabilitadoChange,
                    viewModel::onProvedorSelecionadoChange,
                    viewModel::autenticarProvedor
                )

                9 -> PrivacidadePage(
                    uiState.consentimentoLgpdAceito,
                    viewModel::onConsentimentoLgpdAceito
                )
            }
        }
    }
}


@Composable
private fun OnboardingImportBackupTopButton(
    isImportando: Boolean,
    onImportarBackup: () -> Unit
) {
    AssistChip(
        onClick = onImportarBackup,
        enabled = !isImportando,
        label = {
            Text(
                text = if (isImportando) "Importando..." else "Backup",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        },
        leadingIcon = {
            if (isImportando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
        },
        shape = RoundedCornerShape(999.dp),
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLeadingIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = AssistChipDefaults.assistChipBorder(
            enabled = !isImportando,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
            disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        )
    )
}


@Composable
private fun OnboardingImportBackupSection(
    uiState: OnboardingUiState,
    onImportarBackup: () -> Unit
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        OnboardingImportBackupCard(
            isImportando = uiState.isImportandoBackup,
            onImportarBackup = onImportarBackup
        )
    }
}

@Composable
private fun OnboardingImportBackupCard(
    isImportando: Boolean,
    onImportarBackup: () -> Unit
) {
    OnboardingGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isImportando, onClick = onImportarBackup)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OnboardingIconTile(
                icon = Icons.Default.Restore,
                tint = MaterialTheme.colorScheme.primary,
                size = 58.dp,
                iconSize = 30.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Importar backup do Meu Ponto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Restaure um arquivo local e pule a configuração inicial.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isImportando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.4.dp
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Importar backup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Composable
private fun OnboardingProgressHeader(currentPage: Int, totalPages: Int, onBack: () -> Unit) {
    val stepCount = totalPages - 1
    val adaptive = LocalAdaptiveInfo.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = adaptive.screenHorizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(40.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        )
        Spacer(Modifier.width(16.dp))
        Text(
            "Configuração inicial",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        ) {
            Text(
                "$currentPage de $stepCount",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    currentPage: Int,
    totalPages: Int,
    canContinue: Boolean,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val isLastPage = currentPage == totalPages - 1
    val buttonLabel = when {
        currentPage == 0 -> "Começar configuração"
        currentPage == 8 -> "Permissões e privacidade"
        isLastPage -> "Finalizar"
        else -> "Próximo"
    }
    val adaptive = LocalAdaptiveInfo.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = adaptive.screenHorizontalPadding, vertical = 14.dp)
    ) {
        val backButton: @Composable () -> Unit = {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                modifier = if (adaptive.isLargeFont) Modifier.fillMaxWidth() else Modifier
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Voltar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val nextButton: @Composable () -> Unit = {
            Button(
                onClick = onNext,
                enabled = canContinue,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = if (currentPage == 0 || adaptive.isLargeFont) Modifier.fillMaxWidth() else Modifier
            ) {
                Text(
                    buttonLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(12.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (adaptive.isLargeFont && currentPage > 0) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                nextButton()
                backButton()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentPage > 0) {
                    backButton()
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                nextButton()
            }
        }
    }
}

@Composable
private fun OnboardingHero(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    val titleStyle =
        if (adaptive.isLargeFont) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium
    if (adaptive.isLargeFont) {
        Column(modifier = modifier.fillMaxWidth()) {
            OnboardingIconTile(icon = icon, size = 92.dp, iconSize = 48.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                title,
                style = titleStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OnboardingIconTile(icon = icon, size = 92.dp, iconSize = 48.dp)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = titleStyle,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    val adaptive = LocalAdaptiveInfo.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = adaptive.screenHorizontalPadding,
                vertical = adaptive.screenVerticalPadding
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
private fun OnboardingGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    Column(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = accentColor.copy(alpha = 0.18f),
                spotColor = accentColor.copy(alpha = 0.24f)
            )
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                ),
                RoundedCornerShape(28.dp)
            )
            .border(1.dp, accentColor.copy(alpha = 0.32f), RoundedCornerShape(28.dp))
            .padding(adaptive.cardPadding),
        content = content
    )
}

@Composable
private fun OnboardingIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 56.dp,
    iconSize: Dp = 28.dp
) {
    val adaptive = LocalAdaptiveInfo.current
    val scaledSize =
        if (adaptive.isLargeFont) size * 0.78f else if (adaptive.isLargeFont) size * 0.88f else size
    val scaledIconSize =
        if (adaptive.isLargeFont) iconSize * 0.78f else if (adaptive.isLargeFont) iconSize * 0.88f else iconSize
    Box(
        modifier = modifier
            .size(scaledSize)
            .clip(RoundedCornerShape(scaledSize / 4))
            .background(
                Brush.radialGradient(
                    listOf(
                        tint.copy(alpha = 0.44f),
                        tint.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                    )
                )
            )
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(scaledSize / 4)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(scaledIconSize), tint = tint)
    }
}

@Composable
private fun OnboardingInfoPanel(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    OnboardingGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = accentColor.copy(alpha = 0.8f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OnboardingIconTile(icon = icon, tint = accentColor, size = 58.dp, iconSize = 30.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailingIcon?.let {
                OnboardingIconTile(
                    icon = it,
                    tint = accentColor,
                    size = 46.dp,
                    iconSize = 24.dp
                )
            }
        }
    }
}

@Composable
private fun OnboardingAdvancedSection(
    title: String,
    subtitle: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(Modifier.padding(LocalAdaptiveInfo.current.cardPadding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            AnimatedVisibility(
                expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun ValueChip(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomePage() {
    PageColumn {
        Spacer(Modifier.height(4.dp))

        OnboardingIconTile(
            icon = Icons.Default.Timer,
            size = 92.dp,
            iconSize = 50.dp
        )

        Spacer(Modifier.height(14.dp))

        Text(
            "Meu Ponto",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            "Banco de Horas",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.26f)),
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "Menos de 3 minutos para configurar",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WelcomeFeatureItem(
                Icons.Default.AccessTime,
                "Registre ponto com precisão",
                "Entrada, saída e intervalos com foto, GPS e NSR opcionais"
            )
            WelcomeFeatureItem(
                Icons.Default.AccountBalance,
                "Banco de horas completo",
                "Saldo diário, mensal e acumulado sempre atualizado"
            )
            WelcomeFeatureItem(
                Icons.Default.CloudUpload,
                "Backup opcional na nuvem",
                "Conecte Google Drive, Dropbox ou OneDrive durante a configuração"
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "O que você vai configurar:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(
                Icons.Default.Person to "Perfil",
                Icons.Default.Business to "Emprego atual",
                Icons.Default.Schedule to "Jornadas",
                Icons.Default.AccountBalance to "Banco",
                Icons.Default.Lock to "Privacidade"
            ).forEachIndexed { index, (icon, label) ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                    )
                ) {
                    Row(
                        Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun WelcomeFeatureItem(icon: ImageVector, title: String, description: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 86.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnboardingIconTile(
                icon = icon,
                tint = MaterialTheme.colorScheme.primary,
                size = 52.dp,
                iconSize = 27.dp
            )

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(3.dp))

                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun UserProfilePage(
    uiState: OnboardingUiState,
    onNomeChange: (String) -> Unit,
    onApelidoChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onUsarNomeDetectado: () -> Unit,
    onDetectarUsuario: (android.content.Context) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { onDetectarUsuario(context) }
    PageColumn {
        OnboardingHero(
            Icons.Default.Person,
            "Olá! Vamos nos conhecer?",
            "Suas informações aparecerão nos relatórios e no perfil do app."
        )
        Spacer(Modifier.height(24.dp))
        AnimatedVisibility(uiState.nomeDetectado != null) {
            InfoCard(
                icon = Icons.Default.Check,
                title = "Conta encontrada no dispositivo",
                subtitle = listOfNotNull(
                    uiState.nomeDetectado,
                    uiState.emailDetectado
                ).joinToString("\n"),
                action = "Usar ${uiState.nomeDetectado}",
                onAction = onUsarNomeDetectado
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.nomeUsuario,
            onValueChange = onNomeChange,
            label = { Text("Seu nome completo *") },
            placeholder = { Text("Ex: João Silva") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Person, null) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.apelidoUsuario,
            onValueChange = onApelidoChange,
            label = { Text("Como quer ser chamado") },
            placeholder = { Text("Ex: João") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Person, null) },
            trailingIcon = {
                InfoTooltipIcon(
                    "Apelido",
                    "Aparece nas saudações e notificações. Pode ser seu primeiro nome ou como preferir ser chamado."
                )
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.emailUsuario,
            onValueChange = onEmailChange,
            label = { Text("E-mail") },
            placeholder = { Text("Ex: joao@gmail.com") },
            singleLine = true,
            trailingIcon = {
                InfoTooltipIcon(
                    "E-mail",
                    "Usado para identificar sua conta localmente. Não é compartilhado com terceiros."
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun JobSetupPage(
    uiState: OnboardingUiState,
    onNomeChange: (String) -> Unit,
    onApelidoChange: (String) -> Unit,
    onEnderecoChange: (String) -> Unit,
    onLogoChange: (String?) -> Unit,
    onDataAdmissaoChange: (LocalDate?) -> Unit,
    onDataTerminoChange: (LocalDate?) -> Unit
) {
    val logoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            onLogoChange(uri?.toString())
        }
    PageColumn {
        OnboardingHero(
            Icons.Default.Business,
            "Informações básicas",
            "Informe os dados do emprego que será configurado agora."
        )
        Spacer(Modifier.height(24.dp))
        ThemedCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            logoPicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.logoEmprego != null) {
                        LocalImage(
                            uiState.logoEmprego,
                            "Logo da empresa",
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Business,
                            null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Selecionar logo",
                            tint = Color.White,
                            modifier = Modifier.padding(5.dp)
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Logotipo da empresa",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Toque para selecionar uma imagem da galeria.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.logoEmprego != null) {
                        TextButton(
                            onClick = { onLogoChange(null) },
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("Remover logo") }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = uiState.nomeEmprego,
            onValueChange = onNomeChange,
            label = { Text("Nome da empresa *") },
            placeholder = { Text("Ex: Empresa ABC") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Business, null) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.apelidoEmprego,
            onValueChange = onApelidoChange,
            label = { Text("Apelido") },
            placeholder = { Text("Ex: Trabalho principal") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Business, null) },
            trailingIcon = {
                InfoTooltipIcon(
                    "Apelido do emprego",
                    "Um nome curto para identificar este emprego. Útil se você tiver mais de um emprego cadastrado no futuro."
                )
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Datas do contrato",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                InfoTooltipIcon(
                    "Datas do contrato",
                    "Datas de início e fim do contrato. A data de início define a primeira competência nos relatórios."
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(Modifier.weight(1f)) {
                    OutlinedDatePicker(
                        value = uiState.dataAdmissao,
                        onValueChange = onDataAdmissaoChange,
                        label = "Data início"
                    )
                }
                Box(Modifier.weight(1f)) {
                    OutlinedDatePicker(
                        value = uiState.dataTerminoTrabalho,
                        onValueChange = onDataTerminoChange,
                        label = "Data término"
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.enderecoEmprego,
            onValueChange = onEnderecoChange,
            label = { Text("Endereço") },
            placeholder = { Text("Ex: Avenida Darcy Vargas, 654") },
            leadingIcon = { Icon(Icons.Default.LocationOn, null) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun VigenciaHorariosPage(
    uiState: OnboardingUiState,
    onDescricaoChange: (String) -> Unit,
    onDataInicioChange: (LocalDate?) -> Unit,
    onDataFimChange: (LocalDate?) -> Unit,
    onHorarioChange: (OnboardingHorarioDia) -> Unit,
    onHorarioToggle: (DiaSemana, Boolean) -> Unit
) {
    var horarioEmEdicao by remember { mutableStateOf<OnboardingHorarioDia?>(null) }
    if (horarioEmEdicao != null) {
        EditarHorarioDialog(
            horario = horarioEmEdicao!!,
            onDismiss = { horarioEmEdicao = null },
            onSalvar = {
                onHorarioChange(it)
                horarioEmEdicao = null
            }
        )
    }

    var horarioParaCopiar by remember { mutableStateOf<OnboardingHorarioDia?>(null) }
    horarioParaCopiar?.let { origem ->
        CopiarHorarioOnboardingDialog(
            diaOrigem = origem.diaSemana,
            diasDisponiveis = DiaSemana.TODOS_ORDENADOS,
            onConfirmar = { diasDestino ->
                diasDestino.forEach { dia ->
                    onHorarioChange(origem.copy(diaSemana = dia))
                }
                horarioParaCopiar = null
            },
            onDismiss = { horarioParaCopiar = null }
        )
    }

    PageColumn {
        OnboardingHero(
            Icons.Default.Schedule,
            "Versionamento de jornada e horários",
            "Defina quando esta jornada começa e quais dias fazem parte da sua escala."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(
            Icons.Default.CalendarMonth,
            "Identificação da versão de jornada",
            info = Pair(
                "Versão da jornada",
                "Identifica esta configuração de jornada. Quando você precisar alterar horários no futuro, uma nova versão será criada — esse nome ajuda a distinguir os períodos."
            )
        ) {
            OutlinedTextField(
                value = uiState.versaoDescricao,
                onValueChange = onDescricaoChange,
                label = { Text("Descrição da versão") },
                placeholder = { Text("Ex: Contrato atual") },
                singleLine = true,
                trailingIcon = {
                    InfoTooltipIcon(
                        "Descrição da versão",
                        "Nome para identificar este conjunto de horários. Útil para diferenciar versões quando você alterar a jornada no futuro."
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            if (LocalAdaptiveInfo.current.isLargeFont) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedDatePicker(
                        value = uiState.dataInicioVersao,
                        onValueChange = onDataInicioChange,
                        label = "Data início",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedDatePicker(
                        value = uiState.dataFimVersao,
                        onValueChange = onDataFimChange,
                        label = "Data fim",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(Modifier.weight(1f)) {
                        OutlinedDatePicker(
                            value = uiState.dataInicioVersao,
                            onValueChange = onDataInicioChange,
                            label = "Data início"
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        OutlinedDatePicker(
                            value = uiState.dataFimVersao,
                            onValueChange = onDataFimChange,
                            label = "Data fim"
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SectionCard(
            Icons.Default.Timer,
            "Escala e horários padrão",
            info = Pair(
                "Escala de trabalho",
                "Defina quais dias fazem parte da sua jornada. Toque em um dia ativo para ajustar os horários de entrada, intervalos e saída individualmente."
            )
        ) {
            OutlinedButton(
                onClick = {
                    DiaSemana.TODOS_ORDENADOS.forEach { dia ->
                        val ativo = dia in DiaSemana.DIAS_UTEIS
                        onHorarioChange(
                            OnboardingHorarioDia(
                                diaSemana = dia,
                                ativo = ativo,
                                cargaHorariaMinutos = if (ativo) 480 else 0,
                                pontosHorarios = if (ativo) {
                                    listOf(
                                        LocalTime.of(8, 0),
                                        LocalTime.of(12, 0),
                                        LocalTime.of(13, 0),
                                        LocalTime.of(17, 0)
                                    )
                                } else {
                                    emptyList()
                                }
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Horários rápidos", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            uiState.horarios.forEachIndexed { index, horario ->
                HorarioDiaRow(
                    horario = horario,
                    onClick = { if (horario.ativo) horarioEmEdicao = horario },
                    onToggle = { onHorarioToggle(horario.diaSemana, it) },
                    onCopiarClick = { horarioParaCopiar = horario }
                )
                if (index != uiState.horarios.lastIndex) HorizontalDivider(
                    Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
private fun EditarHorarioDialog(
    horario: OnboardingHorarioDia,
    onDismiss: () -> Unit,
    onSalvar: (OnboardingHorarioDia) -> Unit
) {
    val pontosIniciais = remember(horario) { horario.pontosHorarios }
    val pontos =
        remember(horario) { mutableStateListOf<LocalTime?>().also { it.addAll(pontosIniciais) } }
    var carga by remember(horario) {
        mutableIntStateOf(calcularCargaMinutos(pontosIniciais).takeIf { it > 0 }
            ?: horario.cargaHorariaMinutos)
    }
    var pontoEmEdicao by remember { mutableStateOf<Int?>(null) }

    pontoEmEdicao?.let { index ->
        TimePickerDialog(
            titulo = if (index % 2 == 0) "Entrada — Turno ${index / 2 + 1}" else "Saída — Turno ${index / 2 + 1}",
            horaInicial = pontos.getOrNull(index) ?: LocalTime.of(8, 0),
            onConfirm = { hora ->
                if (index < pontos.size) {
                    pontos[index] = hora
                    carga = calcularCargaMinutos(pontos.toList())
                }
                pontoEmEdicao = null
            },
            onDismiss = { pontoEmEdicao = null }
        )
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        OnboardingGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .safeDialogBounds(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OnboardingIconTile(Icons.Default.Timer, size = 64.dp, iconSize = 34.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            horario.diaSemana.descricao,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Configure sua jornada de trabalho neste dia.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.ExpandMore, contentDescription = "Fechar")
                    }
                }
                Spacer(Modifier.height(20.dp))

                OnboardingGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Jornada do dia",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        ValueChip(formatarMinutos(carga), MaterialTheme.colorScheme.primary)
                    }
                    UnitStepperSlider(
                        value = carga.toFloat(),
                        onValueChange = { novoValor ->
                            carga = novoValor.toInt()
                            val ajustados = ajustarUltimaSaida(pontos.toList(), carga)
                            pontos.clear()
                            pontos.addAll(ajustados)
                        },
                        valueRange = 0f..720f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("0h", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("12h", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(Modifier.height(8.dp))

                val numTurnos = pontos.size / 2
                repeat(numTurnos) { turnoIndex ->
                    val entradaIndex = turnoIndex * 2
                    val saidaIndex = entradaIndex + 1

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Turno ${turnoIndex + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (numTurnos > 1) {
                            TextButton(onClick = {
                                pontos.removeAt(saidaIndex)
                                pontos.removeAt(entradaIndex)
                                carga = calcularCargaMinutos(pontos.toList())
                            }) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remover")
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    OutlinedCard(
                        onClick = { pontoEmEdicao = entradaIndex },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccessTime,
                                null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Entrada",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                pontos.getOrNull(entradaIndex)?.format(FORMATO_HORA) ?: "--:--",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    OutlinedCard(
                        onClick = { pontoEmEdicao = saidaIndex },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccessTime,
                                null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Saída",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                pontos.getOrNull(saidaIndex)?.format(FORMATO_HORA) ?: "--:--",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (turnoIndex < numTurnos - 1) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))
                    }
                }

                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        val ultimaSaida = pontos.lastOrNull { it != null }
                        val novaEntrada = ultimaSaida?.plusMinutes(30) ?: LocalTime.of(8, 0)
                        pontos.add(novaEntrada)
                        pontos.add(novaEntrada.plusHours(1))
                        carga = calcularCargaMinutos(pontos.toList())
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    )
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Adicionar turno")
                }

                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        onSalvar(
                            horario.copy(
                                cargaHorariaMinutos = carga,
                                pontosHorarios = pontos.toList()
                            )
                        )
                    }) { Text("Salvar alterações") }
                }
            }
        }
    }
}

@Composable
private fun HorarioDiaRow(
    horario: OnboardingHorarioDia,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onCopiarClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (horario.ativo) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.24f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = horario.ativo, onClick = onClick)
    ) {
        val adaptive = LocalAdaptiveInfo.current
        val avatarAndText: @Composable RowScope.() -> Unit = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (horario.ativo) 0.35f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    horario.diaSemana.descricaoCurta.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (horario.ativo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    horario.diaSemana.descricao,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${formatarMinutos(horario.cargaHorariaMinutos)} • ${horario.resumo}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val copiarEToggle: @Composable RowScope.() -> Unit = {
            if (horario.ativo) {
                IconButton(
                    onClick = onCopiarClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copiar para outros dias",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Switch(checked = horario.ativo, onCheckedChange = onToggle)
        }
        if (adaptive.isLargeFont) {
            Column(
                Modifier.padding(
                    horizontal = adaptive.cardPadding,
                    vertical = adaptive.cardPadding
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, content = avatarAndText)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = copiarEToggle
                )
            }
        } else {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                avatarAndText()
                copiarEToggle()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CopiarHorarioOnboardingDialog(
    diaOrigem: DiaSemana,
    diasDisponiveis: List<DiaSemana>,
    onConfirmar: (List<DiaSemana>) -> Unit,
    onDismiss: () -> Unit
) {
    val diasSelecionados = remember { mutableStateListOf<DiaSemana>() }

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Copiar ${diaOrigem.descricao}") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Selecione os dias para copiar os horários:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                diasDisponiveis
                    .filter { it != diaOrigem }
                    .forEach { dia ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (dia in diasSelecionados) diasSelecionados.remove(dia)
                                    else diasSelecionados.add(dia)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = dia in diasSelecionados,
                                onCheckedChange = { checked ->
                                    if (checked) diasSelecionados.add(dia) else diasSelecionados.remove(
                                        dia
                                    )
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(dia.descricao)
                        }
                    }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = {
                        diasSelecionados.clear()
                        diasSelecionados.addAll(diasDisponiveis.filter { it != diaOrigem && it.isDiaUtil })
                    }) { Text("Dias úteis", maxLines = 1) }
                    TextButton(onClick = {
                        diasSelecionados.clear()
                        diasSelecionados.addAll(diasDisponiveis.filter { it != diaOrigem })
                    }) { Text("Todos", maxLines = 1) }
                    TextButton(onClick = { diasSelecionados.clear() }) {
                        Text(
                            "Limpar",
                            maxLines = 1
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(diasSelecionados.toList()) },
                enabled = diasSelecionados.isNotEmpty()
            ) {
                Text("Copiar (${diasSelecionados.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CargaHorariaPage(
    uiState: OnboardingUiState,
    onCargaChange: (Int) -> Unit,
    onAcrescimoChange: (Int) -> Unit,
    onJornadaMaximaChange: (Int) -> Unit,
    onTurnoMaximoChange: (Int) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.Schedule,
            "Carga horária",
            "Defina os limites de duração da sua jornada diária."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(
            Icons.Default.Schedule,
            "Jornada de trabalho (tempo entre Entrada e Saída)",
            info = Pair(
                "Parâmetros da jornada",
                "Estes valores definem a duração esperada e os tetos da sua jornada diária. São usados nos cálculos de saldo e nas alertas do app."
            )
        ) {
            SliderComInfo(
                label = "Jornada diária",
                infoTitle = "Jornada horária diária",
                infoMessage = "Duração da jornada num dia de trabalho normal. É o tempo esperado entre início e fim do expediente, descontando intervalos.",
                valor = uiState.cargaHorariaDiaria,
                range = 15f..720f,
                onValorChange = { onCargaChange(it.toInt()) },
                formatar = { formatarMinutos(it) }
            )
            SliderSpace()
            SliderComInfo(
                label = "Acréscimo - dias ponte",
                infoTitle = "Acréscimo dias ponte",
                infoMessage = "Carga horária adicional aplicada aos dias úteis para compensar dias ponte. Entra no cálculo da jornada planejada do dia.",
                valor = uiState.acrescimoMinutosDiasPontes,
                range = 0f..60f,
                onValorChange = { onAcrescimoChange(it.toInt()) },
                formatar = { uiState.acrescimoMinutosDiasPontesFormatado }
            )
        }
        Spacer(Modifier.height(16.dp))
        OnboardingAdvancedSection(
            title = "Limites avançados",
            subtitle = "Ajuste tetos, turno contínuo e acréscimo de dias ponte."
        ) {
            SliderComInfo(
                label = "Jornada máxima diária",
                infoTitle = "Jornada máxima diária",
                infoMessage = "Teto de horas que podem ser registradas por dia, incluindo horas extras. Registros acima deste limite serão sinalizados.",
                valor = uiState.jornadaMaximaDiariaMinutos,
                range = 15f..720f,
                onValorChange = { onJornadaMaximaChange(it.toInt()) },
                formatar = { formatarMinutos(it) }
            )
            SliderSpace()
            SliderComInfo(
                label = "Turno máximo",
                infoTitle = "Turno máximo",
                infoMessage = "Tempo máximo de trabalho contínuo sem intervalo. Ao ultrapassar esse valor, o app pode sinalizar a necessidade de descanso.",
                valor = uiState.turnoMaximoMinutos,
                range = 0f..uiState.cargaHorariaDiaria.coerceAtLeast(1).toFloat(),
                onValorChange = { onTurnoMaximoChange(it.toInt()) },
                formatar = { formatarMinutos(it) }
            )
        }
    }
}

@Composable
private fun IntervalosToleranciasPage(
    uiState: OnboardingUiState,
    onIntervaloAlmocoChange: (Int) -> Unit,
    onIntervaloDescansoChange: (Int) -> Unit,
    onInterjornadaChange: (Int) -> Unit,
    onToleranciaRetornoChange: (Int) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.AccessTime,
            "Intervalos e tolerâncias",
            "Configure os tempos de pausa e as margens de flexibilidade aceitas nos cálculos."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(
            Icons.Default.AccessTime,
            "Intervalos e tolerância",
            info = Pair(
                "O que são intervalos mínimos",
                "Tempo mínimo que cada pausa deve ter para ser considerada regular. Pausas abaixo do mínimo serão sinalizadas no relatório."
            )
        ) {
            SliderComInfo(
                label = "Intervalo mínimo almoço",
                infoTitle = "Intervalo mínimo almoço",
                infoMessage = "Duração mínima que o intervalo de almoço deve ter. Se o retorno for antes deste tempo, o registro será marcado como irregular.",
                valor = uiState.intervaloMinimoAlmocoMinutos,
                range = 15f..120f,
                onValorChange = { onIntervaloAlmocoChange(it.toInt()) },
                formatar = { formatarMinutos(it) }
            )
            SliderSpace()
            SliderComInfo(
                label = "Tolerância retorno almoço",
                infoTitle = "Tolerância retorno do almoço",
                infoMessage = "Atraso tolerado no retorno do intervalo antes de ser contabilizado como atraso. Ex: 5 min → retorno até 5 min atrasado é aceito.",
                valor = uiState.toleranciaRetornoIntervaloMinutos,
                range = 0f..40f,
                onValorChange = { onToleranciaRetornoChange(it.toInt()) },
                formatar = { formatarMinutos(it) }
            )
            SliderSpace()
            SliderComInfo(
                label = "Intervalo mínimo descanso",
                infoTitle = "Intervalo mínimo descanso",
                infoMessage = "Pausa obrigatória de descanso além do almoço, quando previsto no contrato ou convenção coletiva.",
                valor = uiState.intervaloMinimoDescansoMinutos,
                range = 0f..30f,
                onValorChange = { onIntervaloDescansoChange(it.toInt()) },
                formatar = { formatarMinutos(it) }
            )
            SliderSpace()
            SliderComInfo(
                label = "Interjornada mínima",
                infoTitle = "Interjornada mínima",
                infoMessage = "Tempo mínimo obrigatório entre o fim de um turno e o início do próximo dia de trabalho. A CLT prevê 11 horas (660 minutos).",
                valor = uiState.intervaloMinimoInterjornadaMinutos,
                range = 0f..720f,
                onValorChange = { onInterjornadaChange(it.toInt()) },
                formatar = { formatarMinutos(it) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FechamentoBancoPage(
    uiState: OnboardingUiState,
    onDiaFechamentoChange: (Int) -> Unit,
    onPrimeiroDiaSemanaChange: (DiaSemana) -> Unit,
    onZerarSaldoChange: (Boolean) -> Unit,
    onOcultarSaldoChange: (Boolean) -> Unit,
    onBancoHorasChange: (Boolean) -> Unit,
    onProgressoCicloBancoChange: (Float) -> Unit,
    onDataInicioCicloBancoChange: (LocalDate?) -> Unit,
    onHabilitarSugestaoAjusteChange: (Boolean) -> Unit,
    onSaldoInicialHorasChange: (Int) -> Unit,
    onSaldoInicialMinutosChange: (Int) -> Unit,
    onSaldoInicialIsCreditoChange: (Boolean) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.AccountBalance,
            "Fechamento e banco",
            "Configure como o saldo será exibido e quando o ciclo recomeça."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(
            Icons.Default.AccountBalance,
            "Fechamento e saldo",
            info = Pair(
                "Período de apuração",
                "Define como o app divide o mês para fins de cálculo de saldo e geração de relatórios."
            )
        ) {
            SliderComInfo(
                label = "Dia de início do mês RH",
                infoTitle = "Mês RH",
                infoMessage = "Dia do mês em que começa o período de apuração do RH. Você pode escolher de 1 a 30. Em meses sem o dia escolhido, como fevereiro, o app usa o último dia válido do mês.",
                valor = uiState.diaFechamentoRH,
                range = 1f..30f,
                onValorChange = { onDiaFechamentoChange(it.toInt()) },
                formatar = { "Dia $it" },
                steps = 28
            )
            Text(
                "Quando o mês não tiver esse dia, será usado o último dia válido.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Primeiro dia da semana",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                DiaSemana.entries.forEach { dia ->
                    FilterChip(
                        selected = uiState.primeiroDiaSemana == dia,
                        onClick = { onPrimeiroDiaSemanaChange(dia) },
                        label = { Text(dia.descricaoCurta) })
                }
            }
            Spacer(Modifier.height(12.dp))
            OnboardingAdvancedSection(
                title = "Preferências de saldo",
                subtitle = "Opções para zerar ou ocultar saldos acumulados."
            ) {
                ToggleItem(
                    Icons.Default.AccountBalance,
                    "Zerar saldo no fechamento RH",
                    "Reinicia o saldo ao fim de cada período.",
                    uiState.zerarSaldoPeriodoRH,
                    onZerarSaldoChange,
                    info = Pair(
                        "Zerar saldo no fechamento",
                        "Quando ativado, o saldo de horas é zerado ao fim de cada período RH. O histórico é mantido, mas o acumulado recomeça do zero."
                    )
                )
                ToggleItem(
                    Icons.Default.AccountBalance,
                    "Ocultar saldo total na home",
                    "Esconde o saldo acumulado na tela inicial.",
                    uiState.ocultarSaldoTotal,
                    onOcultarSaldoChange,
                    info = Pair(
                        "Ocultar saldo total",
                        "Esconde o número total acumulado na tela principal, exibindo apenas o saldo do período atual."
                    )
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        SectionCard(
            Icons.Default.History,
            "Banco de horas",
            info = Pair(
                "O que é banco de horas",
                "Controla créditos e débitos de horas. Horas extras viram créditos; saídas antecipadas geram débitos. O saldo acumulado pode ser compensado com folgas."
            )
        ) {
            ToggleItem(
                Icons.Default.History,
                "Habilitar banco de horas",
                "Controla créditos, débitos e saldo acumulado.",
                uiState.bancoHorasHabilitado,
                onBancoHorasChange,
                info = Pair(
                    "Banco de horas",
                    "Controla créditos e débitos de horas. Horas extras viram créditos; saídas antecipadas geram débitos. O saldo acumulado pode ser compensado com folgas ou pagamentos."
                )
            )
            AnimatedVisibility(
                uiState.bancoHorasHabilitado,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    OnboardingAdvancedSection(
                        title = "Ciclo do banco",
                        subtitle = "Defina período de compensação e sugestões automáticas."
                    ) {
                        CicloBancoSlider(
                            uiState.progressoCicloBanco,
                            uiState.labelCicloBanco,
                            onProgressoCicloBancoChange
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedDatePicker(
                            value = uiState.dataInicioCicloBancoAtual,
                            onValueChange = onDataInicioCicloBancoChange,
                            label = "Início do ciclo atual"
                        )
                        Spacer(Modifier.height(12.dp))
                        ToggleItem(
                            Icons.Default.History,
                            "Sugestão de ajuste automático",
                            "Sugere compensações perto do fim do ciclo.",
                            uiState.habilitarSugestaoAjuste,
                            onHabilitarSugestaoAjusteChange,
                            info = Pair(
                                "Sugestão de ajuste",
                                "Perto do fim do ciclo, o app notificará e sugerirá compensações se houver saldo positivo ou negativo significativo."
                            )
                        )
                    }
                }
            }
            AnimatedVisibility(
                uiState.bancoHorasHabilitado,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    androidx.compose.material3.HorizontalDivider()
                    Spacer(Modifier.height(16.dp))
                    SaldoInicialStepperField(
                        uiState = uiState,
                        onHorasChange = onSaldoInicialHorasChange,
                        onMinutosChange = onSaldoInicialMinutosChange,
                        onCreditoChange = onSaldoInicialIsCreditoChange
                    )
                }
            }
        }
    }
}


@Composable
private fun SaldoInicialStepperField(
    uiState: OnboardingUiState,
    onHorasChange: (Int) -> Unit,
    onMinutosChange: (Int) -> Unit,
    onCreditoChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Saldo inicial (opcional)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            InfoTooltipIcon(
                "Saldo inicial",
                "Use este campo se você já tinha saldo acumulado antes de começar a usar o app."
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = "Informe crédito ou débito inicial em horas e minutos. Zero mantém o banco começando sem saldo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = uiState.saldoInicialIsCredito,
                onClick = { onCreditoChange(true) },
                label = { Text("Crédito +") }
            )
            FilterChip(
                selected = !uiState.saldoInicialIsCredito,
                onClick = { onCreditoChange(false) },
                label = { Text("Débito -") }
            )
        }

        Spacer(Modifier.height(14.dp))

        OnboardingGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Horas", style = MaterialTheme.typography.labelSmall)
                    NumberPicker(
                        value = uiState.saldoInicialHoras,
                        onValueChange = { onHorasChange(it.coerceIn(0, 999)) },
                        range = 0..999,
                        modifier = Modifier.width(72.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(":", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.width(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Minutos", style = MaterialTheme.typography.labelSmall)
                    NumberPicker(
                        value = uiState.saldoInicialMinutos,
                        onValueChange = { onMinutosChange(it.coerceIn(0, 59)) },
                        range = 0..59,
                        modifier = Modifier.width(72.dp)
                    )
                }
            }

            if (uiState.temSaldoInicial) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Saldo: ${if (uiState.saldoInicialIsCredito) "+" else "-"}${uiState.saldoInicialHoras}h ${uiState.saldoInicialMinutos}min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (uiState.saldoInicialIsCredito)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun OpcoesRegistroPage(
    uiState: OnboardingUiState,
    onNsrChange: (Boolean) -> Unit,
    onTipoNsrChange: (TipoNsr) -> Unit,
    onLocalizacaoChange: (Boolean) -> Unit,
    onLocalizacaoAutomaticaChange: (Boolean) -> Unit,
    onRaioGeofencingChange: (Int) -> Unit,
    onFotoChange: (Boolean) -> Unit,
    onFotoObrigatoriaChange: (Boolean) -> Unit,
    onComentarioChange: (Boolean) -> Unit,
    onExigeJustificativaChange: (Boolean) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.Settings,
            "Opções de registro",
            "Personalize o que será capturado ao bater ponto."
        )
        Spacer(Modifier.height(24.dp))
        OnboardingAdvancedSection(
            title = "NSR",
            subtitle = "Use se sua empresa exige Número Sequencial de Registro."
        ) {
            ToggleItem(
                Icons.Default.Info,
                "Habilitar NSR",
                "Permite informar Número Sequencial de Registro.",
                uiState.nsrHabilitado,
                onNsrChange
            )
            AnimatedVisibility(uiState.nsrHabilitado) {
                Column(Modifier.padding(top = 8.dp)) {
                    RadioRow(
                        "Apenas números",
                        uiState.tipoNsr == TipoNsr.NUMERICO
                    ) { onTipoNsrChange(TipoNsr.NUMERICO) }
                    RadioRow(
                        "Alfanumérico",
                        uiState.tipoNsr == TipoNsr.ALFANUMERICO
                    ) { onTipoNsrChange(TipoNsr.ALFANUMERICO) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionCard(Icons.Default.PinDrop, "Localização") {
            ToggleItem(
                Icons.Default.LocationOn,
                "Habilitar localização",
                "Captura GPS no momento do registro.",
                uiState.localizacaoHabilitada,
                onLocalizacaoChange
            )
            AnimatedVisibility(uiState.localizacaoHabilitada) {
                Column {
                    OnboardingAdvancedSection(
                        title = "Geofence automático",
                        subtitle = "Ative registro automático e ajuste o raio do local."
                    ) {
                        ToggleItem(
                            Icons.Default.LocationOn,
                            "Localização automática",
                            "Registra sem intervenção quando estiver no local.",
                            uiState.localizacaoAutomatica,
                            onLocalizacaoAutomaticaChange,
                            info = Pair(
                                "Localização automática",
                                "Quando você entrar na área definida ao redor do trabalho, o app registra o ponto automaticamente, sem precisar abrir o app."
                            )
                        )
                        SliderComInfo(
                            label = "Raio de geofencing",
                            infoTitle = "Raio de geofencing",
                            infoMessage = "Raio em metros da área circular ao redor do endereço do trabalho. Dentro desse raio o app reconhece que você está no local.",
                            valor = uiState.raioGeofencing,
                            range = 50f..1000f,
                            onValorChange = { onRaioGeofencingChange(it.toInt()) },
                            formatar = { "${it.toInt()} m" }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionCard(Icons.Default.CameraAlt, "Foto e comentários") {
            ToggleItem(
                Icons.Default.CameraAlt,
                "Habilitar foto",
                "Captura foto no momento do registro.",
                uiState.fotoHabilitada,
                onFotoChange
            )
            ToggleItem(
                Icons.AutoMirrored.Filled.Comment,
                "Comentários",
                "Permite observações no registro.",
                uiState.comentarioHabilitado,
                onComentarioChange
            )
            OnboardingAdvancedSection(
                title = "Regras de comprovação",
                subtitle = "Foto obrigatória e justificativas para inconsistências."
            ) {
                AnimatedVisibility(uiState.fotoHabilitada) {
                    ToggleItem(
                        Icons.Default.CameraAlt,
                        "Foto obrigatória",
                        "Impede registro sem foto.",
                        uiState.fotoObrigatoria,
                        onFotoObrigatoriaChange,
                        info = Pair(
                            "Foto obrigatória",
                            "Se ativado, não é possível salvar o registro de ponto sem tirar uma foto no momento."
                        )
                    )
                }
                ToggleItem(
                    Icons.Default.ErrorOutline,
                    "Justificativa em inconsistências",
                    "Solicita justificativa quando algo foge do padrão.",
                    uiState.exigeJustificativaInconsistencia,
                    onExigeJustificativaChange,
                    info = Pair(
                        "Justificativa em inconsistências",
                        "Quando o registro não segue o padrão esperado (fora do horário usual, sem localização, etc.), o app pedirá uma explicação."
                    )
                )
            }
        }
    }
}

@Composable
private fun CloudSyncPage(
    uiState: OnboardingUiState,
    onHabilitadoChange: (Boolean) -> Unit,
    onProvedorChange: (ProvedorNuvem) -> Unit,
    onAutenticar: (ProvedorNuvem) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.CloudUpload,
            "Backup na nuvem",
            "Conecte um serviço agora se quiser deixar o backup automático pronto."
        )
        Spacer(Modifier.height(24.dp))
        ToggleItem(
            Icons.Default.CloudUpload,
            "Backup automático",
            "Ativa o backup depois que a configuração for finalizada.",
            uiState.backupNuvemHabilitado,
            onHabilitadoChange,
            info = Pair(
                "Backup automático",
                "O app enviará uma cópia criptografada dos seus dados para a nuvem escolhida após cada atualização importante. Acontece silenciosamente em segundo plano."
            )
        )
        AnimatedVisibility(
            uiState.backupNuvemHabilitado,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(Modifier.padding(top = 16.dp)) {
                Text(
                    "Escolha um provedor:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                ProvedorNuvem.entries.forEach { provedor ->
                    val isSelected = uiState.provedorSelecionado == provedor
                    val conta = when (provedor) {
                        ProvedorNuvem.GOOGLE_DRIVE -> uiState.contaGoogle
                        ProvedorNuvem.DROPBOX -> uiState.contaDropbox
                        ProvedorNuvem.ONEDRIVE -> uiState.contaOneDrive
                    }
                    val conectado = when (provedor) {
                        ProvedorNuvem.GOOGLE_DRIVE -> uiState.isGoogleAutenticado
                        ProvedorNuvem.DROPBOX -> uiState.isDropboxAutenticado
                        ProvedorNuvem.ONEDRIVE -> uiState.isOneDriveAutenticado
                    }
                    CloudProviderSelectionCard(
                        provedor = provedor,
                        isSelected = isSelected,
                        isConnected = conectado,
                        conta = conta,
                        onClick = { onProvedorChange(provedor) }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(8.dp))
                CloudProviderCard(uiState, uiState.provedorSelecionado, onAutenticar)
            }
        }
        Spacer(Modifier.height(16.dp))
        InfoCard(
            Icons.Default.Info,
            "Sem envio agora",
            "A conexão é opcional. O primeiro backup só será agendado depois que o emprego e a jornada forem criados."
        )
    }
}

@Composable
private fun CloudProviderSelectionCard(
    provedor: ProvedorNuvem,
    isSelected: Boolean,
    isConnected: Boolean,
    conta: String?,
    onClick: () -> Unit
) {
    val borderModifier = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
    } else {
        Modifier
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected)
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else
            MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .then(borderModifier)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isConnected) Icons.Default.CloudDone else Icons.Default.Cloud,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    provedor.titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (isConnected && conta != null) conta else "Não conectado",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isConnected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Conectado",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
            }
            RadioButton(selected = isSelected, onClick = onClick)
        }
    }
}

@Composable
private fun CloudProviderCard(
    uiState: OnboardingUiState,
    provedor: ProvedorNuvem,
    onAutenticar: (ProvedorNuvem) -> Unit
) {
    val conta = when (provedor) {
        ProvedorNuvem.GOOGLE_DRIVE -> uiState.contaGoogle
        ProvedorNuvem.DROPBOX -> uiState.contaDropbox
        ProvedorNuvem.ONEDRIVE -> uiState.contaOneDrive
    }
    val conectado = when (provedor) {
        ProvedorNuvem.GOOGLE_DRIVE -> uiState.isGoogleAutenticado
        ProvedorNuvem.DROPBOX -> uiState.isDropboxAutenticado
        ProvedorNuvem.ONEDRIVE -> uiState.isOneDriveAutenticado
    }
    val isLoading = uiState.autenticandoProvedor == provedor
    SectionCard(if (conectado) Icons.Default.CloudDone else Icons.Default.Cloud, provedor.titulo) {
        Text(
            text = if (conectado) "Conectado como ${conta ?: "conta autorizada"}" else "Autorize o Meu Ponto a criar e ler arquivos de backup neste provedor.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (uiState.erroNuvem != null && uiState.provedorSelecionado == provedor) {
            Spacer(Modifier.height(8.dp))
            Text(
                uiState.erroNuvem,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { onAutenticar(provedor) },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Conectando...")
            } else {
                Icon(
                    if (conectado) Icons.Default.Check else Icons.Default.CloudUpload,
                    null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(if (conectado) "Reconectar" else "Conectar ${provedor.titulo}")
            }
        }
    }
}

@Composable
private fun PrivacidadePage(
    consentimentoAceito: Boolean,
    onConsentimentoChange: (Boolean) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.Lock,
            "Quase pronto!",
            "Revise como o Meu Ponto trata seus dados antes de começar."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(Icons.Default.Lock, "Dados que podem ser tratados") {
            listOf(
                "Horários de registro de ponto",
                "Localização aproximada, somente se autorizada",
                "Fotos de comprovantes, somente se habilitado",
                "Configurações de jornada e emprego",
                "Dados de conta de nuvem, se você conectar um provedor"
            ).forEach { BulletText(it) }
        }
        Spacer(Modifier.height(14.dp))
        SectionCard(Icons.Default.Info, "O Meu Ponto") {
            Text(
                "é uma ferramenta de controle pessoal e conferência. Não substitui o sistema oficial de ponto da empresa e não possui valor legal como registro empregatício oficial.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(18.dp))
        Surface(
            onClick = { onConsentimentoChange(!consentimentoAceito) },
            shape = RoundedCornerShape(14.dp),
            color = if (consentimentoAceito) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = consentimentoAceito, onCheckedChange = onConsentimentoChange)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Li e concordo com a Política de Privacidade do Meu Ponto",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (consentimentoAceito) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun InfoTooltipIcon(infoTitle: String, infoMessage: String) {
    var showDialog by remember { mutableStateOf(false) }
    if (showDialog) {
        ThemedAlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    infoTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    infoMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text("Entendi") }
            }
        )
    }
    IconButton(
        onClick = { showDialog = true },
        modifier = Modifier.size(32.dp)
    ) {
        Icon(
            Icons.Default.Info,
            contentDescription = "Mais informações sobre $infoTitle",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun SliderComInfo(
    label: String,
    infoTitle: String,
    infoMessage: String,
    valor: Int,
    range: ClosedFloatingPointRange<Float>,
    onValorChange: (Float) -> Unit,
    formatar: (Int) -> String,
    steps: Int = 0
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                InfoTooltipIcon(infoTitle, infoMessage)
            }
            ValueChip(formatar(valor))
        }
        UnitStepperSlider(
            value = valor.toFloat(),
            onValueChange = onValorChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SectionCard(
    icon: ImageVector,
    title: String,
    info: Pair<String, String>? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    OnboardingGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBox(icon, size = 44)
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (info != null) {
                InfoTooltipIcon(info.first, info.second)
            }
        }
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun ToggleItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    info: Pair<String, String>? = null
) {
    val adaptive = LocalAdaptiveInfo.current
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(18.dp),
        color = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        val iconAndText: @Composable RowScope.() -> Unit = {
            OnboardingIconTile(
                icon = icon,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 46.dp,
                iconSize = 23.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (info != null) {
                        InfoTooltipIcon(info.first, info.second)
                    }
                }
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (adaptive.isLargeFont) {
            Column(
                Modifier.padding(
                    horizontal = adaptive.cardPadding,
                    vertical = adaptive.cardPadding
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, content = iconAndText)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Switch(checked = checked, onCheckedChange = onCheckedChange)
                }
            }
        } else {
            Row(
                Modifier.padding(horizontal = adaptive.cardPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                iconAndText()
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
        }
    }
}

@Composable
private fun InfoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    OnboardingGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBox(icon, size = 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text(action) }
        }
    }
}

@Composable
private fun RadioRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun BulletText(text: String) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Text(
            "•",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun IconBox(icon: ImageVector, size: Int = 44) {
    OnboardingIconTile(
        icon = icon,
        size = size.dp,
        iconSize = (size - 18).dp
    )
}

@Composable
private fun SliderSpace() {
    Spacer(Modifier.height(16.dp))
}
