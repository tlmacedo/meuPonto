package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/**
 * Tela de conciliação do excedente retido com o extrato oficial. Duas visões numa rota só: a lista de dias
 * do mês e o dia aberto; o botão voltar (e o gesto) fecha o dia antes de sair da tela.
 */
@Composable
fun ConciliacaoScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: ConciliacaoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    // Prévia de reprocessamento aberta por cima da lista (estado só da tela; sobrevive à rotação).
    var reprocessando by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is ConciliacaoEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
            }
        }
    }

    // Com um dia aberto, voltar significa "voltar para a lista", não sair da tela.
    // Durante uma gravação o voltar é consumido sem efeito (a ViewModel também recusa): sair no meio de uma
    // transação deixaria a lista mostrando o estado de antes.
    BackHandler(enabled = uiState.diaSelecionado != null) {
        if (!uiState.ocupado) viewModel.onAction(ConciliacaoAction.VoltarParaLista)
    }

    if (reprocessando) {
        ReprocessamentoTela(
            onAbrirDia = { data ->
                // Confirmar é no fluxo de conciliação existente: abre o dia lá (prévia + aplicar).
                reprocessando = false
                viewModel.onAction(ConciliacaoAction.AbrirDia(data))
            },
            onVoltar = { reprocessando = false },
            empregoNome = uiState.empregoNome,
            empregoLogo = uiState.empregoLogo
        )
    } else {
        ConciliacaoContent(
            uiState = uiState,
            onAction = viewModel::onAction,
            onNavigateBack = onNavigateBack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            onReprocessar = { reprocessando = true }
        )
    }
}

/** Conteúdo sem ViewModel (recebe estado e ações), usado também pelas capturas e testes de Compose. */
@Composable
internal fun ConciliacaoContent(
    uiState: ConciliacaoUiState,
    onAction: (ConciliacaoAction) -> Unit,
    onNavigateBack: () -> Unit,
    snackbarHost: @Composable () -> Unit = {},
    onReprocessar: () -> Unit
) {
    // Movimento cuja reversão está pedindo justificativa (estado só da tela).
    var movimentoParaReverter by remember { mutableStateOf<ConciliacaoMovimento?>(null) }

    TelaAdaptativa(
        tipo = TipoConteudo.Lista,
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.conc_titulo),
                subtitle = uiState.empregoNome?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = {
                    when {
                        uiState.diaSelecionado == null -> onNavigateBack()
                        !uiState.ocupado -> onAction(ConciliacaoAction.VoltarParaLista)
                    }
                }
            )
        },
        snackbarHost = snackbarHost
    ) {
        if (uiState.diaSelecionado == null) {
            ConciliacaoLista(uiState, onAction, onReprocessar)
        } else {
            ConciliacaoDia(uiState, onAction, onReverter = { movimentoParaReverter = it })
        }
    }

    movimentoParaReverter?.let { movimento ->
        DialogoReverter(
            movimento = movimento,
            onConfirmar = { justificativa ->
                // Com operação em andamento o pedido é recusado (a ViewModel avisa por snackbar): o diálogo
                // fica aberto para o usuário tentar de novo, em vez de parecer que a reversão foi feita.
                if (!uiState.bloqueado) movimentoParaReverter = null
                onAction(ConciliacaoAction.ReverterMovimento(movimento.id, justificativa))
            },
            onCancelar = { movimentoParaReverter = null }
        )
    }
}
