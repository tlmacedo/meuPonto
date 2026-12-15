// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/TelaAdaptativa.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FabPosition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo

/**
 * Casca padrão de tela. Envolve o [ThemedScaffold], que já fornece insets (safeDrawing),
 * fundo, banner e o padding horizontal/vertical vindo do [AdaptiveInfo]. Por isso este
 * componente NÃO aplica padding próprio: apenas centraliza o conteúdo e limita sua
 * largura a `contentMaxWidth(tipo)` em janelas largas.
 * A barra superior continua ocupando toda a largura.
 */
@Composable
fun TelaAdaptativa(
    modifier: Modifier = Modifier,
    tipo: TipoConteudo = TipoConteudo.Lista,
    topBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    bottomBar: @Composable () -> Unit = {},
    showAdBanner: Boolean = false,
    conteudo: @Composable BoxScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    ThemedScaffold(
        modifier = modifier,
        topBar = topBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        bottomBar = bottomBar,
        showAdBanner = showAdBanner
    ) { _ ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = adaptive.contentMaxWidth(tipo))
                    .fillMaxSize(),
                content = conteudo
            )
        }
    }
}
