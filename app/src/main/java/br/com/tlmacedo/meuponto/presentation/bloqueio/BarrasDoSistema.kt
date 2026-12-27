package br.com.tlmacedo.meuponto.presentation.bloqueio

import android.app.Activity
import android.graphics.Color
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat

/** Barras do sistema transparentes, com ícones claros ou escuros conforme o tema escolhido. */
@Composable
fun BarrasDoSistema(activity: Activity, tema: String) {
    val sistemaEscuro = isSystemInDarkTheme()
    val escuro = when (tema) {
        "dark", "dark_premium", "darkula", "amoled_dark",
        "sidia_dark", "sidia_premium_dark" -> true

        "light", "light_premium", "sidia" -> false
        else -> sistemaEscuro
    }
    SideEffect {
        val window = activity.window
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !escuro
            isAppearanceLightNavigationBars = !escuro
        }
    }
}
