package br.com.tlmacedo.meuponto.presentation.screen.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.presentation.components.CicloBancoSlider
import br.com.tlmacedo.meuponto.presentation.components.NumberPicker
import br.com.tlmacedo.meuponto.presentation.components.OutlinedDatePicker
import br.com.tlmacedo.meuponto.presentation.components.SliderComLabel
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val TOTAL_PAGES = 10

private val DIAS_UTEIS = listOf(
    DiaSemana.SEGUNDA, DiaSemana.TERCA, DiaSemana.QUARTA, DiaSemana.QUINTA, DiaSemana.SEXTA
)
private val DIAS_FIM_SEMANA = listOf(DiaSemana.SABADO, DiaSemana.DOMINGO)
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
                    2 -> uiState.nomeEmprego.isNotBlank()
                    3 -> uiState.diasTrabalho.isNotEmpty()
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
                    onApelidoChange = viewModel::onApelidoUsuarioChange,
                    onEmailChange = viewModel::onEmailUsuarioChange,
                    onUsarNomeDetectado = viewModel::usarNomeDetectado,
                    onDetectarUsuario = viewModel::detectarUsuarioDispositivo
                )
                2 -> JobSetupPage(
                    nomeEmprego = uiState.nomeEmprego,
                    apelidoEmprego = uiState.apelidoEmprego,
                    dataAdmissao = uiState.dataAdmissao,
                    onNomeChange = viewModel::onNomeEmpregoChange,
                    onApelidoChange = viewModel::onApelidoEmpregoChange,
                    onDataAdmissaoChange = viewModel::onDataAdmissaoChange
                )
                3 -> WorkingDaysPage(
                    diasSelecionados = uiState.diasTrabalho,
                    onToggleDia = viewModel::onDiaTrabalhoToggle
                )
                4 -> ScheduleSetupPage(
                    cargaHoraria = uiState.cargaHorariaDiaria,
                    onCargaHorariaChange = viewModel::onCargaHorariaDiariaChange,
                    acrescimoMinutosDiasPontes = uiState.acrescimoMinutosDiasPontes,
                    acrescimoFormatado = uiState.acrescimoMinutosDiasPontesFormatado,
                    onAcrescimoDiasPontesChange = viewModel::onAcrescimoDiasPontesChange,
                    diasTrabalho = uiState.diasTrabalho,
                    entradaIdeal = uiState.entradaIdeal,
                    saidaIntervaloIdeal = uiState.saidaIntervaloIdeal,
                    voltaIntervaloIdeal = uiState.voltaIntervaloIdeal,
                    saidaIdeal = uiState.saidaIdeal,
                    onEntradaChange = viewModel::onEntradaIdealChange,
                    onSaidaIntervaloChange = viewModel::onSaidaIntervaloIdealChange,
                    onVoltaIntervaloChange = viewModel::onVoltaIntervaloIdealChange,
                    onSaidaChange = viewModel::onSaidaIdealChange
                )
                5 -> JornadaRulesPage(
                    uiState = uiState,
                    onJornadaMaximaChange = viewModel::onJornadaMaximaDiariaChange,
                    onIntervaloAlmocoChange = viewModel::onIntervaloMinimoAlmocoChange,
                    onIntervaloDescansoChange = viewModel::onIntervaloMinimoDescansoChange,
                    onToleranciaRetornoChange = viewModel::onToleranciaRetornoIntervaloChange,
                    onToleranciaHoraExtraChange = viewModel::onToleranciaIntervaloMaisChange,
                    onPrimeiroDiaSemanaChange = viewModel::onPrimeiroDiaSemanaChange,
                    onExigeJustificativaChange = viewModel::onExigeJustificativaChange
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
                    onZerarSaldoChange = viewModel::onZerarSaldoPeriodoRHChange,
                    onOcultarSaldoChange = viewModel::onOcultarSaldoTotalChange,
                    onBancoHorasChange = viewModel::onBancoHorasHabilitadoChange,
                    onProgressoCicloBancoChange = viewModel::onProgressoCicloBancoChange,
                    onDataInicioCicloBancoChange = viewModel::onDataInicioCicloBancoChange,
                    onHabilitarSugestaoAjusteChange = viewModel::onHabilitarSugestaoAjusteChange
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
            text = "Levará menos de 3 minutos para configurar.",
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
    onApelidoChange: (String) -> Unit,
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
            title = "Olá! Vamos nos conhecer?",
            subtitle = "Suas informações aparecerão nos relatórios e no perfil do app."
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
            label = { Text("Seu nome completo *") },
            placeholder = { Text("Ex: João Silva") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            supportingText = { Text("Campo obrigatório") }
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.apelidoUsuario,
            onValueChange = onApelidoChange,
            label = { Text("Como quer ser chamado (opcional)") },
            placeholder = { Text("Ex: João") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            supportingText = { Text("Nome que aparecerá nas saudações do app") }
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
// Página 2 — Emprego
// =============================================================================

@Composable
private fun JobSetupPage(
    nomeEmprego: String,
    apelidoEmprego: String,
    dataAdmissao: LocalDate?,
    onNomeChange: (String) -> Unit,
    onApelidoChange: (String) -> Unit,
    onDataAdmissaoChange: (LocalDate?) -> Unit
) {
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
            subtitle = "Informe os dados do seu emprego atual. Você pode adicionar outros vínculos depois."
        )
        Spacer(Modifier.height(28.dp))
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
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = apelidoEmprego,
            onValueChange = onApelidoChange,
            label = { Text("Apelido (opcional)") },
            placeholder = { Text("Ex: ABC, Freelance") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
            supportingText = { Text("Nome curto exibido na barra superior") }
        )
        Spacer(Modifier.height(12.dp))
        OutlinedDatePicker(
            value = dataAdmissao,
            onValueChange = onDataAdmissaoChange,
            label = "Data de admissão (opcional)"
        )
    }
}

// =============================================================================
// Página 3 — Dias de Trabalho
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
// Página 4 — Horários e Carga Horária
// =============================================================================

@Composable
private fun ScheduleSetupPage(
    cargaHoraria: Int,
    onCargaHorariaChange: (Int) -> Unit,
    acrescimoMinutosDiasPontes: Int,
    acrescimoFormatado: String,
    onAcrescimoDiasPontesChange: (Int) -> Unit,
    diasTrabalho: Set<DiaSemana>,
    entradaIdeal: LocalTime,
    saidaIntervaloIdeal: LocalTime,
    voltaIntervaloIdeal: LocalTime,
    saidaIdeal: LocalTime,
    onEntradaChange: (LocalTime) -> Unit,
    onSaidaIntervaloChange: (LocalTime) -> Unit,
    onVoltaIntervaloChange: (LocalTime) -> Unit,
    onSaidaChange: (LocalTime) -> Unit
) {
    var showEntradaDialog by remember { mutableStateOf(false) }
    var showSaidaIntervaloDialog by remember { mutableStateOf(false) }
    var showVoltaIntervaloDialog by remember { mutableStateOf(false) }
    var showSaidaDialog by remember { mutableStateOf(false) }

    if (showEntradaDialog) {
        TimePickerDialog(
            titulo = "Horário de Entrada",
            horaInicial = entradaIdeal,
            onConfirm = { hora -> onEntradaChange(hora); showEntradaDialog = false },
            onDismiss = { showEntradaDialog = false }
        )
    }
    if (showSaidaIntervaloDialog) {
        TimePickerDialog(
            titulo = "Saída para Intervalo",
            horaInicial = saidaIntervaloIdeal,
            onConfirm = { hora -> onSaidaIntervaloChange(hora); showSaidaIntervaloDialog = false },
            onDismiss = { showSaidaIntervaloDialog = false }
        )
    }
    if (showVoltaIntervaloDialog) {
        TimePickerDialog(
            titulo = "Volta do Intervalo",
            horaInicial = voltaIntervaloIdeal,
            onConfirm = { hora -> onVoltaIntervaloChange(hora); showVoltaIntervaloDialog = false },
            onDismiss = { showVoltaIntervaloDialog = false }
        )
    }
    if (showSaidaDialog) {
        TimePickerDialog(
            titulo = "Horário de Saída",
            horaInicial = saidaIdeal,
            onConfirm = { hora -> onSaidaChange(hora); showSaidaDialog = false },
            onDismiss = { showSaidaDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Schedule,
            title = "Horários e carga horária",
            subtitle = "Informe sua carga diária e os horários padrão da sua jornada."
        )

        Spacer(Modifier.height(28.dp))

        // Carga horária diária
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
                    text = "Carga horária diária",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(16.dp))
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
            }
        }

        Spacer(Modifier.height(16.dp))

        // Horários ideais
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
                Text(
                    text = "Horários padrão da jornada",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Aplicados a todos os dias de trabalho selecionados",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))

                TimePickerRow(
                    label = "Entrada",
                    hora = entradaIdeal,
                    onClick = { showEntradaDialog = true }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                TimePickerRow(
                    label = "Saída p/ intervalo",
                    hora = saidaIntervaloIdeal,
                    onClick = { showSaidaIntervaloDialog = true }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                TimePickerRow(
                    label = "Volta do intervalo",
                    hora = voltaIntervaloIdeal,
                    onClick = { showVoltaIntervaloDialog = true }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                TimePickerRow(
                    label = "Saída",
                    hora = saidaIdeal,
                    onClick = { showSaidaDialog = true }
                )
            }
        }

        // Chips dos dias que usam esses horários
        if (diasTrabalho.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Dias com esses horários",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        diasTrabalho.sortedBy { it.ordinal }.forEach { dia ->
                            FilterChip(
                                selected = true,
                                onClick = {},
                                label = {
                                    Text(
                                        dia.descricaoCurta,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SliderComLabel(
            label = "Acréscimo em dias ponte",
            valor = acrescimoMinutosDiasPontes,
            range = 0f..60f,
            onValorChange = { onAcrescimoDiasPontesChange(it.toInt()) },
            formatar = { acrescimoFormatado }
        )
    }
}

@Composable
private fun TimePickerRow(label: String, hora: LocalTime, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = FORMATO_HORA.format(hora),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// =============================================================================
// Página 5 — Regras de Jornada (NOVA)
// =============================================================================

@Composable
private fun JornadaRulesPage(
    uiState: OnboardingUiState,
    onJornadaMaximaChange: (Int) -> Unit,
    onIntervaloAlmocoChange: (Int) -> Unit,
    onIntervaloDescansoChange: (Int) -> Unit,
    onToleranciaRetornoChange: (Int) -> Unit,
    onToleranciaHoraExtraChange: (Int) -> Unit,
    onPrimeiroDiaSemanaChange: (DiaSemana) -> Unit,
    onExigeJustificativaChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnboardingHero(
            icon = Icons.Default.Tune,
            title = "Regras da Jornada",
            subtitle = "Configure os limites e tolerâncias da sua jornada de trabalho."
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
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                SliderComLabel(
                    label = "Jornada máxima diária",
                    valor = uiState.jornadaMaximaDiariaMinutos,
                    range = 15f..720f,
                    onValorChange = { onJornadaMaximaChange(it.toInt()) },
                    formatar = { formatarMinutos(it) }
                )
                SliderComLabel(
                    label = "Intervalo mínimo de almoço",
                    valor = uiState.intervaloMinimoAlmocoMinutos,
                    range = 15f..120f,
                    onValorChange = { onIntervaloAlmocoChange(it.toInt()) },
                    formatar = { formatarMinutos(it) }
                )
                SliderComLabel(
                    label = "Intervalo mínimo de descanso",
                    valor = uiState.intervaloMinimoDescansoMinutos,
                    range = 0f..30f,
                    onValorChange = { onIntervaloDescansoChange(it.toInt()) },
                    formatar = { formatarMinutos(it) }
                )
                SliderComLabel(
                    label = "Tolerância de retorno do intervalo",
                    valor = uiState.toleranciaRetornoIntervaloMinutos,
                    range = 0f..40f,
                    onValorChange = { onToleranciaRetornoChange(it.toInt()) },
                    formatar = { formatarMinutos(it) }
                )
                SliderComLabel(
                    label = "Tolerância para hora extra",
                    valor = uiState.toleranciaIntervaloMaisMinutos,
                    range = 0f..30f,
                    onValorChange = { onToleranciaHoraExtraChange(it.toInt()) },
                    formatar = { formatarMinutos(it) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Primeiro dia da semana
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Text(
                    text = "Primeiro dia da semana",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DiaSemana.entries.forEach { dia ->
                        FilterChip(
                            selected = uiState.primeiroDiaSemana == dia,
                            onClick = { onPrimeiroDiaSemanaChange(dia) },
                            label = {
                                Text(
                                    dia.descricaoCurta,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        RegistrationToggleItem(
            icon = Icons.Default.Info,
            title = "Exigir justificativa em inconsistências",
            description = "Solicita justificativa quando há registros fora do padrão.",
            checked = uiState.exigeJustificativaInconsistencia,
            onCheckedChange = onExigeJustificativaChange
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
// Página 7 — Fechamento e Banco de Horas
// =============================================================================

@Composable
private fun RhInfoPage(
    uiState: OnboardingUiState,
    onDiaFechamentoChange: (Int) -> Unit,
    onZerarSaldoChange: (Boolean) -> Unit,
    onOcultarSaldoChange: (Boolean) -> Unit,
    onBancoHorasChange: (Boolean) -> Unit,
    onProgressoCicloBancoChange: (Float) -> Unit,
    onDataInicioCicloBancoChange: (LocalDate?) -> Unit,
    onHabilitarSugestaoAjusteChange: (Boolean) -> Unit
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
            title = "Fechamento e Banco de Horas",
            subtitle = "Configure o ciclo de fechamento, saldo e banco de horas."
        )

        Spacer(Modifier.height(28.dp))

        // Dia de início de mês para o RH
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

        Spacer(Modifier.height(12.dp))

        RegistrationToggleItem(
            icon = Icons.Default.AccountBalance,
            title = "Zerar saldo no fechamento RH",
            description = "Reinicia o saldo ao fim de cada período.",
            checked = uiState.zerarSaldoPeriodoRH,
            onCheckedChange = onZerarSaldoChange
        )
        Spacer(Modifier.height(8.dp))
        RegistrationToggleItem(
            icon = Icons.Default.AccountBalance,
            title = "Ocultar saldo total na home",
            description = "Esconde o saldo acumulado na tela inicial.",
            checked = uiState.ocultarSaldoTotal,
            onCheckedChange = onOcultarSaldoChange
        )
        Spacer(Modifier.height(8.dp))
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

                Spacer(Modifier.height(8.dp))

                RegistrationToggleItem(
                    icon = Icons.Default.AccountBalance,
                    title = "Sugestão de ajuste automático",
                    description = "Sugere compensações ao aproximar o fim do ciclo.",
                    checked = uiState.habilitarSugestaoAjuste,
                    onCheckedChange = onHabilitarSugestaoAjusteChange
                )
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
