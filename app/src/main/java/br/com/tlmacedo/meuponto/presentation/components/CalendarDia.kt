// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDia.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.ui.graphics.compositeOver
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.theme.Error
import br.com.tlmacedo.meuponto.presentation.theme.Info
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.presentation.theme.SidiaMediumGray
import br.com.tlmacedo.meuponto.presentation.theme.Success
import br.com.tlmacedo.meuponto.presentation.theme.Warning
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Célula de um dia do calendário do Histórico (extraída de CalendarView.kt) e as cores de status e
 * ausência usadas por ela.
 */
@Composable
internal fun CalendarDay(
    date: LocalDate,
    infoDia: InfoDiaHistorico?,
    isMuted: Boolean,
    isCurrentMonth: Boolean,
    highlightOnlySpecials: Boolean,
    isSpecial: Boolean,
    mostrarTipoFeriado: Boolean = false,
    onClick: () -> Unit
) {
    val isToday = date == LocalDate.now()
    val finalMuted = if (!isCurrentMonth) true else if (highlightOnlySpecials) false else isMuted
    val contentAlpha = if (!isCurrentMonth) 0.15f else if (finalMuted) 0.3f else 1f

    // Degraus tonais (sem sombra): o dia é uma superfície mais clara que o fundo da grade;
    // fim de semana e dias esmaecidos ficam rebaixados. Destaques são compostos sobre a base opaca.
    val cores = MaterialTheme.colorScheme
    val base = cores.surfaceContainerHigh
    val rebaixado = cores.surfaceContainerLow
    val fimDeSemana = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    val backgroundColor = when {
        !isCurrentMonth -> Color.Transparent
        finalMuted -> rebaixado
        isToday && !highlightOnlySpecials -> cores.primary.copy(alpha = 0.24f).compositeOver(base)
        infoDia?.temFeriado == true -> PurpleFeriado.copy(alpha = 0.32f).compositeOver(base)
        infoDia?.ausenciaPrincipal != null ->
            getAbsenceColor(infoDia.ausenciaPrincipal!!).copy(alpha = 0.30f).compositeOver(base)
        fimDeSemana && !highlightOnlySpecials -> cores.error.copy(alpha = 0.07f).compositeOver(rebaixado)
        else -> base
    }

    val forma = RoundedCornerShape(10.dp)
    val hoje = isToday && isCurrentMonth && !finalMuted && !highlightOnlySpecials
    val corBorda = when {
        hoje -> MaterialTheme.colorScheme.primary
        isCurrentMonth -> MaterialTheme.colorScheme.outline.copy(alpha = if (finalMuted) 0.22f else 0.42f)
        else -> Color.Transparent
    }

    // Grade densa: limita a escala de fonte para o conteúdo nunca vazar da célula.
    val densidade = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
            densidade.density,
            densidade.fontScale.coerceAtMost(1.15f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(forma)
                .background(backgroundColor)
                .border(if (hoje) 2.dp else 1.dp, corBorda, forma)
                .clickable(enabled = isCurrentMonth, onClick = onClick, role = Role.Button)
                .padding(horizontal = 4.dp, vertical = 3.dp)
                .alpha(contentAlpha),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // Faixa do topo: número do dia à esquerda, marcador de status à direita, sem se sobrepor ao conteúdo.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (isToday && isCurrentMonth) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isCurrentMonth) 0.9f else 0.3f),
                    modifier = Modifier.weight(1f)
                )
                if (isCurrentMonth && infoDia != null && (!highlightOnlySpecials || isSpecial)) {
                    val emojiExibido = if (mostrarTipoFeriado && infoDia.feriado != null) {
                        infoDia.feriado!!.tipo.emoji
                    } else {
                        infoDia.emoji
                    }
                    Text(text = emojiExibido, fontSize = 11.sp, lineHeight = 14.sp)
                }
            }

            if (isCurrentMonth && infoDia != null && (!highlightOnlySpecials || isSpecial)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        infoDia.pontos.isNotEmpty() && !highlightOnlySpecials -> {
                            Text(
                                text = infoDia.horasTrabalhadasFormatadas,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = getStatusColor(infoDia.statusDia),
                                maxLines = 1
                            )
                            if (infoDia.saldoDiaMinutos != 0) {
                                Text(
                                    text = infoDia.saldoDiaFormatado,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    color = if (infoDia.saldoDiaMinutos > 0) Success else Error,
                                    maxLines = 1
                                )
                            }
                        }

                        infoDia.ausenciaPrincipal != null -> {
                            val principal = infoDia.ausenciaPrincipal!!
                            Text(
                                text = principal.tipo.descricao,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = getAbsenceColor(principal),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        infoDia.temFeriado -> {
                            Text(
                                text = infoDia.feriado?.nome ?: "Feriado",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PurpleFeriado,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (mostrarTipoFeriado) {
                                infoDia.feriado?.tipo?.let { tipo ->
                                    Text(
                                        text = tipo.descricao,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 7.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 8.sp,
                                        color = PurpleFeriado.copy(alpha = 0.75f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        infoDia.isDescanso && !highlightOnlySpecials -> {
                            Text(
                                text = "Descanso",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = PurpleFeriado.copy(alpha = 0.9f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun getStatusColor(status: StatusDiaResumo): Color {
    return when (status) {
        StatusDiaResumo.DESCANSO,
        StatusDiaResumo.FOLGA -> PurpleFeriado

        StatusDiaResumo.POSITIVO -> Success
        StatusDiaResumo.NEUTRO -> Success
        StatusDiaResumo.ABONADO -> Info
        StatusDiaResumo.SEM_REGISTRO -> SidiaMediumGray
        StatusDiaResumo.NEGATIVO -> Warning
        StatusDiaResumo.FALTA -> Error

        StatusDiaResumo.BLOQUEADO -> Error
        StatusDiaResumo.PENDENTE_JUSTIFICATIVA -> Warning

        StatusDiaResumo.COMPLETO,
        StatusDiaResumo.INCOMPLETO,
        StatusDiaResumo.EM_ANDAMENTO,
        StatusDiaResumo.FUTURO,
        StatusDiaResumo.COM_INFORMACOES,
        StatusDiaResumo.DESCANSO_TRABALHADO -> SidiaMediumGray
    }
}

internal fun getAbsenceColor(ausencia: Ausencia): Color {
    return when (ausencia.tipo) {
        TipoAusencia.Ferias -> Info

        TipoAusencia.Feriado.Oficial,
        TipoAusencia.Feriado.DiaPonte,
        TipoAusencia.Feriado.Facultativo -> PurpleFeriado

        TipoAusencia.Atestado,
        TipoAusencia.Falta.Justificada,
        TipoAusencia.DayOff -> Warning

        TipoAusencia.Falta.Injustificada -> Error

        TipoAusencia.Declaracao,
        TipoAusencia.Abono,
        TipoAusencia.CompensacaoBanco,
        TipoAusencia.Treinamento,
        TipoAusencia.Folga -> Color.Gray
    }
}
