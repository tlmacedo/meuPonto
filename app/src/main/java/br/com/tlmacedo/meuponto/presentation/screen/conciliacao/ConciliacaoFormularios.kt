package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoTexto
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

// Os campos HH:mm e saldo (que aceita "-") usam teclado de texto: o teclado numérico do Android
// costuma não ter ":" nem "-".
private val TECLADO_TEXTO = KeyboardOptions(keyboardType = KeyboardType.Text)

/** Dois campos curtos lado a lado só quando há folga (largura >= 480dp e fonte normal; em 360dp o rótulo cortaria); do contrário, um embaixo do outro. */
@Composable
private fun CamposParelhos(
    primeiro: @Composable (Modifier) -> Unit,
    segundo: @Composable (Modifier) -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    if (!adaptive.isLargeFont && adaptive.screenWidthDp >= 480) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            primeiro(Modifier.weight(1f))
            segundo(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            primeiro(Modifier.fillMaxWidth())
            segundo(Modifier.fillMaxWidth())
        }
    }
}

/** Formulário dos eventos do extrato oficial do dia, com adicionar/remover e o botão de registrar. */
@Composable
internal fun FormularioExtrato(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    SecaoCard(stringResource(R.string.conc_extrato_dia_titulo)) {
        Text(
            text = stringResource(R.string.conc_extrato_instrucao),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.eventosForm.forEachIndexed { indice, evento ->
            key(evento.id) { EventoExtratoCampos(indice + 1, evento, state.bloqueado, onAction) }
        }
        BotaoSecundario(
            texto = stringResource(R.string.conc_adicionar_evento),
            onClick = { onAction(ConciliacaoAction.AdicionarEvento()) },
            enabled = !state.bloqueado,
            icone = IconesApp.Adicionar,
            modifier = Modifier.fillMaxWidth()
        )
        BotaoSecundario(
            texto = stringResource(R.string.conc_registrar_extrato),
            onClick = { onAction(ConciliacaoAction.RegistrarExtrato) },
            enabled = state.eventosForm.isNotEmpty() && !state.bloqueado,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EventoExtratoCampos(
    numero: Int,
    evento: EventoExtratoForm,
    ocupado: Boolean,
    onAction: (ConciliacaoAction) -> Unit
) {
    // Item dentro do cartão tonal da seção: fundo de superfície (sem borda) para se destacar do fundo da seção.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.conc_evento_numero, numero),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onAction(ConciliacaoAction.RemoverEvento(evento.id)) }, enabled = !ocupado) {
                    Icon(IconesApp.Lixeira, contentDescription = stringResource(R.string.conc_remover_evento, numero))
                }
            }
            CamposParelhos(
                primeiro = { m ->
                    CampoTexto(
                        valor = evento.codigo,
                        onValorChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(codigo = it))) },
                        rotulo = stringResource(R.string.conc_codigo), modifier = m
                    )
                },
                segundo = { m ->
                    CampoTexto(
                        valor = evento.status,
                        onValorChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(status = it))) },
                        rotulo = stringResource(R.string.conc_status), modifier = m
                    )
                }
            )
            CampoTexto(
                valor = evento.descricao,
                onValorChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(descricao = it))) },
                rotulo = stringResource(R.string.conc_descricao), maxLinhas = 4, modifier = Modifier.fillMaxWidth()
            )
            CamposParelhos(
                primeiro = { m ->
                    CampoTexto(
                        valor = evento.credito,
                        onValorChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(credito = it))) },
                        rotulo = stringResource(R.string.conc_credito_rotulo), dica = stringResource(R.string.conc_hhmm), keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                },
                segundo = { m ->
                    CampoTexto(
                        valor = evento.debito,
                        onValorChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(debito = it))) },
                        rotulo = stringResource(R.string.conc_debito_rotulo), dica = stringResource(R.string.conc_hhmm), keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                }
            )
            CampoTexto(
                valor = evento.saldoOficial,
                onValorChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(saldoOficial = it))) },
                rotulo = stringResource(R.string.conc_saldo_oficial),
                // Rótulo curto (o dos campos é de 1 linha); o detalhe vai no texto de apoio, que quebra.
                ajuda = stringResource(R.string.conc_saldo_oficial_ajuda),
                keyboardOptions = TECLADO_TEXTO, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Formulário das decisões sobre o excedente retido; "Gerar prévia" só simula, nada é gravado. */
@Composable
internal fun FormularioDecisoes(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    SecaoCard(stringResource(R.string.conc_decisoes_titulo)) {
        state.decisoesForm.forEachIndexed { indice, decisao ->
            key(decisao.id) { DecisaoCampos(indice + 1, decisao, state.bloqueado, onAction) }
        }
        BotaoSecundario(
            texto = stringResource(R.string.conc_adicionar_decisao),
            onClick = { onAction(ConciliacaoAction.AdicionarDecisao()) },
            enabled = !state.bloqueado,
            icone = IconesApp.Adicionar,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DecisaoCampos(
    numero: Int,
    decisao: DecisaoForm,
    ocupado: Boolean,
    onAction: (ConciliacaoAction) -> Unit
) {
    // Item dentro do cartão tonal da seção: fundo de superfície (sem borda) para se destacar do fundo da seção.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.conc_decisao_numero, numero),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onAction(ConciliacaoAction.RemoverDecisao(decisao.id)) }, enabled = !ocupado) {
                    Icon(IconesApp.Lixeira, contentDescription = stringResource(R.string.conc_remover_decisao, numero))
                }
            }
            Text(stringResource(R.string.conc_categoria), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoriaHora.entries.forEach { categoria ->
                    AppFilterChip(
                        selected = decisao.categoria == categoria,
                        label = stringResource(rotuloRes(categoria)),
                        onClick = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(categoria = categoria))) }
                    )
                }
            }
            Text(stringResource(R.string.conc_tipo), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoMovimentoConciliacao.entries.forEach { tipo ->
                    AppFilterChip(
                        selected = decisao.tipo == tipo,
                        label = stringResource(rotuloRes(tipo)),
                        onClick = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(tipo = tipo))) }
                    )
                }
            }
            CamposParelhos(
                primeiro = { m ->
                    CampoTexto(
                        valor = decisao.minutos,
                        onValorChange = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(minutos = it))) },
                        rotulo = stringResource(R.string.conc_tempo_rotulo), dica = stringResource(R.string.conc_hhmm), keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                },
                segundo = { m ->
                    CampoTexto(
                        valor = decisao.competencia,
                        onValorChange = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(competencia = it))) },
                        rotulo = stringResource(R.string.conc_competencia),
                        ajuda = stringResource(R.string.conc_competencia_ajuda),
                        keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                }
            )
            CampoTexto(
                valor = decisao.justificativa,
                onValorChange = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(justificativa = it))) },
                rotulo = stringResource(R.string.conc_justificativa), maxLinhas = 4, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
