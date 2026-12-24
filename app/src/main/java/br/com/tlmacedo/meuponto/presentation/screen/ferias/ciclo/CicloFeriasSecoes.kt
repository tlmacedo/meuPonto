package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.components.MensagemErroAnunciada
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.campos.CalendarioPadraoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoNumero
import br.com.tlmacedo.meuponto.presentation.components.campos.SelecaoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

internal val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private const val TEXTO_FRACIONAMENTO =
    "Até 3 períodos; com mais de um, um deles precisa ter 14 dias ou mais e os outros 5 ou mais."

/**
 * Cartão neutro do detalhe do ciclo (padrão C-80): `surfaceContainerHigh`, borda de 1dp `outlineVariant` e forma
 * `large`, sem verde. Com [onClick] o cartão inteiro vira um botão acessível.
 */
@Composable
internal fun CartaoCiclo(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    val cor = MaterialTheme.colorScheme.surfaceContainerHigh
    val borda = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val moldura = modifier.fillMaxWidth()
    val coluna: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(16.dp), content = conteudo)
    }
    if (onClick != null) {
        Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = cor, border = borda, modifier = moldura, content = coluna)
    } else {
        Surface(shape = MaterialTheme.shapes.large, color = cor, border = borda, modifier = moldura, content = coluna)
    }
}

/** Linha fina que separa as linhas rótulo/valor do resumo. */
@Composable
private fun DivisorFino() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Pergunta se registra mesmo com o início nos 2 dias antes de descanso/feriado (art. 134 §3º). */
@Composable
internal fun DialogoConfirmarInicio(mensagem: String, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Início perto de descanso ou feriado") },
        text = { Text(mensagem, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { BotaoTexto(texto = "Registrar mesmo assim", onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = "Cancelar", onClick = onCancelar) }
    )
}

// ───────────────────────── Resumo ─────────────────────────

@Composable
internal fun SecaoResumo(
    ciclo: CicloComSaldo,
    mensagem: String?,
    salvandoFaltas: Boolean,
    onAjustarFaltas: (Int?) -> Unit,
    onVerFaltas: () -> Unit
) {
    val saldo = ciclo.saldo
    val c = ciclo.ciclo
    var mostrarDialogo by rememberSaveable { mutableStateOf(false) }

    CartaoCiclo {
        Text(
            text = "Resumo (estimativa informativa)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LinhaResumo("Direito", "${saldo.diasDeDireito} dias")
        DivisorFino()
        LinhaFaltas(
            faltas = saldo.faltasConsideradas,
            ajustadas = c.faltasAjuste != null,
            temLista = ciclo.faltasAutomaticas.isNotEmpty(),
            onVerFaltas = onVerFaltas
        )
        DivisorFino()
        LinhaResumo("Gozados", "${saldo.gozados} dias")
        DivisorFino()
        LinhaResumo("Marcados (futuros)", "${saldo.marcados} dias")
        DivisorFino()
        LinhaResumo("Vendidos", "${saldo.vendidos} dias")
        DivisorFino()
        LinhaResumo("Restante", "${saldo.restante} dias")
        DivisorFino()
        LinhaResumo("Período aquisitivo", TextosDescansoCiclo.aquisitivo(c))
        DivisorFino()
        LinhaResumo("Período concessivo", TextosDescansoCiclo.concessivo(c))

        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ResumoDescanso(ciclo)

            when (ciclo.estado) {
                EstadoCiclo.VENCIDO -> Text(
                    text = "Prazo concessivo vencido: as férias não gozadas podem ser pagas em dobro (informativo).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                EstadoCiclo.SEM_DIREITO -> Text(
                    text = "Com mais de 32 faltas injustificadas no período aquisitivo não há direito a férias (art. 130 da CLT).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                EstadoCiclo.IGNORADO -> Text(
                    text = "Este ciclo está ignorado e não entra em alertas nem no saldo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                else -> Unit
            }

            MensagemErroAnunciada(mensagem)
            // Ciclo ignorado não entra no saldo: ajustar faltas nele só geraria recusa.
            BotaoSecundario(
                texto = "Ajustar faltas",
                onClick = { mostrarDialogo = true },
                enabled = !c.estaIgnorado && !salvandoFaltas
            )
        }
    }

    if (mostrarDialogo) {
        DialogoAjustarFaltas(
            faltasAtuais = saldo.faltasConsideradas,
            ajusteManual = c.faltasAjuste != null,
            onConfirmar = { onAjustarFaltas(it); mostrarDialogo = false },
            onUsarAutomatico = { onAjustarFaltas(null); mostrarDialogo = false },
            onDismiss = { mostrarDialogo = false }
        )
    }
}

/**
 * "Faltas consideradas: N (...)". Com faltas automáticas a linha inteira é um botão e termina em
 * "ver quais ›", sublinhado e em negrito (não depende só da cor); sem elas é só texto.
 */
@Composable
private fun LinhaFaltas(faltas: Int, ajustadas: Boolean, temLista: Boolean, onVerFaltas: () -> Unit) {
    val base = "Faltas consideradas: $faltas" + if (ajustadas) " (ajustadas manualmente)" else " (contagem automática)"
    if (!temLista) {
        Text(
            base,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        return
    }
    val textoLink = buildAnnotatedString {
        append("$base ")
        // Sem verde (reservado ao botão principal): o destaque vem do negrito e do sublinhado.
        withStyle(
            SpanStyle(
                color = acentoSecundario(),
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline
            )
        ) { append(TextosFaltasCiclo.VER_QUAIS) }
    }
    Text(
        text = textoLink,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = "Ver quais faltas foram contadas", onClick = onVerFaltas)
            .wrapContentHeight(Alignment.CenterVertically)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinhaResumo(rotulo: String, valor: String) {
    // FlowRow: com fonte grande o valor desce para a linha de baixo em vez de quebrar o rótulo no meio da palavra.
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(rotulo, style = MaterialTheme.typography.bodyMedium)
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DialogoAjustarFaltas(
    faltasAtuais: Int,
    ajusteManual: Boolean,
    onConfirmar: (Int) -> Unit,
    onUsarAutomatico: () -> Unit,
    onDismiss: () -> Unit
) {
    var texto by rememberSaveable { mutableStateOf(faltasAtuais.toString()) }
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustar faltas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Faltas injustificadas no período aquisitivo. Elas definem os dias de direito (art. 130).",
                    style = MaterialTheme.typography.bodyMedium
                )
                CampoNumero(
                    valor = texto,
                    onValorChange = { texto = it },
                    rotulo = "Faltas",
                    maxDigitos = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (ajusteManual) {
                    BotaoTexto(texto = "Usar contagem automática", onClick = onUsarAutomatico)
                }
            }
        },
        confirmButton = {
            BotaoTexto(
                texto = "Salvar",
                onClick = { texto.toIntOrNull()?.let(onConfirmar) },
                enabled = texto.toIntOrNull() != null
            )
        },
        dismissButton = { BotaoTexto(texto = "Cancelar", onClick = onDismiss) }
    )
}

// ───────────────────────── Períodos de gozo ─────────────────────────

/** "Descanso no ciclo: ganho X · total Y" e a legenda; sem cálculo disponível, avisa em vez de sumir. */
@Composable
private fun ResumoDescanso(ciclo: CicloComSaldo) {
    val descanso = ciclo.descanso
    when {
        descanso == null && ciclo.ferias.isNotEmpty() -> Text(
            TextosDescansoCiclo.INDISPONIVEL,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        descanso != null && !descanso.vazio -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                TextosDescansoCiclo.resumoCiclo(descanso),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            LegendaDescanso(descanso)
        }
    }
}

/** Linha de um período de gozo: círculo neutro com o ícone de férias, "Férias" + etiqueta de dias e o período. */
@Composable
internal fun LinhaPeriodo(ferias: Ausencia, descanso: DescansoFerias?, onClick: () -> Unit) {
    val dias = ChronoUnit.DAYS.between(ferias.dataInicio, ferias.dataFim) + 1
    val periodo = "${ferias.dataInicio.format(FORMATO_DATA)} a ${ferias.dataFim.format(FORMATO_DATA)}"
    val quantidade = if (dias == 1L) "1 dia" else "$dias dias"
    val descricao = descanso?.let { TextosDescansoCiclo.descricaoLinha(it) }
        ?: "Período de férias, $periodo, $quantidade. Toque para abrir."
    CartaoCiclo(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = descricao }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Icon(
                    imageVector = IconesApp.Ferias,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Férias", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    EtiquetaNeutra(quantidade)
                }
                // Com descanso calculado, o texto do período vem dentro de ConteudoPeriodoComDescanso.
                if (descanso == null) {
                    Text(periodo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (descanso != null) {
            ConteudoPeriodoComDescanso(descanso, Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
}

/** Etiqueta neutra (sem cor de marca) para a quantidade de dias. */
@Composable
private fun EtiquetaNeutra(texto: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
internal fun SecaoAdicionarPeriodo(
    podeAdicionar: Boolean,
    salvando: Boolean,
    mensagem: String?,
    onSalvarPeriodo: (LocalDate, LocalDate) -> Unit
) {
    var mostrarSeletor by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MensagemErroAnunciada(mensagem)
        Text(
            text = TEXTO_FRACIONAMENTO,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (podeAdicionar) {
            // Sem ação principal na tela: o verde fica de fora, então o botão é o secundário neutro.
            BotaoSecundario(
                texto = if (salvando) "Salvando..." else "Adicionar período",
                onClick = { mostrarSeletor = true },
                enabled = !salvando,
                icone = IconesApp.Adicionar
            )
        }
    }

    if (mostrarSeletor) {
        // Calendário padrão em modo período; só confirma com início e fim (a ViewModel segue igual).
        CalendarioPadraoPeriodo(
            periodoInicial = SelecaoPeriodo(),
            onConfirmar = { inicio, fim ->
                mostrarSeletor = false
                onSalvarPeriodo(inicio, fim)
            },
            onCancelar = { mostrarSeletor = false }
        )
    }
}
