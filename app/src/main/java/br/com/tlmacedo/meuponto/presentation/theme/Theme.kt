package br.com.tlmacedo.meuponto.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Claro — Material 3 Expressive próprio: neutros frios, um único acento azul confiante.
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
    surfaceTint = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDFDFE),
    surfaceContainer = Color(0xFFFAFBFC),
    surfaceContainerHigh = Color(0xFFF5F7FA),
    surfaceContainerHighest = Color(0xFFEFF2F6),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE6EAF0),
    error = Error,
    errorContainer = Color(0xFFFCE4E6),
    onErrorContainer = Color(0xFF6B0F1A),
    onError = OnError,
    outline = Color(0xFFC6CCD6),
    outlineVariant = Color(0xFFE0E4EA)
)

// Escuro padrão — paleta "Escuro 1" (Preto Cadeado, Pergaminho, Verde Lanterna e verde-água concluído).
private val SidiaDarkColorScheme = darkColorScheme(
    primary = Escuro1Destaque,
    onPrimary = Color(0xFF04210F),
    primaryContainer = Color(0xFF0F3A26),
    onPrimaryContainer = Color(0xFFBDF5D6),
    inversePrimary = Escuro1DestaqueHover,
    secondary = Escuro1Concluido,
    onSecondary = Color(0xFF00302E),
    secondaryContainer = Color(0xFF133B3A),
    onSecondaryContainer = Color(0xFFCDEFEC),
    tertiary = Escuro1TextoApagado,
    onTertiary = Color.Black,
    background = Escuro1Fundo,
    onBackground = Escuro1Texto,
    surface = Escuro1Fundo,
    onSurface = Escuro1Texto,
    surfaceVariant = Color(0xFF23262D),
    onSurfaceVariant = Escuro1TextoApagado,
    surfaceTint = Escuro1Fundo, // sem tinta verde na elevação tonal (60/30/10)
    surfaceContainerLowest = Color(0xFF111317),
    surfaceContainerLow = Color(0xFF16181D),
    surfaceContainer = Color(0xFF191B21),
    surfaceContainerHigh = Color(0xFF1D2026),
    surfaceContainerHighest = Color(0xFF23262D),
    surfaceBright = Color(0xFF292C34),
    surfaceDim = Escuro1Fundo,
    error = DarkError,
    errorContainer = Color(0xFF4A1F27),
    onErrorContainer = Color(0xFFFFD9DC),
    onError = Color.White,
    outline = Color(0xFF45484F),
    outlineVariant = Color(0xFF2A2D34)
)

private val SidiaPremiumLightColorScheme = lightColorScheme(
    primary = SidiaBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4EAFF),
    onPrimaryContainer = SidiaDarkBlue,

    secondary = SidiaGreen,
    onSecondary = Color.White,
    secondaryContainer = SidiaSoftGreen,
    onSecondaryContainer = SidiaDarkGreen,

    tertiary = Color(0xFF6D4BC7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE9EDF7),
    onTertiaryContainer = Color(0xFF1F2A44),

    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF151A24),

    surface = Color.White,
    onSurface = Color(0xFF151A24),

    surfaceVariant = Color(0xFFECF0F6),
    onSurfaceVariant = Color(0xFF576070),

    outline = Color(0xFFC3CBD8),
    outlineVariant = Color(0xFFE1E7F0),

    surfaceTint = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFDFF),
    surfaceContainer = Color(0xFFF9FBFD),
    surfaceContainerHigh = Color(0xFFF4F7FB),
    surfaceContainerHighest = Color(0xFFEEF2F7),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE4E9F1),
    error = Error,
    errorContainer = Color(0xFFFCE4E6),
    onErrorContainer = Color(0xFF6B0F1A),
    onError = Color.White
)

private val SidiaPremiumDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF0F1830),
    primaryContainer = Color(0xFF1F2C50),
    onPrimaryContainer = Color(0xFFDCE3FF),

    secondary = DarkSecondary,
    onSecondary = Color(0xFF00321F),
    secondaryContainer = Color(0xFF10352C),
    onSecondaryContainer = Color(0xFFD1FAE5),

    tertiary = Color(0xFFB794F6),
    onTertiary = Color(0xFF241046),
    tertiaryContainer = Color(0xFF232C45),
    onTertiaryContainer = Color(0xFFE1E6F5),

    background = Color(0xFF0A0F19),
    onBackground = Color(0xFFEDF1F7),

    surface = Color(0xFF131B2A),
    onSurface = Color(0xFFEDF1F7),

    surfaceVariant = Color(0xFF1B2538),
    onSurfaceVariant = Color(0xFF9FAABB),

    outline = Color(0xFF3B4862),
    outlineVariant = Color(0xFF243049),

    surfaceTint = Color(0xFF131B2A),
    surfaceContainerLowest = Color(0xFF0E1420),
    surfaceContainerLow = Color(0xFF111826),
    surfaceContainer = Color(0xFF131B2A),
    surfaceContainerHigh = Color(0xFF161F31),
    surfaceContainerHighest = Color(0xFF1A2437),
    surfaceBright = Color(0xFF202B41),
    surfaceDim = Color(0xFF0A0F19),
    error = DarkError,
    errorContainer = Color(0xFF4A1F27),
    onErrorContainer = Color(0xFFFFD9DC),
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

    surfaceTint = Color(0xFF313335),
    surfaceContainerLowest = Color(0xFF2E2E2E),
    surfaceContainerLow = Color(0xFF303132),
    surfaceContainer = Color(0xFF313335),
    surfaceContainerHigh = Color(0xFF36383A),
    surfaceContainerHighest = Color(0xFF3C3F41),
    surfaceBright = Color(0xFF44474A),
    surfaceDim = Color(0xFF2B2B2B),
    error = Color(0xFFBC3F3C),
    errorContainer = Color(0xFF4A2422),
    onErrorContainer = Color(0xFFFFD9D6),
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

    surfaceTint = Color(0xFF0D0D0D),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF060606),
    surfaceContainer = Color(0xFF0D0D0D),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1A1A1A),
    surfaceBright = Color(0xFF222222),
    surfaceDim = Color(0xFF000000),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF3D1A20),
    onErrorContainer = Color(0xFFFFD9DC),
    onError = Color(0xFF3B0000),

    outline = Color(0xFF374151),
    outlineVariant = Color(0xFF1F2937),

    inverseSurface = Color(0xFFE8EDF2),
    inverseOnSurface = Color(0xFF0D0D0D),
    inversePrimary = Color(0xFF1E40AF)
)

// Escala única de cantos: cards e superfícies padrão do Material usam 20dp em todo o app.
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(MeuPontoTokens.Raio.Pequeno),
    small = RoundedCornerShape(MeuPontoTokens.Raio.Medio),
    medium = RoundedCornerShape(MeuPontoTokens.Raio.Card),
    large = RoundedCornerShape(MeuPontoTokens.Raio.Card),
    extraLarge = RoundedCornerShape(MeuPontoTokens.Raio.Folha)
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
            shapes = AppShapes,
        ) {
            ProvideAdaptiveInfo(content = content)
        }
    }
}
