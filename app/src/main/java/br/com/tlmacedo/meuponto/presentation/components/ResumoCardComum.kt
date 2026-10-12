// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCardComum.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Barra de progresso única com múltiplos segmentos para mostrar tempo trabalhado,
 * saldo positivo (extra) e tempo faltante em cores distintas.
 */
@Composable
internal fun ResumoProgressBar(
    minutosComputados: Int,
    jornadaMinutos: Int,
    corProgresso: Color,
    compact: Boolean = false
) {
    val adaptive = LocalAdaptiveInfo.current
    val totalMinutosBarra = maxOf(minutosComputados, jornadaMinutos)
    if (totalMinutosBarra <= 0) return

    val minutosTrabalhadosNormal = minOf(minutosComputados, jornadaMinutos)
    val minutosExtra = maxOf(0, minutosComputados - jornadaMinutos)
    val minutosFaltantes = maxOf(0, jornadaMinutos - minutosComputados)

    // CHM-20260817-3676A812: floor abaixo de 100% (não round) para não exibir
    // "100%" antes da jornada ser realmente cumprida (ex. 490min de 492min =
    // 99,59%, que roundToInt() virava 100). A partir de 100% (hora extra)
    // mantém roundToInt normalmente, sem cap.
    val porcentagemJornadaPrecisa = if (jornadaMinutos > 0) {
        minutosComputados.toFloat() / jornadaMinutos.toFloat() * 100
    } else 0f
    val porcentagemJornada = if (porcentagemJornadaPrecisa < 100f) {
        floor(porcentagemJornadaPrecisa).toInt()
    } else {
        porcentagemJornadaPrecisa.roundToInt()
    }

    val corSaldoPositivo = MaterialTheme.appColors.positive
    val corFaltante = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!compact) {
            // Linha de info: Jornada do dia à esquerda e percentual da jornada à direita.
            if (adaptive.isStackedLayout) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Jornada do Dia: ${formatarMinutos(jornadaMinutos)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Trabalhado ${formatarMinutos(minutosComputados)} • $porcentagemJornada% da jornada",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (minutosExtra > 0) corSaldoPositivo else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
                ) {
                Column {
                    Text(
                        text = "Jornada do Dia",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatarMinutos(jornadaMinutos),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Trabalhado ${formatarMinutos(minutosComputados)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "$porcentagemJornada% da jornada",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (minutosExtra > 0) corSaldoPositivo else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            }
        }

        // Barra de progresso multi-segmento
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            // Track (fundo)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            )

            // Segmentos reais (Usando Row com weights para precisão)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            ) {
                if (minutosTrabalhadosNormal > 0) {
                    Box(
                        modifier = Modifier
                            .weight(minutosTrabalhadosNormal.toFloat())
                            .fillMaxHeight()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        corProgresso.copy(alpha = 0.85f),
                                        corProgresso
                                    )
                                )
                            )
                    )
                }

                if (minutosExtra > 0) {
                    Box(
                        modifier = Modifier
                            .weight(minutosExtra.toFloat())
                            .fillMaxHeight()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        corSaldoPositivo.copy(alpha = 0.8f),
                                        corSaldoPositivo
                                    )
                                )
                            )
                    )
                }

                if (minutosFaltantes > 0) {
                    Box(
                        modifier = Modifier
                            .weight(minutosFaltantes.toFloat())
                            .fillMaxHeight()
                            .background(corFaltante)
                    )
                }
            }

            // Marcadores de hora (linhas verticais)
            val totalHoras = totalMinutosBarra / 60
            (1..totalHoras).forEach { hora ->
                val posicao = (hora * 60).toFloat() / totalMinutosBarra.toFloat()
                if (posicao < 0.99f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(posicao)
                            .align(Alignment.CenterStart)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(1.dp)
                                .height(8.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }

        // Escala de horas abaixo da barra
        val horasParaMostrar = totalMinutosBarra / 60
        if (horasParaMostrar >= 2 && !adaptive.isVeryLargeFont) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "0h",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )

                // Marcadores intermediários (a cada hora ou 2h se for muito longo)
                val passo = if (horasParaMostrar > 10) 2 else 1
                (passo until horasParaMostrar step passo).forEach { hora ->
                    Text(
                        text = "${hora}h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = if (totalMinutosBarra % 60 == 0) "${horasParaMostrar}h" else formatarMinutosSimplificado(
                        totalMinutosBarra
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
            }
        }
    }
}

internal fun formatarMinutosSimplificado(totalMinutos: Int): String {
    val h = totalMinutos / 60
    val m = totalMinutos % 60
    return if (m == 0) "${h}h" else "${h}h${m}m"
}

@Composable
internal fun ResumoMetricItem(
    modifier: Modifier = Modifier,
    stacked: Boolean? = null,
    title: String,
    value: String,
    subtitle: String?,
    icon: ImageVector,
    color: Color
) {
    val theme = LocalAppThemeController.current
    val adaptive = LocalAdaptiveInfo.current

    val useStacked = stacked ?: adaptive.isStackedLayout
    if (!useStacked) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PremiumGlowIcon(
                icon = icon,
                color = color,
                size = if (theme.isPremium) 54 else 46,
                iconSize = if (theme.isPremium) 26 else 22
            )

            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )

            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumGlowIcon(
            icon = icon,
            color = color,
            size = when {
                adaptive.isVeryLargeFont -> 40
                theme.isPremium -> 54
                else -> 46
            },
            iconSize = when {
                adaptive.isVeryLargeFont -> 20
                theme.isPremium -> 26
                else -> 22
            }
        )

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                maxLines = 2,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                textAlign = TextAlign.Start,
                fontWeight = FontWeight.ExtraBold,
                maxLines = if (adaptive.isLargeFont) 2 else 1
            )

            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
internal fun PremiumGlowIcon(
    icon: ImageVector,
    color: Color,
    size: Int,
    iconSize: Int
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(color.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(iconSize.dp)
        )
    }
}

@Stable
internal data class ResumoVisualStatus(
    val tituloTrabalhado: String,
    val valorTrabalhado: String?,
    val subtituloTrabalhado: String?,
    val iconeTrabalhado: ImageVector,
    val corTrabalhado: Color,
    val iconeStatus: ImageVector,
    val corStatus: Color
)

@Composable
internal fun resumoDiaStatus(resumoDia: ResumoDia): ResumoVisualStatus {
    val positive = MaterialTheme.colorScheme.secondary
    val warning = MaterialTheme.appColors.warning
    val primary = MaterialTheme.colorScheme.primary
    return when {
        !resumoDia.isNormal -> ResumoVisualStatus(
            tituloTrabalhado = resumoDia.tipoAusencia?.descricao ?: "",
            valorTrabalhado = "—",
            subtituloTrabalhado = "Sem meta",
            iconeTrabalhado = Icons.Default.CalendarMonth,
            corTrabalhado = positive,
            iconeStatus = Icons.Default.CalendarMonth,
            corStatus = positive
        )

        resumoDia.temProblemas -> ResumoVisualStatus(
            tituloTrabalhado = "Trabalhado",
            valorTrabalhado = null,
            subtituloTrabalhado = "Atenção",
            iconeTrabalhado = Icons.Default.Timer,
            corTrabalhado = warning,
            iconeStatus = Icons.Default.TrendingDown,
            corStatus = warning
        )

        else -> ResumoVisualStatus(
            tituloTrabalhado = "Trabalhado no dia",
            valorTrabalhado = null,
            subtituloTrabalhado = null,
            iconeTrabalhado = Icons.Default.Schedule,
            corTrabalhado = primary,
            iconeStatus = Icons.Default.Timer,
            corStatus = primary
        )
    }
}

internal fun formatarSaldo(minutos: Int): String {
    val sinal = when {
        minutos > 0 -> "+"
        minutos < 0 -> "-"
        else -> ""
    }

    return "$sinal${formatarMinutos(abs(minutos))}"
}

internal fun formatarMinutos(totalMinutos: Int): String {
    val minutosPositivos = totalMinutos.coerceAtLeast(0)
    val horas = minutosPositivos / 60
    val minutos = minutosPositivos % 60

    return "${horas.toString().padStart(2, '0')}h ${minutos.toString().padStart(2, '0')}min"
}
