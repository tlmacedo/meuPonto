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
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.theme.JanelaEncolheComTeclado

/** Texto de uma linha de movimento: "Restituído · Diurna · 01h 48min". */
@Composable
private fun resumoMovimento(m: ConciliacaoMovimento): String =
    "${stringResource(rotuloRes(m.tipo))} · ${stringResource(rotuloRes(m.categoria))} · ${textoDuracao(m.minutos)}"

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
    SecaoCard(stringResource(R.string.conc_previa)) {
        if (manuaisMin != 0) {
            AlertaInlineCard(
                tipo = TipoAlertaInline.ATENCAO,
                titulo = stringResource(R.string.conc_ajuste_manual_titulo),
                mensagem = stringResource(R.string.conc_ajuste_manual_msg, textoSaldo(manuaisMin))
            )
        }
        if (previa != null) {
            AlertaInlineCard(
                tipo = TipoAlertaInline.ATENCAO,
                titulo = stringResource(R.string.conc_simulacao),
                mensagem = stringResource(R.string.conc_aviso_previa)
            )
            // Efeito líquido = o que realmente muda no banco (já desconta decisões repetidas ignoradas).
            LinhaValor(stringResource(R.string.conc_efeito_liquido), textoSaldo(previa.bancoDepoisMin - previa.bancoAntesMin), destaque = true)
            LinhaValor(stringResource(R.string.conc_banco_antes), textoSaldo(previa.bancoAntesMin))
            LinhaValor(stringResource(R.string.conc_banco_depois), textoSaldo(previa.bancoDepoisMin))
            if (previa.jaAplicado) {
                Text(
                    text = stringResource(R.string.conc_ja_aplicada),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (previa.decisoesDuplicadasIgnoradas > 0) {
                Text(
                    text = stringResource(R.string.conc_decisoes_repetidas, previa.decisoesDuplicadasIgnoradas),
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
                text = stringResource(R.string.conc_gere_previa),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        BotaoSecundario(
            texto = stringResource(R.string.conc_gerar_previa),
            onClick = { onAction(ConciliacaoAction.GerarPrevia) },
            enabled = state.decisoesForm.isNotEmpty() && !state.bloqueado,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.previa != null) {
            BotaoTexto(
                texto = stringResource(R.string.conc_descartar_previa),
                onClick = { onAction(ConciliacaoAction.DescartarPrevia) },
                enabled = !state.bloqueado,
                modifier = Modifier.fillMaxWidth()
            )
        }
        BotaoPrincipal(
            texto = stringResource(R.string.conc_aplicar),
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
    SecaoCard(stringResource(R.string.conc_ja_aplicados)) {
        ativos.forEach { m ->
            key(m.id) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(resumoMovimento(m), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    m.competencia?.let {
                        Text(stringResource(R.string.conc_competencia_valor, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(textoEfeitoBanco(m), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(m.justificativa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BotaoTexto(texto = stringResource(R.string.conc_reverter), onClick = { onReverter(m) }, enabled = !state.bloqueado)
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
        title = { Text(stringResource(R.string.conc_reverter_titulo)) },
        text = {
            JanelaEncolheComTeclado()
            CorpoDialogoReverter(movimento, onConfirmar, onCancelar)
        },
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
        Text(stringResource(R.string.conc_efeito_atual, textoEfeitoBanco(efeito)), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = if (efeito == 0) stringResource(R.string.conc_ao_reverter_sem_ajuste)
            else stringResource(R.string.conc_ao_reverter_ajuste, textoEfeitoBanco(-efeito)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = stringResource(R.string.conc_reversao_registrada),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoTexto(
            valor = justificativa,
            onValorChange = { justificativa = it },
            rotulo = stringResource(R.string.conc_justificativa),
            maxLinhas = 4,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onCancelar, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.btn_cancelar)) }
            TextButton(
                onClick = { onConfirmar(justificativa.trim()) },
                enabled = justificativa.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.conc_reverter)) }
        }
    }
}
