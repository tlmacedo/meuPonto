// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/theme/PremiumThemeTokens.kt
package br.com.tlmacedo.meuponto.presentation.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

data class PremiumThemeTokens(
    val backgroundBrush: Brush,
    val cardBrush: Brush,
    val cardBorder: Color,
    val elevatedCardBrush: Brush,
    val iconContainerBrush: Brush,
    val primaryGlow: Color,
    val successGlow: Color,
    val dangerGlow: Color,
    val warningGlow: Color,
    val purpleGlow: Color
)

// Premium: superfícies sólidas em degraus tonais, borda fina no lugar de brilho.
// O fundo tem só uma vinheta quase imperceptível (variação de poucos pontos de luminosidade).
val DarkPremiumTokens = PremiumThemeTokens(
    backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F1622),
            Color(0xFF0A0F19)
        )
    ),
    cardBrush = SolidColor(Color(0xFF131B2A)),
    elevatedCardBrush = SolidColor(Color(0xFF19233A)),
    iconContainerBrush = SolidColor(Color(0xFF1C2742)),
    cardBorder = Color(0xFF243049),
    primaryGlow = Color(0xFF7C94FF),
    successGlow = Color(0xFF34D399),
    dangerGlow = Color(0xFFF87171),
    warningGlow = Color(0xFFFBBF24),
    purpleGlow = Color(0xFFB794F6)
)

// Escuro 1: superfícies em degraus sobre o Preto Cadeado, sem azul.
val Escuro1PremiumTokens = DarkPremiumTokens.copy(
    backgroundBrush = SolidColor(Escuro1Fundo),
    cardBrush = SolidColor(Color(0xFF16181D)),
    elevatedCardBrush = SolidColor(Color(0xFF1D2026)),
    iconContainerBrush = SolidColor(Color(0xFF23262D)),
    cardBorder = Color(0xFF2A2D34),
    primaryGlow = Escuro1Texto,
    successGlow = Escuro1Concluido
)

val LightPremiumTokens = PremiumThemeTokens(
    backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF8FAFD),
            Color(0xFFF3F6FA)
        )
    ),
    cardBrush = SolidColor(Color(0xFFFFFFFF)),
    elevatedCardBrush = SolidColor(Color(0xFFFFFFFF)),
    iconContainerBrush = SolidColor(Color(0xFFE9EEFF)),
    cardBorder = Color(0xFFE1E7F0),
    primaryGlow = Color(0xFF3059E3),
    successGlow = Color(0xFF0F9D74),
    dangerGlow = Color(0xFFDC3545),
    warningGlow = Color(0xFFD97706),
    purpleGlow = Color(0xFF7C3AED)
)

val LocalPremiumTokens = staticCompositionLocalOf {
    DarkPremiumTokens
}
