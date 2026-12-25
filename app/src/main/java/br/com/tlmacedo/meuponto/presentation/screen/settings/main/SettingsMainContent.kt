// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainContent.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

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

    // Resources resolve os textos do índice e da lista, que são montados fora de composables.
    val resources = LocalContext.current.resources
    val resultadosBuscaConfiguracoes = buildSettingsSearchResults(
        res = resources,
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
                        title = stringResource(R.string.config_configuracoes),
                        subtitle = uiState.empregoAtual?.apelido?.uppercase(),
                        logo = uiState.empregoAtual?.logo,
                        showBackButton = false, // raiz de aba: sem seta de voltar
                        actions = {
                            IconButton(
                                onClick = onAbrirBusca
                            ) {
                                Icon(
                                    imageVector = IconesApp.Buscar,
                                    contentDescription = stringResource(R.string.config_buscar_nas_configuracoes),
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
                    EmpregoResumoCard(
                        nomeEmprego = emprego.nome,
                        logoUri = emprego.logo,
                        versaoVigente = uiState.versaoVigenteDescricao ?: stringResource(R.string.config_nenhuma_versao_ativa),
                        saldoMensal = uiState.saldoAtualTexto,
                        ultimoBackup = uiState.dataUltimoBackup ?: stringResource(R.string.backup_nunca),
                        onEmpregoClick = { onNavigateToEmpregoSettings(emprego.id) },
                        onBackupClick = onNavigateToBackup,
                    )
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
                // Os 24 itens, na mesma ordem de antes; só a forma de mostrar mudou (Proposta A).
                val secoes = configSecoes(
                    res = resources,
                    possuiMaisDeUmEmprego = uiState.empregosDisponiveis.size > 1,
                    onGerenciarEmpregos = onNavigateToGerenciarEmpregos,
                    onTrocarEmprego = { showTrocarEmpregoSheet = true },
                    onCalculadoraSalario = onNavigateToCalculadoraSalario,
                    onHistorico = onNavigateToHistorico,
                    onEventosSaldo = { uiState.empregoAtualId?.let { onNavigateToIniciosCiclo(it) } },
                    onRelatorios = onNavigateToRelatorios,
                    onGraficos = onNavigateToGraficos,
                    onPendencias = onNavigateToPendencias,
                    onHorasExtras = onNavigateToHorasExtras,
                    onExplicacaoSaldo = onNavigateToExplicacaoSaldo,
                    onConciliacao = onNavigateToConciliacao,
                    onAparencia = onNavigateToAparencia,
                    onNotificacoes = onNavigateToNotificacoes,
                    onPrivacidade = onNavigateToPrivacidade,
                    onJornada = onNavigateToJornada,
                    onBackup = onNavigateToBackup,
                    onLixeira = onNavigateToLixeira,
                    onAuditoria = onNavigateToAuditoria,
                    onComprovantes = onNavigateToComprovantes,
                    onChamados = onNavigateToChamados,
                    onAjuda = onNavigateToAjuda,
                    onAtualizacaoSoftware = onNavigateToAtualizacaoSoftware,
                    onSobre = onNavigateToSobre,
                    onHistoricoAlteracoes = onNavigateToHistoricoAlteracoes,
                )
                item {
                    ConfigSecoesCard(
                        secoes = secoes,
                        expandidas = uiState.secoesExpandidas,
                        onAlternar = onAlternarSecao,
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
