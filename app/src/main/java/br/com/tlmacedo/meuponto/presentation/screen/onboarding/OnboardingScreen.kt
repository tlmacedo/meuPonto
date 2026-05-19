package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.CicloBancoSlider
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.OutlinedDatePicker
import br.com.tlmacedo.meuponto.presentation.components.SliderComLabel
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val TOTAL_PAGES = 9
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
    val uiState by viewModel.uiState.collectAsState()
    val pagerState = rememberPagerState(pageCount = { TOTAL_PAGES })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val mainViewModel: MainViewModel = hiltViewModel(context as FragmentActivity)
    var dropboxCodeVerifier by remember { mutableStateOf("") }
    var oneDriveCodeVerifier by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        scope.launch { pagerState.animateScrollToPage(8) }
    }

    val googleAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result -> viewModel.onGoogleAuthResult(result.data) }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is OnboardingEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                OnboardingEvent.SolicitarAutenticacaoGoogle -> {
                    @Suppress("DEPRECATION")
                    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestEmail()
                        .requestScopes(Scope(DriveScopes.DRIVE_FILE))
                        .build()
                    @Suppress("DEPRECATION")
                    googleAuthLauncher.launch(GoogleSignIn.getClient(context, gso).signInIntent)
                }

                is OnboardingEvent.SolicitarAutenticacaoDropbox -> {
                    dropboxCodeVerifier = evento.codeVerifier
                    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(evento.authUrl))
                }

                is OnboardingEvent.SolicitarAutenticacaoOneDrive -> {
                    oneDriveCodeVerifier = evento.codeVerifier
                    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(evento.authUrl))
                }
            }
        }
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.oauthDeepLink.collectLatest { uri ->
            val code = uri.getQueryParameter("code")
            when (uri.host) {
                "dropbox-auth" -> viewModel.onDropboxAuthResult(code, dropboxCodeVerifier)
                "onedrive-auth" -> viewModel.onOneDriveAuthResult(code, oneDriveCodeVerifier)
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
                visible = currentPage > 0,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OnboardingProgressHeader(currentPage = currentPage, totalPages = TOTAL_PAGES)
            }
        },
        bottomBar = {
            OnboardingBottomBar(
                currentPage = currentPage,
                totalPages = TOTAL_PAGES,
                canContinue = when (currentPage) {
                    1 -> uiState.nomeUsuario.isNotBlank()
                    2 -> uiState.nomeEmprego.isNotBlank()
                    3 -> uiState.horarios.any { it.ativo }
                    8 -> uiState.consentimentoLgpdAceito
                    else -> true
                },
                onNext = {
                    when (currentPage) {
                        in 0..6 -> scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                        7 -> {
                            val perms = mutableListOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                perms.add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            permissionLauncher.launch(perms.toTypedArray())
                        }

                        8 -> viewModel.concluirOnboarding()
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

                3 -> VigenciaHorariosPage(
                    uiState,
                    viewModel::onVersaoDescricaoChange,
                    viewModel::onDataInicioVersaoChange,
                    viewModel::onDataFimVersaoChange,
                    viewModel::onHorarioDiaChange,
                    viewModel::onHorarioDiaToggle
                )

                4 -> JornadaCargaPage(
                    uiState,
                    viewModel::onCargaHorariaDiariaChange,
                    viewModel::onAcrescimoDiasPontesChange,
                    viewModel::onJornadaMaximaDiariaChange,
                    viewModel::onIntervaloMinimoAlmocoChange,
                    viewModel::onIntervaloMinimoDescansoChange,
                    viewModel::onToleranciaRetornoIntervaloChange,
                    viewModel::onToleranciaIntervaloMaisChange,
                    viewModel::onIntervaloMinimoInterjornadaChange,
                    viewModel::onTurnoMaximoChange
                )

                5 -> FechamentoBancoPage(
                    uiState,
                    viewModel::onDiaFechamentoRHChange,
                    viewModel::onPrimeiroDiaSemanaChange,
                    viewModel::onZerarSaldoPeriodoRHChange,
                    viewModel::onOcultarSaldoTotalChange,
                    viewModel::onBancoHorasHabilitadoChange,
                    viewModel::onProgressoCicloBancoChange,
                    viewModel::onDataInicioCicloBancoChange,
                    viewModel::onHabilitarSugestaoAjusteChange
                )

                6 -> OpcoesRegistroPage(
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

                7 -> CloudSyncPage(
                    uiState,
                    viewModel::onBackupNuvemHabilitadoChange,
                    viewModel::onProvedorSelecionadoChange,
                    viewModel::autenticarProvedor
                )

                8 -> PrivacidadePage(
                    uiState.consentimentoLgpdAceito,
                    viewModel::onConsentimentoLgpdAceito
                )
            }
        }
    }
}

@Composable
private fun OnboardingProgressHeader(currentPage: Int, totalPages: Int) {
    val progress by animateFloatAsState(
        targetValue = currentPage.toFloat() / (totalPages - 1),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "progress"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Configuração inicial",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "$currentPage de ${totalPages - 1}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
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
        currentPage == 7 -> "Permissões e privacidade"
        isLastPage -> "Finalizar"
        else -> "Próximo"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (currentPage > 0) {
            TextButton(onClick = onBack) {
                Text(
                    "Voltar",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        } else {
            Spacer(Modifier.width(72.dp))
        }

        Button(
            onClick = onNext,
            enabled = canContinue,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            if (!isLastPage && currentPage > 0) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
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
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(46.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
private fun WelcomePage() {
    PageColumn {
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Timer,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            "Meu Ponto",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Text(
            "Banco de Horas",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(36.dp))
        WelcomeFeatureItem(
            Icons.Default.AccessTime,
            "Registre ponto com precisão",
            "Entrada, saída e intervalos com foto, GPS e NSR opcionais"
        )
        Spacer(Modifier.height(16.dp))
        WelcomeFeatureItem(
            Icons.Default.AccountBalance,
            "Banco de horas completo",
            "Saldo diário, mensal e acumulado sempre atualizado"
        )
        Spacer(Modifier.height(16.dp))
        WelcomeFeatureItem(
            Icons.Default.CloudUpload,
            "Backup opcional na nuvem",
            "Conecte Google Drive, Dropbox ou OneDrive durante a configuração"
        )
        Spacer(Modifier.height(28.dp))
        Text(
            "Levará menos de 3 minutos para configurar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WelcomeFeatureItem(icon: ImageVector, title: String, description: String) {
    ThemedCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBox(icon)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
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
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.emailUsuario,
            onValueChange = onEmailChange,
            label = { Text("E-mail") },
            placeholder = { Text("Ex: joao@gmail.com") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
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
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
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

    PageColumn {
        OnboardingHero(
            Icons.Default.Schedule,
            "Vigência e horários",
            "Defina quando esta jornada começa e quais dias fazem parte da sua escala."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(Icons.Default.CalendarMonth, "Vigência e identificação") {
            OutlinedTextField(
                value = uiState.versaoDescricao,
                onValueChange = onDescricaoChange,
                label = { Text("Descrição da versão") },
                placeholder = { Text("Ex: Contrato atual") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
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
        Spacer(Modifier.height(16.dp))
        SectionCard(Icons.Default.Timer, "Escala e horários padrão") {
            uiState.horarios.forEachIndexed { index, horario ->
                HorarioDiaRow(
                    horario = horario,
                    onClick = { if (horario.ativo) horarioEmEdicao = horario },
                    onToggle = { onHorarioToggle(horario.diaSemana, it) }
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
    var draft by remember(horario) { mutableStateOf(horario) }
    var campoHora by remember { mutableStateOf<String?>(null) }
    campoHora?.let { campo ->
        val horaInicial = when (campo) {
            "entrada" -> draft.entradaIdeal
            "saida_intervalo" -> draft.saidaIntervaloIdeal
            "volta_intervalo" -> draft.voltaIntervaloIdeal
            else -> draft.saidaIdeal
        } ?: LocalTime.of(8, 0)
        TimePickerDialog(
            titulo = when (campo) {
                "entrada" -> "Entrada"
                "saida_intervalo" -> "Saída para intervalo"
                "volta_intervalo" -> "Volta do intervalo"
                else -> "Saída"
            },
            horaInicial = horaInicial,
            onConfirm = { hora ->
                draft = when (campo) {
                    "entrada" -> draft.copy(entradaIdeal = hora)
                    "saida_intervalo" -> draft.copy(saidaIntervaloIdeal = hora)
                    "volta_intervalo" -> draft.copy(voltaIntervaloIdeal = hora)
                    else -> draft.copy(saidaIdeal = hora)
                }
                campoHora = null
            },
            onDismiss = { campoHora = null }
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(draft.diaSemana.descricao) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SliderComLabel(
                    "Carga do dia",
                    draft.cargaHorariaMinutos,
                    0f..720f,
                    { draft = draft.copy(cargaHorariaMinutos = it.toInt()) },
                    { formatarMinutos(it) })
                TimeEditRow("Entrada", draft.entradaIdeal) { campoHora = "entrada" }
                TimeEditRow("Saída p/ intervalo", draft.saidaIntervaloIdeal) {
                    campoHora = "saida_intervalo"
                }
                TimeEditRow("Volta do intervalo", draft.voltaIntervaloIdeal) {
                    campoHora = "volta_intervalo"
                }
                TimeEditRow("Saída", draft.saidaIdeal) { campoHora = "saida" }
            }
        },
        confirmButton = { Button(onClick = { onSalvar(draft) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun HorarioDiaRow(
    horario: OnboardingHorarioDia,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = horario.ativo, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                horario.diaSemana.descricao,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${formatarMinutos(horario.cargaHorariaMinutos)} • ${horario.resumo}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(checked = horario.ativo, onCheckedChange = onToggle)
    }
}

@Composable
private fun TimeEditRow(label: String, hora: LocalTime?, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.AccessTime,
                null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(
                hora?.format(FORMATO_HORA) ?: "--:--",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun JornadaCargaPage(
    uiState: OnboardingUiState,
    onCargaChange: (Int) -> Unit,
    onAcrescimoChange: (Int) -> Unit,
    onJornadaMaximaChange: (Int) -> Unit,
    onIntervaloAlmocoChange: (Int) -> Unit,
    onIntervaloDescansoChange: (Int) -> Unit,
    onToleranciaRetornoChange: (Int) -> Unit,
    onToleranciaHoraExtraChange: (Int) -> Unit,
    onInterjornadaChange: (Int) -> Unit,
    onTurnoMaximoChange: (Int) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.Tune,
            "Jornada e carga horária",
            "Ajuste limites, intervalos e tolerâncias usados nos cálculos."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(Icons.Default.Schedule, "Jornada e carga horária") {
            SliderComLabel(
                "Carga horária diária",
                uiState.cargaHorariaDiaria,
                15f..720f,
                { onCargaChange(it.toInt()) },
                { formatarMinutos(it) })
            SliderSpace()
            SliderComLabel(
                "Acréscimo diário (dias ponte)",
                uiState.acrescimoMinutosDiasPontes,
                0f..60f,
                { onAcrescimoChange(it.toInt()) },
                { uiState.acrescimoMinutosDiasPontesFormatado })
            SliderSpace()
            SliderComLabel(
                "Jornada máxima diária",
                uiState.jornadaMaximaDiariaMinutos,
                15f..720f,
                { onJornadaMaximaChange(it.toInt()) },
                { formatarMinutos(it) })
            SliderSpace()
            SliderComLabel(
                "Intervalo mínimo almoço",
                uiState.intervaloMinimoAlmocoMinutos,
                15f..120f,
                { onIntervaloAlmocoChange(it.toInt()) },
                { formatarMinutos(it) })
            SliderSpace()
            SliderComLabel(
                "Intervalo mínimo de descanso",
                uiState.intervaloMinimoDescansoMinutos,
                0f..30f,
                { onIntervaloDescansoChange(it.toInt()) },
                { formatarMinutos(it) })
            SliderSpace()
            SliderComLabel(
                "Tolerância de retorno do almoço",
                uiState.toleranciaRetornoIntervaloMinutos,
                0f..40f,
                { onToleranciaRetornoChange(it.toInt()) },
                { formatarMinutos(it) })
            SliderSpace()
            SliderComLabel(
                "Tolerância para hora extra",
                uiState.toleranciaIntervaloMaisMinutos,
                0f..30f,
                { onToleranciaHoraExtraChange(it.toInt()) },
                { formatarMinutos(it) })
            SliderSpace()
            SliderComLabel(
                "Interjornada mínima",
                uiState.intervaloMinimoInterjornadaMinutos,
                0f..720f,
                { onInterjornadaChange(it.toInt()) },
                { formatarMinutos(it) })
            SliderSpace()
            SliderComLabel(
                "Turno máximo",
                uiState.turnoMaximoMinutos,
                0f..uiState.cargaHorariaDiaria.coerceAtLeast(1).toFloat(),
                { onTurnoMaximoChange(it.toInt()) },
                { formatarMinutos(it) })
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
    onHabilitarSugestaoAjusteChange: (Boolean) -> Unit
) {
    PageColumn {
        OnboardingHero(
            Icons.Default.AccountBalance,
            "Fechamento e banco",
            "Configure como o saldo será exibido e quando o ciclo recomeça."
        )
        Spacer(Modifier.height(24.dp))
        SectionCard(Icons.Default.AccountBalance, "Fechamento e saldo") {
            Text(
                "Dia de início do mês RH",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                NumberPicker(
                    value = uiState.diaFechamentoRH,
                    onValueChange = onDiaFechamentoChange,
                    range = 1..28
                )
            }
            Text(
                "Dia ${uiState.diaFechamentoRH} de cada mês",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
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
            ToggleItem(
                Icons.Default.AccountBalance,
                "Zerar saldo no fechamento RH",
                "Reinicia o saldo ao fim de cada período.",
                uiState.zerarSaldoPeriodoRH,
                onZerarSaldoChange
            )
            ToggleItem(
                Icons.Default.AccountBalance,
                "Ocultar saldo total na home",
                "Esconde o saldo acumulado na tela inicial.",
                uiState.ocultarSaldoTotal,
                onOcultarSaldoChange
            )
        }
        Spacer(Modifier.height(16.dp))
        SectionCard(Icons.Default.History, "Banco de horas") {
            ToggleItem(
                Icons.Default.History,
                "Habilitar banco de horas",
                "Controla créditos, débitos e saldo acumulado.",
                uiState.bancoHorasHabilitado,
                onBancoHorasChange
            )
            AnimatedVisibility(
                uiState.bancoHorasHabilitado,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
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
                        onHabilitarSugestaoAjusteChange
                    )
                }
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
        SectionCard(Icons.Default.Info, "NSR") {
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
                    ToggleItem(
                        Icons.Default.LocationOn,
                        "Localização automática",
                        "Registra sem intervenção quando estiver no local.",
                        uiState.localizacaoAutomatica,
                        onLocalizacaoAutomaticaChange
                    )
                    SliderComLabel(
                        "Raio de geofencing",
                        uiState.raioGeofencing,
                        50f..1000f,
                        { onRaioGeofencingChange(it.toInt()) },
                        { "$it m" })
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
            AnimatedVisibility(uiState.fotoHabilitada) {
                ToggleItem(
                    Icons.Default.CameraAlt,
                    "Foto obrigatória",
                    "Impede registro sem foto.",
                    uiState.fotoObrigatoria,
                    onFotoObrigatoriaChange
                )
            }
            ToggleItem(
                Icons.Default.Comment,
                "Comentários",
                "Permite observações no registro.",
                uiState.comentarioHabilitado,
                onComentarioChange
            )
            ToggleItem(
                Icons.Default.ErrorOutline,
                "Justificativa em inconsistências",
                "Solicita justificativa quando algo foge do padrão.",
                uiState.exigeJustificativaInconsistencia,
                onExigeJustificativaChange
            )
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
    var selectedTab by remember(uiState.provedorSelecionado) { mutableIntStateOf(uiState.provedorSelecionado.ordinal) }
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
            onHabilitadoChange
        )
        AnimatedVisibility(
            uiState.backupNuvemHabilitado,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(Modifier.padding(top = 16.dp)) {
                TabRow(selectedTabIndex = selectedTab) {
                    ProvedorNuvem.entries.forEachIndexed { index, provedor ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                onProvedorChange(provedor)
                            },
                            text = { Text(provedor.titulo, maxLines = 1) }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                val provedor = ProvedorNuvem.entries[selectedTab]
                CloudProviderCard(uiState, provedor, onAutenticar)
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
private fun SectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    ThemedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBox(icon, size = 38)
                Spacer(Modifier.width(12.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun ToggleItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(14.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                null,
                modifier = Modifier.size(24.dp),
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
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
    ThemedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBox(icon, size = 38)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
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
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size((size - 18).dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun SliderSpace() {
    Spacer(Modifier.height(16.dp))
}
