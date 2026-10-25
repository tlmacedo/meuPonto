// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryFiltros.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSummaryCard
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.Amber
import br.com.tlmacedo.meuponto.presentation.theme.PurpleFeriado
import br.com.tlmacedo.meuponto.util.pluralizar

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SecaoFiltros(
    resumoPeriodo: ResumoPeriodo,
    filtrosAtivos: Set<FiltroHistorico>,
    onFiltroClick: (FiltroHistorico) -> Unit,
    onLimparFiltros: () -> Unit,
    onAbrirFiltros: () -> Unit,
    options: List<HistoryFilterOption>,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HistoryFilterSummaryCard(
                filtrosAtivos = filtrosAtivos,
                options = options,
                onAbrirFiltros = onAbrirFiltros,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HistoryFilterSummaryCard(
    filtrosAtivos: Set<FiltroHistorico>,
    options: List<HistoryFilterOption>,
    onAbrirFiltros: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtrosSelecionados = options.filter { it.isSelected && it.filtro != FiltroHistorico.TODOS }
    val filtrosDescricao = when {
        filtrosSelecionados.isEmpty() -> "Refine a lista por status, ausências e exceções."
        filtrosSelecionados.size == 1 -> filtrosSelecionados.first().label
        else -> "${filtrosSelecionados.first().label} + ${pluralizar(filtrosSelecionados.size - 1, "filtro", "filtros")}"
    }

    AppFilterSummaryCard(
        title = if (filtrosSelecionados.isEmpty()) "Filtros do histórico" else "Filtros ativos",
        description = filtrosDescricao,
        activeFiltersCount = filtrosAtivos.size,
        onOpenFilters = onAbrirFiltros,
        modifier = modifier
    )
}

@Composable
internal fun HistoryFilterBottomSheet(
    filtrosAtivos: Set<FiltroHistorico>,
    options: List<HistoryFilterOption>,
    onDismiss: () -> Unit,
    onApply: (Set<FiltroHistorico>) -> Unit,
    onClear: () -> Unit,
) {
    var draft by remember(filtrosAtivos) { mutableStateOf(filtrosAtivos) }

    AppFilterBottomSheet(
        title = "Filtros do histórico",
        subtitle = "Refine os dias por status, ausências e exceções.",
        clearEnabled = draft.isNotEmpty(),
        onDismissRequest = onDismiss,
        onClear = onClear,
        onApply = { onApply(draft) }
    ) {
        historyFilterSections.forEach { section ->
            val sectionOptions = options.filter { it.section == section }
            if (sectionOptions.isEmpty()) return@forEach

            AppFilterSection(title = section.title) {
                AppFilterChipFlow {
                    sectionOptions.forEach { option ->
                        AppFilterChip(
                            selected = if (option.filtro == FiltroHistorico.TODOS) {
                                draft.isEmpty()
                            } else {
                                option.filtro in draft
                            },
                            label = option.sheetLabel,
                            onClick = {
                                draft = when (option.filtro) {
                                    FiltroHistorico.TODOS -> emptySet()
                                    else -> if (option.filtro in draft) {
                                        draft - option.filtro
                                    } else {
                                        draft + option.filtro
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FiltroAtivoIndicator(
    filtros: Set<FiltroHistorico>,
    quantidadeResultados: Int,
    onLimparFiltro: () -> Unit
) {
    ThemedOutlinedSurface(
        accentColor = MaterialTheme.colorScheme.primary,
        selected = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(role = Role.Button) { onLimparFiltro() },
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (filtros.size == 1) "Filtro: ${filtros.first().descricao}" else "${filtros.size} filtros ativos",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary
                ) {
                    Text(
                        text = quantidadeResultados.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )

                }
            }
        }
    }
}

internal enum class HistoryFilterSection(val title: String) {
    PRINCIPAIS("Visão geral"),
    AUSENCIAS("Ausências e exceções"),
    ESPECIAIS("Especiais")
}

internal data class HistoryFilterOption(
    val filtro: FiltroHistorico,
    val label: String,
    val emoji: String,
    val count: Int,
    val isSelected: Boolean,
    val section: HistoryFilterSection,
    val backgroundColor: Color? = null,
) {
    val sheetLabel: String
        get() = if (count > 0) "$emoji $label • $count" else "$emoji $label"
}

private val historyFilterSections = listOf(
    HistoryFilterSection.PRINCIPAIS,
    HistoryFilterSection.AUSENCIAS,
    HistoryFilterSection.ESPECIAIS,
)

@Composable
internal fun buildHistoryFilterOptions(
    resumoPeriodo: ResumoPeriodo,
    filtrosAtivos: Set<FiltroHistorico>,
): List<HistoryFilterOption> = listOf(
    HistoryFilterOption(
        filtro = FiltroHistorico.TODOS,
        label = "Todos",
        emoji = "✨",
        count = resumoPeriodo.totalDiasPeriodo,
        isSelected = filtrosAtivos.isEmpty(),
        section = HistoryFilterSection.PRINCIPAIS,
    ),
    HistoryFilterOption(
        FiltroHistorico.UTEIS,
        "Úteis",
        "📅",
        resumoPeriodo.diasUteis,
        FiltroHistorico.UTEIS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.COMPLETOS,
        "Completos",
        "✅",
        resumoPeriodo.diasCompletos,
        FiltroHistorico.COMPLETOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.INCOMPLETOS,
        "Incompletos",
        "🔄",
        resumoPeriodo.diasIncompletos,
        FiltroHistorico.INCOMPLETOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.FERIADOS,
        "Feriados",
        "🎉",
        resumoPeriodo.diasFeriado,
        FiltroHistorico.FERIADOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.QUALQUER_AUSENCIA,
        "Ausências",
        "📋",
        0,
        FiltroHistorico.QUALQUER_AUSENCIA in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.COM_PROBLEMAS,
        label = "Ajustes pendentes",
        emoji = "⚠️",
        count = resumoPeriodo.diasComProblemas,
        isSelected = FiltroHistorico.COM_PROBLEMAS in filtrosAtivos,
        section = HistoryFilterSection.PRINCIPAIS,
        backgroundColor = Amber.copy(alpha = 0.1f),
    ),
    HistoryFilterOption(
        FiltroHistorico.DECLARACOES,
        "Declarações",
        "📄",
        resumoPeriodo.quantidadeDeclaracoes,
        FiltroHistorico.DECLARACOES in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.ATESTADOS,
        "Atestados",
        "🏥",
        resumoPeriodo.quantidadeAtestados,
        FiltroHistorico.ATESTADOS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.FALTAS,
        label = "Faltas",
        emoji = "❌",
        count = resumoPeriodo.diasFaltas,
        isSelected = FiltroHistorico.FALTAS in filtrosAtivos,
        section = HistoryFilterSection.AUSENCIAS,
        backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
    ),
    HistoryFilterOption(
        FiltroHistorico.FERIAS,
        "Férias",
        "🏖️",
        resumoPeriodo.diasFerias,
        FiltroHistorico.FERIAS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.FOLGAS,
        "Folgas",
        "😴",
        resumoPeriodo.diasFolga,
        FiltroHistorico.FOLGAS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.DESCANSO,
        "Folga semanal",
        "🛋️",
        resumoPeriodo.diasDescanso,
        FiltroHistorico.DESCANSO in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.DAY_OFF,
        "Day-off",
        "🎁",
        resumoPeriodo.diasFolgaDayOff,
        FiltroHistorico.DAY_OFF in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.FUTUROS,
        label = "Futuros",
        emoji = "🔮",
        count = resumoPeriodo.diasFuturos,
        isSelected = FiltroHistorico.FUTUROS in filtrosAtivos,
        section = HistoryFilterSection.ESPECIAIS,
        backgroundColor = PurpleFeriado.copy(alpha = 0.1f),
    )
)

internal fun sincronizarFiltrosHistorico(
    filtrosAtuais: Set<FiltroHistorico>,
    filtrosDesejados: Set<FiltroHistorico>,
    onToggleFiltro: (FiltroHistorico) -> Unit,
    onLimparFiltros: () -> Unit,
) {
    if (filtrosDesejados.isEmpty()) {
        onLimparFiltros()
        return
    }

    val diferencas =
        (filtrosAtuais union filtrosDesejados) - (filtrosAtuais intersect filtrosDesejados)
    diferencas.forEach(onToggleFiltro)
}
