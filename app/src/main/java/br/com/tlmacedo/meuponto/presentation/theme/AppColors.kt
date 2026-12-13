// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/theme/AppColors.kt
package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.ui.graphics.luminance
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
    val warningContainer: Color,
    val onWarningContainer: Color,
    val onWarningContainerVariant: Color,
    val warningAccent: Color,
    val warningBlock: Color,
    val onWarningBlock: Color,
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
    warningContainer = Color(0xFFFFF3CD),
    onWarningContainer = Color(0xFF2B2200),
    onWarningContainerVariant = Color(0xFF5C4A00),
    warningAccent = Color(0xFF8A5A00),
    warningBlock = Color(0xFFFFFFFF),
    onWarningBlock = Color(0xFF2B2200),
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
    warningContainer = Color(0xFF3A2F00),
    onWarningContainer = Color(0xFFFFF8E1),
    onWarningContainerVariant = Color(0xFFFFECB3),
    warningAccent = Color(0xFFFFC107),
    warningBlock = Color(0xFFFFF3CD),
    onWarningBlock = Color(0xFF2B2200),
)

// Escuro 1: saldo positivo em verde-água, para não competir com o botão principal.
private val escuro1AppColors = darkAppColors.copy(positive = Escuro1Concluido)

val MaterialTheme.appColors: AppColors
    @Composable
    @ReadOnlyComposable
    get() = when {
        MaterialTheme.colorScheme.primary == Escuro1Destaque -> escuro1AppColors
        isDarkSurface -> darkAppColors
        else -> lightAppColors
    }

/**
 * O fundo do tema ativo é escuro? Usa a luminosidade do fundo, mesmo critério do
 * [br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard].
 */
val isDarkSurface: Boolean
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background.luminance() < 0.35f

