package br.com.tlmacedo.meuponto.wear.theme

import androidx.compose.runtime.Composable
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

val wearColorPalette: Colors = Colors(
    primary = androidx.compose.ui.graphics.Color(0xFF2196F3),
    primaryVariant = androidx.compose.ui.graphics.Color(0xFF1976D2),
    secondary = androidx.compose.ui.graphics.Color(0xFF03DAC5),
    secondaryVariant = androidx.compose.ui.graphics.Color(0xFF018786),
    error = androidx.compose.ui.graphics.Color(0xFFCF6679),
    onPrimary = androidx.compose.ui.graphics.Color.Black,
    onSecondary = androidx.compose.ui.graphics.Color.Black,
    onError = androidx.compose.ui.graphics.Color.Black
)

@Composable
fun MeuPontoWearTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colors = wearColorPalette,
        content = content
    )
}
