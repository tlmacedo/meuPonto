// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/main/SettingsMainScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.main

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchDestination
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.platform.LocalContext

@Composable
fun SettingsMainScreen(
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
    modifier: Modifier = Modifier,
    viewModel: SettingsMainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val buscaAtiva by viewModel.buscaAtiva.collectAsStateWithLifecycle()
    val textoBuscaConfiguracoes by viewModel.textoBusca.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val adaptive = LocalAdaptiveInfo.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is SettingsMainEvent.MostrarMensagem -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is SettingsMainEvent.EmpregoTrocado -> {
                    snackbarHostState.showSnackbar(context.getString(R.string.config_emprego_ativo_alterado_para, evento.nomeEmprego))
                }
            }
        }
    }

    SettingsMainContent(
        uiState = uiState,
        onNavigateToEmpregoEdit = onNavigateToEmpregoEdit,
        onNavigateToGerenciarEmpregos = onNavigateToGerenciarEmpregos,
        onNavigateToEmpregoSettings = onNavigateToEmpregoSettings,
        onNavigateToEmpregoSearchTarget = onNavigateToEmpregoSearchTarget,
        onNavigateToIniciosCiclo = onNavigateToIniciosCiclo,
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
        onNavigateToConciliacao = onNavigateToConciliacao,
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
