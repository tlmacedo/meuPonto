// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCardResumido.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.presentation.components.painel.SplitFlapRow
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.LocalVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixa
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfimApagado

@Composable
internal fun CompactMetricRow(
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
internal fun CompactMetricLine(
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
internal fun CompactMetricLineMaterial3(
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
internal fun CompactMetricLinePainel(
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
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
internal fun CompactMetricLineExtrato(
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
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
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
internal fun CompactMetricLineCtps(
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
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            .background(kraft)
            .border(1.dp, tintaApagada.copy(alpha = 0.3f), RoundedCornerShape(MeuPontoTokens.Raio.Grande))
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
