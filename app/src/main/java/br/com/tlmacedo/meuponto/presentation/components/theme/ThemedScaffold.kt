// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/theme/ThemedScaffold.kt
package br.com.tlmacedo.meuponto.presentation.components.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import br.com.tlmacedo.meuponto.presentation.components.ads.AdBannerHost

/**
 * Scaffold com suporte a temas (incluindo premium com gradiente).
 *
 * Substitui o Scaffold padrão em todas as telas para garantir que o fundo
 * responda corretamente ao tema selecionado pelo usuário.
 *
 * @author Thiago
 * @since 14.0.0
 */
@Composable
fun ThemedScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    showAdBanner: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = {
            if (showAdBanner) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    bottomBar()
                    AdBannerHost()
                }
            } else {
                bottomBar()
            }
        },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = Color.Transparent,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets
    ) { paddingValues ->
        ThemedBackground(modifier = Modifier.fillMaxSize()) {
            content(paddingValues)
        }
    }
}
