// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/feriados/components/FeriadoFilterChips.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.lista.OrdemData

/**
 * Chips de filtro para tipos de feriado com suporte a múltipla seleção e ordenação.
 *
 * @author Thiago
 * @since 3.0.0
 * @updated 5.3.0 - Múltipla seleção de tipos e ordenação
 */
@Composable
fun FeriadoFilterChips(
    tiposSelecionados: Set<TipoFeriado>,
    anoSelecionado: Int?,
    anosDisponiveis: List<Int>,
    ordemData: OrdemData,
    buscaAtiva: Boolean = false,
    onToggleTipo: (TipoFeriado) -> Unit,
    onAnoChange: (Int?) -> Unit,
    onToggleOrdem: () -> Unit,
    onLimparFiltros: () -> Unit,
    modifier: Modifier = Modifier
) {
    val temFiltrosAtivos = tiposSelecionados.isNotEmpty() || anoSelecionado != null || buscaAtiva

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Linha 1: Tipos de feriado
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Chip de ordenação
            AssistChip(
                onClick = onToggleOrdem,
                label = {
                    Text(
                        text = when (ordemData) {
                            OrdemData.CRESCENTE -> "Próximos"
                            OrdemData.DECRESCENTE -> "Distantes"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = when (ordemData) {
                            OrdemData.CRESCENTE -> Icons.Default.ArrowUpward
                            OrdemData.DECRESCENTE -> Icons.Default.ArrowDownward
                        },
                        contentDescription = "Ordenação"
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )

            // Separador visual
            Text(
                text = "|",
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Chips de tipo (múltipla seleção)
            TipoFeriado.entries.forEach { tipo ->
                FilterChip(
                    selected = tipo in tiposSelecionados,
                    onClick = { onToggleTipo(tipo) },
                    label = { Text("${tipo.emoji} ${tipo.descricao}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        // Linha 2: Anos e limpar filtros
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Chip para limpar filtros
            if (temFiltrosAtivos) {
                FilterChip(
                    selected = false,
                    onClick = onLimparFiltros,
                    label = { Text("Limpar filtros") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "Limpar filtros",
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        labelColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                )

                // Separador visual
                Text(
                    text = "|",
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Chips de ano
            anosDisponiveis.forEach { ano ->
                val selecionado = anoSelecionado == ano
                FilterChip(
                    selected = selecionado,
                    onClick = {
                        onAnoChange(if (anoSelecionado == ano) null else ano)
                    },
                    label = { Text(ano.toString()) },
                    leadingIcon = if (selecionado) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        // Indicador de filtros ativos
        if (tiposSelecionados.isNotEmpty()) {
            Text(
                text = "${tiposSelecionados.size} tipo(s) selecionado(s)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
