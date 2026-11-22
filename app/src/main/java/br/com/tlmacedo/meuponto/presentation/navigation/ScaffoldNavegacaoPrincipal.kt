// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/navigation/ScaffoldNavegacaoPrincipal.kt
package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoBottomBar

/**
 * Rota-base da aba (`home`, `history`, `settings`) a que uma rota atual pertence, ou null.
 *
 * As rotas reais trazem argumentos (`home?data={data}`, `history?filtro={filtro}`), então a
 * comparação aceita a base exata ou seguida de `?`. Rotas de detalhe (ex.: `settings/emprego/…`)
 * não são abas: a barra some nelas, como pede o padrão de barra de navegação.
 */
internal fun abaPrincipalDaRota(rota: String?): String? =
    BottomNavItem.getItems().map { it.route }
        .firstOrNull { base -> rota == base || rota?.startsWith("$base?") == true }

/**
 * Envolve o NavHost com a barra inferior das 3 abas (Início, Histórico, Configurações).
 *
 * A barra só aparece nas telas-raiz de cada aba. O padding do sistema (barra de gestos) é aplicado
 * aqui e consumido do conteúdo, para as telas — que já tratam os próprios insets — não somarem
 * um espaço extra embaixo.
 */
@Composable
internal fun ScaffoldNavegacaoPrincipal(
    navController: NavHostController,
    content: @Composable () -> Unit
) {
    val entradaAtual by navController.currentBackStackEntryAsState()
    val aba = abaPrincipalDaRota(entradaAtual?.destination?.route)

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (aba != null) {
                MeuPontoBottomBar(
                    currentRoute = aba,
                    onNavigate = { destino ->
                        if (destino != aba) navegarParaAba(navController, destino)
                    },
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            content()
        }
    }
}

/**
 * Troca de aba sem empilhar telas: volta à raiz do grafo, guarda o estado da aba que sai e
 * restaura o da que entra (rolagem, filtros), com uma única cópia de cada destino.
 */
private fun navegarParaAba(navController: NavHostController, rota: String) {
    navController.navigate(rota) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
