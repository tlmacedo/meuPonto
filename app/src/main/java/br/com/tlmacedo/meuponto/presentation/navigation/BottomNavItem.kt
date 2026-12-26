// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/navigation/BottomNavItem.kt
package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Sealed class que define os itens da barra de navegação inferior.
 *
 * Cada item contém as informações necessárias para renderização
 * e navegação: rota, label, e ícones para estados selecionado/não selecionado.
 *
 * @property route Rota de navegação associada ao item
 * @property label Recurso do texto exibido abaixo do ícone
 * @property selectedIcon Ícone quando o item está selecionado
 * @property unselectedIcon Ícone quando o item não está selecionado
 *
 * @author Thiago
 * @since 1.0.0
 */
sealed class BottomNavItem(
    val route: String,
    @StringRes val label: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    /**
     * Item de navegação para a tela inicial.
     */
    data object Home : BottomNavItem(
        route = MeuPontoDestinations.HOME_BASE,
        label = R.string.nav_home,
        selectedIcon = IconesApp.Inicio,
        unselectedIcon = IconesApp.Inicio
    )

    /**
     * Item de navegação para a tela de histórico.
     */
    data object History : BottomNavItem(
        route = MeuPontoDestinations.HISTORY_BASE,
        label = R.string.nav_historico,
        selectedIcon = IconesApp.Historico,
        unselectedIcon = IconesApp.Historico
    )

    /**
     * Item de navegação para a tela de configurações.
     */
    data object Settings : BottomNavItem(
        route = MeuPontoDestinations.SETTINGS,
        label = R.string.nav_configuracoes,
        selectedIcon = IconesApp.Ajustes,
        unselectedIcon = IconesApp.Ajustes
    )

    companion object {
        /**
         * Lista de todos os itens da barra de navegação inferior.
         *
         * @return Lista ordenada dos itens de navegação
         */
        fun getItems(): List<BottomNavItem> = listOf(Home, History, Settings)
    }
}
