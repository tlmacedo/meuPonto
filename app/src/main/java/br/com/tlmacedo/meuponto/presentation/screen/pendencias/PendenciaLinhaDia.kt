// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciaLinhaDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.core.texto.rotulos.detalhesTexto
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.annotation.StringRes

internal val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private val FormatoDiaMes: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

/** Texto da linha para dia sem nenhum ponto registrado; null quando há pontos. */
@StringRes
internal fun textoPontosDoDia(quantidadePontos: Int): Int? =
    if (quantidadePontos == 0) R.string.pend_sem_registro else null

/** "ter, 01/12": dia da semana abreviado (sem o ponto que alguns aparelhos acrescentam) e dia/mês. */
internal fun rotuloDiaCurto(data: LocalDate): String {
    val semana = data.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("pt-BR")).trimEnd('.')
    return "$semana, ${data.format(FormatoDiaMes)}"
}

/** Descrição principal do dia: o motivo mais relevante, mais "justificada" e a quantidade de itens extras. */
@Composable
internal fun descricaoPrincipalDoDia(dia: PendenciaDia): String {
    val motivo = dia.inconsistencias.firstOrNull()?.inconsistencia?.let { stringResource(it.rotuloRes()) }
        ?: stringResource(dia.status.rotuloRes())
    val extras = (dia.inconsistencias.size - 1).coerceAtLeast(0)
    return buildString {
        append(motivo)
        if (dia.temJustificativa) append(stringResource(R.string.pend_sufixo_justificada))
        if (extras > 0) append(pluralStringResource(R.plurals.pend_sufixo_extras, formaPlural(extras), extras))
    }
}

/**
 * Linha fina de um dia (sem cartão próprio, o divisor fica a cargo do chamador): data em destaque e descrição
 * principal apagada. Tocar no texto abre o dia ([onDiaClick]); a seta expande/recolhe ([onToggleExpand]) as
 * inconsistências, a justificativa registrada e o botão "Justificar"/"Editar".
 * [recuo] alinha o texto ao título da seção.
 */
@Composable
internal fun PendenciaLinhaDia(
    dia: PendenciaDia,
    expandido: Boolean,
    recuo: Dp,
    onToggleExpand: () -> Unit,
    onDiaClick: () -> Unit,
    onJustificar: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.pend_abrir_dia), onClick = onDiaClick)
                    .padding(start = recuo, top = 10.dp, bottom = 10.dp, end = 8.dp)
            ) {
                Text(
                    text = rotuloDiaCurto(dia.data),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = descricaoPrincipalDoDia(dia),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                textoPontosDoDia(dia.quantidadePontos)?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // Alvo de toque de 48dp para a seta, sem competir com o toque que abre o dia.
            Row(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onToggleExpand),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (expandido) IconesApp.Recolher else IconesApp.Expandir,
                    contentDescription = stringResource(
                        if (expandido) R.string.pend_recolher else R.string.pend_expandir,
                        rotuloDiaCurto(dia.data)
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(TAMANHO_SETA_PENDENCIAS)
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        AnimatedVisibility(
            visible = expandido,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            DetalhesDoDia(dia = dia, recuo = recuo, onJustificar = onJustificar)
        }
    }
}

@Composable
private fun DetalhesDoDia(dia: PendenciaDia, recuo: Dp, onJustificar: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = recuo, end = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        dia.inconsistencias.forEach { item ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = IconesApp.Alerta,
                    contentDescription = null,
                    tint = corDaSeveridade(item),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(item.inconsistencia.rotuloRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    item.detalhesTexto(LocalContext.current)?.let { detalhe ->
                        Text(
                            text = detalhe,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (dia.temJustificativa) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = IconesApp.UsarItem,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pend_justificativa_registrada),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    dia.justificativa?.takeIf { it.isNotBlank() }?.let { texto ->
                        Text(
                            text = texto,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // O botão fica numa linha própria, à direita: com fonte grande não divide espaço com textos longos.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BotaoTexto(
                texto = stringResource(if (dia.temJustificativa) R.string.btn_editar else R.string.pend_justificar),
                onClick = onJustificar,
                icone = IconesApp.Editar
            )
        }
    }
}

@Composable
private fun corDaSeveridade(inconsistencia: InconsistenciaDetectada): Color = when {
    inconsistencia.isBloqueante -> MaterialTheme.colorScheme.error
    inconsistencia.isPendente -> warningColor()
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Seta de recolher/expandir, do mesmo tamanho das de Configurações. */
internal val TAMANHO_SETA_PENDENCIAS = 20.dp
