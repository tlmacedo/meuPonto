// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveMetricGrid
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ResumoCard(
    resumoDia: ResumoDia,
    bancoHoras: BancoHoras,
    horaAtual: LocalTime = LocalTime.now(),
    versaoJornada: VersaoJornada? = null,
    dataHoraInicioContador: LocalDateTime? = null,
    mostrarContador: Boolean = false,
    horasTrabalhadasCalculadasMinutos: Int? = null,
    tempoAbonadoMinutos: Int = 0,
    saldoDiaCalculadoMinutos: Int? = null,
    bancoHorasCalculadoMinutos: Int? = null,
    classificacaoDia: String? = null,
    isExpandido: Boolean = true,
    onToggleExpandido: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = LocalAppThemeController.current
    val adaptive = LocalAdaptiveInfo.current

    val minutosTrabalhados =
        horasTrabalhadasCalculadasMinutos ?: resumoDia.horasTrabalhadasComAndamentoMinutos
    val saldoDiaMinutos = saldoDiaCalculadoMinutos ?: resumoDia.saldoDiaComAndamentoMinutos
    val bancoTotalMinutos = bancoHorasCalculadoMinutos
        ?: (bancoHoras.saldoTotalMinutos + saldoDiaMinutos - resumoDia.saldoDiaMinutos)

    val temAbono = tempoAbonadoMinutos > 0
    val minutosComputados =
        if (temAbono) minutosTrabalhados + tempoAbonadoMinutos else minutosTrabalhados

    val jornadaMinutos = resumoDia.cargaHorariaEfetivaMinutos
    val progressoTrabalhado = if (jornadaMinutos > 0) {
        minutosComputados.toFloat() / jornadaMinutos.toFloat()
    } else {
        0f
    }

    val status = resumoDiaStatus(resumoDia)

    ThemedCard(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = tween(durationMillis = 240)
                )
                .padding(
                    when {
                        adaptive.isVeryLargeFont -> 14.dp
                        theme.isPremium -> 18.dp
                        else -> 16.dp
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(if (adaptive.isLargeFont) 12.dp else 14.dp)
        ) {
            ResumoHeader(
                resumoDia = resumoDia,
                status = status,
                jornadaMinutos = jornadaMinutos,
                classificacaoDia = classificacaoDia,
                isExpandido = isExpandido,
                onToggle = onToggleExpandido
            )

            AnimatedContent(
                targetState = isExpandido,
                transitionSpec = {
                    fadeIn(animationSpec = tween(durationMillis = 160)) togetherWith
                            fadeOut(animationSpec = tween(durationMillis = 120)) using
                            SizeTransform(clip = false)
                },
                label = "ResumoCardMetrics"
            ) {
                if (it) {
                    AdaptiveMetricGrid(
                        modifier = Modifier.fillMaxWidth(),
                        itemSpacing = if (adaptive.isLargeFont) 10.dp else 12.dp,
                        preferRowInCompact = true,
                        minRowWidth = 300.dp,
                        content = {
                        ResumoMetricItem(
                            modifier = Modifier.weight(1f),
                            stacked = false,
                            title = if (temAbono) "Total computado" else status.tituloTrabalhado,
                            value = status.valorTrabalhado ?: formatarMinutos(minutosComputados),
                            subtitle = "",
//                    when {
//                        status.valorTrabalhado != null -> status.subtituloTrabalhado
//                        temAbono -> "${formatarMinutos(minutosTrabalhados)} + ${
//                            formatarMinutos(
//                                tempoAbonadoMinutos
//                            )
//                        } abono"
//
//                        jornadaMinutos > 0 -> "${(progressoTrabalhado * 100f).roundToInt()}% da meta"
//                        else -> status.subtituloTrabalhado
//                    },
                            icon = status.iconeTrabalhado,
                            color = status.corTrabalhado
                        )

                        ResumoMetricItem(
                            modifier = Modifier.weight(1f),
                            stacked = false,
                            title = "Saldo do dia",
                            value = formatarSaldo(saldoDiaMinutos),
                            subtitle = "",
//                        when {
//                        saldoDiaMinutos > 0 -> "Positivo"
//                        saldoDiaMinutos < 0 -> "Negativo"
//                        else -> "Neutro"
//                    },
                            icon = when {
                                saldoDiaMinutos > 0 -> Icons.Default.TrendingUp
                                saldoDiaMinutos < 0 -> Icons.Default.TrendingDown
                                else -> Icons.Default.TrendingFlat
                            },
                            color = when {
                                saldoDiaMinutos > 0 -> MaterialTheme.appColors.positive
                                saldoDiaMinutos < 0 -> MaterialTheme.appColors.negative
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )

                        ResumoMetricItem(
                            modifier = Modifier.weight(1f),
                            stacked = false,
                            title = "Banco de horas",
                            value = formatarSaldo(bancoTotalMinutos),
                            subtitle = "", // "Acumulado",
                            icon = Icons.Default.AccountBalance,
                            color = when {
                                bancoTotalMinutos > 0 -> MaterialTheme.appColors.purple
                                bancoTotalMinutos < 0 -> MaterialTheme.appColors.negative
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                        },
                        stackedContent = {
                            ResumoMetricItem(
                                modifier = Modifier.fillMaxWidth(),
                                stacked = true,
                                title = if (temAbono) "Total computado" else status.tituloTrabalhado,
                                value = status.valorTrabalhado
                                    ?: formatarMinutos(minutosComputados),
                                subtitle = null,
                                icon = status.iconeTrabalhado,
                                color = status.corTrabalhado
                            )
                            ResumoMetricItem(
                                modifier = Modifier.fillMaxWidth(),
                                stacked = true,
                                title = "Saldo do dia",
                                value = formatarSaldo(saldoDiaMinutos),
                                subtitle = null,
                                icon = when {
                                    saldoDiaMinutos > 0 -> Icons.Default.TrendingUp
                                    saldoDiaMinutos < 0 -> Icons.Default.TrendingDown
                                    else -> Icons.Default.TrendingFlat
                                },
                                color = when {
                                    saldoDiaMinutos > 0 -> MaterialTheme.appColors.positive
                                    saldoDiaMinutos < 0 -> MaterialTheme.appColors.negative
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                            ResumoMetricItem(
                                modifier = Modifier.fillMaxWidth(),
                                stacked = true,
                                title = "Banco de horas",
                                value = formatarSaldo(bancoTotalMinutos),
                                subtitle = null,
                                icon = Icons.Default.AccountBalance,
                                color = when {
                                    bancoTotalMinutos > 0 -> MaterialTheme.appColors.purple
                                    bancoTotalMinutos < 0 -> MaterialTheme.appColors.negative
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    )
                } else {
                    CompactMetricRow(
                        minutosTrabalhados = minutosComputados,
                        saldoDiaMinutos = saldoDiaMinutos,
                        bancoTotalMinutos = bancoTotalMinutos,
                        corTrabalhado = status.corTrabalhado,
                        corSaldo = when {
                            saldoDiaMinutos > 0 -> MaterialTheme.appColors.positive
                            saldoDiaMinutos < 0 -> MaterialTheme.appColors.negative
                            else -> MaterialTheme.colorScheme.primary
                        },
                        corBanco = when {
                            bancoTotalMinutos > 0 -> MaterialTheme.appColors.purple
                            bancoTotalMinutos < 0 -> MaterialTheme.appColors.negative
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            // Barra de progresso única com escala de horas
            if (jornadaMinutos > 0) {
                ResumoProgressBar(
                    minutosComputados = minutosComputados,
                    jornadaMinutos = jornadaMinutos,
                    corProgresso = status.corTrabalhado,
                    compact = !isExpandido
                )
            }

        }
    }
}

@Composable
private fun CompactMetricRow(
    minutosTrabalhados: Int,
    saldoDiaMinutos: Int,
    bancoTotalMinutos: Int,
    corTrabalhado: Color,
    corSaldo: Color,
    corBanco: Color
) {
    val adaptive = LocalAdaptiveInfo.current
    if (adaptive.isVeryLargeFont || adaptive.screenWidthDp < 380) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactMetricLine("Trabalhado", formatarMinutos(minutosTrabalhados), corTrabalhado)
            CompactMetricLine("Saldo", formatarSaldo(saldoDiaMinutos), corSaldo)
            CompactMetricLine("Banco", formatarSaldo(bancoTotalMinutos), corBanco)
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Trabalhado",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatarMinutos(minutosTrabalhados),
                style = MaterialTheme.typography.titleSmall,
                color = corTrabalhado,
                fontWeight = FontWeight.ExtraBold
            )
        }
        VerticalDivider(modifier = Modifier.height(32.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Saldo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatarSaldo(saldoDiaMinutos),
                style = MaterialTheme.typography.titleSmall,
                color = corSaldo,
                fontWeight = FontWeight.ExtraBold
            )
        }
        VerticalDivider(modifier = Modifier.height(32.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Banco",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatarSaldo(bancoTotalMinutos),
                style = MaterialTheme.typography.titleSmall,
                color = corBanco,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun CompactMetricLine(
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Barra de progresso única com múltiplos segmentos para mostrar tempo trabalhado,
 * saldo positivo (extra) e tempo faltante em cores distintas.
 */
@Composable
private fun ResumoProgressBar(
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

    val porcentagemJornada = if (jornadaMinutos > 0) {
        (minutosComputados.toFloat() / jornadaMinutos.toFloat() * 100).roundToInt()
    } else 0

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
                        fontSize = 10.sp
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
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            )

            // Segmentos reais (Usando Row com weights para precisão)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(4.dp))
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
                    fontSize = 9.sp
                )

                // Marcadores intermediários (a cada hora ou 2h se for muito longo)
                val passo = if (horasParaMostrar > 10) 2 else 1
                (passo until horasParaMostrar step passo).forEach { hora ->
                    Text(
                        text = "${hora}h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = if (totalMinutosBarra % 60 == 0) "${horasParaMostrar}h" else formatarMinutosSimplificado(
                        totalMinutosBarra
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    fontSize = 9.sp
                )
            }
        }
    }
}

private fun formatarMinutosSimplificado(totalMinutos: Int): String {
    val h = totalMinutos / 60
    val m = totalMinutos % 60
    return if (m == 0) "${h}h" else "${h}h${m}m"
}

@Composable
private fun ResumoHeader(
    resumoDia: ResumoDia,
    status: ResumoVisualStatus,
    jornadaMinutos: Int,
    classificacaoDia: String?,
    isExpandido: Boolean,
    onToggle: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Resumo do Dia",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = status.iconeStatus,
                    contentDescription = null,
                    tint = status.corStatus,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(Modifier.width(4.dp))

                Text(
                    text = if (resumoDia.isNormal) {
                        classificacaoDia ?: "Dia Útil"
                    } else {
                        "${resumoDia.tipoAusencia?.descricao} • Sem jornada obrigatória"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = if (adaptive.isLargeFont) 2 else 1
                )
            }
        }

        Icon(
            imageVector = if (isExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpandido) "Recolher" else "Expandir",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(22.dp)
                .clickable { onToggle() }
        )
    }
}

@Composable
private fun ResumoMetricItem(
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
private fun PremiumGlowIcon(
    icon: ImageVector,
    color: Color,
    size: Int,
    iconSize: Int
) {
    val theme = LocalAppThemeController.current
    val tokens = LocalPremiumTokens.current

    val backgroundBrush = when {
        theme.isPremium -> Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = 0.34f),
                color.copy(alpha = 0.16f),
                Color.Transparent
            )
        )

        theme.isDarkula -> Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = 0.26f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            )
        )

        else -> Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = 0.18f),
                color.copy(alpha = 0.10f)
            )
        )
    }

    Box(
        modifier = Modifier
            .size(size.dp)
            .then(
                if (theme.isPremium) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = color.copy(alpha = 0.18f),
                        spotColor = tokens.primaryGlow.copy(alpha = 0.22f)
                    )
                } else {
                    Modifier
                }
            )
            .background(backgroundBrush, CircleShape),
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
private data class ResumoVisualStatus(
    val tituloTrabalhado: String,
    val valorTrabalhado: String?,
    val subtituloTrabalhado: String?,
    val iconeTrabalhado: ImageVector,
    val corTrabalhado: Color,
    val iconeStatus: ImageVector,
    val corStatus: Color
)

@Composable
private fun resumoDiaStatus(resumoDia: ResumoDia): ResumoVisualStatus {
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

private fun formatarSaldo(minutos: Int): String {
    val sinal = when {
        minutos > 0 -> "+"
        minutos < 0 -> "-"
        else -> ""
    }

    return "$sinal${formatarMinutos(abs(minutos))}"
}

private fun formatarMinutos(totalMinutos: Int): String {
    val minutosPositivos = totalMinutos.coerceAtLeast(0)
    val horas = minutosPositivos / 60
    val minutos = minutosPositivos % 60

    return "${horas.toString().padStart(2, '0')}h ${minutos.toString().padStart(2, '0')}min"
}
