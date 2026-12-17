// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainContent.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CompareArrows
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.components.TrocarEmpregoBottomSheet
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import kotlinx.coroutines.launch
import br.com.tlmacedo.meuponto.presentation.screen.settings.main.components.SettingsSearchTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMainContent(
    uiState: SettingsMainUiState,
    onNavigateToEmpregoEdit: (Long) -> Unit,
    onNavigateToGerenciarEmpregos: () -> Unit,
    onNavigateToEmpregoSettings: (Long) -> Unit,
    onNavigateToEmpregoSearchTarget: (Long, String) -> Unit,
    onNavigateToIniciosCiclo: (Long) -> Unit,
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
    onNavigateToConciliacao: () -> Unit = {},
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
        onNavigateToIniciosCiclo = onNavigateToIniciosCiclo,
        onNavigateToRelatorios = onNavigateToRelatorios,
        onNavigateToGraficos = onNavigateToGraficos,
        onNavigateToPendencias = onNavigateToPendencias,
        onNavigateToHorasExtras = onNavigateToHorasExtras,
        onNavigateToExplicacaoSaldo = onNavigateToExplicacaoSaldo,
        onNavigateToConciliacao = onNavigateToConciliacao,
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
                        showBackButton = false, // raiz de aba: sem seta de voltar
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
                            title = "Histórico",
                            subtitle = "Resumo do período, filtros e dias registrados",
                            icon = Icons.Outlined.History,
                            onClick = onNavigateToHistorico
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
                        SettingsNavigationItem(
                            title = "Conciliação",
                            subtitle = "Compare o app com o extrato da empresa",
                            icon = Icons.Outlined.CompareArrows,
                            onClick = onNavigateToConciliacao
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
