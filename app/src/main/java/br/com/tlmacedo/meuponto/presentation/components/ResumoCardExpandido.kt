// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCardExpandido.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.layout.IntrinsicSize
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Icon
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
import br.com.tlmacedo.meuponto.presentation.components.painel.SplitFlapRow
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixa
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfimApagado

@Composable
internal fun ExpandedMetricCardsRow(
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
internal fun MetricMiniCard(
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
internal fun MetricMiniCardMaterial3(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande)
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
internal fun MetricMiniCardPainel(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(MeuPontoTokens.Raio.Pequeno)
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
internal fun MetricMiniCardExtrato(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val papel = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaClaro
    val shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande)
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
internal fun MetricMiniCardCtps(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val kraft = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaClaro
    val shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande)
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
