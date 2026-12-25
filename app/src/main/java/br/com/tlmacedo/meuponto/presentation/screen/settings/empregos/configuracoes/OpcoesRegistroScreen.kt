package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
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
    val listState = rememberLazyListState()
    val highlightedTarget = rememberSearchTargetHighlight(initialSearchTarget)

    // Vindo da busca das Configurações: abre o grupo do alvo e rola até ele (a ordem dos cartões é a da busca).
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
            listState.animateScrollToItem(it.ordinal)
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
                listState = listState,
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
    listState: LazyListState = rememberLazyListState(),
    highlightedTarget: String? = null,
    modifier: Modifier = Modifier
) {
    val cor = MaterialTheme.colorScheme.primary
    // A ordem dos itens (NSR, localização, foto, comentários, exibição) é a de [SecaoOpcoes] e dos alvos da busca.
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            GrupoNsr(uiState, onAction, Modifier.searchTargetHighlight(highlightedTarget == SettingsSearchTargets.OPCOES_REGISTRO_NSR, cor))
        }
        item {
            GrupoLocalizacao(uiState, onAction, Modifier.searchTargetHighlight(highlightedTarget == SettingsSearchTargets.OPCOES_REGISTRO_LOCALIZACAO, cor))
        }
        item {
            GrupoFoto(uiState, onAction, Modifier.searchTargetHighlight(highlightedTarget == SettingsSearchTargets.OPCOES_REGISTRO_FOTO, cor))
        }
        item {
            GrupoComentarios(uiState, onAction, Modifier.searchTargetHighlight(highlightedTarget == SettingsSearchTargets.OPCOES_REGISTRO_COMENTARIOS, cor))
        }
        item {
            GrupoExibicao(uiState, onAction, Modifier.searchTargetHighlight(highlightedTarget == SettingsSearchTargets.OPCOES_REGISTRO_EXIBICAO, cor))
        }
    }
}
