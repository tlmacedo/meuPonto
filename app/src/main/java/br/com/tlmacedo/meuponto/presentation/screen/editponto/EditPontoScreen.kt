// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/editponto/EditPontoScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.editponto

import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.presentation.components.ExclusaoModal
import br.com.tlmacedo.meuponto.presentation.components.botoes.DialogoSairSemSalvar

/**
 * Tela de edição de ponto existente.
 *
 * Permite ao usuário alterar data, hora e observação e tratar a foto do comprovante de um ponto já registrado.
 * O emprego não é editável aqui (decisão do dono): o ponto fica sempre no emprego em que foi registrado.
 * O desenho está em [EditPontoContent]; esta função cuida de ViewModel, efeitos e diálogos.
 *
 * ## Sobre tipoPonto:
 * Esta tela não exibe nem edita o tipo do ponto. O tipo é calculado
 * dinamicamente pelo domínio (ímpar=entrada, par=saída) e não é
 * uma informação editável pelo usuário.
 *
 * ## Correções aplicadas (12.0.0):
 * - uiEvent (inexistente) substituído por uiState (confirmado no ViewModel)
 * - DatePickerField, TimePickerField, DropdownField, ObservacaoField agora
 *   estão definidos em EditPontoComponents.kt no mesmo pacote — sem import
 *   necessário pois estão no mesmo package declaration
 * - Todas as referências a onAction resolvidas via viewModel.onAction(Action)
 * - Removidas chamadas suspend diretas no corpo da composable
 *
 * @param onNavigateBack Callback para navegação de volta
 * @param viewModel ViewModel injetado via Hilt
 *
 * @author Thiago
 * @since 1.0.0
 * @updated 12.0.0 - Todos os erros de compilação resolvidos
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPontoScreen(
    onNavigateBack: () -> Unit,
    viewModel: EditPontoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    // C-149: girar a tela não fecha a janela de excluir (o motivo digitado também é guardado, em ExclusaoModal).
    var mostrarConfirmacaoExclusao by rememberSaveable { mutableStateOf(false) }

    // Navega de volta quando o ponto for salvo ou excluído com sucesso
    LaunchedEffect(uiState.isSalvo) {
        if (uiState.isSalvo) {
            onNavigateBack()
        }
    }

    // Aviso de sucesso quando a edição fica na tela
    LaunchedEffect(uiState.mensagem) {
        uiState.mensagem?.let { mensagem ->
            snackbarHostState.showSnackbar(mensagem)
            viewModel.onAction(EditPontoAction.LimparMensagem)
        }
    }

    // Sair com alterações não salvas: o voltar do topo e o do sistema passam pelo mesmo aviso.
    val totalAlteracoes = uiState.totalAlteracoes
    var pedindoSaida by remember { mutableStateOf(false) }
    BackHandler(enabled = totalAlteracoes > 0) { pedindoSaida = true }
    if (pedindoSaida) {
        DialogoSairSemSalvar(
            quantidade = totalAlteracoes,
            podeSalvar = uiState.empregoSelecionado != null,
            onSalvarESair = {
                pedindoSaida = false
                viewModel.onAction(EditPontoAction.SalvarESair)
            },
            onContinuar = { pedindoSaida = false },
            onDescartar = {
                pedindoSaida = false
                viewModel.onAction(EditPontoAction.Descartar)
                onNavigateBack()
            },
        )
    }

    // Exibe erros via Snackbar e limpa após exibição
    LaunchedEffect(uiState.erro) {
        uiState.erro?.let { mensagem ->
            snackbarHostState.showSnackbar(mensagem)
            viewModel.onAction(EditPontoAction.LimparErro)
        }
    }

    EditPontoContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onVoltar = { if (totalAlteracoes > 0) pedindoSaida = true else onNavigateBack() },
        onExcluir = { mostrarConfirmacaoExclusao = true },
        onAction = viewModel::onAction
    )

    // ========================================================================
    // DIALOG DE CONFIRMAÇÃO DE EXCLUSÃO
    // ========================================================================
    val pontoParaExcluir = uiState.ponto
    if (mostrarConfirmacaoExclusao && pontoParaExcluir != null) {
        ExclusaoModal(
            ponto = pontoParaExcluir,
            tipoDescricao = stringResource(uiState.tipoPonto.rotuloRes()),
            onDismiss = { mostrarConfirmacaoExclusao = false },
            onConfirmar = { motivo ->
                mostrarConfirmacaoExclusao = false
                viewModel.onAction(EditPontoAction.Excluir(motivo))
            }
        )
    }
}
