package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.launch
import java.util.Locale

private const val TOTAL_PAGES = 10

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { TOTAL_PAGES })
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        scope.launch { pagerState.animateScrollToPage(9) }
    }

    LaunchedEffect(uiState.isConcluido) {
        if (uiState.isConcluido) {
            onFinish()
        }
    }

    ThemedScaffold(
        bottomBar = {
            OnboardingBottomBar(
                currentPage = pagerState.currentPage,
                totalPages = TOTAL_PAGES,
                onNext = {
                    when (pagerState.currentPage) {
                        in 0..7 -> scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        8 -> {
                            val permissions = mutableListOf<String>()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
                            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            permissionLauncher.launch(permissions.toTypedArray())
                        }
                        9 -> viewModel.concluirOnboarding()
                    }
                },
                onBack = {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                },
                canContinue = when (pagerState.currentPage) {
                    1 -> uiState.nomeUsuario.isNotBlank()
                    2 -> uiState.metodoAcesso != MetodoAcesso.NENHUM &&
                            (uiState.metodoAcesso == MetodoAcesso.BIOMETRIA ||
                                    (uiState.senha.length >= 6 && uiState.senha == uiState.confirmarSenha))
                    3 -> uiState.nomeEmprego.isNotBlank()
                    4 -> uiState.diasTrabalho.isNotEmpty()
                    9 -> uiState.consentimentoLgpdAceito
                    else -> true
                }
            )
        }
    ) { padding ->
        androidx.compose.foundation.pager.HorizontalPager(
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
                    onCargaHorariaChange = viewModel::onCargaHorariaDiariaChange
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
                    onBancoHorasChange = viewModel::onBancoHorasHabilitadoChange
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
// Página 0 — Boas-vindas
// =============================================================================

@Composable
private fun WelcomePage() {
    OnboardingPageContent(
        icon = Icons.Default.Timer,
        title = "Bem-vindo ao Meu Ponto",
        description = "Sua jornada de trabalho organizada e transparente.\n\nRegistre seus pontos com precisão, gerencie seu banco de horas e tenha relatórios detalhados na palma da sua mão."
    )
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
    onDetectarUsuario: (Context) -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        onDetectarUsuario(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Olá! Como podemos te chamar?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Seu nome aparecerá nos relatórios e no perfil do app.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (uiState.nomeDetectado != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Encontramos no seu dispositivo:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiState.nomeDetectado,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onUsarNomeDetectado,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sim, usar ${uiState.nomeDetectado}")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        OutlinedTextField(
            value = uiState.nomeUsuario,
            onValueChange = onNomeChange,
            label = { Text("Seu nome *") },
            placeholder = { Text("Ex: João Silva") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.emailUsuario,
            onValueChange = onEmailChange,
            label = { Text("E-mail (opcional)") },
            placeholder = { Text("Ex: joao@gmail.com") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "O e-mail é usado apenas localmente para recuperar acesso.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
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
        val resultado = BiometricManager.from(context)
            .canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        onBiometriaDisponivel(resultado == BiometricManager.BIOMETRIC_SUCCESS)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Security,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Acesso Seguro",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Escolha como deseja entrar no Meu Ponto.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(28.dp))

        if (uiState.biometriaDisponivel) {
            SecurityMethodCard(
                icon = Icons.Default.Fingerprint,
                title = "Biometria",
                description = "Use impressão digital ou reconhecimento facial. Mais rápido e seguro.",
                isSelected = uiState.metodoAcesso == MetodoAcesso.BIOMETRIA,
                showRecommendedChip = true,
                onClick = { onMetodoChange(MetodoAcesso.BIOMETRIA) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            SecurityMethodCard(
                icon = Icons.Default.Lock,
                title = "Senha",
                description = "Crie uma senha para proteger seus registros.",
                isSelected = uiState.metodoAcesso == MetodoAcesso.SENHA,
                showRecommendedChip = false,
                onClick = { onMetodoChange(MetodoAcesso.SENHA) }
            )
        } else {
            SecurityMethodCard(
                icon = Icons.Default.Lock,
                title = "Senha",
                description = "Crie uma senha para proteger seus registros.",
                isSelected = true,
                showRecommendedChip = false,
                onClick = { onMetodoChange(MetodoAcesso.SENHA) }
            )
            LaunchedEffect(Unit) { onMetodoChange(MetodoAcesso.SENHA) }
        }

        if (uiState.metodoAcesso == MetodoAcesso.SENHA) {
            Spacer(modifier = Modifier.height(24.dp))
            PasswordFields(
                senha = uiState.senha,
                confirmarSenha = uiState.confirmarSenha,
                erro = uiState.senhaErro,
                onSenhaChange = onSenhaChange,
                onConfirmarSenhaChange = onConfirmarSenhaChange
            )
        }

        if (uiState.metodoAcesso == MetodoAcesso.BIOMETRIA) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Você poderá configurar sua digital ou face no próximo acesso ao app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SecurityMethodCard(
    icon: ImageVector,
    title: String,
    description: String,
    isSelected: Boolean,
    showRecommendedChip: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outlineVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = borderColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (showRecommendedChip) {
                        Spacer(modifier = Modifier.width(8.dp))
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = { Text("Recomendado", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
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
                    imageVector = if (senhaVisivel) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (senhaVisivel) "Ocultar senha" else "Mostrar senha"
                )
            }
        },
        isError = erro != null && senha.isNotEmpty()
    )
    Spacer(modifier = Modifier.height(12.dp))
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
                    imageVector = if (confirmarVisivel) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (confirmarVisivel) "Ocultar senha" else "Mostrar senha"
                )
            }
        },
        isError = erro != null && confirmarSenha.isNotEmpty()
    )
    if (erro != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = erro,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

// =============================================================================
// Página 3 — Emprego
// =============================================================================

@Composable
private fun JobSetupPage(
    nomeEmprego: String,
    onNomeChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Business,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Onde você trabalha?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Informe o nome da empresa ou do seu emprego atual. Você pode adicionar outros empregos depois.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(32.dp))
        OutlinedTextField(
            value = nomeEmprego,
            onValueChange = onNomeChange,
            label = { Text("Nome do emprego *") },
            placeholder = { Text("Ex: Empresa X, Freelance, Projeto Y") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) }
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Quais dias você trabalha?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Selecione os dias da semana que fazem parte da sua jornada padrão.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(32.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiaSemana.entries.forEach { dia ->
                val selecionado = diasSelecionados.contains(dia)
                Surface(
                    onClick = { onToggleDia(dia) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selecionado) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selecionado,
                            onCheckedChange = { onToggleDia(dia) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = dia.descricao,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Página 5 — Jornada
// =============================================================================

@Composable
private fun ScheduleSetupPage(
    cargaHoraria: Int,
    onCargaHorariaChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Timer,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Sua Jornada",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Qual é a sua carga horária diária padrão? Você poderá ajustar os horários detalhados depois.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(48.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            NumberPicker(
                value = cargaHoraria / 60,
                onValueChange = { onCargaHorariaChange(it * 60 + (cargaHoraria % 60)) },
                range = 0..23,
                suffix = "h"
            )
            Spacer(modifier = Modifier.width(16.dp))
            NumberPicker(
                value = cargaHoraria % 60,
                onValueChange = { onCargaHorariaChange((cargaHoraria / 60) * 60 + it) },
                range = 0..59,
                suffix = "m"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = String.format(
                Locale.getDefault(),
                "%02d:%02d",
                cargaHoraria / 60,
                cargaHoraria % 60
            ),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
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
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Opções de Registro",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(32.dp))

        OnboardingSwitchItem(
            title = "Foto de Comprovante",
            description = "Solicitar foto ao registrar o ponto.",
            checked = uiState.fotoHabilitada,
            onCheckedChange = onFotoChange
        )
        OnboardingSwitchItem(
            title = "Localização",
            description = "Registrar coordenadas GPS do ponto.",
            checked = uiState.localizacaoHabilitada,
            onCheckedChange = onLocalizacaoChange
        )
        OnboardingSwitchItem(
            title = "Habilitar NSR",
            description = "Número Sequencial de Registro (REP).",
            checked = uiState.nsrHabilitado,
            onCheckedChange = onNsrChange
        )
    }
}

// =============================================================================
// Página 7 — RH e Banco de Horas
// =============================================================================

@Composable
private fun RhInfoPage(
    uiState: OnboardingUiState,
    onDiaFechamentoChange: (Int) -> Unit,
    onBancoHorasChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "RH e Banco de Horas",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Dia de fechamento do RH:",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth()
        )
        NumberPicker(
            value = uiState.diaFechamentoRH,
            onValueChange = onDiaFechamentoChange,
            range = 1..28,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        OnboardingSwitchItem(
            title = "Banco de Horas",
            description = "Compensar horas extras e atrasos.",
            checked = uiState.bancoHorasHabilitado,
            onCheckedChange = onBancoHorasChange
        )
    }
}

// =============================================================================
// Página 8 — Sincronização na Nuvem
// =============================================================================

@Composable
private fun CloudSyncPage(
    habilitado: Boolean,
    onHabilitadoChange: (Boolean) -> Unit
) {
    OnboardingPageContent(
        icon = Icons.Default.CloudUpload,
        title = "Sincronização na Nuvem",
        description = "Mantenha seus dados seguros e sincronizados entre dispositivos. Recomendamos manter o backup ativado.",
        content = {
            Spacer(modifier = Modifier.height(32.dp))
            OnboardingSwitchItem(
                title = "Backup Automático",
                description = "Sincronizar fotos e registros na nuvem.",
                checked = habilitado,
                onCheckedChange = onHabilitadoChange
            )
        }
    )
}

// =============================================================================
// Página 9 — Privacidade e LGPD
// =============================================================================

@Composable
private fun PrivacidadePage(
    consentimentoAceito: Boolean,
    onConsentimentoChange: (Boolean) -> Unit
) {
    OnboardingPageContent(
        icon = Icons.Default.Info,
        title = "Privacidade e Dados",
        description = "O Meu Ponto armazena seus dados de jornada localmente. Conforme a LGPD, precisamos do seu consentimento."
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Dados processados",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                listOf(
                    "Horários de registro de ponto",
                    "Localização (apenas se você permitir)",
                    "Fotos de comprovantes",
                    "Configurações da jornada de trabalho"
                ).forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = consentimentoAceito,
                onCheckedChange = onConsentimentoChange
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Li e concordo com a Política de Privacidade do Meu Ponto",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// =============================================================================
// Componentes reutilizáveis
// =============================================================================

@Composable
private fun OnboardingSwitchItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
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

@Composable
private fun OnboardingPageContent(
    icon: ImageVector,
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

@Composable
private fun OnboardingBottomBar(
    currentPage: Int,
    totalPages: Int,
    onNext: () -> Unit,
    onBack: () -> Unit,
    canContinue: Boolean
) {
    val lastPage = totalPages - 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (currentPage > 0) {
            TextButton(onClick = onBack) {
                Text("Voltar")
            }
        } else {
            Spacer(modifier = Modifier.width(80.dp))
        }

        Button(
            onClick = onNext,
            enabled = canContinue,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(if (currentPage == lastPage) "Começar" else "Próximo")
            if (currentPage < lastPage) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}
