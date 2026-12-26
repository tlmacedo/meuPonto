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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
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
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

internal val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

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
        title = { Text(stringResource(R.string.ferias_inicio_perto_descanso)) },
        text = { Text(mensagem, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { BotaoTexto(texto = stringResource(R.string.ferias_registrar_mesmo_assim), onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = stringResource(R.string.btn_cancelar), onClick = onCancelar) }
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
    val res = LocalContext.current.resources
    var mostrarDialogo by rememberSaveable { mutableStateOf(false) }

    CartaoCiclo {
        Text(
            text = stringResource(R.string.ferias_resumo_estimativa),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        LinhaResumo(stringResource(R.string.ferias_direito), stringResource(R.string.ferias_quantidade_dias, saldo.diasDeDireito))
        DivisorFino()
        LinhaFaltas(
            faltas = saldo.faltasConsideradas,
            ajustadas = c.faltasAjuste != null,
            temLista = ciclo.faltasAutomaticas.isNotEmpty(),
            onVerFaltas = onVerFaltas
        )
        DivisorFino()
        LinhaResumo(stringResource(R.string.ferias_gozados), stringResource(R.string.ferias_quantidade_dias, saldo.gozados))
        DivisorFino()
        LinhaResumo(stringResource(R.string.ferias_marcados_futuros), stringResource(R.string.ferias_quantidade_dias, saldo.marcados))
        DivisorFino()
        LinhaResumo(stringResource(R.string.ferias_vendidos), stringResource(R.string.ferias_quantidade_dias, saldo.vendidos))
        DivisorFino()
        LinhaResumo(stringResource(R.string.ferias_restante), stringResource(R.string.ferias_quantidade_dias, saldo.restante))
        DivisorFino()
        LinhaResumo(stringResource(R.string.ferias_periodo_aquisitivo), TextosDescansoCiclo.aquisitivo(res, c))
        DivisorFino()
        LinhaResumo(stringResource(R.string.ferias_periodo_concessivo), TextosDescansoCiclo.concessivo(res, c))

        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ResumoDescanso(ciclo)

            when (ciclo.estado) {
                EstadoCiclo.VENCIDO -> Text(
                    text = stringResource(R.string.ferias_concessivo_vencido),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                EstadoCiclo.SEM_DIREITO -> Text(
                    text = stringResource(R.string.ferias_sem_direito_faltas),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                EstadoCiclo.IGNORADO -> Text(
                    text = stringResource(R.string.ferias_ciclo_esta_ignorado),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                else -> Unit
            }

            MensagemErroAnunciada(mensagem)
            // Ciclo ignorado não entra no saldo: ajustar faltas nele só geraria recusa.
            BotaoSecundario(
                texto = stringResource(R.string.ferias_ajustar_faltas),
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
    val base = stringResource(
        if (ajustadas) R.string.ferias_faltas_ajustadas else R.string.ferias_faltas_automaticas,
        faltas
    )
    if (!temLista) {
        Text(
            base,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        return
    }
    val verQuais = stringResource(R.string.ferias_faltas_ver_quais)
    val rotuloClique = stringResource(R.string.ferias_ver_faltas_contadas)
    val textoLink = buildAnnotatedString {
        append("$base ")
        // Sem verde (reservado ao botão principal): o destaque vem do negrito e do sublinhado.
        withStyle(
            SpanStyle(
                color = acentoSecundario(),
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline
            )
        ) { append(verQuais) }
    }
    Text(
        text = textoLink,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = rotuloClique, onClick = onVerFaltas)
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
        title = { Text(stringResource(R.string.ferias_ajustar_faltas)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.ferias_ajustar_faltas_explicacao),
                    style = MaterialTheme.typography.bodyMedium
                )
                CampoNumero(
                    valor = texto,
                    onValorChange = { texto = it },
                    rotulo = stringResource(R.string.ferias_faltas),
                    maxDigitos = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (ajusteManual) {
                    BotaoTexto(texto = stringResource(R.string.ferias_usar_contagem_automatica), onClick = onUsarAutomatico)
                }
            }
        },
        confirmButton = {
            BotaoTexto(
                texto = stringResource(R.string.btn_salvar),
                onClick = { texto.toIntOrNull()?.let(onConfirmar) },
                enabled = texto.toIntOrNull() != null
            )
        },
        dismissButton = { BotaoTexto(texto = stringResource(R.string.btn_cancelar), onClick = onDismiss) }
    )
}

// ───────────────────────── Períodos de gozo ─────────────────────────

/** "Descanso no ciclo: ganho X · total Y" e a legenda; sem cálculo disponível, avisa em vez de sumir. */
@Composable
private fun ResumoDescanso(ciclo: CicloComSaldo) {
    val descanso = ciclo.descanso
    when {
        descanso == null && ciclo.ferias.isNotEmpty() -> Text(
            stringResource(R.string.ferias_descanso_indisponivel),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        descanso != null && !descanso.vazio -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                TextosDescansoCiclo.resumoCiclo(LocalContext.current.resources, descanso),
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
    val periodo = stringResource(
        R.string.ferias_intervalo_datas,
        ferias.dataInicio.format(FORMATO_DATA),
        ferias.dataFim.format(FORMATO_DATA)
    )
    val res = LocalContext.current.resources
    val quantidade = pluralStringResource(R.plurals.ferias_dias, formaPlural(dias.toInt()), dias.toInt())
    val descricao = descanso?.let { TextosDescansoCiclo.descricaoLinha(res, it) }
        ?: stringResource(R.string.ferias_periodo_descricao, periodo, quantidade)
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
                    Text(stringResource(R.string.ferias_titulo), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
            text = stringResource(R.string.ferias_fracionamento),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (podeAdicionar) {
            // Sem ação principal na tela: o verde fica de fora, então o botão é o secundário neutro.
            BotaoSecundario(
                texto = stringResource(if (salvando) R.string.ferias_salvando_reticencias else R.string.ferias_adicionar_periodo),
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
