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
 * O padding da barra de navegação do sistema é centralizado aqui via
 * [navigationBarsPadding] no bottomBar, e [contentWindowInsets] é zerado
 * para evitar dupla contagem. Os TopAppBars do Material3 gerenciam a
 * status bar via seus próprios windowInsets.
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
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = {
            // Sempre envolve o bottomBar com navigationBarsPadding para garantir
            // que o FAB e o conteúdo nunca fiquem atrás da barra de navegação
            // do sistema, independentemente do modo de navegação do dispositivo.
            Column(modifier = Modifier.navigationBarsPadding()) {
                bottomBar()
                if (showAdBanner) {
                    AdBannerHost()
                }
            }
        },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = Color.Transparent,
        contentColor = contentColor,
        // Zeramos os contentWindowInsets pois o bottomBar já cuida da
        // navigation bar via navigationBarsPadding(), e o topBar cuida
        // da status bar via seus próprios windowInsets. Isso evita
        // dupla contagem de insets no cálculo do Scaffold.
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        ThemedBackground(modifier = Modifier.fillMaxSize()) {
            content(paddingValues)
        }
    }
}
