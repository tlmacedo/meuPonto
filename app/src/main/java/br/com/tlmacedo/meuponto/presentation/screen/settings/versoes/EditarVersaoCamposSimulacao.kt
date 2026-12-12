package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/**
 * Campos do divisor da hora mensal e dos adicionais de hora extra e noturno
 * (chamado CHM-20261130-3F748AF8). Valem só para a simulação de pagamento (estimativa) e
 * não alteram nenhum cálculo de saldo ou banco de horas.
 */
@Composable
internal fun CamposSimulacaoPagamento(
    uiState: EditarVersaoUiState,
    onAction: (EditarVersaoAction) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Simulação de pagamento",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Usado apenas na simulação de pagamento (estimativa).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        CampoNumerico(
            rotulo = "Divisor da hora mensal (1 a 400)",
            texto = uiState.divisorHoraMensalTexto,
            erro = uiState.erroDivisorHoraMensal,
            onChange = { onAction(EditarVersaoAction.AlterarDivisorHoraMensal(it)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumerico(
            rotulo = "Adicional de hora extra (% de 0 a 300)",
            texto = uiState.adicionalHoraExtraTexto,
            erro = uiState.erroAdicionalHoraExtra,
            onChange = { onAction(EditarVersaoAction.AlterarAdicionalHoraExtra(it)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumerico(
            rotulo = "Adicional noturno (% de 0 a 300)",
            texto = uiState.adicionalNoturnoTexto,
            erro = uiState.erroAdicionalNoturno,
            onChange = { onAction(EditarVersaoAction.AlterarAdicionalNoturno(it)) }
        )
    }
}

@Composable
private fun CampoNumerico(
    rotulo: String,
    texto: String,
    erro: String?,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = texto,
        onValueChange = onChange,
        label = { Text(rotulo) },
        isError = erro != null,
        supportingText = erro?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}
