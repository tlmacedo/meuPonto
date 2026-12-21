// path: app/src/main/java/br/com/tlmacedo/meuponto/presentation/widget/WidgetThemePalettes.kt
package br.com.tlmacedo.meuponto.presentation.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.glance.unit.ColorProvider
import br.com.tlmacedo.meuponto.presentation.theme.DarkError
import br.com.tlmacedo.meuponto.presentation.theme.Error
import br.com.tlmacedo.meuponto.presentation.theme.Escuro1Destaque
import br.com.tlmacedo.meuponto.presentation.theme.Escuro1Fundo
import br.com.tlmacedo.meuponto.presentation.theme.Escuro1Texto
import br.com.tlmacedo.meuponto.presentation.theme.Escuro1TextoApagado
import br.com.tlmacedo.meuponto.presentation.theme.SidiaMediumGray
import br.com.tlmacedo.meuponto.presentation.theme.SidiaNavy

/** Cores de texto da prévia na tela de configuração: (título, valor) conforme a luminância do fundo. */
internal fun coresTextoPreviaWidget(corFundo: Int): Pair<Color, Color> =
    if (Color(corFundo).luminance() < 0.5f) Escuro1TextoApagado to Escuro1Texto
    else SidiaMediumGray to SidiaNavy

internal data class WidgetThemePalette(
    val id: String,
    val background: ColorProvider,
    val surface: ColorProvider,
    val surfaceAlt: ColorProvider,
    val border: ColorProvider,
    val primary: ColorProvider,
    val primarySoft: ColorProvider,
    val accentPink: ColorProvider,
    val accentPinkSoft: ColorProvider,
    val accentGreen: ColorProvider,
    val accentGreenSoft: ColorProvider,
    val accentBlue: ColorProvider,
    val accentBlueSoft: ColorProvider,
    val accentOrange: ColorProvider,
    val textPrimary: ColorProvider,
    val textSecondary: ColorProvider,
    val tagBg: ColorProvider,
    val textPrimaryArgb: Int,
    val textSecondaryArgb: Int,
    val accentPinkArgb: Int
)

internal object WidgetThemePalettes { // padrão visual Escuro 1 do app: neutros + verde/vermelho só semânticos (2026-12-20)
    val PremiumDark = WidgetThemePalette(
        id = "premium_dark",
        background = ColorProvider(Escuro1Fundo.copy(alpha = 0.9f)),
        surface = ColorProvider(Color(0xFF1D2026)),
        surfaceAlt = ColorProvider(Color(0xFF23262D)),
        border = ColorProvider(Color(0xFF2A2D34)),
        primary = ColorProvider(Escuro1Texto),
        primarySoft = ColorProvider(Escuro1Texto.copy(alpha = 0.12f)),
        accentPink = ColorProvider(DarkError),
        accentPinkSoft = ColorProvider(DarkError.copy(alpha = 0.2f)),
        accentGreen = ColorProvider(Escuro1Destaque),
        accentGreenSoft = ColorProvider(Escuro1Destaque.copy(alpha = 0.2f)),
        accentBlue = ColorProvider(Escuro1TextoApagado),
        accentBlueSoft = ColorProvider(Escuro1Texto.copy(alpha = 0.07f)),
        accentOrange = ColorProvider(Escuro1Texto),
        textPrimary = ColorProvider(Escuro1Texto),
        textSecondary = ColorProvider(Escuro1TextoApagado),
        tagBg = ColorProvider(Escuro1Texto.copy(alpha = 0.1f)),
        textPrimaryArgb = 0xFFE6DCC8.toInt(),
        textSecondaryArgb = 0xFFA9A18F.toInt(),
        accentPinkArgb = 0xFFF87171.toInt()
    )

    val Light = WidgetThemePalette(
        id = "light",
        background = ColorProvider(Color(0xE6F7F8FA)),
        surface = ColorProvider(Color(0xFFFFFFFF)),
        surfaceAlt = ColorProvider(Color(0xCCEEF1F5)),
        border = ColorProvider(Color(0xFFC6CCD6)),
        primary = ColorProvider(SidiaNavy),
        primarySoft = ColorProvider(SidiaNavy.copy(alpha = 0.08f)),
        accentPink = ColorProvider(Error),
        accentPinkSoft = ColorProvider(Error.copy(alpha = 0.13f)),
        accentGreen = ColorProvider(Color(0xFF1E9B55)),
        accentGreenSoft = ColorProvider(Color(0x221E9B55)),
        accentBlue = ColorProvider(SidiaMediumGray),
        accentBlueSoft = ColorProvider(SidiaNavy.copy(alpha = 0.05f)),
        accentOrange = ColorProvider(SidiaNavy),
        textPrimary = ColorProvider(SidiaNavy),
        textSecondary = ColorProvider(SidiaMediumGray),
        tagBg = ColorProvider(SidiaNavy.copy(alpha = 0.08f)),
        textPrimaryArgb = 0xFF181C25.toInt(),
        textSecondaryArgb = 0xFF5B6472.toInt(),
        accentPinkArgb = 0xFFDC3545.toInt()
    )

    val Amoled = WidgetThemePalette(
        id = "amoled",
        background = ColorProvider(Color.Black.copy(alpha = 0.9f)),
        surface = ColorProvider(Color(0xFF111111)),
        surfaceAlt = ColorProvider(Color(0xFF181818)),
        border = ColorProvider(Color(0xFF2C2C2C)),
        primary = ColorProvider(Escuro1Texto),
        primarySoft = ColorProvider(Escuro1Texto.copy(alpha = 0.12f)),
        accentPink = ColorProvider(DarkError),
        accentPinkSoft = ColorProvider(DarkError.copy(alpha = 0.2f)),
        accentGreen = ColorProvider(Escuro1Destaque),
        accentGreenSoft = ColorProvider(Escuro1Destaque.copy(alpha = 0.2f)),
        accentBlue = ColorProvider(Escuro1TextoApagado),
        accentBlueSoft = ColorProvider(Escuro1Texto.copy(alpha = 0.07f)),
        accentOrange = ColorProvider(Escuro1Texto),
        textPrimary = ColorProvider(Escuro1Texto),
        textSecondary = ColorProvider(Escuro1TextoApagado),
        tagBg = ColorProvider(Escuro1Texto.copy(alpha = 0.1f)),
        textPrimaryArgb = 0xFFE6DCC8.toInt(),
        textSecondaryArgb = 0xFFA9A18F.toInt(),
        accentPinkArgb = 0xFFF87171.toInt()
    )

    fun from(id: String?): WidgetThemePalette {
        return when (id?.lowercase()) {
            "light", "claro", "light_premium" -> Light
            "amoled", "amoled_dark", "black", "preto" -> Amoled
            "dark", "dark_premium", "darkula", "system", "sistema", null -> PremiumDark
            else -> PremiumDark
        }
    }
}
