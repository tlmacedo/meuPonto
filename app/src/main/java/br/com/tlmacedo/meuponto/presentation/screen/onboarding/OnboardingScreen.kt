package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.presentation.components.CicloBancoSlider
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.OutlinedDatePicker
import br.com.tlmacedo.meuponto.presentation.components.SliderComLabel
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

private const val TOTAL_PAGES = 10

private val DIAS_UTEIS = listOf(
    DiaSemana.SEGUNDA, DiaSemana.TERCA, DiaSemana.QUARTA, DiaSemana.QUINTA, DiaSemana.SEXTA
)
private val DIAS_FIM_SEMANA = listOf(DiaSemana.SABADO, DiaSemana.DOMINGO)

// =============================================================================
// Tela principal
// =============================================================================

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val pagerState = rememberPagerState(pageCount = { TOTAL_PAGES })
    val scope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        scope.launch { pagerState.animateScrollToPage(9) }
    }

    LaunchedEffect(uiState.isConcluido) {
        if (uiState.isConcluido) onFinish()
    }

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
                    2 -> uiState.metodoAcesso != MetodoAcesso.NENHUM &&
                            (uiState.metodoAcesso == MetodoAcesso.BIOMETRIA ||
                                    (uiState.senha.length >= 6 && uiState.senha == uiState.confirmarSenha))
                    3 -> uiState.nomeEmprego.isNotBlank()
                    4 -> uiState.diasTrabalho.isNotEmpty()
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
        }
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
                    uiState = uiState,
                    onNomeChange = viewModel::onNomeUsuarioChange,
                    onEmailChange = viewModel::onEmailUsuarioChange,
                    onUsarNomeDetectado = viewModel::usarNomeDetectado,
                    onDetectarUsuario = viewModel::detectarUsuarioDispositivo
                )
                2 -> SecuritySetupPage(
                    uiState = uiState,
                    onMetodoChange = viewModel::onMetodoAcessoChange,
                    onSenhaChange = viewModel::onSenhaChange,
                    onConfirmarSenhaChange = viewModel::onConfirmarSenhaChange,
                    onBiometriaDisponivel = viewModel::onBiometriaDisponivel
                )
                3 -> JobSetupPage(
                    nomeEmprego = uiState.nomeEmprego,
                    onNomeChange = viewModel::onNomeEmpregoChange
                )
                4 -> WorkingDaysPage(
                    diasSelecionados = uiState.diasTrabalho,
                    onToggleDia = viewModel::onDiaTrabalhoToggle
                )
                5 -> ScheduleSetupPage(
                    cargaHoraria = uiState.cargaHorariaDiaria,
                    onCargaHorariaChange = viewModel::onCargaHorariaDiariaChange,
                    acrescimoMinutosDiasPontes = uiState.acrescimoMinutosDiasPontes,
                    acrescimoFormatado = uiState.acrescimoMinutosDiasPontesFormatado,
                    onAcrescimoDiasPontesChange = viewModel::onAcrescimoDiasPontesChange
                )
                6 -> RegistrationOptionsPage(
                    uiState = uiState,
                    onFotoChange = viewModel::onFotoHabilitadaChange,
                    onLocalizacaoChange = viewModel::onLocalizacaoHabilitadaChange,
                    onNsrChange = viewModel::onNsrHabilitadoChange
                )
                7 -> RhInfoPage(
                    uiState = uiState,
                    onDiaFechamentoChange = viewModel::onDiaFechamentoRHChange,
                    onBancoHorasChange = viewModel::onBancoHorasHabilitadoChange,
                    onProgressoCicloBancoChange = viewModel::onProgressoCicloBancoChange,
                    onDataInicioCicloBancoChange = viewModel::onDataInicioCicloBancoChange
                )
                8 -> CloudSyncPage(
                    habilitado = uiState.backupNuvemHabilitado,
                    onHabilitadoChange = viewModel::onBackupNuvemHabilitadoChange
                )
                9 -> PrivacidadePage(
                    consentimentoAceito = uiState.consentimentoLgpdAceito,
                    onConsentimentoChange = viewModel::onConsentimentoLgpdAceito
                )
            }
        }
    }
}

// =============================================================================
// Barra de progresso superior
// =============================================================================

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
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Configuração inicial",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$currentPage de ${totalPages - 1}",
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

// =============================================================================
// Barra de navegação inferior
// =============================================================================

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
                Text("Voltar", style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Spacer(Modifier.width(72.dp))
        }

        Button(
            onClick = onNext,
            enabled = canContinue,
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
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

// =============================================================================
// Componente hero reutilizável
// =============================================================================

@Composable
private fun OnboardingHero(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(52.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// =============================================================================
// Página 0 — Boas-vindas
// =============================================================================

@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = "Meu Ponto",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Banco de Horas",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(40.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(32.dp))

        WelcomeFeatureItem(
            icon = Icons.Default.AccessTime,
            title = "Registre ponto com precisão",
            description = "Entrada, saída e intervalos com foto, GPS e NSR opcionais"
        )
        Spacer(Modifier.height(20.dp))
        WelcomeFeatureItem(
            icon = Icons.Default.AccountBalance,
            title = "Banco de horas completo",
            description = "Saldo diário, mensal e acumulado sempre atualizado"
        )
        Spacer(Modifier.height(20.dp))
        WelcomeFeatureItem(
            icon = Icons.Default.History,
            title = "Histórico e relatórios",
            description = "Jornada, ausências, feriados e conferência pessoal"
        )

        Spacer(Modifier.height(32.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(20.dp))

        Text(
            text = "Levará menos de 2 minutos para configurar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WelcomeFeatureItem(icon: ImageVector, title: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// =============================================================================
// Página 1 — Perfil do Usuário
// =============================================================================

@Composable
private fun UserProfilePage(
    uiState: OnboardingUiState,
    onNomeChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onUsarNomeDetectado: () -> Unit,
    onDetectarUsuario: (android.content.Context) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { onDetectarUsuario(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Person,
            title = "Olá! Como podemos te chamar?",
            subtitle = "Seu nome aparecerá nos relatórios e no perfil do app."
        )

        Spacer(Modifier.height(28.dp))

        AnimatedVisibility(
            visible = uiState.nomeDetectado != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Conta encontrada no dispositivo",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = uiState.nomeDetectado ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (!uiState.emailDetectado.isNullOrBlank()) {
                        Text(
                            text = uiState.emailDetectado,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onUsarNomeDetectado,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Usar ${uiState.nomeDetectado}")
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = uiState.nomeUsuario,
            onValueChange = onNomeChange,
            label = { Text("Seu nome *") },
            placeholder = { Text("Ex: João Silva") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            supportingText = { Text("Campo obrigatório") }
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.emailUsuario,
            onValueChange = onEmailChange,
            label = { Text("E-mail (opcional)") },
            placeholder = { Text("Ex: joao@gmail.com") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            supportingText = { Text("Usado apenas para recuperar acesso no futuro") }
        )
    }
}

// =============================================================================
// Página 2 — Acesso Seguro
// =============================================================================

@Composable
private fun SecuritySetupPage(
    uiState: OnboardingUiState,
    onMetodoChange: (MetodoAcesso) -> Unit,
    onSenhaChange: (String) -> Unit,
    onConfirmarSenhaChange: (String) -> Unit,
    onBiometriaDisponivel: (Boolean) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val result = BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        val disponivel = result == BiometricManager.BIOMETRIC_SUCCESS
        onBiometriaDisponivel(disponivel)
        if (!disponivel) onMetodoChange(MetodoAcesso.SENHA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Security,
            title = "Proteja seus registros",
            subtitle = "Escolha como deseja acessar o Meu Ponto nos próximos usos."
        )

        Spacer(Modifier.height(28.dp))

        if (uiState.biometriaDisponivel) {
            SecurityOptionCard(
                icon = Icons.Default.Fingerprint,
                title = "Biometria",
                description = "Impressão digital ou reconhecimento facial.",
                badge = "Recomendado",
                selected = uiState.metodoAcesso == MetodoAcesso.BIOMETRIA,
                onClick = { onMetodoChange(MetodoAcesso.BIOMETRIA) }
            )
            Spacer(Modifier.height(12.dp))
            SecurityOptionCard(
                icon = Icons.Default.Lock,
                title = "Senha",
                description = "Crie uma senha para proteger o app.",
                badge = null,
                selected = uiState.metodoAcesso == MetodoAcesso.SENHA,
                onClick = { onMetodoChange(MetodoAcesso.SENHA) }
            )
        } else {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Acesso por senha",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Biometria não disponível neste dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.metodoAcesso == MetodoAcesso.SENHA,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Crie sua senha",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                PasswordFields(
                    senha = uiState.senha,
                    confirmarSenha = uiState.confirmarSenha,
                    erro = uiState.senhaErro,
                    onSenhaChange = onSenhaChange,
                    onConfirmarSenhaChange = onConfirmarSenhaChange
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.metodoAcesso == MetodoAcesso.BIOMETRIA,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Spacer(Modifier.height(16.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Na primeira vez que abrir o app, seu leitor biométrico ou de tela será solicitado para confirmar sua identidade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityOptionCard(
    icon: ImageVector,
    title: String,
    description: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) androidx.compose.foundation.BorderStroke(
            2.dp, MaterialTheme.colorScheme.primary
        ) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = {
                                Text(badge, style = MaterialTheme.typography.labelSmall)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PasswordFields(
    senha: String,
    confirmarSenha: String,
    erro: String?,
    onSenhaChange: (String) -> Unit,
    onConfirmarSenhaChange: (String) -> Unit
) {
    var senhaVisivel by remember { mutableStateOf(false) }
    var confirmarVisivel by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = senha,
        onValueChange = onSenhaChange,
        label = { Text("Senha (mínimo 6 caracteres)") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (senhaVisivel) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { senhaVisivel = !senhaVisivel }) {
                Icon(
                    if (senhaVisivel) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = null
                )
            }
        },
        isError = erro != null && senha.isNotEmpty()
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = confirmarSenha,
        onValueChange = onConfirmarSenhaChange,
        label = { Text("Confirmar senha") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (confirmarVisivel) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { confirmarVisivel = !confirmarVisivel }) {
                Icon(
                    if (confirmarVisivel) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = null
                )
            }
        },
        isError = erro != null && confirmarSenha.isNotEmpty()
    )
    AnimatedVisibility(visible = erro != null) {
        Text(
            text = erro ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

// =============================================================================
// Página 3 — Emprego
// =============================================================================

@Composable
private fun JobSetupPage(nomeEmprego: String, onNomeChange: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Business,
            title = "Onde você trabalha?",
            subtitle = "Informe o nome da empresa ou do seu emprego atual. Você pode adicionar outros vínculos depois."
        )
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = nomeEmprego,
            onValueChange = onNomeChange,
            label = { Text("Nome do emprego *") },
            placeholder = { Text("Ex: Empresa ABC, Projeto Freelance") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
            supportingText = { Text("Usado nos relatórios e na tela inicial") }
        )
    }
}

// =============================================================================
// Página 4 — Dias de Trabalho
// =============================================================================

@Composable
private fun WorkingDaysPage(
    diasSelecionados: Set<DiaSemana>,
    onToggleDia: (DiaSemana) -> Unit
) {
    val count = diasSelecionados.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.CalendarToday,
            title = "Seus dias de trabalho",
            subtitle = "Selecione os dias da semana que compõem sua jornada padrão."
        )

        Spacer(Modifier.height(32.dp))

        // Dias úteis — linha única
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            DIAS_UTEIS.forEach { dia ->
                DayChip(
                    dia = dia,
                    selected = diasSelecionados.contains(dia),
                    onClick = { onToggleDia(dia) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Fim de semana — centralizado
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DIAS_FIM_SEMANA.forEach { dia ->
                DayChip(
                    dia = dia,
                    selected = diasSelecionados.contains(dia),
                    onClick = { onToggleDia(dia) }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Resumo dinâmico
        AnimatedVisibility(visible = count > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "$count dia${if (count != 1) "s" else ""} selecionado${if (count != 1) "s" else ""}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun DayChip(dia: DiaSemana, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(width = 56.dp, height = 64.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dia.descricaoCurta,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// =============================================================================
// Página 5 — Carga Horária
// =============================================================================

@Composable
private fun ScheduleSetupPage(
    cargaHoraria: Int,
    onCargaHorariaChange: (Int) -> Unit,
    acrescimoMinutosDiasPontes: Int,
    acrescimoFormatado: String,
    onAcrescimoDiasPontesChange: (Int) -> Unit
) {
    // Estima o horário de saída considerando 1h de almoço
    val entradaMin = 8 * 60
    val saidaMin = entradaMin + cargaHoraria + 60
    val saidaHora = saidaMin / 60
    val saidaMinuto = saidaMin % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Schedule,
            title = "Sua carga horária diária",
            subtitle = "Quantas horas você trabalha por dia? Os horários detalhados podem ser ajustados depois."
        )

        Spacer(Modifier.height(36.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            NumberPicker(
                value = cargaHoraria / 60,
                onValueChange = { onCargaHorariaChange(it * 60 + (cargaHoraria % 60)) },
                range = 1..23,
                suffix = "h"
            )
            Spacer(Modifier.width(16.dp))
            NumberPicker(
                value = cargaHoraria % 60,
                onValueChange = { onCargaHorariaChange((cargaHoraria / 60) * 60 + it) },
                range = 0..59,
                suffix = "m"
            )
        }

        Spacer(Modifier.height(24.dp))

        // Preview de horário estimado
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Horário estimado",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = String.format(Locale.getDefault(), "08:00  →  %02d:%02d", saidaHora, saidaMinuto),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Entrada 08:00, almoço 12:00–13:00",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        SliderComLabel(
            label = "Acréscimo em dias ponte",
            valor = acrescimoMinutosDiasPontes,
            range = 0f..60f,
            onValorChange = { onAcrescimoDiasPontesChange(it.toInt()) },
            formatar = { acrescimoFormatado }
        )
    }
}

// =============================================================================
// Página 6 — Opções de Registro
// =============================================================================

@Composable
private fun RegistrationOptionsPage(
    uiState: OnboardingUiState,
    onFotoChange: (Boolean) -> Unit,
    onLocalizacaoChange: (Boolean) -> Unit,
    onNsrChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Settings,
            title = "Opções de registro",
            subtitle = "Personalize o que será capturado ao bater ponto. Tudo pode ser alterado nas configurações."
        )

        Spacer(Modifier.height(28.dp))

        RegistrationToggleItem(
            icon = Icons.Default.CameraAlt,
            title = "Foto de comprovante",
            description = "Solicita foto ao registrar cada ponto.",
            checked = uiState.fotoHabilitada,
            onCheckedChange = onFotoChange
        )
        Spacer(Modifier.height(8.dp))
        RegistrationToggleItem(
            icon = Icons.Default.LocationOn,
            title = "Localização GPS",
            description = "Salva as coordenadas do local de registro.",
            checked = uiState.localizacaoHabilitada,
            onCheckedChange = onLocalizacaoChange
        )
        Spacer(Modifier.height(8.dp))
        RegistrationToggleItem(
            icon = Icons.Default.Info,
            title = "NSR (Número Sequencial)",
            description = "Para sistemas REP que emitem número sequencial.",
            checked = uiState.nsrHabilitado,
            onCheckedChange = onNsrChange
        )
    }
}

@Composable
private fun RegistrationToggleItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(16.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = if (checked) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

// =============================================================================
// Página 7 — RH e Banco de Horas
// =============================================================================

@Composable
private fun RhInfoPage(
    uiState: OnboardingUiState,
    onDiaFechamentoChange: (Int) -> Unit,
    onBancoHorasChange: (Boolean) -> Unit,
    onProgressoCicloBancoChange: (Float) -> Unit,
    onDataInicioCicloBancoChange: (LocalDate?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.AccountBalance,
            title = "Banco de horas e RH",
            subtitle = "Configure o ciclo de fechamento e habilite o controle de banco de horas."
        )

        Spacer(Modifier.height(28.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Dia de início de mês para o RH",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Quando seu RH inicia o período mensal?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                NumberPicker(
                    value = uiState.diaFechamentoRH,
                    onValueChange = onDiaFechamentoChange,
                    range = 1..28
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Dia ${uiState.diaFechamentoRH} de cada mês",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        RegistrationToggleItem(
            icon = Icons.Default.AccountBalance,
            title = "Banco de horas",
            description = "Controla créditos, débitos e saldo acumulado.",
            checked = uiState.bancoHorasHabilitado,
            onCheckedChange = onBancoHorasChange
        )

        AnimatedVisibility(
            visible = uiState.bancoHorasHabilitado,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Spacer(Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CicloBancoSlider(
                            valorProgresso = uiState.progressoCicloBanco,
                            labelCiclo = uiState.labelCicloBanco,
                            onProgressoChange = onProgressoCicloBancoChange
                        )

                        OutlinedDatePicker(
                            value = uiState.dataInicioCicloBancoAtual,
                            onValueChange = onDataInicioCicloBancoChange,
                            label = "Início do ciclo atual"
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Página 8 — Sincronização na Nuvem e Permissões
// =============================================================================

@Composable
private fun CloudSyncPage(habilitado: Boolean, onHabilitadoChange: (Boolean) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.CloudUpload,
            title = "Backup na nuvem",
            subtitle = "Mantenha seus dados protegidos e restauráveis em qualquer dispositivo."
        )

        Spacer(Modifier.height(28.dp))

        RegistrationToggleItem(
            icon = Icons.Default.CloudUpload,
            title = "Backup automático",
            description = "Sincroniza registros e fotos periodicamente.",
            checked = habilitado,
            onCheckedChange = onHabilitadoChange
        )

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Próximo passo: permissões",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Na próxima tela o sistema solicitará acesso à localização e notificações. Essas permissões são necessárias para o app funcionar corretamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// =============================================================================
// Página 9 — Privacidade e LGPD
// =============================================================================

@Composable
private fun PrivacidadePage(
    consentimentoAceito: Boolean,
    onConsentimentoChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Lock,
            title = "Quase pronto!",
            subtitle = "Revise como o Meu Ponto trata seus dados antes de começar."
        )

        Spacer(Modifier.height(24.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Dados que podem ser tratados",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                listOf(
                    "Horários de registro de ponto",
                    "Localização aproximada (somente se autorizada)",
                    "Fotos de comprovantes (somente se habilitado)",
                    "Configurações de jornada e emprego",
                    "Dados de identificadores para anúncios (AdMob)"
                ).forEach { item ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                        )
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "O Meu Ponto",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "é uma ferramenta de controle pessoal e conferência. Não substitui o sistema oficial de ponto da empresa e não possui valor legal como registro empregatício oficial.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Surface(
            onClick = { onConsentimentoChange(!consentimentoAceito) },
            shape = RoundedCornerShape(12.dp),
            color = if (consentimentoAceito) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = consentimentoAceito,
                    onCheckedChange = onConsentimentoChange
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Li e concordo com a Política de Privacidade do Meu Ponto",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (consentimentoAceito) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
