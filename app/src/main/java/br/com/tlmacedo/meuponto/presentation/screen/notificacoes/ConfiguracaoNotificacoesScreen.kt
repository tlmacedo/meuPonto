package br.com.tlmacedo.meuponto.presentation.screen.notificacoes

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AntecedenciaNotificacao
import br.com.tlmacedo.meuponto.domain.model.AtrasoNotificacao
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val TOTAL_PAGINAS = 3

@Composable
fun ConfiguracaoNotificacoesScreen(
    onNavigateBack: () -> Unit,
    viewModel: ConfiguracaoNotificacoesViewModel = hiltViewModel()
) {
    ConfiguracaoNotificacoesContent(onNavigateBack = onNavigateBack, viewModel = viewModel)
}

@Composable
private fun ConfiguracaoNotificacoesContent(
    onNavigateBack: () -> Unit,
    viewModel: ConfiguracaoNotificacoesViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { TOTAL_PAGINAS })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is ConfiguracaoNotificacoesEvent.MostrarMensagem ->
                    snackbarHostState.showSnackbar(evento.mensagem)
                ConfiguracaoNotificacoesEvent.Salvo -> onNavigateBack()
            }
        }
    }

    val page = pagerState.currentPage

    ThemedScaffold(
        topBar = {
            NotificacoesProgressHeader(
                paginaAtual = page,
                totalPaginas = TOTAL_PAGINAS,
                onBack = {
                    if (page > 0) scope.launch { pagerState.animateScrollToPage(page - 1) }
                    else onNavigateBack()
                }
            )
        },
        bottomBar = {
            NotificacoesBottomBar(
                paginaAtual = page,
                totalPaginas = TOTAL_PAGINAS,
                onNext = {
                    if (page < TOTAL_PAGINAS - 1) {
                        scope.launch { pagerState.animateScrollToPage(page + 1) }
                    } else {
                        viewModel.salvar()
                    }
                },
                onBack = {
                    if (page > 0) scope.launch { pagerState.animateScrollToPage(page - 1) }
                    else onNavigateBack()
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (!uiState.isLoading) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                userScrollEnabled = false
            ) { pagina ->
                when (pagina) {
                    0 -> PaginaLembretesHorario(
                        config = uiState.config,
                        onUpdate = viewModel::atualizarConfig
                    )
                    1 -> PaginaAlertasJornadaSaldo(
                        config = uiState.config,
                        onUpdate = viewModel::atualizarConfig
                    )
                    2 -> PaginaComportamento(
                        config = uiState.config,
                        onUpdate = viewModel::atualizarConfig
                    )
                }
            }
        }
    }
}

// ─── Header com progresso ────────────────────────────────────────────────────

@Composable
private fun NotificacoesProgressHeader(
    paginaAtual: Int,
    totalPaginas: Int,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .size(24.dp)
                    .clickable(onClick = onBack)
            )
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            )
            Spacer(Modifier.width(16.dp))
            Text(
                "Configurar Notificações",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            ) {
                Text(
                    "${paginaAtual + 1} de $totalPaginas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            repeat(totalPaginas) { index ->
                val completed = index < paginaAtual
                val selected = index == paginaAtual
                val accent = when {
                    completed || selected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                }
                Box(
                    modifier = Modifier
                        .size(if (selected) 34.dp else 28.dp)
                        .clip(CircleShape)
                        .background(
                            if (completed || selected) Brush.linearGradient(
                                listOf(MaterialTheme.colorScheme.primary, Color(0xFF2563EB))
                            ) else Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                                )
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (completed) {
                        Icon(
                            Icons.Default.Check, null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    } else {
                        Text(
                            (index + 1).toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < totalPaginas - 1) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(accent.copy(alpha = if (completed) 0.95f else 0.35f))
                    )
                }
            }
        }
    }
}

// ─── Bottom bar ──────────────────────────────────────────────────────────────

@Composable
private fun NotificacoesBottomBar(
    paginaAtual: Int,
    totalPaginas: Int,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val isUltima = paginaAtual == totalPaginas - 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (paginaAtual > 0) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Voltar")
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Button(
                onClick = onNext,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isUltima) "Salvar" else "Próximo")
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (isUltima) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                    null,
                    Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Página 1: Lembretes de horário ──────────────────────────────────────────

@Composable
private fun PaginaLembretesHorario(
    config: ConfiguracaoNotificacoes,
    onUpdate: (ConfiguracaoNotificacoes) -> Unit
) {
    PaginaColuna {
        NotificacoesHero(
            icon = Icons.Default.AccessTime,
            titulo = "Lembretes de Horário",
            subtitulo = "Configure quando receber avisos sobre o início e fim da jornada"
        )
        Spacer(Modifier.height(20.dp))

        // Hora de começar
        NotificacoesGlassCard {
            ItemNotificacaoComComboboxes(
                icon = Icons.Default.Schedule,
                titulo = "Hora de começar",
                descricao = "Avise-me quando chegar a hora de começar o trabalho",
                ativo = config.horaComecaAtivo,
                onToggle = { onUpdate(config.copy(horaComecaAtivo = it)) },
                antesMinutos = config.entradaAntesMinutos,
                onAntesChange = {
                    onUpdate(
                        config.copy(
                            entradaAntesMinutos = it,
                            horaComecaAntecedenciaMinutos = it
                        )
                    )
                },
                depoisMinutos = config.entradaDepoisMinutos,
                onDepoisChange = { onUpdate(config.copy(entradaDepoisMinutos = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Hora do intervalo
        NotificacoesGlassCard {
            ItemNotificacaoComComboboxes(
                icon = Icons.Default.Timer,
                titulo = "Hora do intervalo",
                descricao = "Avise-me quando chegar a hora do intervalo",
                ativo = config.horaIntervaloAtivo,
                onToggle = { onUpdate(config.copy(horaIntervaloAtivo = it)) },
                antesMinutos = config.intervaloAntesMinutos,
                onAntesChange = { onUpdate(config.copy(intervaloAntesMinutos = it)) },
                depoisMinutos = config.intervaloDepoisMinutos,
                onDepoisChange = { onUpdate(config.copy(intervaloDepoisMinutos = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Hora de retornar
        NotificacoesGlassCard {
            ItemNotificacaoComComboboxes(
                icon = Icons.Default.Schedule,
                titulo = "Hora de retornar",
                descricao = "Avise-me quando o tempo de intervalo estiver completo",
                ativo = config.horaRetornarAtivo,
                onToggle = { onUpdate(config.copy(horaRetornarAtivo = it)) },
                antesMinutos = config.retornoAntesMinutos,
                onAntesChange = { onUpdate(config.copy(retornoAntesMinutos = it)) },
                depoisMinutos = config.retornoDepoisMinutos,
                onDepoisChange = { onUpdate(config.copy(retornoDepoisMinutos = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Hora de ir para casa
        NotificacoesGlassCard {
            ItemNotificacaoComComboboxes(
                icon = Icons.Default.Home,
                titulo = "Hora de ir para casa",
                descricao = "Avise-me quando a carga horária estiver completa",
                ativo = config.horaIrCasaAtivo,
                onToggle = { onUpdate(config.copy(horaIrCasaAtivo = it)) },
                antesMinutos = config.saidaAntesMinutos,
                onAntesChange = { onUpdate(config.copy(saidaAntesMinutos = it)) },
                depoisMinutos = config.saidaDepoisMinutos,
                onDepoisChange = { onUpdate(config.copy(saidaDepoisMinutos = it)) }
            )
        }
    }
}

// ─── Página 2: Alertas de jornada e saldo ────────────────────────────────────

@Composable
private fun PaginaAlertasJornadaSaldo(
    config: ConfiguracaoNotificacoes,
    onUpdate: (ConfiguracaoNotificacoes) -> Unit
) {
    PaginaColuna {
        NotificacoesHero(
            icon = Icons.Default.Warning,
            titulo = "Alertas de Jornada e Saldo",
            subtitulo = "Seja avisado quando atingir limites ou marcos importantes"
        )
        Spacer(Modifier.height(20.dp))

        // Turno máximo
        NotificacoesGlassCard {
            ItemNotificacaoComAntecedencia(
                icon = Icons.Default.Timer,
                titulo = "Turno máximo de trabalho excedido",
                descricao = "Avise-me quando o turno máximo de trabalho for excedido",
                ativo = config.turnoMaximoExcedidoAtivo,
                onToggle = { onUpdate(config.copy(turnoMaximoExcedidoAtivo = it)) },
                antecedenciaMinutos = config.turnoMaximoAntecedenciaMinutos,
                labelAntecedencia = "Notificar antes sobre turno máximo",
                onAntecedenciaChange = { onUpdate(config.copy(turnoMaximoAntecedenciaMinutos = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Jornada máxima
        NotificacoesGlassCard {
            ItemNotificacaoComAntecedencia(
                icon = Icons.Default.Timer,
                titulo = "Jornada máxima de trabalho excedida",
                descricao = "Avise-me quando a jornada máxima de trabalho for excedida",
                ativo = config.jornadaMaximaExcedidaAtivo,
                onToggle = { onUpdate(config.copy(jornadaMaximaExcedidaAtivo = it)) },
                antecedenciaMinutos = config.jornadaMaximaAntecedenciaMinutos,
                labelAntecedencia = "Notificar antes sobre jornada máxima",
                onAntecedenciaChange = { onUpdate(config.copy(jornadaMaximaAntecedenciaMinutos = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Saldo mensal positivo
        NotificacoesGlassCard {
            ItemNotificacaoSimples(
                icon = Icons.Default.CheckCircle,
                titulo = "Jornada completa",
                descricao = "Avise-me quando a jornada prevista do dia for completada",
                ativo = config.jornadaCompletaAtivo,
                onToggle = { onUpdate(config.copy(jornadaCompletaAtivo = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Banco de horas positivo
        NotificacoesGlassCard {
            ItemNotificacaoSimples(
                icon = Icons.Default.AccountBalance,
                titulo = "Saldo positivo",
                descricao = "Avise-me quando o banco sair do negativo e ficar zerado ou positivo",
                ativo = config.bancoHorasPositivoAtivo,
                onToggle = { onUpdate(config.copy(bancoHorasPositivoAtivo = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Meta semanal
        NotificacoesGlassCard {
            ItemNotificacaoSimples(
                icon = Icons.Default.TrendingUp,
                titulo = "Meta semanal cumprida",
                descricao = "Avise-me quando a meta semanal for cumprida",
                ativo = config.metaSemanalAtivo,
                onToggle = { onUpdate(config.copy(metaSemanalAtivo = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Meta mensal
        NotificacoesGlassCard {
            ItemNotificacaoSimples(
                icon = Icons.Default.TrendingUp,
                titulo = "Meta mensal cumprida",
                descricao = "Avise-me quando a meta mensal for cumprida",
                ativo = config.metaMensalAtivo,
                onToggle = { onUpdate(config.copy(metaMensalAtivo = it)) }
            )
        }
    }
}

// ─── Página 3: Comportamento ──────────────────────────────────────────────────

@Composable
private fun PaginaComportamento(
    config: ConfiguracaoNotificacoes,
    onUpdate: (ConfiguracaoNotificacoes) -> Unit
) {
    val context = LocalContext.current

    PaginaColuna {
        NotificacoesHero(
            icon = Icons.Default.Notifications,
            titulo = "Comportamento",
            subtitulo = "Personalize como as notificações se apresentam"
        )
        Spacer(Modifier.height(20.dp))

        // Som da notificação (abre configurações do sistema)
        NotificacoesGlassCard {
            ItemNotificacaoLink(
                icon = Icons.Default.VolumeUp,
                titulo = "Som da notificação",
                descricao = "Você será redirecionado para as configurações do sistema para definir o som de cada tipo de notificação",
                onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    }
                    context.startActivity(intent)
                }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Tocar incessantemente
        NotificacoesGlassCard {
            ItemNotificacaoSimples(
                icon = Icons.Default.Notifications,
                titulo = "Tocar incessantemente",
                descricao = "O alarme da notificação soará até que ela seja visualizada",
                ativo = config.tocarIncessantemente,
                onToggle = { onUpdate(config.copy(tocarIncessantemente = it)) }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Ignorar Não Perturbe (abre configurações do sistema)
        NotificacoesGlassCard {
            ItemNotificacaoLink(
                icon = Icons.Outlined.NotificationsOff,
                titulo = "Ignorar modo \"Não Perturbe\"",
                descricao = "Você será redirecionado para as configurações do sistema para configurar o modo Não Perturbe",
                onClick = {
                    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    context.startActivity(intent)
                }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Permitir ver notificações agendadas
        NotificacoesGlassCard {
            ItemNotificacaoSimples(
                icon = Icons.Default.Schedule,
                titulo = "Permitir ver notificações agendadas",
                descricao = "Habilite esta opção se quiser ter a opção na tela \"Dia\" de ver as próximas notificações agendadas",
                ativo = config.permitirVerAgendadas,
                onToggle = { onUpdate(config.copy(permitirVerAgendadas = it)) }
            )
        }
    }
}

// ─── Componentes base (estilo onboarding) ────────────────────────────────────

@Composable
private fun PaginaColuna(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
private fun NotificacoesGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalPremiumTokens.current
    val accentColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = accentColor.copy(alpha = 0.18f),
                spotColor = accentColor.copy(alpha = 0.24f)
            )
            .background(tokens.cardBrush, RoundedCornerShape(28.dp))
            .border(1.dp, accentColor.copy(alpha = 0.32f), RoundedCornerShape(28.dp))
            .padding(18.dp),
        content = content
    )
}

@Composable
private fun NotificacoesIconTile(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: androidx.compose.ui.unit.Dp = 46.dp,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(
                Brush.radialGradient(
                    listOf(
                        tint.copy(alpha = 0.44f),
                        tint.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                    )
                )
            )
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(size / 4)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(iconSize), tint = tint)
    }
}

@Composable
private fun NotificacoesHero(icon: ImageVector, titulo: String, subtitulo: String) {
    NotificacoesIconTile(icon = icon, size = 80.dp, iconSize = 44.dp)
    Spacer(Modifier.height(16.dp))
    Text(
        titulo,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(8.dp))
    Text(
        subtitulo,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}

// ─── Itens de notificação ─────────────────────────────────────────────────────

@Composable
private fun ItemNotificacaoSimples(
    icon: ImageVector,
    titulo: String,
    descricao: String,
    ativo: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotificacoesIconTile(
            icon = icon,
            tint = if (ativo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(descricao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = ativo, onCheckedChange = onToggle)
    }
}

@Composable
private fun ItemNotificacaoComAntecedencia(
    icon: ImageVector,
    titulo: String,
    descricao: String,
    ativo: Boolean,
    onToggle: (Boolean) -> Unit,
    antecedenciaMinutos: Int,
    labelAntecedencia: String,
    onAntecedenciaChange: (Int) -> Unit
) {
    ItemNotificacaoSimples(icon, titulo, descricao, ativo, onToggle)

    AnimatedVisibility(
        visible = ativo,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column {
            Spacer(Modifier.height(12.dp))
            SeletorAntecedencia(
                label = labelAntecedencia,
                minutosAtual = antecedenciaMinutos,
                opcoes = AntecedenciaNotificacao.entries,
                labelOpcao = { it.label },
                minutosOpcao = { it.minutos },
                onChange = onAntecedenciaChange
            )
        }
    }
}

@Composable
private fun ItemNotificacaoComAntecedenciaEAtraso(
    icon: ImageVector,
    titulo: String,
    descricao: String,
    ativo: Boolean,
    onToggle: (Boolean) -> Unit,
    antecedenciaMinutos: Int,
    labelAntecedencia: String,
    onAntecedenciaChange: (Int) -> Unit,
    atrasoMinutos: Int,
    labelAtraso: String,
    onAtrasoChange: (Int) -> Unit
) {
    ItemNotificacaoSimples(icon, titulo, descricao, ativo, onToggle)

    AnimatedVisibility(
        visible = ativo,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column {
            Spacer(Modifier.height(12.dp))
            SeletorAntecedencia(
                label = labelAntecedencia,
                minutosAtual = antecedenciaMinutos,
                opcoes = AntecedenciaNotificacao.entries,
                labelOpcao = { it.label },
                minutosOpcao = { it.minutos },
                onChange = onAntecedenciaChange
            )
            Spacer(Modifier.height(8.dp))
            SeletorAntecedencia(
                label = labelAtraso,
                minutosAtual = atrasoMinutos,
                opcoes = AtrasoNotificacao.entries,
                labelOpcao = { it.label },
                minutosOpcao = { it.minutos },
                onChange = onAtrasoChange
            )
        }
    }
}

@Composable
private fun ItemNotificacaoComComboboxes(
    icon: ImageVector,
    titulo: String,
    descricao: String,
    ativo: Boolean,
    onToggle: (Boolean) -> Unit,
    antesMinutos: Int,
    onAntesChange: (Int) -> Unit,
    depoisMinutos: Int,
    onDepoisChange: (Int) -> Unit
) {
    ItemNotificacaoSimples(icon, titulo, descricao, ativo, onToggle)

    AnimatedVisibility(
        visible = ativo,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(modifier = Modifier.padding(top = 12.dp)) {
            Text(
                "Notificar em:",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            SeletorTempo(
                label = "Antes do horário",
                minutosAtual = antesMinutos,
                onChange = onAntesChange
            )
            Spacer(Modifier.height(8.dp))
            SeletorTempo(
                label = "Depois do horário",
                minutosAtual = depoisMinutos,
                onChange = onDepoisChange
            )
        }
    }
}

@Composable
private fun ItemNotificacaoLink(
    icon: ImageVector,
    titulo: String,
    descricao: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotificacoesIconTile(icon = icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(descricao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.Default.KeyboardArrowRight,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─── Seletor de antecedência (estilo Google Agenda) ──────────────────────────

@Composable
private fun <T> SeletorAntecedencia(
    label: String,
    minutosAtual: Int,
    opcoes: List<T>,
    labelOpcao: (T) -> String,
    minutosOpcao: (T) -> Int,
    onChange: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val opcaoAtual = opcoes.find { minutosOpcao(it) == minutosAtual }
    val labelAtual = opcaoAtual?.let { labelOpcao(it) } ?: "Não notificar"

    Surface(
        onClick = { expanded = true },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    labelAtual,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                Icons.Default.ArrowDropDown,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            opcoes.forEach { opcao ->
                val minutos = minutosOpcao(opcao)
                DropdownMenuItem(
                    text = {
                        Text(
                            labelOpcao(opcao),
                            fontWeight = if (minutos == minutosAtual) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingIcon = if (minutos == minutosAtual) {
                        { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                    } else null,
                    onClick = {
                        onChange(minutos)
                        expanded = false
                    }
                )
            }
        }
    }
}

// ─── Seletor de tempo (combobox) ───────────────────────────────────────────────

@Composable
private fun SeletorTempo(
    label: String,
    minutosAtual: Int,
    onChange: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val opcoes = listOf(0, 5, 10, 15, 20, 25, 30)
    val labelAtual = if (minutosAtual == 0) "Desativado" else "$minutosAtual min"

    Surface(
        onClick = { expanded = true },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    labelAtual,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                Icons.Default.ArrowDropDown,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            opcoes.forEach { minutos ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (minutos == 0) "Desativado" else "$minutos minutos",
                            fontWeight = if (minutos == minutosAtual) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingIcon = if (minutos == minutosAtual) {
                        { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                    } else null,
                    onClick = {
                        onChange(minutos)
                        expanded = false
                    }
                )
            }
        }
    }
}
