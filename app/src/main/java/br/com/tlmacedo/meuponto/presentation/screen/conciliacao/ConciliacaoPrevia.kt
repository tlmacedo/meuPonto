package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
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
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto

/** Texto de uma linha de movimento: "Restituído · Diurna · 01h 48min". */
private fun resumoMovimento(m: ConciliacaoMovimento): String =
    "${rotulo(m.tipo)} · ${rotulo(m.categoria)} · ${textoDuracao(m.minutos)}"

/**
 * Seção "Prévia" (simulação), dentro do cartão do dia; só aparece com a prévia gerada ou com ajuste manual já
 * lançado no dia. O aviso de hipótese é fixo e em cor de aviso (nunca verde).
 */
@Composable
internal fun BlocoPrevia(state: ConciliacaoUiState) {
    // Ajuste manual já lançado no dia: aplicar a conciliação creditaria o excedente de novo.
    val manuaisMin = state.divergencia?.ajustesManuaisMin ?: 0
    val previa = state.previa
    if (manuaisMin == 0 && previa == null) return
    SecaoCard("Prévia") {
        if (manuaisMin != 0) {
            AlertaInlineCard(
                tipo = TipoAlertaInline.ATENCAO,
                titulo = "Ajuste manual já lançado",
                mensagem = "Este dia já tem ${textoSaldo(manuaisMin)} em ajustes manuais no banco de horas. " +
                    "Aplicar a conciliação credita o excedente de novo e pode duplicar o ajuste."
            )
        }
        if (previa != null) {
            AlertaInlineCard(
                tipo = TipoAlertaInline.ATENCAO,
                titulo = "Simulação",
                mensagem = ConciliacaoUiState.AVISO_PREVIA
            )
            // Efeito líquido = o que realmente muda no banco (já desconta decisões repetidas ignoradas).
            LinhaValor("Efeito líquido no banco", textoSaldo(previa.bancoDepoisMin - previa.bancoAntesMin), destaque = true)
            LinhaValor("Banco de horas antes", textoSaldo(previa.bancoAntesMin))
            LinhaValor("Banco de horas depois", textoSaldo(previa.bancoDepoisMin))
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
                        Text(textoEfeitoBanco(m), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = m.justificativa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Botões de fluxo do dia, FORA do cartão: "Gerar prévia" (secundário) e "Aplicar conciliação" (o único verde,
 * habilitado só com [ConciliacaoUiState.podeAplicar]). Descartar a prévia fica aqui, como ação de baixa ênfase.
 */
@Composable
internal fun AcoesDoFluxo(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (state.previa == null) {
            Text(
                text = "Gere a prévia para ver o banco de horas antes e depois. Nada é gravado até você aplicar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        BotaoSecundario(
            texto = "Gerar prévia",
            onClick = { onAction(ConciliacaoAction.GerarPrevia) },
            enabled = state.decisoesForm.isNotEmpty() && !state.bloqueado,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.previa != null) {
            BotaoTexto(
                texto = "Descartar prévia",
                onClick = { onAction(ConciliacaoAction.DescartarPrevia) },
                enabled = !state.bloqueado,
                modifier = Modifier.fillMaxWidth()
            )
        }
        BotaoPrincipal(
            texto = "Aplicar conciliação",
            onClick = { onAction(ConciliacaoAction.Aplicar) },
            enabled = state.podeAplicar,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Movimentos ainda ativos do dia, cada um com a ação "Reverter" (abre o diálogo de justificativa). */
@Composable
internal fun BlocoMovimentosAplicados(state: ConciliacaoUiState, onReverter: (ConciliacaoMovimento) -> Unit) {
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
                    Text(textoEfeitoBanco(m), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(m.justificativa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BotaoTexto(texto = "Reverter", onClick = { onReverter(m) }, enabled = !state.bloqueado)
                }
            }
        }
    }
}

/**
 * Diálogo local de reversão: resume o movimento (tipo, categoria, minutos, efeito no banco e o efeito inverso
 * que será aplicado) e pede a justificativa, obrigatória. O conteúdo fica em [CorpoDialogoReverter], sem
 * AlertDialog, para ser testável (diálogo com campo não fica ocioso no Robolectric).
 */
@Composable
internal fun DialogoReverter(
    movimento: ConciliacaoMovimento,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Reverter movimento") },
        text = { CorpoDialogoReverter(movimento, onConfirmar, onCancelar) },
        // Os botões ficam dentro do corpo (assim o teste cobre a regra "sem justificativa, sem confirmar").
        confirmButton = {}
    )
}

@Composable
internal fun CorpoDialogoReverter(
    movimento: ConciliacaoMovimento,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    var justificativa by remember { mutableStateOf("") }
    val efeito = movimento.tipo.deltaSaldo(movimento.minutos)
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(resumoMovimento(movimento), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        Text("Efeito atual: ${textoEfeitoBanco(efeito)}", style = MaterialTheme.typography.bodyMedium)
        Text(
            text = if (efeito == 0) "Ao reverter: nenhum ajuste no banco; o movimento só deixa de valer."
            else "Ao reverter: ${textoEfeitoBanco(-efeito)} (ajuste inverso).",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "A reversão fica registrada com a sua justificativa.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoTexto(
            valor = justificativa,
            onValorChange = { justificativa = it },
            rotulo = "Justificativa",
            maxLinhas = 4,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onCancelar, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
            TextButton(
                onClick = { onConfirmar(justificativa.trim()) },
                enabled = justificativa.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Reverter") }
        }
    }
}
