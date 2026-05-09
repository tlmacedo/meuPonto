// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/theme/AppColors.kt
package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Tokens semânticos de cor para o app. Adaptam automaticamente ao tema claro/escuro.
 *
 * Uso: MaterialTheme.appColors.positive
 */
data class AppColors(
    val positive: Color,
    val negative: Color,
    val warning: Color,
    val info: Color,
    val purple: Color,
    val teal: Color,
    val cyan: Color,
    val rose: Color,
    val indigo: Color,
    val indigoContainer: Color,
    val amber: Color,
)

val lightAppColors = AppColors(
    positive = Color(0xFF22C55E),
    negative = Color(0xFFE53935),
    warning = Color(0xFFF59E0B),
    info = Color(0xFF2196F3),
    purple = Color(0xFF9C27B0),
    teal = Color(0xFF00897B),
    cyan = Color(0xFF00BCD4),
    rose = Color(0xFFE91E63),
    indigo = Color(0xFF3949AB),
    indigoContainer = Color(0xFFE8EAF6),
    amber = Color(0xFFFF9800),
)

val darkAppColors = AppColors(
    positive = Color(0xFF34D399),
    negative = Color(0xFFF87171),
    warning = Color(0xFFFBBF24),
    info = Color(0xFF60A5FA),
    purple = Color(0xFFCE93D8),
    teal = Color(0xFF4DB6AC),
    cyan = Color(0xFF26C6DA),
    rose = Color(0xFFF06292),
    indigo = Color(0xFF7986CB),
    indigoContainer = Color(0xFF1A237E),
    amber = Color(0xFFFFB74D),
)

val MaterialTheme.appColors: AppColors
    @Composable
    @ReadOnlyComposable
    get() = if (isSystemInDarkTheme()) darkAppColors else lightAppColors
