// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedIconTile
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.components.TrocarEmpregoBottomSheet
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.Normalizer

@Composable
fun SettingsMainScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEmpregoEdit: (Long) -> Unit,
    onNavigateToGerenciarEmpregos: () -> Unit,
    onNavigateToEmpregoSettings: (Long) -> Unit,
    onNavigateToEmpregoSearchTarget: (Long, String) -> Unit,
    onNavigateToAusencias: (Long) -> Unit,
    onNavigateToIniciosCiclo: (Long) -> Unit,
    onNavigateToCalendario: () -> Unit,
    onNavigateToHistoryCalendar: () -> Unit,
    onNavigateToAparencia: () -> Unit,
    onNavigateToNotificacoes: () -> Unit,
    onNavigateToPrivacidade: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToSobre: () -> Unit,
    onNavigateToAtualizacaoSoftware: () -> Unit,
    onNavigateToAjuda: () -> Unit,
    onNavigateToHistoricoAlteracoes: () -> Unit,
    onNavigateToLixeira: () -> Unit,
    onNavigateToAuditoria: () -> Unit,
    onNavigateToPendencias: () -> Unit,
    onNavigateToRelatorios: () -> Unit,
    onNavigateToGraficos: () -> Unit,
    onNavigateToHorasExtras: () -> Unit = {},
    onNavigateToExplicacaoSaldo: () -> Unit = {},
    onNavigateToHistorico: () -> Unit = {},
    onNavigateToCalculadoraSalario: () -> Unit = {},
    onNavigateToComprovantes: () -> Unit,
    onNavigateToOpcoesRegistro: (Long) -> Unit,
    onNavigateToOpcoesRegistroSearchTarget: (Long, String) -> Unit,
    onNavigateToJornada: () -> Unit,
    onNavigateToChamados: () -> Unit,
    onNavigateToSettingsSearchTarget: (SettingsSearchDestination, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsMainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val buscaAtiva by viewModel.buscaAtiva.collectAsStateWithLifecycle()
    val textoBuscaConfiguracoes by viewModel.textoBusca.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val adaptive = LocalAdaptiveInfo.current

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is SettingsMainEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is SettingsMainEvent.EmpregoTrocado -> {
                    snackbarHostState.showSnackbar("Emprego ativo alterado para: ${evento.nomeEmprego}")
                }
            }
        }
    }

    SettingsMainContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToEmpregoEdit = onNavigateToEmpregoEdit,
        onNavigateToGerenciarEmpregos = onNavigateToGerenciarEmpregos,
        onNavigateToEmpregoSettings = onNavigateToEmpregoSettings,
        onNavigateToEmpregoSearchTarget = onNavigateToEmpregoSearchTarget,
        onNavigateToAusencias = onNavigateToAusencias,
        onNavigateToIniciosCiclo = onNavigateToIniciosCiclo,
        onNavigateToCalendario = onNavigateToCalendario,
        onNavigateToHistoryCalendar = onNavigateToHistoryCalendar,
        onNavigateToAparencia = onNavigateToAparencia,
        onNavigateToNotificacoes = onNavigateToNotificacoes,
        onNavigateToPrivacidade = onNavigateToPrivacidade,
        onNavigateToBackup = onNavigateToBackup,
        onNavigateToSobre = onNavigateToSobre,
        onNavigateToAtualizacaoSoftware = onNavigateToAtualizacaoSoftware,
        onNavigateToAjuda = onNavigateToAjuda,
        onNavigateToHistoricoAlteracoes = onNavigateToHistoricoAlteracoes,
        onNavigateToLixeira = onNavigateToLixeira,
        onNavigateToAuditoria = onNavigateToAuditoria,
        onNavigateToPendencias = onNavigateToPendencias,
        onNavigateToRelatorios = onNavigateToRelatorios,
        onNavigateToGraficos = onNavigateToGraficos,
        onNavigateToHorasExtras = onNavigateToHorasExtras,
        onNavigateToExplicacaoSaldo = onNavigateToExplicacaoSaldo,
        onNavigateToHistorico = onNavigateToHistorico,
        onNavigateToCalculadoraSalario = onNavigateToCalculadoraSalario,
        onNavigateToComprovantes = onNavigateToComprovantes,
        onNavigateToOpcoesRegistro = onNavigateToOpcoesRegistro,
        onNavigateToOpcoesRegistroSearchTarget = onNavigateToOpcoesRegistroSearchTarget,
        onNavigateToJornada = onNavigateToJornada,
        onNavigateToChamados = onNavigateToChamados,
        onNavigateToSettingsSearchTarget = onNavigateToSettingsSearchTarget,
        buscaAtiva = buscaAtiva,
        textoBuscaConfiguracoes = textoBuscaConfiguracoes,
        onAbrirBusca = viewModel::abrirBusca,
        onAtualizarTextoBusca = viewModel::atualizarTextoBusca,
        onFecharBusca = viewModel::fecharBusca,
        onTrocarEmprego = { viewModel.onAction(SettingsMainAction.TrocarEmprego(it)) },
        onAlternarSecao = { viewModel.onAction(SettingsMainAction.AlternarExpansaoSecao(it)) },
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMainContent(
    uiState: SettingsMainUiState,
    onNavigateBack: () -> Unit,
    onNavigateToEmpregoEdit: (Long) -> Unit,
    onNavigateToGerenciarEmpregos: () -> Unit,
    onNavigateToEmpregoSettings: (Long) -> Unit,
    onNavigateToEmpregoSearchTarget: (Long, String) -> Unit,
    onNavigateToAusencias: (Long) -> Unit,
    onNavigateToIniciosCiclo: (Long) -> Unit,
    onNavigateToCalendario: () -> Unit,
    onNavigateToHistoryCalendar: () -> Unit,
    onNavigateToAparencia: () -> Unit,
    onNavigateToNotificacoes: () -> Unit,
    onNavigateToPrivacidade: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToSobre: () -> Unit,
    onNavigateToAtualizacaoSoftware: () -> Unit,
    onNavigateToAjuda: () -> Unit,
    onNavigateToHistoricoAlteracoes: () -> Unit,
    onNavigateToLixeira: () -> Unit,
    onNavigateToAuditoria: () -> Unit,
    onNavigateToPendencias: () -> Unit,
    onNavigateToRelatorios: () -> Unit,
    onNavigateToGraficos: () -> Unit,
    onNavigateToHorasExtras: () -> Unit = {},
    onNavigateToExplicacaoSaldo: () -> Unit = {},
    onNavigateToHistorico: () -> Unit = {},
    onNavigateToCalculadoraSalario: () -> Unit = {},
    onNavigateToComprovantes: () -> Unit,
    onNavigateToOpcoesRegistro: (Long) -> Unit,
    onNavigateToOpcoesRegistroSearchTarget: (Long, String) -> Unit,
    onNavigateToJornada: () -> Unit,
    onNavigateToChamados: () -> Unit,
    onNavigateToSettingsSearchTarget: (SettingsSearchDestination, String) -> Unit,
    buscaAtiva: Boolean,
    textoBuscaConfiguracoes: String,
    onAbrirBusca: () -> Unit,
    onAtualizarTextoBusca: (String) -> Unit,
    onFecharBusca: () -> Unit,
    onTrocarEmprego: (Emprego) -> Unit,
    onAlternarSecao: (String) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val scope = rememberCoroutineScope()
    val adaptive = LocalAdaptiveInfo.current

    var showTrocarEmpregoSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val resultadosBuscaConfiguracoes = buildSettingsSearchResults(
        empregoAtualId = uiState.empregoAtualId,
        possuiMaisDeUmEmprego = uiState.empregosDisponiveis.size > 1,
        onNavigateToGerenciarEmpregos = onNavigateToGerenciarEmpregos,
        onNavigateToTrocarEmprego = { showTrocarEmpregoSheet = true },
        onNavigateToEmpregoSettings = {
            uiState.empregoAtualId?.let { onNavigateToEmpregoSettings(it) }
        },
        onNavigateToEmpregoSearchTarget = { target ->
            uiState.empregoAtualId?.let { onNavigateToEmpregoSearchTarget(it, target) }
        },
        onNavigateToOpcoesRegistro = onNavigateToOpcoesRegistro,
        onNavigateToOpcoesRegistroSearchTarget = { target ->
            uiState.empregoAtualId?.let { onNavigateToOpcoesRegistroSearchTarget(it, target) }
        },
        onNavigateToHistoryCalendar = onNavigateToHistoryCalendar,
        onNavigateToCalendario = onNavigateToCalendario,
        onNavigateToAusencias = onNavigateToAusencias,
        onNavigateToIniciosCiclo = onNavigateToIniciosCiclo,
        onNavigateToRelatorios = onNavigateToRelatorios,
        onNavigateToGraficos = onNavigateToGraficos,
        onNavigateToPendencias = onNavigateToPendencias,
        onNavigateToHorasExtras = onNavigateToHorasExtras,
        onNavigateToExplicacaoSaldo = onNavigateToExplicacaoSaldo,
        onNavigateToHistorico = onNavigateToHistorico,
        onNavigateToCalculadoraSalario = onNavigateToCalculadoraSalario,
        onNavigateToAparencia = onNavigateToAparencia,
        onNavigateToNotificacoes = onNavigateToNotificacoes,
        onNavigateToPrivacidade = onNavigateToPrivacidade,
        onNavigateToJornada = onNavigateToJornada,
        onNavigateToBackup = onNavigateToBackup,
        onNavigateToLixeira = onNavigateToLixeira,
        onNavigateToComprovantes = onNavigateToComprovantes,
        onNavigateToAuditoria = onNavigateToAuditoria,
        onNavigateToChamados = onNavigateToChamados,
        onNavigateToAtualizacaoSoftware = onNavigateToAtualizacaoSoftware,
        onNavigateToAjuda = onNavigateToAjuda,
        onNavigateToSobre = onNavigateToSobre,
        onNavigateToHistoricoAlteracoes = onNavigateToHistoricoAlteracoes,
        onNavigateToSearchTarget = onNavigateToSettingsSearchTarget,
    )

    if (showTrocarEmpregoSheet) {
        TrocarEmpregoBottomSheet(
            empregos = uiState.empregosDisponiveis,
            empregoAtivoId = uiState.empregoAtualId,
            sheetState = sheetState,
            onEmpregoSelecionado = onTrocarEmprego,
            onGerenciarEmpregos = onNavigateToGerenciarEmpregos,
            onDismiss = {
                scope.launch {
                    sheetState.hide()
                    showTrocarEmpregoSheet = false
                }
            }
        )
    }

    ThemedScaffold(
        topBar = {
            AnimatedContent(
                targetState = buscaAtiva,
                label = "settings_search_topbar_transition",
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { searchEnabled ->
                if (searchEnabled) {
                    SettingsSearchTopBar(
                        query = textoBuscaConfiguracoes,
                        onQueryChange = onAtualizarTextoBusca,
                        onClose = onFecharBusca,
                    )
                } else {
                    MeuPontoTopBar(
                        title = "Configurações",
                        subtitle = uiState.empregoAtual?.apelido?.uppercase(),
                        logo = uiState.empregoAtual?.logo,
                        showBackButton = true,
                        onBackClick = onNavigateBack,
                        actions = {
                            IconButton(
                                onClick = onAbrirBusca
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Buscar nas configurações",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                horizontal = adaptive.screenHorizontalPadding,
                vertical = adaptive.screenVerticalPadding
            ),
            verticalArrangement = Arrangement.spacedBy(adaptive.cardSpacing),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!buscaAtiva) uiState.empregoAtual?.let { emprego ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        ActiveEmploymentCard(
                            nomeEmprego = emprego.nome,
                            logoUri = emprego.logo,
                            versaoVigente = uiState.versaoVigenteDescricao
                                ?: "Nenhuma versão ativa",
                            onClick = { onNavigateToEmpregoSettings(emprego.id) }
                        )

                        SystemStatusCard(
                            saldoMensal = uiState.saldoAtualTexto,
                            ultimoBackup = uiState.dataUltimoBackup,
                            onBackupClick = onNavigateToBackup
                        )
                    }
                }
            }

            if (buscaAtiva) {
                item {
                    if (textoBuscaConfiguracoes.isBlank()) {
                        SettingsSearchSuggestionsSection(results = resultadosBuscaConfiguracoes)
                    } else {
                        SettingsSearchResultsSection(
                            query = textoBuscaConfiguracoes,
                            results = resultadosBuscaConfiguracoes,
                            onClear = { onAtualizarTextoBusca("") },
                        )
                    }
                }
            } else {

            item {
                CollapsibleSettingsSection(
                    title = "Gestão de Empregos",
                    icon = Icons.Outlined.Work,
                    isExpanded = uiState.secoesExpandidas.contains("Empregos"),
                    onToggle = { onAlternarSecao("Empregos") }
                ) {
                    SettingsItemsLayout {
                        SettingsNavigationItem(
                            title = "Meus Empregos",
                            subtitle = "Cadastre, edite e organize seus empregos",
                            icon = Icons.Outlined.Business,
                            onClick = onNavigateToGerenciarEmpregos
                        )

                        if (uiState.empregosDisponiveis.size > 1) {
                            SettingsNavigationItem(
                                title = "Trocar Emprego Ativo",
                                subtitle = "Selecione qual emprego estará ativo agora",
                                icon = Icons.Outlined.SwapHoriz,
                                onClick = { showTrocarEmpregoSheet = true }
                            )
                        }
                        SettingsNavigationItem(
                            title = "Calculadora de Salário",
                            subtitle = "Valor da hora, da hora extra e do banco de horas em R$",
                            icon = Icons.Outlined.Calculate,
                            onClick = onNavigateToCalculadoraSalario
                        )
                    }
                }
            }

            item {
                CollapsibleSettingsSection(
                    title = "Calendário",
                    icon = Icons.Outlined.CalendarMonth,
                    isExpanded = uiState.secoesExpandidas.contains("Calendario"),
                    onToggle = { onAlternarSecao("Calendario") }
                ) {
                    SettingsItemsLayout {
                        SettingsNavigationItem(
                            title = "Visualizar Calendário",
                            subtitle = "Consulte os registros em visão mensal",
                            icon = Icons.Outlined.CalendarMonth,
                            onClick = onNavigateToHistoryCalendar
                        )
                        SettingsNavigationItem(
                            title = "Histórico",
                            subtitle = "Resumo do período, filtros e dias registrados",
                            icon = Icons.Outlined.History,
                            onClick = onNavigateToHistorico
                        )
                        SettingsNavigationItem(
                            title = "Feriados",
                            subtitle = "Nacionais, Estaduais e Municipais",
                            icon = Icons.AutoMirrored.Outlined.EventNote,
                            onClick = onNavigateToCalendario
                        )
                        SettingsNavigationItem(
                            title = "Ausências",
                            subtitle = "Cadastre e acompanhe faltas e afastamentos",
                            icon = Icons.Outlined.Add,
                            onClick = {
                                uiState.empregoAtualId?.let {
                                    onNavigateToAusencias(it)
                                }
                            }
                        )

                        SettingsNavigationItem(
                            title = "Eventos de saldo",
                            subtitle = "Veja saldos iniciais, ajustes e reinícios do banco",
                            icon = Icons.Outlined.RestartAlt,
                            onClick = {
                                uiState.empregoAtualId?.let {
                                    onNavigateToIniciosCiclo(it)
                                }
                            }
                        )
                    }
                }
            }

            item {
                CollapsibleSettingsSection(
                    title = "Relatórios",
                    icon = Icons.AutoMirrored.Outlined.EventNote,
                    isExpanded = uiState.secoesExpandidas.contains("Relatorios"),
                    onToggle = { onAlternarSecao("Relatorios") }
                ) {
                    SettingsItemsLayout {
                        SettingsNavigationItem(
                            title = "Espelho de Ponto",
                            subtitle = "Gerar PDF ou CSV mensal",
                            icon = Icons.Outlined.History,
                            onClick = onNavigateToRelatorios
                        )
                        SettingsNavigationItem(
                            title = "Gráficos do Ponto",
                            subtitle = "Visualizar mês RH, ciclo do banco, saldo e horários",
                            icon = Icons.Outlined.Analytics,
                            onClick = onNavigateToGraficos
                        )
                        SettingsNavigationItem(
                            title = "Painel de Pendências",
                            subtitle = "Saúde e inconsistências do ponto",
                            icon = Icons.Outlined.Notifications,
                            onClick = onNavigateToPendencias
                        )
                        SettingsNavigationItem(
                            title = "Horas Extras",
                            subtitle = "Dias com hora extra e justificativas por período",
                            icon = Icons.Outlined.Schedule,
                            onClick = onNavigateToHorasExtras
                        )
                        SettingsNavigationItem(
                            title = "Como o saldo foi calculado",
                            subtitle = "Dia a dia de como o saldo do banco de horas foi formado",
                            icon = Icons.Outlined.Info,
                            onClick = onNavigateToExplicacaoSaldo
                        )
                    }
                }
            }

            item {
                CollapsibleSettingsSection(
                    title = "Configurações Gerais",
                    icon = Icons.Outlined.Palette,
                    isExpanded = uiState.secoesExpandidas.contains("ConfiguracoesGerais"),
                    onToggle = { onAlternarSecao("ConfiguracoesGerais") }
                ) {
                    SettingsItemsLayout {
                        SettingsNavigationItem(
                            title = "Aparência",
                            subtitle = "Tema, cores e densidade visual",
                            icon = Icons.Outlined.DarkMode,
                            onClick = onNavigateToAparencia
                        )
                        SettingsNavigationItem(
                            title = "Notificações",
                            subtitle = "Lembretes e alertas de ponto",
                            icon = Icons.Outlined.Notifications,
                            onClick = onNavigateToNotificacoes
                        )
                        SettingsNavigationItem(
                            title = "Privacidade",
                            subtitle = "Proteção do app e biometria",
                            icon = Icons.Outlined.Security,
                            onClick = onNavigateToPrivacidade
                        )
                        SettingsNavigationItem(
                            title = "Configuração de Jornada",
                            subtitle = "Padrões de carga horária e tolerâncias",
                            icon = Icons.Outlined.AccessTime,
                            onClick = onNavigateToJornada
                        )
                    }
                }
            }

            item {
                CollapsibleSettingsSection(
                    title = "Backups e Dados",
                    icon = Icons.Outlined.CloudSync,
                    isExpanded = uiState.secoesExpandidas.contains("Dados"),
                    onToggle = { onAlternarSecao("Dados") }
                ) {
                    SettingsItemsLayout {
                        SettingsNavigationItem(
                            title = "Gerenciar Dados",
                            subtitle = "Exporte, importe e organize seus dados",
                            icon = Icons.Outlined.Storage,
                            onClick = onNavigateToBackup
                        )
                        SettingsNavigationItem(
                            icon = Icons.Outlined.Delete,
                            title = "Lixeira",
                            subtitle = "Itens excluídos recentemente",
                            onClick = onNavigateToLixeira
                        )
                        SettingsNavigationItem(
                            icon = Icons.Outlined.History,
                            title = "Auditoria",
                            subtitle = "Histórico de alterações no sistema",
                            onClick = onNavigateToAuditoria
                        )
                        SettingsNavigationItem(
                            icon = Icons.AutoMirrored.Outlined.EventNote,
                            title = "Gerenciador de Comprovantes",
                            subtitle = "Galeria de fotos e recibos",
                            onClick = onNavigateToComprovantes
                        )
                    }
                }
            }

            item {
                CollapsibleSettingsSection(
                    title = "Sobre",
                    icon = Icons.Outlined.Info,
                    isExpanded = uiState.secoesExpandidas.contains("Sobre"),
                    onToggle = { onAlternarSecao("Sobre") }
                ) {
                    SettingsItemsLayout {
                        SettingsNavigationItem(
                            title = "Suporte e Chamados",
                            subtitle = "Envie dúvidas, sugestões ou problemas",
                            icon = Icons.AutoMirrored.Outlined.EventNote,
                            onClick = onNavigateToChamados
                        )
                        SettingsNavigationItem(
                            title = "Ajuda",
                            subtitle = "Perguntas frequentes, guia de recursos e contato",
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            onClick = onNavigateToAjuda
                        )
                        SettingsNavigationItem(
                            title = "Atualização de software",
                            subtitle = "Confira se há nova versão disponível",
                            icon = Icons.Outlined.SystemUpdate,
                            onClick = onNavigateToAtualizacaoSoftware
                        )
                        SettingsNavigationItem(
                            title = "Informações do App",
                            subtitle = "Versão, desenvolvedor e contato",
                            icon = Icons.Outlined.Apps,
                            onClick = onNavigateToSobre
                        )
                        SettingsNavigationItem(
                            title = "Histórico de alterações",
                            subtitle = "Novidades e correções por versão",
                            icon = Icons.Outlined.NewReleases,
                            onClick = onNavigateToHistoricoAlteracoes
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
        }

    }
}

// ════════════════════════════════════════════════════════════════════════════════
// COMPONENTES INTERNOS
// ════════════════════════════════════════════════════════════════════════════════

@Composable
private fun SettingsItemsLayout(
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

@Composable
private fun SystemStatusCard(
    saldoMensal: String,
    ultimoBackup: String,
    onBackupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    val stacked = adaptive.isStackedLayout
    val containerModifier = modifier.fillMaxWidth()

    val content: @Composable (Modifier) -> Unit = { itemModifier ->
        ThemedOutlinedSurface(
            modifier = itemModifier.heightIn(min = 78.dp),
            accentColor = when {
                saldoMensal.startsWith("-") -> MaterialTheme.colorScheme.error
                saldoMensal.contains("00:00") -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.secondary
            }
        ) {
            Row(
                modifier = Modifier
                    .padding(if (adaptive.isLargeFont) 14.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saldo no Mês",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = saldoMensal,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = when {
                            saldoMensal.startsWith("-") -> MaterialTheme.colorScheme.error
                            saldoMensal.contains("00:00") -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.secondary
                        },
                        maxLines = if (adaptive.isLargeFont) 2 else 1
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = when {
                        saldoMensal.startsWith("-") -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        saldoMensal.contains("00:00") -> MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.6f
                        )

                        else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        ThemedOutlinedSurface(
            onClick = onBackupClick,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = itemModifier.heightIn(min = 78.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(if (adaptive.isLargeFont) 14.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Último Backup",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = ultimoBackup,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (adaptive.isLargeFont) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (stacked) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = containerModifier
        ) {
            content(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = containerModifier.height(IntrinsicSize.Min)
        ) {
            content(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ActiveEmploymentCard(
    nomeEmprego: String,
    logoUri: String?,
    versaoVigente: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        accentColor = MaterialTheme.colorScheme.primary,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (adaptive.isLargeFont) 14.dp else 16.dp,
                    vertical = if (adaptive.isLargeFont) 12.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(if (adaptive.isLargeFont) 48.dp else 56.dp),
                contentAlignment = Alignment.Center
            ) {
                if (logoUri != null) {
                    LocalImage(
                        imagePath = logoUri,
                        contentDescription = "Logo da empresa",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    ThemedIconTile(
                        icon = Icons.Outlined.Business,
                        tint = MaterialTheme.colorScheme.primary,
                        size = if (adaptive.isLargeFont) 48.dp else 56.dp,
                        iconSize = if (adaptive.isLargeFont) 24.dp else 28.dp
                    )
                }
            }

            Spacer(modifier = Modifier.width(if (adaptive.isLargeFont) 12.dp else 14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Emprego Ativo",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = nomeEmprego,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = if (adaptive.isLargeFont) 24.sp else 22.sp,
                    maxLines = if (adaptive.isVeryLargeFont) 4 else 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.EventNote,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = versaoVigente,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun CollapsibleSettingsSection(
    title: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button) { onToggle() }
                    .padding(vertical = 12.dp, horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (isExpanded) "Recolher" else "Expandir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 12.dp)
                        .fillMaxWidth()
                ) {
                    content()
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun SettingsNavigationItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    ThemedOutlinedSurface(
        onClick = if (enabled) onClick else null,
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            ThemedIconTile(
                icon = icon,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.9f else 0.45f),
                size = 44.dp,
                iconSize = 22.dp
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.52f)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.52f)
                )
            }

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}


internal data class SettingsSearchResult(
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val id: String = "$group/$title",
    val screen: String = title,
    val section: String? = null,
    val keywords: List<String> = emptyList(),
    /** Valor atual preenchido pelo usuário para este item (ex: "20 min", "João"), se houver. */
    val value: String? = null,
    val onClick: () -> Unit
) {
    val breadcrumb: String
        get() = listOfNotNull(group, screen, section)
            .distinct()
            .joinToString(" › ")
}

/**
 * Índice local da busca da tela Configurações.
 *
 * Mantém a feature sem alterar rotas, ViewModel ou componentes globais nesta fase.
 * Cada resultado navega diretamente para a configuração correspondente.
 */
private fun buildSettingsSearchResults(
    empregoAtualId: Long?,
    possuiMaisDeUmEmprego: Boolean,
    onNavigateToGerenciarEmpregos: () -> Unit,
    onNavigateToTrocarEmprego: () -> Unit,
    onNavigateToEmpregoSettings: () -> Unit,
    onNavigateToEmpregoSearchTarget: (String) -> Unit,
    onNavigateToOpcoesRegistro: (Long) -> Unit,
    onNavigateToOpcoesRegistroSearchTarget: (String) -> Unit,
    onNavigateToHistoryCalendar: () -> Unit,
    onNavigateToCalendario: () -> Unit,
    onNavigateToAusencias: (Long) -> Unit,
    onNavigateToIniciosCiclo: (Long) -> Unit,
    onNavigateToRelatorios: () -> Unit,
    onNavigateToGraficos: () -> Unit,
    onNavigateToPendencias: () -> Unit,
    onNavigateToHorasExtras: () -> Unit,
    onNavigateToExplicacaoSaldo: () -> Unit,
    onNavigateToHistorico: () -> Unit,
    onNavigateToCalculadoraSalario: () -> Unit,
    onNavigateToAparencia: () -> Unit,
    onNavigateToNotificacoes: () -> Unit,
    onNavigateToPrivacidade: () -> Unit,
    onNavigateToJornada: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToLixeira: () -> Unit,
    onNavigateToComprovantes: () -> Unit,
    onNavigateToAuditoria: () -> Unit,
    onNavigateToChamados: () -> Unit,
    onNavigateToAtualizacaoSoftware: () -> Unit,
    onNavigateToAjuda: () -> Unit,
    onNavigateToSobre: () -> Unit,
    onNavigateToHistoricoAlteracoes: () -> Unit,
    onNavigateToSearchTarget: (SettingsSearchDestination, String) -> Unit,
): List<SettingsSearchResult> = buildList {
    empregoAtualId?.let { id ->
        add(
            SettingsSearchResult(
                title = "Emprego ativo",
                subtitle = "Editar dados, versão, jornada e opções do emprego atual",
                group = "Gestão de Empregos",
                icon = Icons.Outlined.Work,
                keywords = listOf("empresa", "trabalho", "vínculo", "vinculo", "contrato"),
                onClick = onNavigateToEmpregoSettings
            )
        )
        listOf(
            SettingsSearchResult(
                id = SettingsSearchTargets.EMPREGO_EMPRESA,
                title = "Empresa e Cargos",
                subtitle = "Dados da empresa, cargos, salários e histórico profissional",
                group = "Gestão de Empregos",
                screen = "Emprego ativo",
                section = "Empresa e Cargos",
                icon = Icons.Outlined.Business,
                keywords = listOf("empresa", "cargo", "salário", "salario", "endereço", "endereco"),
                onClick = {
                    onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_EMPRESA)
                },
            ),
            SettingsSearchResult(
                id = SettingsSearchTargets.EMPREGO_GERAL,
                title = "Configuração Geral",
                subtitle = "Opções de registro, NSR, localização e foto",
                group = "Gestão de Empregos",
                screen = "Emprego ativo",
                section = "Configuração Geral",
                icon = Icons.Outlined.AccessTime,
                keywords = listOf("registro", "nsr", "localização", "localizacao", "foto"),
                onClick = {
                    onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_GERAL)
                },
            ),
            SettingsSearchResult(
                id = SettingsSearchTargets.EMPREGO_JORNADAS,
                title = "Jornadas e Registros",
                subtitle = "Versões de jornada, ausências e ajustes de saldo",
                group = "Gestão de Empregos",
                screen = "Emprego ativo",
                section = "Jornadas e Registros",
                icon = Icons.Outlined.History,
                keywords = listOf("jornada", "versão", "versao", "ausência", "ausencia", "saldo"),
                onClick = {
                    onNavigateToEmpregoSearchTarget(SettingsSearchTargets.EMPREGO_JORNADAS)
                },
            ),
        ).forEach(::add)
        add(
            SettingsSearchResult(
                title = "Opções de registro",
                subtitle = "Ajustar regras e opções usadas no registro de ponto",
                group = "Gestão de Empregos",
                icon = Icons.Outlined.AccessTime,
                keywords = listOf("ponto", "registro", "batida", "entrada", "saída", "saida"),
                onClick = { onNavigateToOpcoesRegistro(id) }
            )
        )
        listOf(
            SettingsSearchResult(
                id = SettingsSearchTargets.OPCOES_REGISTRO_NSR,
                title = "Número Sequencial de Registro (NSR)",
                subtitle = "Exigir e configurar o NSR do comprovante",
                group = "Gestão de Empregos",
                screen = "Opções de registro",
                section = "Número Sequencial de Registro (NSR)",
                icon = Icons.Outlined.AccessTime,
                keywords = listOf("nsr", "numero sequencial", "comprovante", "obrigatorio"),
                onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_NSR) }
            ),
            SettingsSearchResult(
                id = SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO,
                title = "Localização no registro",
                subtitle = "Vincular e exigir coordenadas geográficas ao registro",
                group = "Gestão de Empregos",
                screen = "Opções de registro",
                section = "Localização",
                icon = Icons.Outlined.AccessTime,
                keywords = listOf(
                    "localizacao",
                    "localização",
                    "gps",
                    "geolocalizacao",
                    "obrigatoria"
                ),
                onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO) }
            ),
            SettingsSearchResult(
                id = SettingsSearchTargets.OPCOES_REGISTRO_FOTO,
                title = "Foto e Comprovante",
                subtitle = "Exigir foto e validar comprovante no registro",
                group = "Gestão de Empregos",
                screen = "Opções de registro",
                section = "Foto e Comprovante",
                icon = Icons.Outlined.AccessTime,
                keywords = listOf("foto", "comprovante", "ocr", "camera", "obrigatoria"),
                onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_FOTO) }
            ),
            SettingsSearchResult(
                id = SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS,
                title = "Comentário em Hora Extra",
                subtitle = "Exigir justificativa em hora extra e sinalizar débito de saldo significativo",
                group = "Gestão de Empregos",
                screen = "Opções de registro",
                section = "Comentários",
                icon = Icons.Outlined.AccessTime,
                keywords = listOf(
                    "extra", "hora extra", "debito", "débito", "justificativa",
                    "comentario", "comentário", "comentarios obrigatorios"
                ),
                onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS) }
            ),
            SettingsSearchResult(
                id = SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO,
                title = "Opções de Exibição do registro",
                subtitle = "Exibir duração do turno e do intervalo",
                group = "Gestão de Empregos",
                screen = "Opções de registro",
                section = "Opções de Exibição",
                icon = Icons.Outlined.AccessTime,
                keywords = listOf(
                    "exibicao",
                    "exibição",
                    "duracao",
                    "duração",
                    "turno",
                    "intervalo"
                ),
                onClick = { onNavigateToOpcoesRegistroSearchTarget(SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO) }
            ),
        ).forEach(::add)
        add(
            SettingsSearchResult(
                title = "Ausências",
                subtitle = "Cadastre e acompanhe faltas e afastamentos",
                group = "Calendário",
                icon = Icons.Outlined.Add,
                keywords = listOf("falta", "afastamento", "ferias", "férias", "abono"),
                onClick = { onNavigateToAusencias(id) }
            )
        )
        add(
            SettingsSearchResult(
                title = "Eventos de saldo",
                subtitle = "Veja saldos iniciais, ajustes e reinícios do banco",
                group = "Calendário",
                icon = Icons.Outlined.RestartAlt,
                keywords = listOf("banco de horas", "saldo", "ajuste", "reinício", "reinicio"),
                onClick = { onNavigateToIniciosCiclo(id) }
            )
        )
    }

    add(
        SettingsSearchResult(
            title = "Meus Empregos",
            subtitle = "Cadastre, edite e organize seus empregos",
            group = "Gestão de Empregos",
            icon = Icons.Outlined.Business,
            keywords = listOf("emprego", "empresa", "trabalho", "cadastro"),
            onClick = onNavigateToGerenciarEmpregos
        )
    )

    if (possuiMaisDeUmEmprego) {
        add(
            SettingsSearchResult(
                title = "Trocar Emprego Ativo",
                subtitle = "Selecione qual emprego estará ativo agora",
                group = "Gestão de Empregos",
                icon = Icons.Outlined.SwapHoriz,
                keywords = listOf("alternar", "mudar", "empresa ativa"),
                onClick = onNavigateToTrocarEmprego
            )
        )
    }

    add(
        SettingsSearchResult(
            title = "Visualizar Calendário",
            subtitle = "Consulte os registros em visão mensal",
            group = "Calendário",
            icon = Icons.Outlined.CalendarMonth,
            keywords = listOf("histórico", "historico", "mês", "mes", "dia"),
            onClick = onNavigateToHistoryCalendar
        )
    )
    add(
        SettingsSearchResult(
            title = "Feriados",
            subtitle = "Nacionais, Estaduais e Municipais",
            group = "Calendário",
            icon = Icons.AutoMirrored.Outlined.EventNote,
            keywords = listOf("calendário", "calendario", "municipal", "estadual", "nacional"),
            onClick = onNavigateToCalendario
        )
    )

    add(
        SettingsSearchResult(
            title = "Espelho de Ponto",
            subtitle = "Gerar PDF ou CSV mensal",
            group = "Relatórios",
            icon = Icons.Outlined.History,
            keywords = listOf("relatório", "relatorio", "pdf", "csv", "exportar"),
            onClick = onNavigateToRelatorios
        )
    )
    add(
        SettingsSearchResult(
            title = "Gráficos do Ponto",
            subtitle = "Visualizar mês RH, ciclo do banco, saldo e horários",
            group = "Relatórios",
            icon = Icons.Outlined.Analytics,
            keywords = listOf("grafico", "gráfico", "saldo", "jornada", "banco"),
            onClick = onNavigateToGraficos
        )
    )
    add(
        SettingsSearchResult(
            title = "Painel de Pendências",
            subtitle = "Saúde e inconsistências do ponto",
            group = "Relatórios",
            icon = Icons.Outlined.Notifications,
            keywords = listOf("pendência", "pendencia", "inconsistência", "inconsistencia", "erro"),
            onClick = onNavigateToPendencias
        )
    )
    add(
        SettingsSearchResult(
            title = "Horas Extras",
            subtitle = "Dias com hora extra e justificativas por período",
            group = "Relatórios",
            icon = Icons.Outlined.Schedule,
            keywords = listOf("hora extra", "horas extras", "justificativa", "período", "periodo"),
            onClick = onNavigateToHorasExtras
        )
    )
    add(
        SettingsSearchResult(
            title = "Histórico",
            subtitle = "Resumo do período, filtros e dias registrados",
            group = "Calendário",
            icon = Icons.Outlined.History,
            keywords = listOf("histórico", "historico", "calendário", "calendario", "dias", "registros", "período", "periodo"),
            onClick = onNavigateToHistorico
        )
    )
    add(
        SettingsSearchResult(
            title = "Como o saldo foi calculado",
            subtitle = "Dia a dia de como o saldo do banco de horas foi formado",
            group = "Relatórios",
            icon = Icons.Outlined.Info,
            keywords = listOf("saldo", "banco de horas", "cálculo", "calculo", "explicação", "explicacao", "como foi calculado"),
            onClick = onNavigateToExplicacaoSaldo
        )
    )
    add(
        SettingsSearchResult(
            title = "Calculadora de Salário",
            subtitle = "Valor da hora, da hora extra e do banco de horas em R$",
            group = "Gestão de Empregos",
            icon = Icons.Outlined.Calculate,
            keywords = listOf("salário", "salario", "valor da hora", "hora extra", "calculadora", "reais", "emprego"),
            onClick = onNavigateToCalculadoraSalario
        )
    )

    add(
        SettingsSearchResult(
            title = "Aparência",
            subtitle = "Tema, cores e densidade visual",
            group = "Configurações Gerais",
            icon = Icons.Outlined.DarkMode,
            keywords = listOf("tema", "cor", "modo escuro", "visual"),
            onClick = onNavigateToAparencia
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.APARENCIA_PERSONALIZACAO,
            "Personalização",
            listOf("apelido", "perfil")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_SPLASH,
            "Telas splash",
            listOf("abertura", "animação", "animacao")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_TEMA,
            "Tema do aplicativo",
            listOf("tema", "claro", "escuro", "amoled")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_VISUALIZACAO_TURNO,
            "Visualização de turnos",
            listOf("turno", "entrada", "saída", "saida", "visualizacao", "exibicao")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_MATERIAL_YOU,
            "Material You",
            listOf("cores dinâmicas", "cores dinamicas")
        ),
        Triple(
            SettingsSearchTargets.APARENCIA_ACESSIBILIDADE,
            "Acessibilidade",
            listOf("contraste", "fonte", "tamanho")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de aparência",
                group = "Configurações Gerais",
                screen = "Aparência",
                section = title,
                icon = Icons.Outlined.DarkMode,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.APARENCIA, target) },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = "Notificações",
            subtitle = "Lembretes e alertas de ponto",
            group = "Configurações Gerais",
            icon = Icons.Outlined.Notifications,
            keywords = listOf("alerta", "lembrete", "aviso", "notificação", "notificacao"),
            onClick = onNavigateToNotificacoes
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.NOTIFICACOES_GERAL,
            "Ativação geral",
            listOf("habilitar", "desativar")
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_PERMISSOES,
            "Permissões e comportamento",
            listOf("vibração", "vibracao", "alarme", "agendada")
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_PONTO,
            "Lembretes de ponto",
            listOf("entrada", "saída", "saida", "intervalo")
        ),
        Triple(
            SettingsSearchTargets.NOTIFICACOES_BANCO,
            "Alertas de jornada e banco",
            listOf("saldo", "banco", "jornada")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de notificações",
                group = "Configurações Gerais",
                screen = "Notificações",
                section = title,
                icon = Icons.Outlined.Notifications,
                keywords = keywords,
                onClick = {
                    onNavigateToSearchTarget(
                        SettingsSearchDestination.NOTIFICACOES,
                        target
                    )
                },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = "Privacidade",
            subtitle = "Proteção do app e biometria",
            group = "Configurações Gerais",
            icon = Icons.Outlined.Security,
            keywords = listOf("biometria", "senha", "segurança", "seguranca", "bloqueio"),
            onClick = onNavigateToPrivacidade
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.PRIVACIDADE_PROTECAO,
            "Proteção do aplicativo",
            listOf("biometria", "senha", "bloqueio")
        ),
        Triple(
            SettingsSearchTargets.PRIVACIDADE_CONTEUDO,
            "Conteúdo sensível",
            listOf("prévia", "preview", "ocultar")
        ),
        Triple(
            SettingsSearchTargets.PRIVACIDADE_DADOS,
            "Meus Dados",
            listOf("lgpd", "exportar", "excluir dados")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de privacidade",
                group = "Configurações Gerais",
                screen = "Privacidade",
                section = title,
                icon = Icons.Outlined.Security,
                keywords = keywords,
                onClick = {
                    onNavigateToSearchTarget(
                        SettingsSearchDestination.PRIVACIDADE,
                        target
                    )
                },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = "Configuração de Jornada",
            subtitle = "Padrões de carga horária e tolerâncias",
            group = "Configurações Gerais",
            icon = Icons.Outlined.AccessTime,
            keywords = listOf(
                "jornada",
                "horário",
                "horario",
                "tolerância",
                "tolerancia",
                "almoço",
                "almoco"
            ),
            onClick = onNavigateToJornada
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.JORNADA_CARGA,
            "Carga Horária Diária",
            listOf("horas", "carga")
        ),
        Triple(
            SettingsSearchTargets.JORNADA_INTERVALO,
            "Intervalo Mínimo",
            listOf("almoço", "almoco", "pausa")
        ),
        Triple(
            SettingsSearchTargets.JORNADA_TOLERANCIA,
            "Tolerância Geral",
            listOf("atraso", "minutos")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente este ajuste de jornada",
                group = "Configurações Gerais",
                screen = "Configuração de Jornada",
                section = title,
                icon = Icons.Outlined.AccessTime,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.JORNADA, target) },
            )
        )
    }

    add(
        SettingsSearchResult(
            title = "Gerenciar Dados",
            subtitle = "Exporte, importe e organize seus dados",
            group = "Backups e Dados",
            icon = Icons.Outlined.Storage,
            keywords = listOf("backup", "dados", "exportar", "importar", "restaurar"),
            onClick = onNavigateToBackup
        )
    )
    listOf(
        Triple(
            SettingsSearchTargets.BACKUP_NUVEM,
            "Backup em Nuvem",
            listOf("google", "dropbox", "onedrive", "backup")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_AGENDAMENTO,
            "Agendamento do Backup Automático",
            listOf(
                "agendamento",
                "automatico",
                "automático",
                "periodo",
                "período",
                "horario",
                "horário"
            )
        ),
        Triple(
            SettingsSearchTargets.BACKUP_LOCAL,
            "Backups internos",
            listOf("local", "pasta", "download", "backup")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_EXPORTAR,
            "Exportar Pacote Completo",
            listOf("zip", "exportar", "backup")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_MIGRACAO,
            "Migração de Dados",
            listOf("importar", "ponto fácil", "ponto facil")
        ),
        Triple(
            SettingsSearchTargets.BACKUP_MANUTENCAO,
            "Manutenção",
            listOf("limpar", "registros antigos")
        ),
    ).forEach { (target, title, keywords) ->
        add(
            SettingsSearchResult(
                id = target,
                title = title,
                subtitle = "Abrir diretamente esta seção de dados",
                group = "Backups e Dados",
                screen = "Gerenciar Dados",
                section = title,
                icon = Icons.Outlined.Storage,
                keywords = keywords,
                onClick = { onNavigateToSearchTarget(SettingsSearchDestination.BACKUP, target) },
            )
        )
    }
    add(
        SettingsSearchResult(
            title = "Lixeira",
            subtitle = "Itens excluídos recentemente",
            group = "Backups e Dados",
            icon = Icons.Outlined.Delete,
            keywords = listOf("excluir", "apagados", "removidos", "restaurar"),
            onClick = onNavigateToLixeira
        )
    )
    add(
        SettingsSearchResult(
            title = "Comprovantes",
            subtitle = "Fotos, anexos e comprovantes salvos",
            group = "Backups e Dados",
            icon = Icons.Outlined.Storage,
            keywords = listOf("foto", "imagem", "anexo", "arquivo"),
            onClick = onNavigateToComprovantes
        )
    )
    add(
        SettingsSearchResult(
            title = "Auditoria",
            subtitle = "Logs e rastreio de ações importantes",
            group = "Backups e Dados",
            icon = Icons.Outlined.Security,
            keywords = listOf("log", "logs", "histórico", "historico", "rastreio"),
            onClick = onNavigateToAuditoria
        )
    )

    add(
        SettingsSearchResult(
            title = "Chamados e Suporte",
            subtitle = "Abra chamados e acompanhe solicitações de suporte",
            group = "Sobre",
            icon = Icons.Outlined.Info,
            keywords = listOf("suporte", "chamado", "atendimento", "ajuda", "bug"),
            onClick = onNavigateToChamados
        )
    )
    add(
        SettingsSearchResult(
            title = "Atualização de Software",
            subtitle = "Verifique versão e atualizações disponíveis",
            group = "Sobre",
            icon = Icons.Outlined.SystemUpdate,
            keywords = listOf("atualização", "atualizacao", "versão", "versao", "update"),
            onClick = onNavigateToAtualizacaoSoftware
        )
    )
    listOf(
        Triple(
            "Ajuda",
            "Orientações de uso do aplicativo",
            listOf("manual", "dúvida", "duvida", "orientação", "orientacao")
        ),
        Triple(
            "E-mail de Suporte",
            "Enviar uma mensagem para o suporte por e-mail",
            listOf("email", "e-mail", "contato", "suporte")
        ),
        Triple(
            "Perguntas Frequentes",
            "Respostas para as dúvidas mais comuns",
            listOf("faq", "duvida", "dúvida", "pergunta", "frequente")
        ),
        Triple(
            "Guia de Recursos",
            "Exemplos visuais de como usar cada funcionalidade",
            listOf("tutorial", "guia", "como usar", "exemplo", "passo a passo")
        ),
        Triple(
            "Manual do Usuário",
            "Guia completo de uso do aplicativo",
            listOf("manual", "guia", "documentação", "documentacao")
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = "Sobre",
                screen = "Ajuda",
                icon = Icons.Outlined.Info,
                keywords = keywords,
                onClick = onNavigateToAjuda
            )
        )
    }
    listOf(
        Triple(
            "Sobre",
            "Informações do app, versão e licenças",
            listOf("app", "aplicativo", "licença", "licenca", "informações", "informacoes")
        ),
        Triple(
            "Versão do aplicativo",
            "Número da versão instalada e build",
            listOf("versao", "versão", "build", "release")
        ),
        Triple(
            "Desenvolvido por",
            "Informações sobre o desenvolvedor do app",
            listOf("desenvolvedor", "autor", "criador")
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = "Sobre",
                screen = "Sobre",
                icon = Icons.Outlined.Info,
                keywords = keywords,
                onClick = onNavigateToSobre
            )
        )
    }
    listOf(
        Triple(
            "Histórico de alterações",
            "Novidades e correções de cada versão do app",
            listOf(
                "novidades",
                "changelog",
                "versão",
                "versao",
                "atualização",
                "atualizacao",
                "release"
            )
        ),
    ).forEach { (title, subtitle, keywords) ->
        add(
            SettingsSearchResult(
                title = title,
                subtitle = subtitle,
                group = "Sobre",
                screen = "Histórico de alterações",
                icon = Icons.Outlined.History,
                keywords = keywords,
                onClick = onNavigateToHistoricoAlteracoes
            )
        )
    }
}

@Composable
private fun SettingsSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        // O atraso evita pedir foco antes da troca animada do top bar terminar.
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
            IconButton(
                onClick = {
                    focusManager.clearFocus()
                    onClose()
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Fechar busca",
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
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { focusManager.clearFocus() }
                ),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isBlank()) {
                                Text(
                                    text = "Buscar nas configurações",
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
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Limpar busca",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSearchStartState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = "Digite para buscar uma configuração",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Você pode procurar por uma tela, seção ou opção específica.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SettingsSearchSuggestionsSection(
    results: List<SettingsSearchResult>,
    modifier: Modifier = Modifier
) {
    val sugestoes = listOf(
        "Gerenciar Dados",
        "Configuração de Jornada",
        "Notificações",
        "Espelho de Ponto",
        "Feriados",
        "Chamados e Suporte"
    ).mapNotNull { title ->
        results.firstOrNull { it.title == title }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsSearchHeader(
            title = "Sugestões rápidas",
            subtitle = "Toque em uma configuração comum ou digite o que procura."
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sugestoes.forEach { result ->
                SettingsSearchResultRow(
                    result = result,
                    isSuggestion = true
                )
            }
        }
    }
}

@Composable
private fun SettingsSearchResultsSection(
    query: String,
    results: List<SettingsSearchResult>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rankedResults = rankSettingsSearchResults(results, query)
    val groupedResults = rankedResults.groupBy { it.group }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsSearchHeader(
            title = if (rankedResults.isEmpty()) "Nenhum resultado" else "Resultados",
            subtitle = if (rankedResults.isEmpty()) {
                "Não encontrei configurações para “${query.trim()}”."
            } else {
                "${pluralizar(rankedResults.size, "resultado", "resultados")} para “${query.trim()}”."
            }
        )

        if (rankedResults.isEmpty()) {
            SettingsSearchEmptyState(query = query, onClear = onClear)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                groupedResults.forEach { (group, groupResults) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = group,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        groupResults.forEach { result ->
                            SettingsSearchResultRow(
                                result = result,
                                isSuggestion = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSearchHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSearchResultRow(
    result: SettingsSearchResult,
    isSuggestion: Boolean,
    modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { result.onClick() },
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isSuggestion) 0.14f else 0.18f)
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = result.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = result.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                }

                Text(
                    text = result.breadcrumb,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = result.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

            }

            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsSearchEmptyState(
    query: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Box(
                    modifier = Modifier.padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = "Nada encontrado",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Tente buscar por uma palavra mais simples, como backup, jornada, relatório ou notificação.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Limpar busca",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClear, role = Role.Button)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

internal fun rankSettingsSearchResults(
    results: List<SettingsSearchResult>,
    query: String,
): List<SettingsSearchResult> = results
    .mapNotNull { result ->
        val score = result.relevanceScore(query)
        if (score > 0) result to score else null
    }
    .sortedWith(
        compareByDescending<Pair<SettingsSearchResult, Int>> { it.second }
            .thenBy { it.first.group }
            .thenBy { it.first.title }
    )
    .distinctBy { it.first.id }
    .map { it.first }

internal fun SettingsSearchResult.relevanceScore(query: String): Int {
    val normalizedQuery = query.normalizarBuscaConfiguracoes()
    if (normalizedQuery.isBlank()) return 0

    val normalizedTitle = title.normalizarBuscaConfiguracoes()
    val normalizedScreen = screen.normalizarBuscaConfiguracoes()
    val normalizedSection = section.orEmpty().normalizarBuscaConfiguracoes()
    val normalizedSubtitle = subtitle.normalizarBuscaConfiguracoes()
    val normalizedValue = value.orEmpty().normalizarBuscaConfiguracoes()
    val normalizedKeywords = keywords
        .joinToString(" ")
        .normalizarBuscaConfiguracoes()

    return when {
        normalizedTitle == normalizedQuery -> 1_000
        normalizedTitle.startsWith(normalizedQuery) -> 900
        normalizedTitle.contains(normalizedQuery) -> 800
        normalizedValue.isNotBlank() && normalizedValue.contains(normalizedQuery) -> 750
        normalizedSection.contains(normalizedQuery) -> 700
        normalizedScreen.contains(normalizedQuery) -> 600
        normalizedKeywords.contains(normalizedQuery) -> 500
        normalizedSubtitle.contains(normalizedQuery) -> 400
        else -> 0
    }
}


internal fun String.normalizarBuscaConfiguracoes(): String {
    val normalized = Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")

    return normalized.lowercase().trim()
}
