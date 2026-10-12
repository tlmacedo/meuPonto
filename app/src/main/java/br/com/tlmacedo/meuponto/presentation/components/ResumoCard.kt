// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactMetricLine("Trabalhado", workedValue, corTrabalhado)
        CompactMetricLine("Saldo", saldoValue, corSaldo)
        CompactMetricLine("Banco", bancoValue, corBanco)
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
        // Três cartões lado a lado sempre que couberem; só empilha com fonte grande ou área muito estreita.
        val spacing = if (adaptive.isLargeFont) 10.dp else 8.dp
        val forceStack = adaptive.isLargeFont || maxWidth < 250.dp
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.Top
            ) {
                // fillMaxHeight: os três cartões têm a mesma altura mesmo quando um rótulo quebra em duas linhas.
                MetricMiniCard(
                    workedTitle,
                    workedValue,
                    workedIcon,
                    workedColor,
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricMiniCard("Saldo", saldoValue, saldoIcon, saldoColor, Modifier.weight(1f).fillMaxHeight())
                MetricMiniCard(
                    "Banco de horas",
                    bancoValue,
                    Icons.Default.AccountBalance,
                    bancoColor,
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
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
            .padding(horizontal = 6.dp, vertical = 10.dp),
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
        // Empurra o valor para a base: os três valores ficam alinhados mesmo com rótulos de 1 ou 2 linhas.
        Spacer(Modifier.weight(1f, fill = true))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.tabular(),
            color = color,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1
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
