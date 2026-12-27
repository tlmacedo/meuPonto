package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import br.com.tlmacedo.meuponto.presentation.components.ESPERA_DA_EXPANSAO_MS
import br.com.tlmacedo.meuponto.presentation.components.CartaoDeGrupos
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.rememberSearchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Opções de registro do emprego (NSR, localização, foto, comentários e exibição), no padrão de salvar (C-92):
 * barra de salvar só com alterações, aviso ao sair (voltar do topo e do sistema) e marca de "não salvo" por campo.
 */
@Composable
fun OpcoesRegistroScreen(
    onNavigateBack: () -> Unit,
    onNavigateToLocalizacao: (Long) -> Unit,
    initialSearchTarget: String? = null,
    modifier: Modifier = Modifier,
    viewModel: OpcoesRegistroViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val rolagens = remember { SecaoOpcoes.entries.associateWith { BringIntoViewRequester() } }
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    // Vindo da busca das Configurações: abre o grupo do alvo e rola até ele.
    LaunchedEffect(initialSearchTarget, uiState.isLoading) {
        if (uiState.isLoading) return@LaunchedEffect
        val secao = when (initialSearchTarget) {
            SettingsSearchTargets.OPCOES_REGISTRO_NSR -> SecaoOpcoes.NSR
            SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO -> SecaoOpcoes.LOCALIZACAO
            SettingsSearchTargets.OPCOES_REGISTRO_FOTO -> SecaoOpcoes.FOTO
            SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS -> SecaoOpcoes.COMENTARIOS
            SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO -> SecaoOpcoes.EXIBICAO
            else -> null
        }
        secao?.let {
            viewModel.onAction(OpcoesRegistroAction.AbrirSecao(it))
            delay(ESPERA_DA_EXPANSAO_MS)
            rolagens.getValue(it).bringIntoView()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is OpcoesRegistroEvent.SalvoComSucesso -> snackbarHostState.showSnackbar(evento.mensagem)
                is OpcoesRegistroEvent.MostrarErro -> snackbarHostState.showSnackbar(evento.mensagem)
                OpcoesRegistroEvent.Voltar -> onNavigateBack()
                is OpcoesRegistroEvent.NavegarParaLocalizacao -> onNavigateToLocalizacao(evento.empregoId)
            }
        }
    }

    // Sair com alterações não salvas: o voltar do topo e o do sistema passam pelo mesmo aviso.
    val totalAlteracoes = uiState.totalAlteracoes
    var pedindoSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            onSalvarESair = {
                pedindoSaida = false
                viewModel.onAction(OpcoesRegistroAction.SalvarESair)
            },
            onContinuar = { pedindoSaida = false },
            onDescartar = {
                pedindoSaida = false
                viewModel.onAction(OpcoesRegistroAction.Descartar)
                viewModel.onAction(OpcoesRegistroAction.Voltar)
            },
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_opcoes_de_registro_2),
                subtitle = (uiState.apelidoEmprego ?: uiState.nomeEmprego).uppercase(),
                logo = uiState.logoEmprego,
                showBackButton = true,
                onBackClick = {
                    if (totalAlteracoes > 0) pedindoSaida = true else viewModel.onAction(OpcoesRegistroAction.Voltar)
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading) {
                BarraSalvar(
                    quantidade = totalAlteracoes,
                    salvando = uiState.isSaving,
                    podeSalvar = true,
                    onDescartar = { viewModel.onAction(OpcoesRegistroAction.Descartar) },
                    onSalvar = { viewModel.onAction(OpcoesRegistroAction.Salvar) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                CircularProgressIndicator()
            }
        } else {
            OpcoesRegistroContent(
                uiState = uiState,
                onAction = viewModel::onAction,
                rolagens = rolagens,
                highlightedTarget = highlightedTarget,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

@Composable
internal fun OpcoesRegistroContent(
    uiState: OpcoesRegistroUiState,
    onAction: (OpcoesRegistroAction) -> Unit,
    rolagens: Map<SecaoOpcoes, BringIntoViewRequester> = emptyMap(),
    highlightedTarget: String? = null,
    modifier: Modifier = Modifier
) {
    val cor = MaterialTheme.colorScheme.primary
    fun alvo(secao: SecaoOpcoes, nome: String): Modifier =
        (rolagens[secao]?.let { Modifier.bringIntoViewRequester(it) } ?: Modifier)
            .searchTargetHighlight(highlightedTarget == nome, cor)
    // A ordem dos grupos (NSR, localização, foto, comentários, exibição) é a de [SecaoOpcoes].
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        CartaoDeGrupos {
            GrupoNsr(uiState, onAction, alvo(SecaoOpcoes.NSR, SettingsSearchTargets.OPCOES_REGISTRO_NSR))
            GrupoLocalizacao(uiState, onAction, alvo(SecaoOpcoes.LOCALIZACAO, SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO))
            GrupoFoto(uiState, onAction, alvo(SecaoOpcoes.FOTO, SettingsSearchTargets.OPCOES_REGISTRO_FOTO))
            GrupoComentarios(uiState, onAction, alvo(SecaoOpcoes.COMENTARIOS, SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS))
            GrupoExibicao(uiState, onAction, alvo(SecaoOpcoes.EXIBICAO, SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO))
        }
    }
}
