// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCardValores.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.tabular

/** Um valor rotulado do resumo (trabalhado, saldo, banco). */
internal data class ValorResumo(val rotulo: String, val valor: String, val cor: Color)

/** Cor semântica de um saldo: sobra, falta ou zerado. */
@Composable
internal fun corDoSaldo(minutos: Int): Color = when {
    minutos > 0 -> MaterialTheme.appColors.positive
    minutos < 0 -> MaterialTheme.appColors.negative
    else -> MaterialTheme.colorScheme.onSurface
}

/** Número grande do dia e o texto ao lado (ou abaixo, quando não couber). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NumeroGrandeResumo(valor: String, complemento: String?, cor: Color) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = valor,
            style = MaterialTheme.typography.headlineLarge.tabular(),
            fontWeight = FontWeight.ExtraBold,
            color = cor
        )
        if (complemento != null) {
            Text(
                text = complemento,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Expandido: valores em colunas; empilhados com fonte grande, sem cartões dentro do cartão. */
@Composable
internal fun ValoresExpandidos(valores: List<ValorResumo>) {
    if (LocalAdaptiveInfo.current.isLargeFont) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            valores.forEach { Coluna(it) }
        }
    } else {
        // Pela base: um rótulo que quebre em duas linhas não desalinha o valor dos vizinhos.
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            valores.forEach { Coluna(it, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Coluna(v: ValorResumo, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = v.rotulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = v.valor,
            style = MaterialTheme.typography.titleSmall.tabular(),
            fontWeight = FontWeight.ExtraBold,
            color = v.cor
        )
    }
}

/** Resumido: saldo e banco em uma linha, quebrando quando não couber. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ValoresEmLinha(valores: List<ValorResumo>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        valores.forEach { v ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = v.rotulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline()
                )
                Text(
                    text = v.valor,
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    fontWeight = FontWeight.ExtraBold,
                    color = v.cor,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
    }
}
