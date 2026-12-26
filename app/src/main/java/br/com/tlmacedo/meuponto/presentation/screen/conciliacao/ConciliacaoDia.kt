package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.LoadingIndicator
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveCardSpacing
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/** Visão do dia aberto: divergência, extrato, sugestão, decisões, prévia e movimentos já aplicados. */
@Composable
internal fun ConciliacaoDia(
    state: ConciliacaoUiState,
    onAction: (ConciliacaoAction) -> Unit,
    onReverter: (ConciliacaoMovimento) -> Unit
) {
    val dia = state.diaSelecionado ?: return
    if (state.carregandoDia) {
        LoadingIndicator()
        return
    }
    // O erro de ação fica FIXO sob a área rolável: as ações ficam no fim de uma tela longa e, no topo, o erro
    // sumia da vista. Um só lugar, sempre visível, anunciado pelo leitor de tela (liveRegion).
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())
        ) {
            Text(
                text = tituloDia(dia),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            // Todas as seções num cartão neutro só, separadas por divisor fino.
            CartaoSecoes {
                BlocoDivergencia(state)
                BlocoExtratoRegistrado(state)
                FormularioExtrato(state, onAction)
                BlocoSugestao(state, onAction)
                FormularioDecisoes(state, onAction)
                BlocoPrevia(state)
                BlocoSimulacao(state, onAction)
                BlocoMovimentosAplicados(state, onReverter)
            }
            // Os dois botões de fluxo ficam FORA do cartão; "Aplicar conciliação" é o único verde da tela.
            AcoesDoFluxo(state, onAction)
        }
        state.mensagemErro?.let { erro ->
            AlertaInlineCard(
                tipo = TipoAlertaInline.BLOQUEANTE,
                mensagem = erro,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            BotaoTexto(texto = stringResource(R.string.conc_dispensar_aviso), onClick = { onAction(ConciliacaoAction.LimparErro) })
        }
    }
}

@Composable
private fun BlocoDivergencia(state: ConciliacaoUiState) {
    val div = state.divergencia
    SecaoCard(stringResource(R.string.conc_divergencia_titulo), comDivisor = false) {
        if (state.erroDivergencia != null) {
            // Falha ao calcular: não convidar a "registrar o extrato", que não resolve.
            AlertaInlineCard(
                tipo = TipoAlertaInline.BLOQUEANTE,
                titulo = stringResource(R.string.conc_divergencia_falha),
                mensagem = state.erroDivergencia,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            return@SecaoCard
        }
        if (div == null) {
            Text(
                text = stringResource(R.string.conc_registre_extrato),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SecaoCard
        }
        LinhaValor(stringResource(R.string.conc_app), textoDuracao(div.appMin))
        // Sem extrato registrado o "oficial" é zero e a diferença não significa nada.
        if (state.extratoRegistrado.isNotEmpty()) {
            LinhaValor(stringResource(R.string.conc_oficial), textoDuracao(div.oficialMin))
            LinhaValor(stringResource(R.string.conc_diferenca), textoSaldo(div.diferencaMin), corValor = saldoColor(div.diferencaMin))
        } else {
            Text(
                text = stringResource(R.string.conc_oficial_nao_informado),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinhaValor(stringResource(R.string.conc_retido_pendente), textoDuracao(div.retidoPendenteMin))
    }
}

@Composable
private fun BlocoExtratoRegistrado(state: ConciliacaoUiState) {
    if (state.extratoRegistrado.isEmpty()) return
    SecaoCard(stringResource(R.string.conc_extrato_registrado_titulo)) {
        state.extratoRegistrado.forEach { evento ->
            key(evento.id) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${evento.codigoEvento} · ${evento.descricao}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = buildString {
                            append(
                                stringResource(
                                    R.string.conc_credito_debito,
                                    textoDuracao(evento.minutosCredito), textoDuracao(evento.minutosDebito)
                                )
                            )
                            evento.saldoOficialMin?.let { append(stringResource(R.string.conc_saldo_extrato, textoSaldo(it))) }
                            append(" · ${evento.statusOficial}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BlocoSugestao(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    val sugestao = state.sugestaoDecisao
    if (sugestao == null) {
        if (state.semRetidoParaSugerir) {
            SecaoCard(stringResource(R.string.conc_sugestao)) {
                Text(
                    text = stringResource(R.string.conc_sem_retido),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }
    SecaoCard(stringResource(R.string.conc_sugestao)) {
        Text(
            text = "${stringResource(rotuloRes(sugestao.tipo))} · ${stringResource(rotuloRes(sugestao.categoria))} · ${sugestao.minutos.ifBlank { "00:00" }}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = stringResource(R.string.conc_sugestao_explicacao),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BotaoSecundario(
            texto = stringResource(R.string.conc_usar_sugestao),
            onClick = { onAction(ConciliacaoAction.UsarSugestao) },
            enabled = !state.bloqueado,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
