// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryBarraSuperior.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Barra superior do Histórico: título com o emprego ativo, o botão de filtros sempre à vista
 * (com a quantidade de filtros ativos) e o menu de 3 pontos.
 */
@Composable
internal fun HistoryBarraSuperior(
    uiState: HistoryUiState,
    onAbrirFiltros: () -> Unit,
    overflowActions: List<TopBarOverflowAction>,
    /** Falso nos estados sem conteúdo (sem emprego, erro de carga): não há o que filtrar. */
    mostrarFiltro: Boolean = true,
    /** Tablet: "Hoje" e a troca de visão ficam à vista como ícones (fora do menu de 3 pontos). */
    atalhos: AtalhosBarraHistory? = null
) {
    val quantidadeFiltros = uiState.filtrosAtivos.size
    val acoes: (@Composable RowScope.() -> Unit)? = if (!mostrarFiltro && atalhos == null) null else {
        {
            atalhos?.let { BotoesAtalho(it) }
            if (mostrarFiltro) BotaoFiltros(quantidadeFiltros, onAbrirFiltros)
        }
    }
    MeuPontoTopBar(
        title = stringResource(R.string.historico_titulo),
        subtitle = (uiState.apelidoEmprego ?: uiState.nomeEmprego)?.uppercase(),
        logo = uiState.logoEmprego,
        // Raiz de aba (barra inferior): sem seta de voltar. O voltar do sistema volta à tela anterior da pilha
        // (o Início, quando aberta pela aba).
        showBackButton = false,
        actions = acoes,
        overflowActions = overflowActions
    )
}

/** Atalhos da barra no tablet: ir para hoje e alternar Calendário/Lista. */
internal data class AtalhosBarraHistory(
    val visualizacaoCalendario: Boolean,
    val listaForcada: Boolean,
    val onIrParaHoje: () -> Unit,
    val onToggleVisualizacao: () -> Unit
)

@Composable
private fun BotoesAtalho(atalhos: AtalhosBarraHistory) {
    IconButton(onClick = atalhos.onIrParaHoje) {
        // Alvo (e não calendário) para não confundir com o ícone de "Ver Calendário" ao lado.
        Icon(IconesApp.MinhaPosicao, contentDescription = stringResource(R.string.historico_ir_para_hoje))
    }
    // Com a Lista forçada pela fonte/largura o atalho fica desabilitado (Ruling 12), sem gravar preferência.
    IconButton(onClick = atalhos.onToggleVisualizacao, enabled = !atalhos.listaForcada) {
        Icon(
            imageVector = if (atalhos.visualizacaoCalendario) IconesApp.Lista else IconesApp.Grade,
            contentDescription = when {
                atalhos.listaForcada -> stringResource(R.string.historico_calendario_indisponivel)
                atalhos.visualizacaoCalendario -> stringResource(R.string.historico_ver_lista)
                else -> stringResource(R.string.historico_ver_calendario)
            }
        )
    }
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
                imageVector = IconesApp.Filtro,
                contentDescription = when (quantidadeFiltros) {
                    0 -> stringResource(R.string.historico_filtrar_dias)
                    1 -> stringResource(R.string.historico_filtrar_dias_um)
                    else -> stringResource(R.string.historico_filtrar_dias_varios, quantidadeFiltros)
                }
            )
        }
    }
}
