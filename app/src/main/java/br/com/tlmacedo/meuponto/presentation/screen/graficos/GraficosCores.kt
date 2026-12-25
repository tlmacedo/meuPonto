// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosCores.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.appColors

/**
 * Paleta de dados do gráfico (decisão C-80/1): linha, ponto e balão no acento secundário (Pergaminho no Escuro 1,
 * azul no Claro); verde-água acima do zero e vermelho abaixo SOMENTE em Saldo do dia e Banco de horas;
 * os demais tipos preenchem com a cor da linha a 10%. Referência e zero em tracejado neutro.
 * O sinal (+/−) e a posição em relação ao zero também informam, para a cor não ser o único canal.
 */
@Immutable
internal data class ChartColors(
    val line: Color,
    /** Área acima do zero (só tipos por sinal). */
    val areaPositiva: Color,
    /** Área abaixo do zero (só tipos por sinal). */
    val areaNegativa: Color,
    /** Área dos tipos que não pintam por sinal. */
    val areaNeutra: Color,
    val reference: Color,
    val grid: Color,
    val marker: Color,
    val tooltip: Color,
    val tooltipBorda: Color,
    val tooltipData: Color
)

/** Só Saldo do dia e Banco de horas pintam a área por sinal. */
internal fun TipoGraficoUi.pintaPorSinal(): Boolean =
    this == TipoGraficoUi.SALDO_DO_DIA || this == TipoGraficoUi.BANCO_DE_HORAS

@Composable
internal fun chartColors(): ChartColors {
    val scheme = MaterialTheme.colorScheme
    val linha = acentoSecundario()
    return ChartColors(
        line = linha,
        areaPositiva = MaterialTheme.appColors.positive.copy(alpha = 0.24f),
        areaNegativa = MaterialTheme.appColors.negative.copy(alpha = 0.24f),
        areaNeutra = linha.copy(alpha = 0.10f),
        reference = scheme.onSurfaceVariant,
        grid = scheme.outlineVariant.copy(alpha = 0.35f),
        marker = scheme.onSurface,
        tooltip = scheme.surfaceContainerHighest,
        tooltipBorda = scheme.outlineVariant,
        tooltipData = scheme.onSurfaceVariant
    )
}
