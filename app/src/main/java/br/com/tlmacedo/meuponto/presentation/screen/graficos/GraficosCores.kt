// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosCores.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

@Immutable
internal data class ChartColors(
    val line: androidx.compose.ui.graphics.Color,
    val fillTop: androidx.compose.ui.graphics.Color,
    val fillBottom: androidx.compose.ui.graphics.Color,
    val reference: androidx.compose.ui.graphics.Color,
    val grid: androidx.compose.ui.graphics.Color,
    val marker: androidx.compose.ui.graphics.Color,
    val tooltip: androidx.compose.ui.graphics.Color,
    val tooltipText: androidx.compose.ui.graphics.Color
)

@Composable
internal fun chartColors(): ChartColors {
    val scheme = MaterialTheme.colorScheme
    return ChartColors(
        line = scheme.primary,
        fillTop = scheme.primary.copy(alpha = 0.35f),
        fillBottom = scheme.primary.copy(alpha = 0.04f),
        reference = scheme.error,
        grid = scheme.outlineVariant.copy(alpha = 0.35f),
        marker = scheme.onSurface,
        tooltip = scheme.surfaceContainerHighest,
        tooltipText = scheme.onSurface
    )
}
