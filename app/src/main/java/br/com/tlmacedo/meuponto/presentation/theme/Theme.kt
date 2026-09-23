package br.com.tlmacedo.meuponto.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Claro — Material 3 Moderno: neutros frios, um único acento azul confiante.
private val SidiaLightColorScheme = lightColorScheme(
    primary = SidiaBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4EAFF),
    onPrimaryContainer = SidiaDarkBlue,
    secondary = SidiaGreen,
    onSecondary = Color.White,
    secondaryContainer = SidiaSoftGreen,
    onSecondaryContainer = SidiaDarkGreen,
    tertiary = SidiaMediumGray,
    onTertiary = Color.White,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    error = Error,
    onError = OnError,
    outline = Color(0xFFC6CCD6),
    outlineVariant = Color(0xFFE0E4EA)
)

// Escuro — Material 3 Moderno: neutros frios profundos, mesmo acento azul.
private val SidiaDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF0F1830),
    primaryContainer = Color(0xFF243768),
    onPrimaryContainer = Color(0xFFDCE3FF),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF00321F),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = DarkOnSurfaceVariant,
    onTertiary = Color.Black,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    error = DarkError,
    onError = Color.White,
    outline = Color(0xFF3A4150),
    outlineVariant = Color(0xFF232834)
)

private val SidiaPremiumLightColorScheme = lightColorScheme(
    primary = Color(0xFF1F5FD9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F1FF),
    onPrimaryContainer = Color(0xFF082F66),

    secondary = Color(0xFF148A43),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF052E16),

    tertiary = Color(0xFF7D3FD1),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF3B0764),

    background = Color(0xFFF3F8FF),
    onBackground = Color(0xFF0F172A),

    surface = Color(0xFFFCFEFF),
    onSurface = Color(0xFF0F172A),

    surfaceVariant = Color(0xFFF1F6FF),
    onSurfaceVariant = Color(0xFF475569),

    outline = Color(0xFF91AED9),
    outlineVariant = Color(0x4D7AA0D9),

    error = Color(0xFFE11D48),
    onError = Color.White
)

private val SidiaPremiumDarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0F2F66),
    onPrimaryContainer = Color(0xFFDCEAFF),

    secondary = Color(0xFF22C55E),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFD1FAE5),

    tertiary = Color(0xFFA855F7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFF3E8FF),

    background = Color(0xFF020814),
    onBackground = Color(0xFFEAF2FF),

    surface = Color(0xFF0B1A33),
    onSurface = Color(0xFFF8FAFC),

    surfaceVariant = Color(0xFF102A55),
    onSurfaceVariant = Color(0xFFB6C8E6),

    outline = Color(0xFF4F7DCC),
    outlineVariant = Color(0x663B82F6),

    error = Color(0xFFFF4D67),
    onError = Color.White
)

/**
 * Darkula inspirado em IDEs JetBrains:
 * fundo cinza escuro, texto azul acinzentado, amarelo como destaque,
 * verde para sucesso e laranja para ações secundárias.
 */
private val DarkulaColorScheme = darkColorScheme(
    primary = Color(0xFFFFC66D),
    onPrimary = Color(0xFF2B2B2B),
    primaryContainer = Color(0xFF4A3A24),
    onPrimaryContainer = Color(0xFFFFE3B0),

    secondary = Color(0xFF6A8759),
    onSecondary = Color(0xFF10140E),
    secondaryContainer = Color(0xFF34462C),
    onSecondaryContainer = Color(0xFFD6EAC8),

    tertiary = Color(0xFFCC7832),
    onTertiary = Color(0xFF261000),
    tertiaryContainer = Color(0xFF4B2A0F),
    onTertiaryContainer = Color(0xFFFFD2A6),

    background = Color(0xFF2B2B2B),
    onBackground = Color(0xFFA9B7C6),

    surface = Color(0xFF313335),
    onSurface = Color(0xFFA9B7C6),

    surfaceVariant = Color(0xFF3C3F41),
    onSurfaceVariant = Color(0xFFBBBBBB),

    error = Color(0xFFBC3F3C),
    onError = Color.White,

    outline = Color(0xFF606366),
    outlineVariant = Color(0xFF4E5254),

    inverseSurface = Color(0xFFA9B7C6),
    inverseOnSurface = Color(0xFF2B2B2B),
    inversePrimary = Color(0xFF805500)
)

private val AmoledDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF001E3C),
    primaryContainer = Color(0xFF0D2137),
    onPrimaryContainer = Color(0xFFBFDDFF),

    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF003826),
    secondaryContainer = Color(0xFF003520),
    onSecondaryContainer = Color(0xFFB8F5DA),

    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF1A0040),
    tertiaryContainer = Color(0xFF1E0057),
    onTertiaryContainer = Color(0xFFE8D5FF),

    background = Color(0xFF000000),
    onBackground = Color(0xFFE8EDF2),

    surface = Color(0xFF0D0D0D),
    onSurface = Color(0xFFE8EDF2),

    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFF9CA3AF),

    error = Color(0xFFF87171),
    onError = Color(0xFF3B0000),

    outline = Color(0xFF374151),
    outlineVariant = Color(0xFF1F2937),

    inverseSurface = Color(0xFFE8EDF2),
    inverseOnSurface = Color(0xFF0D0D0D),
    inversePrimary = Color(0xFF1E40AF)
)

@Composable
fun MeuPontoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    temaForcado: String = "system",
    estiloVisualForcado: String = "material3",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val colorScheme = when (temaForcado) {
        "light" -> SidiaLightColorScheme
        "dark" -> SidiaDarkColorScheme

        "light_premium" -> SidiaPremiumLightColorScheme
        "dark_premium" -> SidiaPremiumDarkColorScheme
        "darkula" -> DarkulaColorScheme
        "amoled_dark" -> AmoledDarkColorScheme

        // Compatibilidade com temas antigos
        "sidia" -> SidiaLightColorScheme
        "sidia_dark" -> SidiaDarkColorScheme
        "sidia_premium_dark" -> SidiaPremiumDarkColorScheme

        "system" -> {
            if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) SidiaDarkColorScheme else SidiaLightColorScheme
            }
        }

        else -> {
            if (darkTheme) SidiaDarkColorScheme else SidiaLightColorScheme
        }
    }

    val premiumTokens = when (temaForcado) {
        "light_premium" -> LightPremiumTokens
        "dark_premium" -> DarkPremiumTokens
        else -> if (darkTheme) DarkPremiumTokens else LightPremiumTokens
    }

    val themeController = AppThemeController(
        themeKey = temaForcado,
        isPremium = temaForcado == "light_premium" || temaForcado == "dark_premium",
        isDarkula = temaForcado == "darkula"
    )

    CompositionLocalProvider(
        LocalPremiumTokens provides premiumTokens,
        LocalAppThemeController provides themeController,
        LocalVisualStyle provides AppVisualStyle.fromKey(estiloVisualForcado)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
        ) {
            ProvideAdaptiveInfo(content = content)
        }
    }
}
