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
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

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
            text = stringResource(R.string.config_simulacao_de_pagamento),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = stringResource(R.string.config_usado_apenas_na_simulacao_de_pagamento_estimativa),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        CampoNumero(
            rotulo = stringResource(R.string.config_divisor_da_hora_mensal),
            ajuda = stringResource(R.string.config_de_a, LimitesSimulacao.DIVISOR_MIN, LimitesSimulacao.DIVISOR_MAX),
            valor = uiState.divisorHoraMensalTexto,
            maxDigitos = 4,
            erro = uiState.erroDivisorHoraMensal?.let {
                stringResource(it, LimitesSimulacao.DIVISOR_MIN, LimitesSimulacao.DIVISOR_MAX)
            },
            valorAnterior = uiState.anterior(CampoVersao.DIVISOR_HORA_MENSAL),
            onValorChange = { onAction(EditarVersaoAction.AlterarDivisorHoraMensal(it)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumero(
            rotulo = stringResource(R.string.config_adicional_de_hora_extra),
            ajuda = stringResource(
                R.string.config_de_a,
                LimitesSimulacao.PERCENTUAL_MIN,
                LimitesSimulacao.PERCENTUAL_MAX,
            ),
            valor = uiState.adicionalHoraExtraTexto,
            maxDigitos = 4,
            erro = uiState.erroAdicionalHoraExtra?.let {
                stringResource(it, LimitesSimulacao.PERCENTUAL_MIN, LimitesSimulacao.PERCENTUAL_MAX)
            },
            valorAnterior = uiState.anterior(CampoVersao.ADICIONAL_HORA_EXTRA),
            onValorChange = { onAction(EditarVersaoAction.AlterarAdicionalHoraExtra(it)) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumero(
            rotulo = stringResource(R.string.config_adicional_noturno),
            ajuda = stringResource(
                R.string.config_de_a,
                LimitesSimulacao.PERCENTUAL_MIN,
                LimitesSimulacao.PERCENTUAL_MAX,
            ),
            valor = uiState.adicionalNoturnoTexto,
            maxDigitos = 4,
            erro = uiState.erroAdicionalNoturno?.let {
                stringResource(it, LimitesSimulacao.PERCENTUAL_MIN, LimitesSimulacao.PERCENTUAL_MAX)
            },
            valorAnterior = uiState.anterior(CampoVersao.ADICIONAL_NOTURNO),
            onValorChange = { onAction(EditarVersaoAction.AlterarAdicionalNoturno(it)) }
        )
    }
}
