package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SimulacaoPagamento
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import kotlin.math.abs
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/**
 * Bloco "Simulação (estimativa)": só aparece com minutos PAGO. Mostra o valor das extras, o adicional noturno,
 * o total e o salário usado; o campo de salário aparece quando a simulação o pediu; o valor do contracheque
 * gera uma diferença apenas INFORMATIVA (nenhuma ação grava a partir dela).
 */
@Composable
internal fun BlocoSimulacao(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    if (!state.exibirSimulacao) return
    SecaoCard(stringResource(R.string.conc_simulacao_titulo)) {
        Text(
            text = stringResource(R.string.conc_aviso_simulacao),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            // Premissa da estimativa (regra ainda sem decisão do dono, C-44): o que NÃO entra na conta.
            text = stringResource(R.string.conc_premissa_simulacao),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val sim = state.simulacaoVigente
        if (sim != null) {
            ResultadoSimulacao(sim)
        } else if (state.erroSimulacao != null) {
            AlertaInlineCard(
                tipo = TipoAlertaInline.ATENCAO,
                titulo = stringResource(R.string.conc_sem_simulacao),
                mensagem = state.erroSimulacao,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        if (state.pedeSalario || state.salarioTexto.isNotBlank()) {
            CampoMoeda(
                centavos = ValorMonetario.centavosDoTexto(state.salarioTexto),
                onCentavosChange = { onAction(ConciliacaoAction.AlterarSalarioSimulacao(ValorMonetario.textoDosCentavos(it))) },
                rotulo = if (state.pedeSalario && sim == null) stringResource(R.string.conc_salario_obrigatorio) else stringResource(R.string.conc_salario),
                ajuda = if (state.salarioTextoInvalido) null else stringResource(R.string.conc_salario_ajuda),
                erro = if (state.salarioTextoInvalido) stringResource(R.string.conc_valor_invalido) else null,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (sim != null) {
            CampoMoeda(
                centavos = ValorMonetario.centavosDoTexto(state.contrachequeTexto),
                onCentavosChange = { onAction(ConciliacaoAction.AlterarContracheque(ValorMonetario.textoDosCentavos(it))) },
                rotulo = stringResource(R.string.conc_contracheque),
                ajuda = stringResource(R.string.conc_contracheque_ajuda),
                erro = if (state.contrachequeTexto.isNotBlank() && ValorMonetario.analisar(state.contrachequeTexto, permitirZero = true) == null) stringResource(R.string.conc_valor_invalido) else null,
                modifier = Modifier.fillMaxWidth()
            )
            state.diferencaContracheque?.let { DiferencaContracheque(it) }
        }
    }
}

@Composable
private fun ResultadoSimulacao(sim: SimulacaoPagamento) {
    LinhaValor(stringResource(R.string.conc_valor_extras), ValorMonetario.formatar(sim.valorExtrasCentavos))
    LinhaValor(stringResource(R.string.conc_adicional_noturno), ValorMonetario.formatar(sim.adicionalNoturnoCentavos))
    LinhaValor(stringResource(R.string.conc_total_estimado), ValorMonetario.formatar(sim.totalCentavos), destaque = true)
    Text(
        text = stringResource(
            R.string.conc_salario_usado,
            ValorMonetario.formatar(sim.salarioUsado), "${sim.divisor}",
            "${sim.adicionalExtrasPercentual}", "${sim.adicionalNoturnoPercentual}"
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Divergência informativa (contracheque − simulação). Aviso neutro, nunca verde e sem botão que grave. */
@Composable
private fun DiferencaContracheque(diferenca: Double) {
    if (abs(diferenca) < 0.005) {
        Text(
            text = stringResource(R.string.conc_contracheque_bate),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val sinal = if (diferenca > 0) "+" else "-"
    AlertaInlineCard(
        tipo = TipoAlertaInline.ATENCAO,
        titulo = stringResource(R.string.conc_contracheque_divergencia),
        mensagem = stringResource(R.string.conc_contracheque_diferenca, sinal + ValorMonetario.formatar(abs(diferenca))),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
