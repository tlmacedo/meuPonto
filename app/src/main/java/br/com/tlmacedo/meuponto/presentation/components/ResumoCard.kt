// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.presentation.components.painel.SplitFlapRow
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import br.com.tlmacedo.meuponto.presentation.theme.LocalVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.PainelAmbar
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixa
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfim
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfimApagado
import br.com.tlmacedo.meuponto.presentation.theme.PainelVerde
import br.com.tlmacedo.meuponto.presentation.theme.PainelVermelho
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.floor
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
    isResumoDiaCalculando: Boolean = false,
    isBancoHorasCalculando: Boolean = false,
    classificacaoDia: String? = null,
    estilo: EstiloResumoDia = EstiloResumoDia.EXPANDIDO,
    onToggleExpandido: () -> Unit = {},
    isResumoBotaoRegistroFixo: Boolean = false,
    onToggleResumoBotaoRegistroFixo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = LocalAppThemeController.current
    val adaptive = LocalAdaptiveInfo.current
    val isPainel = LocalVisualStyle.current == AppVisualStyle.PAINEL_AEROPORTO

    val minutosTrabalhados =
        horasTrabalhadasCalculadasMinutos ?: resumoDia.horasTrabalhadasComAndamentoMinutos
    val saldoDiaMinutos = saldoDiaCalculadoMinutos ?: resumoDia.saldoDiaComAndamentoMinutos
    val bancoTotalMinutos = bancoHorasCalculadoMinutos
        ?: (bancoHoras.saldoTotalMinutos + saldoDiaMinutos - resumoDia.saldoDiaMinutos)

    val temAbono = tempoAbonadoMinutos > 0
    val minutosComputados =
        if (temAbono) minutosTrabalhados + tempoAbonadoMinutos else minutosTrabalhados

    val valorCalculando = "--h --min"
    val jornadaMinutos = resumoDia.cargaHorariaEfetivaMinutos
    val progressoTrabalhado = if (jornadaMinutos > 0) {
        minutosComputados.toFloat() / jornadaMinutos.toFloat()
    } else {
        0f
    }

    val status = resumoDiaStatus(resumoDia)

    val workedDisplayValue = if (isResumoDiaCalculando) {
        valorCalculando
    } else {
        status.valorTrabalhado ?: formatarMinutos(minutosComputados)
    }

    val saldoDisplayValue = if (isResumoDiaCalculando) {
        valorCalculando
    } else {
        formatarSaldo(saldoDiaMinutos)
    }

    val bancoDisplayValue = if (isBancoHorasCalculando) {
        valorCalculando
    } else {
        formatarSaldo(bancoTotalMinutos)
    }

    val isMinimizado = estilo == EstiloResumoDia.MINIMIZADO
    val horizontalPadding = when {
        adaptive.isVeryLargeFont -> 14.dp
        theme.isPremium -> 18.dp
        else -> 16.dp
    }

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
                    horizontal = horizontalPadding,
                    // MINIMIZADO: card deve ficar com a menor altura possível (só alfinete,
                    // seta e barra de progresso) — respiro vertical bem menor que os outros
                    // estilos, sem cortar o alfinete (32dp) nem a seta de expandir (22dp).
                    vertical = if (isMinimizado) 4.dp else horizontalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(
                when {
                    isMinimizado -> 4.dp
                    adaptive.isLargeFont -> 12.dp
                    else -> 14.dp
                }
            )
        ) {
            ResumoHeader(
                resumoDia = resumoDia,
                status = status,
                jornadaMinutos = jornadaMinutos,
                classificacaoDia = classificacaoDia,
                estilo = estilo,
                onToggle = onToggleExpandido,
                isResumoBotaoRegistroFixo = isResumoBotaoRegistroFixo,
                onToggleResumoBotaoRegistroFixo = onToggleResumoBotaoRegistroFixo
            )

            // MINIMIZADO não exibe nenhuma métrica — pular o AnimatedContent inteiro (em vez
            // de deixá-lo vazio) evita que o espaçamento entre itens do Column conte um gap
            // extra para um conteúdo que não desenha nada.
            if (!isMinimizado) {
            AnimatedContent(
                targetState = estilo,
                transitionSpec = {
                    fadeIn(animationSpec = tween(durationMillis = 160)) togetherWith
                            fadeOut(animationSpec = tween(durationMillis = 120)) using
                            SizeTransform(clip = false)
                },
                label = "ResumoCardMetrics"
            ) { estiloAtual ->
                if (estiloAtual == EstiloResumoDia.EXPANDIDO) {
                    ExpandedMetricCardsRow(
                        workedTitle = if (temAbono) "Total computado" else status.tituloTrabalhado,
                        workedValue = workedDisplayValue,
                        workedIcon = status.iconeTrabalhado,
                        workedColor = if (isPainel) PainelMarfim else status.corTrabalhado,
                        saldoValue = saldoDisplayValue,
                        saldoIcon = when {
                            saldoDiaMinutos > 0 -> Icons.Default.TrendingUp
                            saldoDiaMinutos < 0 -> Icons.Default.TrendingDown
                            else -> Icons.Default.TrendingFlat
                        },
                        saldoColor = when {
                            saldoDiaMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.positive
                            saldoDiaMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelMarfim else MaterialTheme.colorScheme.primary
                        },
                        bancoValue = bancoDisplayValue,
                        bancoColor = when {
                            bancoTotalMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.purple
                            bancoTotalMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelAmbar else MaterialTheme.colorScheme.primary
                        }
                    )
                } else if (estiloAtual == EstiloResumoDia.COMPACTO) {
                    CompactMetricRow(
                        workedValue = workedDisplayValue,
                        saldoValue = saldoDisplayValue,
                        bancoValue = bancoDisplayValue,
                        corTrabalhado = if (isPainel) PainelMarfim else status.corTrabalhado,
                        corSaldo = when {
                            saldoDiaMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.positive
                            saldoDiaMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelMarfim else MaterialTheme.colorScheme.primary
                        },
                        corBanco = when {
                            bancoTotalMinutos > 0 -> if (isPainel) PainelVerde else MaterialTheme.appColors.purple
                            bancoTotalMinutos < 0 -> if (isPainel) PainelVermelho else MaterialTheme.appColors.negative
                            else -> if (isPainel) PainelAmbar else MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
            }

            // Barra de progresso única com escala de horas
            if (jornadaMinutos > 0 && !isResumoDiaCalculando) {
                ResumoProgressBar(
                    minutosComputados = minutosComputados,
                    jornadaMinutos = jornadaMinutos,
                    corProgresso = status.corTrabalhado,
                    compact = estilo != EstiloResumoDia.EXPANDIDO
                )
            }

        }
    }
}

@Composable
private fun CompactMetricRow(
    workedValue: String,
    saldoValue: String,
    bancoValue: String,
    corTrabalhado: Color,
    corSaldo: Color,
    corBanco: Color
) {
    val adaptive = LocalAdaptiveInfo.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // Lado a lado é a leitura padrão; fonte muito grande ou área estreita voltam para linhas.
        val empilhar = adaptive.isLargeFont || maxWidth < 300.dp
        if (empilhar) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactMetricLine("Trabalhado", workedValue, corTrabalhado)
                CompactMetricLine("Saldo", saldoValue, corSaldo)
                CompactMetricLine("Banco de horas", bancoValue, corBanco)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactMetricCell("Trabalhado", workedValue, corTrabalhado, Modifier.weight(1f))
                CompactMetricCell("Saldo", saldoValue, corSaldo, Modifier.weight(1f))
                CompactMetricCell("Banco de horas", bancoValue, corBanco, Modifier.weight(1f))
            }
        }
    }
}

/** Uma métrica do resumo em coluna: rótulo acima, valor abaixo; acompanha o visual escolhido. */
@Composable
private fun CompactMetricCell(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val estilo = LocalVisualStyle.current
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val fundo: Color?
    val borda: Color?
    val corRotulo: Color
    when (estilo) {
        AppVisualStyle.PAINEL_AEROPORTO -> { fundo = PainelCaixa; borda = null; corRotulo = PainelMarfimApagado }
        AppVisualStyle.EXTRATO_BANCARIO -> {
            fundo = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelClaro
            borda = null
            corRotulo = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaClaro
        }
        AppVisualStyle.CARTEIRA_TRABALHO -> {
            corRotulo = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaClaro
            fundo = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftClaro
            borda = corRotulo.copy(alpha = 0.3f)
        }
        AppVisualStyle.MATERIAL3 -> { fundo = null; borda = null; corRotulo = MaterialTheme.colorScheme.onSurfaceVariant }
    }
    val forma = RoundedCornerShape(16.dp)
    val painel = estilo != AppVisualStyle.MATERIAL3
    Column(
        modifier = modifier
            .then(if (fundo != null) Modifier.clip(forma).background(fundo) else Modifier)
            .then(if (borda != null) Modifier.border(1.dp, borda, forma) else Modifier)
            .padding(horizontal = 6.dp, vertical = if (painel) 8.dp else 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = if (painel) label.substringBefore(" de ").uppercase() else label,
            style = MaterialTheme.typography.labelSmall,
            color = corRotulo,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (estilo == AppVisualStyle.PAINEL_AEROPORTO) {
            SplitFlapRow(text = value, charWidth = 11.dp, charHeight = 17.dp, gap = 1.dp, textColor = color)
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontFamily = if (estilo == AppVisualStyle.EXTRATO_BANCARIO) androidx.compose.ui.text.font.FontFamily.Monospace else null,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpandedMetricCardsRow(
    workedTitle: String,
    workedValue: String,
    workedIcon: ImageVector,
    workedColor: Color,
    saldoValue: String,
    saldoIcon: ImageVector,
    saldoColor: Color,
    bancoValue: String,
    bancoColor: Color
) {
    val adaptive = LocalAdaptiveInfo.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val spacing = if (adaptive.isLargeFont) 10.dp else 12.dp
        val forceStack = maxWidth < 340.dp || (adaptive.isVeryLargeFont && maxWidth < 430.dp)
        if (forceStack) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                MetricMiniCard(
                    "Trabalhado",
                    workedValue,
                    workedIcon,
                    workedColor,
                    Modifier.fillMaxWidth()
                )
                MetricMiniCard("Saldo", saldoValue, saldoIcon, saldoColor, Modifier.fillMaxWidth())
                MetricMiniCard(
                    "Banco",
                    bancoValue,
                    Icons.Default.AccountBalance,
                    bancoColor,
                    Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.Top
            ) {
                MetricMiniCard(
                    workedTitle,
                    workedValue,
                    workedIcon,
                    workedColor,
                    Modifier.weight(1f)
                )
                MetricMiniCard("Saldo", saldoValue, saldoIcon, saldoColor, Modifier.weight(1f))
                MetricMiniCard(
                    "Banco",
                    bancoValue,
                    Icons.Default.AccountBalance,
                    bancoColor,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    when (LocalVisualStyle.current) {
        AppVisualStyle.PAINEL_AEROPORTO -> MetricMiniCardPainel(title, value, icon, color, modifier)
        AppVisualStyle.EXTRATO_BANCARIO -> MetricMiniCardExtrato(title, value, icon, color, modifier)
        AppVisualStyle.CARTEIRA_TRABALHO -> MetricMiniCardCtps(title, value, icon, color, modifier)
        AppVisualStyle.MATERIAL3 -> MetricMiniCardMaterial3(title, value, icon, color, modifier)
    }
}

@Composable
private fun MetricMiniCardMaterial3(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f), shape)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MetricMiniCardPainel(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(PainelCaixa)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = PainelMarfimApagado,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = 0.8.sp,
                textAlign = TextAlign.Center
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val charW = (maxWidth / value.length.coerceAtLeast(1)).coerceIn(11.dp, 18.dp)
            SplitFlapRow(
                text = value,
                charWidth = charW,
                charHeight = charW * 1.5f,
                gap = 1.dp,
                textColor = color,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun MetricMiniCardExtrato(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val papel = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaClaro
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(papel)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tintaApagada,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            letterSpacing = 0.6.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MetricMiniCardCtps(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val kraft = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaClaro
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(kraft)
            .border(1.dp, tintaApagada.copy(alpha = 0.3f), shape)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tintaApagada,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            letterSpacing = 0.6.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompactMetricLine(
    label: String,
    value: String,
    color: Color
) {
    when (LocalVisualStyle.current) {
        AppVisualStyle.PAINEL_AEROPORTO -> CompactMetricLinePainel(label, value, color)
        AppVisualStyle.EXTRATO_BANCARIO -> CompactMetricLineExtrato(label, value, color)
        AppVisualStyle.CARTEIRA_TRABALHO -> CompactMetricLineCtps(label, value, color)
        AppVisualStyle.MATERIAL3 -> CompactMetricLineMaterial3(label, value, color)
    }
}

@Composable
private fun CompactMetricLineMaterial3(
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

@Composable
private fun CompactMetricLinePainel(
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PainelCaixa)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = PainelMarfimApagado,
            letterSpacing = 0.8.sp
        )
        SplitFlapRow(
            text = value,
            charWidth = 12.dp,
            charHeight = 18.dp,
            gap = 1.dp,
            textColor = color
        )
    }
}

@Composable
private fun CompactMetricLineExtrato(
    label: String,
    value: String,
    color: Color
) {
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val papel = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaClaro
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(papel)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tintaApagada,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun CompactMetricLineCtps(
    label: String,
    value: String,
    color: Color
) {
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val kraft = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaClaro
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(kraft)
            .border(1.dp, tintaApagada.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tintaApagada,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            )

            // Segmentos reais (Usando Row com weights para precisão)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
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
    estilo: EstiloResumoDia,
    onToggle: () -> Unit,
    isResumoBotaoRegistroFixo: Boolean,
    onToggleResumoBotaoRegistroFixo: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val isMinimizado = estilo == EstiloResumoDia.MINIMIZADO

    // Ícone/descrição refletem a ação do PRÓXIMO toque no ciclo
    // Expandido -> Compacto -> Minimizado -> Expandido.
    val (chevronIcon, chevronDescricao) = when (estilo) {
        EstiloResumoDia.EXPANDIDO -> Icons.Default.ExpandLess to "Recolher para compacto"
        EstiloResumoDia.COMPACTO -> Icons.Default.UnfoldLess to "Minimizar"
        EstiloResumoDia.MINIMIZADO -> Icons.Default.ExpandMore to "Expandir"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onToggleResumoBotaoRegistroFixo,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isResumoBotaoRegistroFixo) {
                            Icons.Default.PushPin
                        } else {
                            Icons.Outlined.PushPin
                        },
                        contentDescription = if (isResumoBotaoRegistroFixo) {
                            "Resumo e botão de registro fixados. Toque para soltar."
                        } else {
                            "Fixar resumo e botão de registro no topo."
                        },
                        tint = if (isResumoBotaoRegistroFixo) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (!isMinimizado) {
                    Text(
                        text = "Resumo do Dia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
            }

            if (!isMinimizado) {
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
        }

        Icon(
            imageVector = chevronIcon,
            contentDescription = chevronDescricao,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(22.dp)
                .clickable(role = Role.Button) { onToggle() }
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
