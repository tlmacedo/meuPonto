// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/navigation/ScaffoldNavegacaoPrincipal.kt
package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoBottomBar
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeAction
import br.com.tlmacedo.meuponto.presentation.screen.home.HomeViewModel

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

/** O que um toque na barra inferior faz. */
internal enum class ToqueNaBarra { TROCAR_DE_ABA, IR_PARA_HOJE, NADA }

/**
 * C-63: de outra aba, o toque só troca de aba (a Home volta no dia em que estava);
 * já na Home, um novo toque em Início leva para hoje.
 */
internal fun toqueNaBarra(abaAtual: String, destino: String): ToqueNaBarra = when {
    destino != abaAtual -> ToqueNaBarra.TROCAR_DE_ABA
    destino == MeuPontoDestinations.HOME_BASE -> ToqueNaBarra.IR_PARA_HOJE
    else -> ToqueNaBarra.NADA
}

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

    // Mesma instância que a HomeScreen usa: o ViewModel é o da entrada de navegação atual.
    val homeViewModel: HomeViewModel? = entradaAtual
        ?.takeIf { aba == MeuPontoDestinations.HOME_BASE }
        ?.let { hiltViewModel<HomeViewModel>(it) }

    // Guardado como lista de rotas para sobreviver à recriação da Activity.
    var abasVisitadas by rememberSaveable { mutableStateOf(emptyList<String>()) }

    // C-77: a troca de aba deixa só a aba na pilha, e o voltar fecharia o app. Declarado antes do
    // conteúdo para que os voltares das telas (busca, seleção) e o do NavHost tenham prioridade.
    BackHandler(
        enabled = aba != null && aba != MeuPontoDestinations.HOME_BASE &&
            navController.previousBackStackEntry == null
    ) {
        val historico = HistoricoDeAbas(abasVisitadas)
        abasVisitadas = historico.aposVoltar().abas
        navegarParaAba(navController, historico.anterior())
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (aba != null) {
                MeuPontoBottomBar(
                    currentRoute = aba,
                    onNavigate = { destino ->
                        when (toqueNaBarra(aba, destino)) {
                            ToqueNaBarra.TROCAR_DE_ABA -> {
                                abasVisitadas =
                                    HistoricoDeAbas(abasVisitadas).trocar(
                                        abaDeOrigem(
                                            aba,
                                            abaPrincipalDaRota(
                                                navController.previousBackStackEntry?.destination?.route
                                            )
                                        ),
                                        destino
                                    ).abas
                                navegarParaAba(navController, destino)
                            }
                            ToqueNaBarra.IR_PARA_HOJE -> homeViewModel?.onAction(HomeAction.IrParaHoje)
                            ToqueNaBarra.NADA -> Unit
                        }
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
 *
 * C-64: o estado guardado de uma aba pode trazer outra tela por cima (o dia aberto pelo Histórico,
 * ou o Histórico aberto de dentro da Home). Como o toque na barra pede a tela da aba, o que voltar
 * por cima dela é desempilhado.
 */
internal fun navegarParaAba(navController: NavHostController, rota: String) {
    navController.navigate(rota) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    // popBackStack casa pelo padrão da rota (com os argumentos), não pela rota-base da aba.
    val telaDaAba = when (rota) {
        MeuPontoDestinations.HOME_BASE -> MeuPontoDestinations.HOME
        MeuPontoDestinations.HISTORY_BASE -> MeuPontoDestinations.HISTORY
        else -> rota
    }
    navController.popBackStack(telaDaAba, inclusive = false)
}
