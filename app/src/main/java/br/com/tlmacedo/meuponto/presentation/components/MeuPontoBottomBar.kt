// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/MeuPontoBottomBar.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedBottomBarSurface
import br.com.tlmacedo.meuponto.presentation.navigation.BottomNavItem
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario

/** Escala de fonte máxima aplicada aos rótulos da barra inferior. */
private const val FONT_SCALE_MAXIMA_DA_BARRA = 1.15f

/**
 * Barra de navegação inferior do aplicativo.
 *
 * Exibe os itens de navegação principais permitindo ao usuário
 * alternar entre as telas Home, Histórico e Configurações.
 *
 * @param currentRoute Rota atual para destacar o item selecionado
 * @param onNavigate Callback chamado quando um item é clicado
 * @param modifier Modificador opcional para customização do layout
 *
 * @author Thiago
 * @since 1.0.0
 */
@Composable
fun MeuPontoBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Rótulos de barra de navegação não devem crescer sem limite: a 2.0× eles quebravam no meio da
    // palavra ("Históric/o") e a barra comia boa parte da tela. A escala da barra fica em no máximo
    // 1,15× (a 360dp, "Configurações" não cabe acima disso); o resto do app continua obedecendo à fonte do sistema.
    val densidade = LocalDensity.current
    val densidadeDaBarra = Density(densidade.density, fontScale = minOf(densidade.fontScale, FONT_SCALE_MAXIMA_DA_BARRA))
    CompositionLocalProvider(LocalDensity provides densidadeDaBarra) {
        ThemedBottomBarSurface(modifier = modifier) {
            NavigationBar(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                // Os insets do sistema ficam por conta do host da navegação (ScaffoldNavegacaoPrincipal).
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                BottomNavItem.getItems().forEach { item ->
                    val isSelected = currentRoute == item.route

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { onNavigate(item.route) },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                // O rótulo já está no item; repetir aqui faz o TalkBack ler "Início, Início".
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(text = stringResource(item.label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = acentoSecundario(),
                            selectedTextColor = acentoSecundario(),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = acentoSecundario().copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    }
}
