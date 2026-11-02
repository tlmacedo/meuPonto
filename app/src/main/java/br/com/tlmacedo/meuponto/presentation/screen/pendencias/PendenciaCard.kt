// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciaCard.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Texto do card para dia sem nenhum ponto registrado; null quando há pontos. */
internal fun textoPontosDoDia(quantidadePontos: Int): String? =
    if (quantidadePontos == 0) "Sem registro neste dia" else null

@Composable
internal fun PendenciaCard(
    dia: PendenciaDia,
    expandido: Boolean,
    onToggleExpand: () -> Unit,
    onDiaClick: () -> Unit,
    onJustificar: () -> Unit
) {
    val cor = corDoStatus(dia.status)
    val icone = iconeDoStatus(dia.status)
    val animatedBorderColor by animateColorAsState(
        targetValue = cor,
        animationSpec = tween(300),
        label = "borderColor"
    )

    ThemedSectionSurface(
        modifier = Modifier.fillMaxWidth(),
        accentColor = cor
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDiaClick, role = Role.Button)
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(cor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icone,
                        contentDescription = null,
                        tint = cor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dia.data.format(DATE_FORMATTER),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = diaSemanaFormatado(dia.data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    /*
                     * Resumo visível no card recolhido para evitar que o usuário
                     * precise expandir cada pendência apenas para descobrir o motivo.
                     */
                    PendenciaResumoRecolhido(
                        dia = dia,
                        cor = cor
                    )
                }
                StatusChip(status = dia.status, cor = cor)
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expandido) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expandido) "Recolher" else "Expandir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(onClick = onToggleExpand, role = Role.Button)
                        .padding(4.dp)
                )
                Spacer(Modifier.width(8.dp))
            }

            AnimatedVisibility(
                visible = expandido,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    InconsistenciasLista(
                        inconsistencias = dia.inconsistencias,
                        temJustificativa = dia.temJustificativa,
                        justificativa = dia.justificativa,
                        onJustificar = onJustificar
                    )
                }
            }
        }
    }
}

@Composable
private fun PendenciaResumoRecolhido(
    dia: PendenciaDia,
    cor: Color
) {
    val motivoPrincipal = dia.inconsistencias
        .firstOrNull()
        ?.inconsistencia
        ?.descricao
        ?: dia.status.label

    val quantidadeExtra = (dia.inconsistencias.size - 1).coerceAtLeast(0)

    Column(
        modifier = Modifier.padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        textoPontosDoDia(dia.quantidadePontos)?.let { textoPontos ->
            Text(
                text = textoPontos,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = motivoPrincipal,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dia.temJustificativa) {
                PendenciaResumoChip(
                    texto = "Justificada",
                    cor = MaterialTheme.colorScheme.tertiary
                )
            }

            if (quantidadeExtra > 0) {
                PendenciaResumoChip(
                    texto = "+$quantidadeExtra itens",
                    cor = cor
                )
            }
        }
    }
}

@Composable
private fun PendenciaResumoChip(
    texto: String,
    cor: Color
) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelSmall,
        color = cor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(CircleShape)
            .background(cor.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}


@Composable
private fun InconsistenciasLista(
    inconsistencias: List<InconsistenciaDetectada>,
    temJustificativa: Boolean,
    justificativa: String?,
    onJustificar: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        inconsistencias.forEach { item ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val cor = corDaSeveridade(item)
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(cor)
                        .align(Alignment.CenterVertically)
                )
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.inconsistencia.descricao,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.detalhes?.let { detalhe ->
                        Text(
                            text = detalhe,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        /*
         * O bloco de justificativa não deve dividir a mesma linha com textos longos
         * e o botão de ação. Em telas estreitas, isso fazia o botão "Editar"
         * quebrar verticalmente e sobrepor/cortar a justificativa.
         */
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (temJustificativa) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Justificativa registrada",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AcaoJustificativaPendencia(
                        temJustificativa = true,
                        onJustificar = onJustificar
                    )
                }

                justificativa
                    ?.takeIf { it.isNotBlank() }
                    ?.let { textoJustificativa ->
                        Text(
                            text = textoJustificativa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    AcaoJustificativaPendencia(
                        temJustificativa = false,
                        onJustificar = onJustificar
                    )
                }
            }
        }
    }
}

@Composable
private fun AcaoJustificativaPendencia(
    temJustificativa: Boolean,
    onJustificar: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(onClick = onJustificar, role = Role.Button)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = if (temJustificativa) "Editar" else "Justificar",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StatusChip(status: StatusDiaPonto, cor: Color) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(cor.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = cor,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun corDaSeveridade(inconsistencia: InconsistenciaDetectada): Color {
    return when {
        inconsistencia.isBloqueante -> MaterialTheme.colorScheme.error
        inconsistencia.isPendente -> warningColor()
        else -> MaterialTheme.colorScheme.tertiary
    }
}

@Composable
private fun corDoStatus(status: StatusDiaPonto): Color {
    return when (status) {
        StatusDiaPonto.BLOQUEADO -> MaterialTheme.colorScheme.error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> warningColor()
        StatusDiaPonto.EM_ANDAMENTO -> MaterialTheme.colorScheme.primary
        StatusDiaPonto.INFO -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outline
    }
}

private fun iconeDoStatus(status: StatusDiaPonto): ImageVector {
    return when (status) {
        StatusDiaPonto.BLOQUEADO -> Icons.Outlined.Error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> Icons.Outlined.Warning
        StatusDiaPonto.EM_ANDAMENTO -> Icons.Outlined.Schedule
        StatusDiaPonto.INFO -> Icons.Outlined.Info
        else -> Icons.Outlined.CheckCircle
    }
}

private fun diaSemanaFormatado(data: LocalDate): String {
    val diaSemana = data.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"))
    return diaSemana.replaceFirstChar { it.uppercase() }
}
