package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AntecedenciaNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import kotlinx.coroutines.flow.collectLatest

private val reminderOffsets = listOf(0, 5, 10, 15, 20, 25, 30)
private val alertAntecedencias = AntecedenciaNotificacao.entries.filter { it.minutos >= 0 }

@Composable
fun NotificacoesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDia: () -> Unit = {},
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: NotificacoesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val notificacoesSistemaHabilitadas =
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    val listState = rememberLazyListState()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    LaunchedEffect(
        initialSearchTarget,
        uiState.notificacoesHabilitadas,
        notificacoesSistemaHabilitadas
    ) {
        val warningOffset = if (!notificacoesSistemaHabilitadas) 1 else 0
        val permissionsIndex = 1 + warningOffset
        val index = when {
            initialSearchTarget == SettingsSearchTargets.NOTIFICACOES_GERAL -> 0
            !uiState.notificacoesHabilitadas -> 0
            initialSearchTarget == SettingsSearchTargets.NOTIFICACOES_PERMISSOES -> permissionsIndex
            initialSearchTarget == SettingsSearchTargets.NOTIFICACOES_PONTO -> permissionsIndex + 1
            initialSearchTarget == SettingsSearchTargets.NOTIFICACOES_BANCO -> permissionsIndex + 2
            initialSearchTarget == SettingsSearchTargets.NOTIFICACOES_MENSAGENS -> permissionsIndex + 3
            else -> null
        }
        index?.let { listState.animateScrollToItem(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is NotificacoesEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.atualizarEstadoSistema()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Notificações",
                subtitle = (uiState.empregoApelido ?: uiState.empregoNome)?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                MasterNotificationCard(
                    enabled = uiState.notificacoesHabilitadas,
                    onToggle = viewModel::alternarNotificacoes,
                    modifier = Modifier.searchTargetHighlight(
                        highlightedTarget != null &&
                                (highlightedTarget == SettingsSearchTargets.NOTIFICACOES_GERAL || !uiState.notificacoesHabilitadas),
                        MaterialTheme.colorScheme.primary,
                    ),
                )
            }

            if (uiState.notificacoesHabilitadas && !notificacoesSistemaHabilitadas) {
                item {
                    PermissionWarningCard(
                        title = "Notificações do Android desativadas",
                        message = "Ative as notificações do app no Android para receber lembretes e alertas.",
                        actionLabel = "Abrir configurações"
                    ) {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                        )
                    }
                }
            }

            if (uiState.notificacoesHabilitadas) {
                item {
                    SectionCard(
                        title = "Permissões e comportamento",
                        icon = Icons.Default.Notifications,
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.NOTIFICACOES_PERMISSOES,
                            MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        PermissionRow(
                            icon = Icons.Default.Shield,
                            title = "Autorizar alertas em horário exato",
                            subtitle = if (uiState.podeAgendarExato) {
                                "Permissão ativa. O app pode disparar alertas no horário exato."
                            } else {
                                "Ative para o app disparar alertas no horário exato."
                            },
                            trailingLabel = if (uiState.podeAgendarExato) "Autorizado" else "Ajustar"
                        ) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                            }
                        }

                        DividerSpacing()

                        ToggleRow(
                            icon = Icons.Default.Schedule,
                            title = "Permitir ver notificações agendadas",
                            subtitle = "Veja e acompanhe as notificações programadas",
                            checked = uiState.permitirVerAgendadas,
                            onCheckedChange = viewModel::atualizarPermitirVerAgendadas
                        )

                        AnimatedVisibility(
                            visible = uiState.permitirVerAgendadas,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                PermissionRow(
                                    icon = Icons.Default.CalendarMonth,
                                    title = "Visualizar notificações do dia",
                                    subtitle = "Abra a lista de notificações programadas para hoje",
                                    trailingLabel = "Abrir",
                                    nested = true,
                                    onClick = onNavigateToDia
                                )
                            }
                        }

                        DividerSpacing("Comportamento")

                        ToggleRow(
                            icon = Icons.Default.Vibration,
                            title = "Vibração",
                            subtitle = "Defina se os alertas devem vibrar",
                            checked = uiState.vibracaoHabilitada,
                            onCheckedChange = { viewModel.alternarVibracao() }
                        )

                        ToggleRow(
                            icon = Icons.Default.VolumeUp,
                            title = "Som",
                            subtitle = "Defina se os alertas devem tocar som",
                            checked = uiState.somHabilitado,
                            onCheckedChange = { viewModel.alternarSom() }
                        )

                        AnimatedVisibility(
                            visible = uiState.somHabilitado,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                PermissionRow(
                                    icon = Icons.Default.Campaign,
                                    title = "Som de notificação",
                                    subtitle = "Escolha o som nas configurações do Android",
                                    trailingLabel = "Abrir",
                                    nested = true
                                ) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(
                                                Settings.EXTRA_APP_PACKAGE,
                                                context.packageName
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        ToggleRow(
                            icon = Icons.Default.Notifications,
                            title = "Tocar incessantemente",
                            subtitle = "Mantém toque e vibração até você visualizar a notificação",
                            checked = uiState.config.tocarIncessantemente,
                            onCheckedChange = viewModel::atualizarTocarIncessantemente
                        )

                        PermissionRow(
                            icon = Icons.Outlined.Bedtime,
                            title = "Ignorar modo \"Não Perturber\"",
                            subtitle = if (uiState.podeIgnorarNaoPerturbe) {
                                "Permissão ativa. O app pode alertar mesmo no modo Não Perturber."
                            } else {
                                "Ative para permitir alertas mesmo no modo Não Perturber."
                            },
                            trailingLabel = if (uiState.podeIgnorarNaoPerturbe) "Autorizado" else "Ajustar"
                        ) {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        }
                    }
                }

                item {
                    SectionCard(
                        title = "Lembretes",
                        icon = Icons.Default.AccessTime,
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.NOTIFICACOES_PONTO,
                            MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        ReminderSettingRow(
                            icon = Icons.Default.AccessTime,
                            title = "Hora de começar",
                            subtitle = "Avise-me quando chegar a hora de começar o trabalho",
                            checked = uiState.config.horaComecaAtivo,
                            beforeMinutes = uiState.config.entradaAntesMinutos,
                            afterMinutes = uiState.config.entradaDepoisMinutos,
                            onCheckedChange = viewModel::atualizarHoraComecaAtivo,
                            onBeforeChange = viewModel::atualizarHoraComecaAntes,
                            onAfterChange = viewModel::atualizarHoraComecaDepois
                        )

                        DividerSpacing()

                        ReminderSettingRow(
                            icon = Icons.Default.PauseCircle,
                            title = "Hora do intervalo",
                            subtitle = "Avise-me quando chegar a hora do intervalo",
                            checked = uiState.config.horaIntervaloAtivo,
                            beforeMinutes = uiState.config.intervaloAntesMinutos,
                            afterMinutes = uiState.config.intervaloDepoisMinutos,
                            onCheckedChange = viewModel::atualizarHoraIntervaloAtivo,
                            onBeforeChange = viewModel::atualizarHoraIntervaloAntes,
                            onAfterChange = viewModel::atualizarHoraIntervaloDepois
                        )

                        DividerSpacing()

                        ReminderSettingRow(
                            icon = Icons.Default.PlayCircle,
                            title = "Hora de retornar",
                            subtitle = "Avise-me quando o tempo de intervalo estiver completo",
                            checked = uiState.config.horaRetornarAtivo,
                            beforeMinutes = uiState.config.retornoAntesMinutos,
                            afterMinutes = uiState.config.retornoDepoisMinutos,
                            onCheckedChange = viewModel::atualizarHoraRetornarAtivo,
                            onBeforeChange = viewModel::atualizarHoraRetornarAntes,
                            onAfterChange = viewModel::atualizarHoraRetornarDepois
                        )

                        DividerSpacing()

                        ReminderSettingRow(
                            icon = Icons.Default.Home,
                            title = "Hora de saída",
                            subtitle = "Avise-me quando estiver perto do horário de saída",
                            checked = uiState.config.horaIrCasaAtivo,
                            beforeMinutes = uiState.config.saidaAntesMinutos,
                            afterMinutes = uiState.config.saidaDepoisMinutos,
                            onCheckedChange = viewModel::atualizarHoraSaidaAtivo,
                            onBeforeChange = viewModel::atualizarHoraSaidaAntes,
                            onAfterChange = viewModel::atualizarHoraSaidaDepois
                        )
                    }
                }

                item {
                    SectionCard(
                        title = "Alertas",
                        icon = Icons.Outlined.Warning,
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.NOTIFICACOES_BANCO,
                            MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        AlertSettingRow(
                            icon = Icons.Default.Timer,
                            title = "Turno máximo permitido",
                            subtitle = "Avise-me quando o turno máximo de trabalho estiver próximo ou for excedido",
                            checked = uiState.config.turnoMaximoExcedidoAtivo,
                            minutes = uiState.config.turnoMaximoAntecedenciaMinutos,
                            onCheckedChange = viewModel::atualizarTurnoMaximoAtivo,
                            onMinutesChange = viewModel::atualizarTurnoMaximoAntecedencia
                        )

                        DividerSpacing()

                        AlertSettingRow(
                            icon = Icons.Default.CalendarMonth,
                            title = "Jornada máxima permitida",
                            subtitle = "Avise-me quando a jornada máxima diária estiver próxima ou for excedida",
                            checked = uiState.config.jornadaMaximaExcedidaAtivo,
                            minutes = uiState.config.jornadaMaximaAntecedenciaMinutos,
                            onCheckedChange = viewModel::atualizarJornadaMaximaAtivo,
                            onMinutesChange = viewModel::atualizarJornadaMaximaAntecedencia
                        )

                        DividerSpacing()

                        ToggleRow(
                            icon = Icons.Default.Schedule,
                            title = "Saldo positivo",
                            subtitle = if (uiState.bancoHorasDisponivel) {
                                "Avise-me quando o banco sair do negativo e ficar zerado ou positivo"
                            } else {
                                "Disponível apenas quando o banco de horas estiver ativo"
                            },
                            checked = uiState.config.bancoHorasPositivoAtivo && uiState.bancoHorasDisponivel,
                            enabled = uiState.bancoHorasDisponivel,
                            onCheckedChange = viewModel::atualizarSaldoPositivoAtivo
                        )
                    }
                }

                item {
                    SectionCard(
                        title = "Estilo das mensagens",
                        icon = Icons.Default.Notifications,
                        modifier = Modifier.searchTargetHighlight(
                            highlightedTarget == SettingsSearchTargets.NOTIFICACOES_MENSAGENS,
                            MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        OpcaoTomMensagens(
                            titulo = "Sérias",
                            descricao = "Mensagens diretas, sem brincadeiras",
                            selecionada = uiState.tomMensagens == TomMensagensNotificacao.SERIAS,
                            onClick = { viewModel.atualizarTomMensagens(TomMensagensNotificacao.SERIAS) }
                        )
                        OpcaoTomMensagens(
                            titulo = "Misturar",
                            descricao = "Um pouco de cada, como sempre foi",
                            selecionada = uiState.tomMensagens == TomMensagensNotificacao.MISTURAR,
                            onClick = { viewModel.atualizarTomMensagens(TomMensagensNotificacao.MISTURAR) }
                        )
                        OpcaoTomMensagens(
                            titulo = "Engraçadas",
                            descricao = "Mais humor nos lembretes",
                            selecionada = uiState.tomMensagens == TomMensagensNotificacao.ENGRACADAS,
                            onClick = { viewModel.atualizarTomMensagens(TomMensagensNotificacao.ENGRACADAS) }
                        )
                        Text(
                            text = "Avisos importantes (atrasos, limites de jornada e saldo negativo) sempre usam texto sério.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterNotificationCard(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(
                icon = Icons.Default.Notifications,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Notificações",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (enabled) "Ativadas" else "Desativadas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = enabled, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(
            icon = icon,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingLabel: String,
    nested: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (nested) 12.dp else 0.dp,
                    top = 6.dp,
                    bottom = 6.dp
                )
        ) {
            if (nested) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                )
                Spacer(Modifier.width(10.dp))
            }
            IconBadge(icon = icon, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

@Composable
private fun ReminderSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    beforeMinutes: Int,
    afterMinutes: Int,
    onCheckedChange: (Boolean) -> Unit,
    onBeforeChange: (Int) -> Unit,
    onAfterChange: (Int) -> Unit
) {
    BoxWithConstraints {
        val compact = maxWidth < 720.dp
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(icon = icon, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }

            AnimatedVisibility(
                visible = checked,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                if (compact) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MinuteSelector(
                            label = "Notificar antes",
                            value = beforeMinutes,
                            options = reminderOffsets,
                            valueLabel = { if (it == 0) "Desativado" else "$it min antes" },
                            onChange = onBeforeChange
                        )
                        MinuteSelector(
                            label = "Notificar depois",
                            value = afterMinutes,
                            options = reminderOffsets,
                            valueLabel = { if (it == 0) "Desativado" else "$it min depois" },
                            onChange = onAfterChange
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MinuteSelector(
                            label = "Notificar antes",
                            value = beforeMinutes,
                            options = reminderOffsets,
                            valueLabel = { if (it == 0) "Desativado" else "$it min antes" },
                            onChange = onBeforeChange,
                            modifier = Modifier.weight(1f)
                        )
                        MinuteSelector(
                            label = "Notificar depois",
                            value = afterMinutes,
                            options = reminderOffsets,
                            valueLabel = { if (it == 0) "Desativado" else "$it min depois" },
                            onChange = onAfterChange,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    minutes: Int,
    onCheckedChange: (Boolean) -> Unit,
    onMinutesChange: (Int) -> Unit
) {
    BoxWithConstraints {
        val compact = maxWidth < 720.dp
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(icon = icon, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }

            AnimatedVisibility(
                visible = checked,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                MinuteSelector(
                    label = "Alertar em",
                    value = minutes,
                    options = alertAntecedencias.map { it.minutos },
                    valueLabel = { value ->
                        alertAntecedencias.firstOrNull { it.minutos == value }?.label
                            ?: "No horário"
                    },
                    onChange = onMinutesChange,
                    modifier = if (compact) Modifier.fillMaxWidth() else Modifier.fillMaxWidth(0.52f)
                )
            }
        }
    }
}

@Composable
private fun MinuteSelector(
    label: String,
    value: Int,
    options: List<Int>,
    valueLabel: (Int) -> String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        onClick = { expanded = true },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = valueLabel(value),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = valueLabel(option),
                            fontWeight = if (option == value) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingIcon = if (option == value) {
                        {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onChange(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun PermissionWarningCard(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                modifier = Modifier.clickable(onClick = onAction, role = Role.Button)
            )
        }
    }
}

@Composable
private fun DividerSpacing(label: String? = null) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
        )
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun OpcaoTomMensagens(
    titulo: String,
    descricao: String,
    selecionada: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selecionada, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selecionada, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = descricao,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
