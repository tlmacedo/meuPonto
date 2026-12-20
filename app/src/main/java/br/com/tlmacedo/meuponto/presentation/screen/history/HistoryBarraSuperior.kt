// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryBarraSuperior.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.LocalImage
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Cabeçalho do Histórico (padrão das telas redesenhadas): título e emprego em caixa alta pequena alinhados à
 * esquerda, sem moldura arredondada ao redor; o filtro (com a quantidade de filtros ativos) e o menu ⋮ à direita.
 * Os itens do menu vêm em [overflowActions]; no tablet "Hoje" e a troca de visão ficam à vista ([atalhos]).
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
    val emprego = (uiState.apelidoEmprego ?: uiState.nomeEmprego)?.uppercase()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // O ThemedScaffold não dá margem à barra superior: 16dp alinham o título com as bordas dos cartões.
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)
    ) {
        uiState.logoEmprego?.let {
            LocalImage(
                imagePath = it,
                contentDescription = "Logo",
                modifier = Modifier.padding(end = 12.dp).size(36.dp).clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Crop
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Histórico",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            emprego?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        atalhos?.let { BotoesAtalho(it) }
        if (mostrarFiltro) BotaoFiltros(quantidadeFiltros, onAbrirFiltros)
        MenuMais(overflowActions)
    }
}

/** Botão ⋮ com o menu suspenso das ações do Histórico; some quando não há ação. */
@Composable
private fun MenuMais(acoes: List<TopBarOverflowAction>) {
    if (acoes.isEmpty()) return
    var aberto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { aberto = true }) {
            Icon(IconesApp.MaisAcoes, contentDescription = "Mais opções")
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            acoes.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label) },
                    onClick = {
                        aberto = false
                        item.onClick()
                    },
                    enabled = item.enabled,
                    leadingIcon = item.icon?.let { icone ->
                        {
                            Icon(
                                imageVector = icone,
                                contentDescription = null,
                                tint = item.tint ?: MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        }
    }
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
        Icon(IconesApp.MinhaPosicao, contentDescription = "Ir para hoje")
    }
    // Com a Lista forçada pela fonte/largura o atalho fica desabilitado (Ruling 12), sem gravar preferência.
    IconButton(onClick = atalhos.onToggleVisualizacao, enabled = !atalhos.listaForcada) {
        Icon(
            imageVector = if (atalhos.visualizacaoCalendario) IconesApp.Lista else IconesApp.Grade,
            contentDescription = when {
                atalhos.listaForcada -> "Calendário indisponível nesta tela"
                atalhos.visualizacaoCalendario -> "Ver Lista"
                else -> "Ver Calendário"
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
                    0 -> "Filtrar dias"
                    1 -> "Filtrar dias, 1 filtro ativo"
                    else -> "Filtrar dias, $quantidadeFiltros filtros ativos"
                }
            )
        }
    }
}
