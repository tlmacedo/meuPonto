package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraCriar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.flow.collectLatest
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Tela de criação/edição de cargo e salário.
 *
 * Permite configurar:
 * - Função/cargo
 * - Salário inicial
 * - Data de início e fim
 * - Ajustes e dissídios salariais
 *
 * @author Thiago
 * @since 29.0.0
 */
@Composable
fun EditarCargoScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarCargoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is EditarCargoEvent.SalvoComSucesso -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                    onNavigateBack()
                }

                // Edição gravada: a tela continua aberta e a barra de salvar some.
                is EditarCargoEvent.Salvo -> snackbarHostState.showSnackbar(evento.mensagem)

                is EditarCargoEvent.MostrarErro -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is EditarCargoEvent.Voltar -> onNavigateBack()
            }
        }
    }

    EditarCargoContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditarCargoContent(
    uiState: EditarCargoUiState,
    onAction: (EditarCargoAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    // Sair com alterações não salvas (só na edição): o voltar do topo e o do sistema passam pelo mesmo aviso.
    val totalAlteracoes = uiState.totalAlteracoes
    var pedindoSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            podeSalvar = uiState.formularioValido,
            onSalvarESair = {
                pedindoSaida = false
                onAction(EditarCargoAction.SalvarESair)
            },
            onContinuar = { pedindoSaida = false },
            onDescartar = {
                pedindoSaida = false
                onAction(EditarCargoAction.Descartar)
                onAction(EditarCargoAction.Cancelar)
            },
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = if (uiState.isNovoCargo) stringResource(R.string.config_novo_cargo_2) else stringResource(R.string.config_editar_cargo),
                subtitle = uiState.nomeEmprego.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = {
                    if (totalAlteracoes > 0) pedindoSaida = true else onAction(EditarCargoAction.Cancelar)
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading) {
                if (uiState.isNovoCargo) {
                    BarraCriar(
                        texto = stringResource(R.string.config_criar_cargo),
                        habilitado = uiState.formularioValido,
                        salvando = uiState.isSaving,
                        onClick = { onAction(EditarCargoAction.Salvar) },
                    )
                } else {
                    BarraSalvar(
                        quantidade = totalAlteracoes,
                        salvando = uiState.isSaving,
                        podeSalvar = uiState.formularioValido,
                        onDescartar = { onAction(EditarCargoAction.Descartar) },
                        onSalvar = { onAction(EditarCargoAction.Salvar) },
                    )
                }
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
            ) { CircularProgressIndicator() }
        } else {
            EditarCargoForm(
                uiState = uiState,
                onAction = onAction,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

@Composable
private fun EditarCargoForm(
    uiState: EditarCargoUiState,
    onAction: (EditarCargoAction) -> Unit,
    modifier: Modifier = Modifier
) {
    // Três cartões neutros (ver EditarCargoSecoes.kt); a barra de salvar fica no rodapé da tela.
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        item { SecaoDadosDoCargo(uiState, onAction) }
        item { SecaoPeriodo(uiState, onAction) }
        item { SecaoReajustes(uiState, onAction) }
    }
}
