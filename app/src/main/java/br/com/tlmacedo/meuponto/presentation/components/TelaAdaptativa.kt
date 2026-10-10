// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/TelaAdaptativa.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo

/**
 * Casca padrão de tela. Envolve o [ThemedScaffold] (insets, fundo, banner) e resolve
 * padding horizontal/vertical e largura máxima do conteúdo a partir do [AdaptiveInfo].
 * O conteúdo fica centralizado e limitado a `contentMaxWidth(tipo)` em janelas largas;
 * a barra superior continua ocupando toda a largura.
 */
@Composable
fun TelaAdaptativa(
    modifier: Modifier = Modifier,
    tipo: TipoConteudo = TipoConteudo.Lista,
    topBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    showAdBanner: Boolean = false,
    conteudo: @Composable BoxScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedScaffold(
        modifier = modifier,
        topBar = topBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        showAdBanner = showAdBanner
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = adaptive.contentMaxWidth(tipo))
                    .fillMaxSize()
                    .padding(
                        horizontal = adaptive.screenHorizontalPadding,
                        vertical = adaptive.screenVerticalPadding
                    ),
                content = conteudo
            )
        }
    }
}
