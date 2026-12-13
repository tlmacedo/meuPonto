package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SimulacaoPagamento
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import kotlin.math.abs

private val TECLADO_VALOR = KeyboardOptions(keyboardType = KeyboardType.Decimal)

/** Texto fixo do bloco: a simulação nunca substitui o contracheque. */
internal const val AVISO_SIMULACAO = "Simulação: estimativa, não substitui o contracheque."

/**
 * Bloco "Simulação (estimativa)": só aparece com minutos PAGO. Mostra o valor das extras, o adicional noturno,
 * o total e o salário usado; o campo de salário aparece quando a simulação o pediu; o valor do contracheque
 * gera uma diferença apenas INFORMATIVA (nenhuma ação grava a partir dela).
 */
@Composable
internal fun BlocoSimulacao(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    if (!state.exibirSimulacao) return
    SecaoCard("Simulação (estimativa)") {
        Text(
            text = AVISO_SIMULACAO,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val sim = state.simulacao
        if (sim != null) {
            ResultadoSimulacao(sim)
        } else if (state.erroSimulacao != null) {
            AlertaInlineCard(
                tipo = TipoAlertaInline.ATENCAO,
                titulo = "Sem simulação",
                mensagem = state.erroSimulacao,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        if (state.pedeSalario || state.salarioTexto.isNotBlank()) {
            CleanOutlinedTextField(
                value = state.salarioTexto,
                onValueChange = { onAction(ConciliacaoAction.AlterarSalarioSimulacao(it)) },
                label = "Salário para simular",
                placeholder = "Ex.: 1.234,56",
                required = state.pedeSalario && sim == null,
                isError = state.salarioTextoInvalido,
                supportingText = { Text(if (state.salarioTextoInvalido) "Valor inválido. Use o formato 1.234,56." else "Só para esta simulação; nada é gravado.") },
                singleLine = true,
                keyboardOptions = TECLADO_VALOR,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (sim != null) {
            CleanOutlinedTextField(
                value = state.contrachequeTexto,
                onValueChange = { onAction(ConciliacaoAction.AlterarContracheque(it)) },
                label = "Valor no contracheque (R$)",
                placeholder = "Ex.: 1.234,56",
                isError = state.contrachequeTexto.isNotBlank() && ValorMonetario.analisar(state.contrachequeTexto, permitirZero = true) == null,
                supportingText = { Text("Opcional. Só compara; nada é ajustado automaticamente.") },
                singleLine = true,
                keyboardOptions = TECLADO_VALOR,
                modifier = Modifier.fillMaxWidth()
            )
            state.diferencaContracheque?.let { DiferencaContracheque(it) }
        }
    }
}

@Composable
private fun ResultadoSimulacao(sim: SimulacaoPagamento) {
    LinhaValor("Valor das extras", ValorMonetario.formatar(SimulacaoPagamento.arredondarCentavos(sim.valorExtras)))
    LinhaValor("Adicional noturno", ValorMonetario.formatar(SimulacaoPagamento.arredondarCentavos(sim.adicionalNoturno)))
    LinhaValor("Total estimado", ValorMonetario.formatar(sim.totalExibido()), destaque = true)
    Text(
        text = "Salário usado: ${ValorMonetario.formatar(sim.salarioUsado)} · divisor ${sim.divisor} · " +
            "extras +${sim.adicionalExtrasPercentual}% · noturno +${sim.adicionalNoturnoPercentual}%",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Divergência informativa (contracheque − simulação). Aviso neutro, nunca verde e sem botão que grave. */
@Composable
private fun DiferencaContracheque(diferenca: Double) {
    if (abs(diferenca) < 0.005) {
        Text(
            text = "O contracheque bate com a simulação.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val sinal = if (diferenca > 0) "+" else "-"
    AlertaInlineCard(
        tipo = TipoAlertaInline.ATENCAO,
        titulo = "Divergência com o contracheque",
        mensagem = "Contracheque − simulação: $sinal${ValorMonetario.formatar(abs(diferenca))}. " +
            "É só uma comparação: nada foi alterado no banco de horas.",
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
