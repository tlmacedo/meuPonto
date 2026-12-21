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


/** Texto fixo do bloco: a simulação nunca substitui o contracheque. */
internal const val AVISO_SIMULACAO = "Simulação: estimativa, não substitui o contracheque."

/** Premissa da estimativa (regra ainda sem decisão do dono, C-44): o que NÃO entra na conta. */
internal const val PREMISSA_SIMULACAO =
    "Considera as extras pagas e só o adicional noturno sobre a hora reduzida. Não inclui reflexos (DSR, férias, 13º)."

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
        Text(
            text = PREMISSA_SIMULACAO,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val sim = state.simulacaoVigente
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
            CampoMoeda(
                centavos = ValorMonetario.centavosDoTexto(state.salarioTexto),
                onCentavosChange = { onAction(ConciliacaoAction.AlterarSalarioSimulacao(ValorMonetario.textoDosCentavos(it))) },
                rotulo = if (state.pedeSalario && sim == null) "Salário para simular *" else "Salário para simular",
                ajuda = if (state.salarioTextoInvalido) null else "Só para esta simulação; nada é gravado.",
                erro = if (state.salarioTextoInvalido) "Valor inválido. Use o formato 1.234,56." else null,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (sim != null) {
            CampoMoeda(
                centavos = ValorMonetario.centavosDoTexto(state.contrachequeTexto),
                onCentavosChange = { onAction(ConciliacaoAction.AlterarContracheque(ValorMonetario.textoDosCentavos(it))) },
                rotulo = "Contracheque (R$)",
                ajuda = "Opcional. Só compara; nada é ajustado automaticamente.",
                erro = if (state.contrachequeTexto.isNotBlank() && ValorMonetario.analisar(state.contrachequeTexto, permitirZero = true) == null) "Valor inválido. Use o formato 1.234,56." else null,
                modifier = Modifier.fillMaxWidth()
            )
            state.diferencaContracheque?.let { DiferencaContracheque(it) }
        }
    }
}

@Composable
private fun ResultadoSimulacao(sim: SimulacaoPagamento) {
    LinhaValor("Valor das extras", ValorMonetario.formatar(sim.valorExtrasCentavos))
    LinhaValor("Adicional noturno", ValorMonetario.formatar(sim.adicionalNoturnoCentavos))
    LinhaValor("Total estimado", ValorMonetario.formatar(sim.totalCentavos), destaque = true)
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
