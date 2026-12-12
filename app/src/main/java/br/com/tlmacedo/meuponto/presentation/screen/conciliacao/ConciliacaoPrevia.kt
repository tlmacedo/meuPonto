package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline

/** Texto de uma linha de movimento: "Restituído · Diurna · 01h 48min". */
private fun resumoMovimento(m: ConciliacaoMovimento): String =
    "${rotulo(m.tipo)} · ${rotulo(m.categoria)} · ${textoDuracao(m.minutos)}"

/**
 * Prévia da conciliação (simulação). Aparece depois de "Gerar prévia"; o botão Aplicar só habilita com
 * [ConciliacaoUiState.podeAplicar]. O aviso de hipótese é fixo e em cor de aviso (nunca verde).
 */
@Composable
internal fun BlocoPrevia(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    SecaoCard("Prévia e aplicação") {
        FilledTonalButton(
            onClick = { onAction(ConciliacaoAction.GerarPrevia) },
            enabled = state.decisoesForm.isNotEmpty() && !state.ocupado,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Gerar prévia") }

        val previa = state.previa
        if (previa != null) {
            AlertaInlineCard(
                tipo = TipoAlertaInline.ATENCAO,
                titulo = "Simulação",
                mensagem = ConciliacaoUiState.AVISO_PREVIA
            )
            LinhaValor("Banco de horas antes", textoSaldo(previa.bancoAntesMin))
            LinhaValor("Banco de horas depois", textoSaldo(previa.bancoDepoisMin), destaque = true)
            if (previa.jaAplicado) {
                Text(
                    text = "Esta conciliação já está aplicada neste dia; nada novo será gravado.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (previa.decisoesDuplicadasIgnoradas > 0) {
                Text(
                    text = "${previa.decisoesDuplicadasIgnoradas} decisão(ões) repetida(s) foram ignoradas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Na prévia os movimentos ainda não foram gravados (id 0): a chave estável é a de idempotência.
            previa.movimentos.forEach { m ->
                key(m.chaveIdempotencia) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(resumoMovimento(m), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = m.justificativa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            TextButton(
                onClick = { onAction(ConciliacaoAction.DescartarPrevia) },
                enabled = !state.ocupado,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Descartar prévia") }
        } else {
            Text(
                text = "Gere a prévia para ver o banco de horas antes e depois. Nada é gravado até você aplicar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = { onAction(ConciliacaoAction.Aplicar) },
            enabled = state.podeAplicar,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Aplicar") }
    }
}

/** Movimentos ainda ativos do dia, cada um com a ação "Reverter" (abre o diálogo de justificativa). */
@Composable
internal fun BlocoMovimentosAplicados(state: ConciliacaoUiState, onReverter: (Long) -> Unit) {
    val ativos = state.movimentosAtivos
    if (ativos.isEmpty()) return
    SecaoCard("Já aplicados neste dia") {
        ativos.forEach { m ->
            key(m.id) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(resumoMovimento(m), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    m.competencia?.let {
                        Text("Competência $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(m.justificativa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(
                        onClick = { onReverter(m.id) },
                        enabled = !state.ocupado,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Reverter") }
                }
            }
        }
    }
}

/** Diálogo local que pede a justificativa da reversão; só confirma com texto preenchido. */
@Composable
internal fun DialogoReverter(
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    var justificativa by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Reverter movimento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "A reversão desfaz o efeito no banco de horas e fica registrada com a sua justificativa.",
                    style = MaterialTheme.typography.bodyMedium
                )
                CleanOutlinedTextField(
                    value = justificativa,
                    onValueChange = { justificativa = it },
                    label = "Justificativa",
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(justificativa.trim()) },
                enabled = justificativa.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Reverter") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
        }
    )
}
