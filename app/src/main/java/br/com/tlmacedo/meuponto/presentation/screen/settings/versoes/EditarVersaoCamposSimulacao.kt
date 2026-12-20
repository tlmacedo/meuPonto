package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.LimitesSimulacao
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero

/**
 * Campos do divisor da hora mensal e dos adicionais de hora extra e noturno
 * (chamado CHM-20261130-3F748AF8). Valem só para a simulação de pagamento (estimativa) e
 * não alteram nenhum cálculo de saldo ou banco de horas.
 *
 * Campos da família padrão (C-87): [CampoNumero] só aceita dígitos (teclado numérico) e o estado segue como texto
 * no ViewModel, com a validação de faixa de sempre. Os adicionais ficam em CampoNumero (e não CampoPercentual)
 * porque o domínio é percentual INTEIRO e o CampoPercentual digita com 2 casas decimais, o que mudaria o valor.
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
        CampoNumero(
            rotulo = "Divisor da hora mensal",
            ajuda = "De ${LimitesSimulacao.DIVISOR_MIN} a ${LimitesSimulacao.DIVISOR_MAX}",
            valor = uiState.divisorHoraMensalTexto,
            maxDigitos = 4,
            erro = uiState.erroDivisorHoraMensal,
            valorAnterior = uiState.anterior(CampoVersao.DIVISOR_HORA_MENSAL),
            onValorChange = { onAction(EditarVersaoAction.AlterarDivisorHoraMensal(it)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumero(
            rotulo = "Adicional de hora extra (%)",
            ajuda = "De ${LimitesSimulacao.PERCENTUAL_MIN} a ${LimitesSimulacao.PERCENTUAL_MAX}",
            valor = uiState.adicionalHoraExtraTexto,
            maxDigitos = 4,
            erro = uiState.erroAdicionalHoraExtra,
            valorAnterior = uiState.anterior(CampoVersao.ADICIONAL_HORA_EXTRA),
            onValorChange = { onAction(EditarVersaoAction.AlterarAdicionalHoraExtra(it)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumero(
            rotulo = "Adicional noturno (%)",
            ajuda = "De ${LimitesSimulacao.PERCENTUAL_MIN} a ${LimitesSimulacao.PERCENTUAL_MAX}",
            valor = uiState.adicionalNoturnoTexto,
            maxDigitos = 4,
            erro = uiState.erroAdicionalNoturno,
            valorAnterior = uiState.anterior(CampoVersao.ADICIONAL_NOTURNO),
            onValorChange = { onAction(EditarVersaoAction.AlterarAdicionalNoturno(it)) }
        )
    }
}
