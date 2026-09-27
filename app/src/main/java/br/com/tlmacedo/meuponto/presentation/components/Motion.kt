// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/Motion.kt
package br.com.tlmacedo.meuponto.presentation.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Indica se o usuário desligou as animações do sistema ("Remover animações").
 * Animações do Compose já respeitam a escala; use isto para sequências com delay
 * e para efeitos contínuos, que devem virar estado estático.
 */
@Composable
fun rememberAnimacoesDesligadas(): Boolean {
    val contexto = LocalContext.current
    return remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
