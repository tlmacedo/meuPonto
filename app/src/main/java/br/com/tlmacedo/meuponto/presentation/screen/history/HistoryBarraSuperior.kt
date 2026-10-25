// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryBarraSuperior.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction

/**
 * Barra superior do Histórico: título com o emprego ativo, o botão de filtros sempre à vista
 * (com a quantidade de filtros ativos) e o menu de 3 pontos.
 */
@Composable
internal fun HistoryBarraSuperior(
    uiState: HistoryUiState,
    onNavigateBack: () -> Unit,
    onAbrirFiltros: () -> Unit,
    overflowActions: List<TopBarOverflowAction>,
    /** Falso nos estados sem conteúdo (sem emprego, erro de carga): não há o que filtrar. */
    mostrarFiltro: Boolean = true
) {
    val quantidadeFiltros = uiState.filtrosAtivos.size
    val acoes: (@Composable RowScope.() -> Unit)? = if (!mostrarFiltro) null else {
        { BotaoFiltros(quantidadeFiltros, onAbrirFiltros) }
    }
    MeuPontoTopBar(
        title = "Histórico",
        subtitle = (uiState.apelidoEmprego ?: uiState.nomeEmprego)?.uppercase(),
        logo = uiState.logoEmprego,
        showBackButton = true,
        onBackClick = onNavigateBack,
        actions = acoes,
        overflowActions = overflowActions
    )
}

/** Botão de filtros com a quantidade de filtros ativos no selo e na descrição falada. */
@Composable
private fun BotaoFiltros(quantidadeFiltros: Int, onAbrirFiltros: () -> Unit) {
    IconButton(onClick = onAbrirFiltros) {
        BadgedBox(
            badge = {
                if (quantidadeFiltros > 0) Badge { Text(quantidadeFiltros.toString()) }
            }
        ) {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = when (quantidadeFiltros) {
                    0 -> "Filtrar dias"
                    1 -> "Filtrar dias, 1 filtro ativo"
                    else -> "Filtrar dias, $quantidadeFiltros filtros ativos"
                }
            )
        }
    }
}
