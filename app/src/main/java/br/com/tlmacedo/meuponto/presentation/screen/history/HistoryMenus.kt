// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryMenus.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.TopBarOverflowAction

/** Opções do menu do botão flutuante (+). */
internal enum class OpcaoFabHistory(val rotulo: String, val icone: ImageVector) {
    NOVA_AUSENCIA("Registrar ausência", Icons.Default.NoteAlt),
    NOVO_FERIADO("Registrar feriado", Icons.Default.Event)
}

/**
 * Espaço reservado no fim de listas e calendários para o botão flutuante não cobrir o último item
 * nem a legenda: FAB (56dp) + margem do Scaffold (16dp) + folga de 40dp para o item ficar tocável.
 */
internal val ESPACO_FIM_COM_FAB = 112.dp

/** Botão flutuante com o menu de Registrar ausência / Registrar feriado (mesmos nomes do speed dial da Home). */
@Composable
internal fun HistoryFab(onEscolher: (OpcaoFabHistory) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        FloatingActionButton(
            onClick = { aberto = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Adicionar")
        }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            OpcaoFabHistory.entries.forEach { opcao ->
                DropdownMenuItem(
                    text = { Text(opcao.rotulo) },
                    onClick = {
                        aberto = false
                        onEscolher(opcao)
                    },
                    leadingIcon = { Icon(opcao.icone, null) }
                )
            }
        }
    }
}

/**
 * Itens do menu (overflow) da barra superior: visão, hoje, importar feriados, exportar CSV
 * (mês de RH visível) e gráficos.
 */
internal fun acoesMenuHistory(
    visualizacaoCalendario: Boolean,
    listaForcada: Boolean,
    hasRegistros: Boolean,
    isExporting: Boolean,
    onToggleVisualizacao: () -> Unit,
    onIrParaHoje: () -> Unit,
    onImportarFeriados: () -> Unit,
    onExportar: () -> Unit,
    onNavigateToGraficos: () -> Unit,
    /** Falso quando a barra já mostra "Hoje" e a troca de visão como ícones (tablet). */
    incluirAtalhos: Boolean = true,
    /** Abre a legenda do calendário; só aparece na visão de calendário (a legenda não vale para a lista). */
    onLegenda: (() -> Unit)? = null,
    /** Abre o Histórico de Ciclos do banco (visão de histórico que antes ficava no menu da Home). */
    onHistoricoCiclos: (() -> Unit)? = null
): List<TopBarOverflowAction> = buildList {
    if (incluirAtalhos) add(
        if (listaForcada) {
            // Lista forçada pela fonte/largura: o calendário não está disponível e
            // o item não toca na preferência salva.
            TopBarOverflowAction(
                label = "Calendário indisponível nesta tela",
                icon = Icons.Default.ViewModule,
                onClick = {},
                enabled = false
            )
        } else {
            TopBarOverflowAction(
                label = if (visualizacaoCalendario) "Ver Lista" else "Ver Calendário",
                icon = if (visualizacaoCalendario) Icons.AutoMirrored.Filled.List else Icons.Default.ViewModule,
                onClick = onToggleVisualizacao
            )
        }
    )
    if (incluirAtalhos) {
        add(TopBarOverflowAction(label = "Ir para hoje", icon = Icons.Default.Today, onClick = onIrParaHoje))
    }
    // A legenda ficava só no fim do calendário contínuo; o item a deixa a um toque, onde quer que se esteja.
    if (onLegenda != null && visualizacaoCalendario && !listaForcada) {
        add(TopBarOverflowAction(label = "Legenda do calendário", icon = Icons.Default.Info, onClick = onLegenda))
    }
    add(
        TopBarOverflowAction(
            label = "Importar feriados",
            icon = Icons.Default.CloudDownload,
            onClick = onImportarFeriados
        )
    )
    if (hasRegistros) {
        add(
            TopBarOverflowAction(
                label = "Exportar CSV",
                icon = Icons.Default.Share,
                onClick = onExportar,
                enabled = !isExporting
            )
        )
    }
    add(TopBarOverflowAction(label = "Gráficos", icon = Icons.Default.BarChart, onClick = onNavigateToGraficos))
    if (onHistoricoCiclos != null) {
        add(TopBarOverflowAction(label = "Histórico de Ciclos", icon = Icons.Default.EventRepeat, onClick = onHistoricoCiclos))
    }
}
