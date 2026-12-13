package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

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
    SecaoCard("Extrato oficial do dia") {
        Text(
            text = "Informe cada evento como aparece no espelho da empresa. Tempos no formato HH:mm.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.eventosForm.forEachIndexed { indice, evento ->
            key(evento.id) { EventoExtratoCampos(indice + 1, evento, state.bloqueado, onAction) }
        }
        OutlinedButton(
            onClick = { onAction(ConciliacaoAction.AdicionarEvento()) },
            enabled = !state.bloqueado,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("Adicionar evento", modifier = Modifier.padding(start = 8.dp))
        }
        OutlinedButton(
            onClick = { onAction(ConciliacaoAction.RegistrarExtrato) },
            enabled = state.eventosForm.isNotEmpty() && !state.bloqueado,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Registrar extrato") }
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
                    text = "Evento $numero",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onAction(ConciliacaoAction.RemoverEvento(evento.id)) }, enabled = !ocupado) {
                    Icon(Icons.Default.Delete, contentDescription = "Remover evento $numero")
                }
            }
            CamposParelhos(
                primeiro = { m ->
                    CleanOutlinedTextField(
                        value = evento.codigo,
                        onValueChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(codigo = it))) },
                        label = "Código", singleLine = true, modifier = m
                    )
                },
                segundo = { m ->
                    CleanOutlinedTextField(
                        value = evento.status,
                        onValueChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(status = it))) },
                        label = "Status", singleLine = true, modifier = m
                    )
                }
            )
            CleanOutlinedTextField(
                value = evento.descricao,
                onValueChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(descricao = it))) },
                label = "Descrição", modifier = Modifier.fillMaxWidth()
            )
            CamposParelhos(
                primeiro = { m ->
                    CleanOutlinedTextField(
                        value = evento.credito,
                        onValueChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(credito = it))) },
                        label = "Crédito (HH:mm)", singleLine = true, keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                },
                segundo = { m ->
                    CleanOutlinedTextField(
                        value = evento.debito,
                        onValueChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(debito = it))) },
                        label = "Débito (HH:mm)", singleLine = true, keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                }
            )
            CleanOutlinedTextField(
                value = evento.saldoOficial,
                onValueChange = { onAction(ConciliacaoAction.EditarEvento(evento.copy(saldoOficial = it))) },
                label = "Saldo oficial",
                // Rótulo curto (o dos campos é de 1 linha); o detalhe vai no texto de apoio, que quebra.
                supportingText = { Text("Opcional. HH:mm, aceita sinal -") },
                singleLine = true, keyboardOptions = TECLADO_TEXTO, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Formulário das decisões sobre o excedente retido; "Gerar prévia" só simula, nada é gravado. */
@Composable
internal fun FormularioDecisoes(state: ConciliacaoUiState, onAction: (ConciliacaoAction) -> Unit) {
    SecaoCard("Decisões sobre o excedente") {
        state.decisoesForm.forEachIndexed { indice, decisao ->
            key(decisao.id) { DecisaoCampos(indice + 1, decisao, state.bloqueado, onAction) }
        }
        OutlinedButton(
            onClick = { onAction(ConciliacaoAction.AdicionarDecisao()) },
            enabled = !state.bloqueado,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("Adicionar decisão", modifier = Modifier.padding(start = 8.dp))
        }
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
                    text = "Decisão $numero",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onAction(ConciliacaoAction.RemoverDecisao(decisao.id)) }, enabled = !ocupado) {
                    Icon(Icons.Default.Delete, contentDescription = "Remover decisão $numero")
                }
            }
            Text("Categoria", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoriaHora.entries.forEach { categoria ->
                    AppFilterChip(
                        selected = decisao.categoria == categoria,
                        label = rotulo(categoria),
                        onClick = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(categoria = categoria))) }
                    )
                }
            }
            Text("Tipo", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoMovimentoConciliacao.entries.forEach { tipo ->
                    AppFilterChip(
                        selected = decisao.tipo == tipo,
                        label = rotulo(tipo),
                        onClick = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(tipo = tipo))) }
                    )
                }
            }
            CamposParelhos(
                primeiro = { m ->
                    CleanOutlinedTextField(
                        value = decisao.minutos,
                        onValueChange = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(minutos = it))) },
                        label = "Tempo (HH:mm)", singleLine = true, keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                },
                segundo = { m ->
                    CleanOutlinedTextField(
                        value = decisao.competencia,
                        onValueChange = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(competencia = it))) },
                        label = "Competência",
                        supportingText = { Text("Opcional. AAAA-MM") },
                        singleLine = true, keyboardOptions = TECLADO_TEXTO, modifier = m
                    )
                }
            )
            CleanOutlinedTextField(
                value = decisao.justificativa,
                onValueChange = { onAction(ConciliacaoAction.EditarDecisao(decisao.copy(justificativa = it))) },
                label = "Justificativa", modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
