package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraCriar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BarraSalvar
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Barra de salvar de "Dados da empresa" (padrão de salvar, C-92), para o `bottomBar` do Scaffold: na criação,
 * "Criar emprego" sempre visível; na edição, a [BarraSalvar] que só aparece quando há alterações não salvas.
 */
@Composable
internal fun BarraDoEmprego(uiState: EditarEmpregoUiState, onAction: (EditarEmpregoAction) -> Unit) {
    if (uiState.isNovoEmprego) {
        BarraCriar(
            texto = stringResource(R.string.config_criar_emprego),
            habilitado = uiState.formularioValido,
            salvando = uiState.isSaving,
            onClick = { onAction(EditarEmpregoAction.Salvar) },
        )
    } else {
        BarraSalvar(
            quantidade = uiState.totalAlteracoes,
            salvando = uiState.isSaving,
            podeSalvar = uiState.podeSalvar,
            onDescartar = { onAction(EditarEmpregoAction.Descartar) },
            onSalvar = { onAction(EditarEmpregoAction.Salvar) },
        )
    }
}
