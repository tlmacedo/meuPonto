// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/theme/ThemedScaffold.kt
package br.com.tlmacedo.meuponto.presentation.components.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.ads.AdBannerHost
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

/**
 * Scaffold com suporte a temas (incluindo premium com gradiente).
 *
 * Substitui o Scaffold padrão em todas as telas para garantir que o fundo
 * responda corretamente ao tema selecionado pelo usuário.
 *
 * Mantém o fundo em edge-to-edge, mas centraliza a proteção dos system bars:
 * [statusBarsPadding] no topBar e [navigationBarsPadding] no bottomBar.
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
    val adaptive = LocalAdaptiveInfo.current
    Scaffold(
        modifier = modifier,
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                topBar()
            }
        },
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
        // O Scaffold calcula o padding a partir do tamanho real dos slots.
        // Os slots já incluem system-bar padding, preservando o fundo
        // edge-to-edge sem deixar conteúdo por baixo das barras do Android.
        contentWindowInsets = WindowInsets.safeDrawing
    ) { paddingValues ->
        ThemedBackground(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(
                        horizontal = adaptive.screenHorizontalPadding,
                        vertical = adaptive.screenVerticalPadding
                    )
            ) {
                content(PaddingValues(0.dp))
            }
        }
    }
}
