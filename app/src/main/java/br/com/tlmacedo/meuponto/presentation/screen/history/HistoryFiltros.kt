// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryFiltros.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.util.pluralizar

@Composable
internal fun HistoryFilterBottomSheet(
    filtrosAtivos: Set<FiltroHistorico>,
    options: List<HistoryFilterOption>,
    onDismiss: () -> Unit,
    onApply: (Set<FiltroHistorico>) -> Unit,
    onClear: () -> Unit,
    /** Intervalo do período do resumo à vista (`dd/MM a dd/MM`): as contagens dos chips são dele. */
    intervaloMesRh: String? = null,
    /** Como o período do resumo é chamado na frase: "mês de RH" ou "ciclo do banco". */
    nomePeriodo: String = "mês de RH",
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

            // As contagens vêm do resumo do mês de RH; o filtro vale para todos os meses carregados.
            val subtitulo = if (section == HistoryFilterSection.PRINCIPAIS && intervaloMesRh != null) {
                "Números do $nomePeriodo à vista ($intervaloMesRh); o filtro vale para todos os meses. " +
                    "\"Ajustes pendentes\" conta saldo negativo e falta."
            } else {
                null
            }
            AppFilterSection(title = section.title, subtitle = subtitulo) {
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

/**
 * Faixa fixa com o filtro ativo e quantos dias ele mostra; o "x" (alvo de 48dp) limpa os filtros.
 * A quantidade fica em texto neutro: verde é só para saldo positivo.
 */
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
            .padding(vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp)
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    text = if (filtros.size == 1) "Filtro: ${filtros.first().descricao}" else "${filtros.size} filtros ativos",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = pluralizar(quantidadeResultados, "dia carregado", "dias carregados"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onLimparFiltro) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Limpar filtros",
                    tint = MaterialTheme.colorScheme.primary
                )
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

/** Opções da folha de filtros com as contagens do resumo; função pura (a tela guarda o resultado). */
internal fun buildHistoryFilterOptions(
    resumoPeriodo: ResumoPeriodo,
    filtrosAtivos: Set<FiltroHistorico>,
    /** Falso enquanto o resumo não é o do mês de RH à vista: os chips ficam sem número (Ruling 10). */
    comContagem: Boolean = true,
): List<HistoryFilterOption> = if (!comContagem) {
    opcoesFiltro(resumoPeriodo, filtrosAtivos).map { it.copy(count = 0) }
} else {
    opcoesFiltro(resumoPeriodo, filtrosAtivos)
}

private fun opcoesFiltro(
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
        resumoPeriodo.diasAusenciaTotal,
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
