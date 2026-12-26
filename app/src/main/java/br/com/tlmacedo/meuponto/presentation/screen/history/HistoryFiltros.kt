// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryFiltros.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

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
    nomePeriodo: String = stringResource(R.string.historico_mes_de_rh_na_frase),
) {
    var draft by remember(filtrosAtivos) { mutableStateOf(filtrosAtivos) }

    AppFilterBottomSheet(
        title = stringResource(R.string.historico_filtros_titulo),
        subtitle = stringResource(R.string.historico_filtros_subtitulo),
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
                stringResource(R.string.historico_filtros_contagens, nomePeriodo, intervaloMesRh)
            } else {
                null
            }
            AppFilterSection(title = stringResource(section.titleRes), subtitle = subtitulo) {
                AppFilterChipFlow {
                    sectionOptions.forEach { option ->
                        AppFilterChip(
                            selected = if (option.filtro == FiltroHistorico.TODOS) {
                                draft.isEmpty()
                            } else {
                                option.filtro in draft
                            },
                            label = option.sheetLabel(stringResource(option.labelRes)),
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
                    text = if (filtros.size == 1) {
                        stringResource(R.string.historico_filtro_ativo, stringResource(filtros.first().descricaoRes))
                    } else {
                        stringResource(R.string.historico_filtros_ativos, filtros.size)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.historico_dias_carregados, formaPlural(quantidadeResultados), quantidadeResultados
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onLimparFiltro) {
                Icon(
                    imageVector = IconesApp.Fechar,
                    contentDescription = stringResource(R.string.historico_limpar_filtros),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

internal enum class HistoryFilterSection(@StringRes val titleRes: Int) {
    PRINCIPAIS(R.string.historico_filtros_secao_visao_geral),
    AUSENCIAS(R.string.historico_filtros_secao_ausencias),
    ESPECIAIS(R.string.historico_filtros_secao_especiais)
}

internal data class HistoryFilterOption(
    val filtro: FiltroHistorico,
    @StringRes val labelRes: Int,
    val emoji: String,
    val count: Int,
    val isSelected: Boolean,
    val section: HistoryFilterSection,
    val backgroundColor: Color? = null,
) {
    fun sheetLabel(label: String): String =
        if (count > 0) "$emoji $label • $count" else "$emoji $label"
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
        labelRes = R.string.historico_filtro_todos,
        emoji = "✨",
        count = resumoPeriodo.totalDiasPeriodo,
        isSelected = filtrosAtivos.isEmpty(),
        section = HistoryFilterSection.PRINCIPAIS,
    ),
    HistoryFilterOption(
        FiltroHistorico.UTEIS,
        R.string.historico_filtro_uteis,
        "📅",
        resumoPeriodo.diasUteis,
        FiltroHistorico.UTEIS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.COMPLETOS,
        R.string.historico_filtro_completos,
        "✅",
        resumoPeriodo.diasCompletos,
        FiltroHistorico.COMPLETOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.INCOMPLETOS,
        R.string.historico_filtro_incompletos,
        "🔄",
        resumoPeriodo.diasIncompletos,
        FiltroHistorico.INCOMPLETOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.FERIADOS,
        R.string.historico_filtro_feriados,
        "🎉",
        resumoPeriodo.diasFeriado,
        FiltroHistorico.FERIADOS in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        FiltroHistorico.QUALQUER_AUSENCIA,
        R.string.historico_filtro_ausencias,
        "📋",
        resumoPeriodo.diasAusenciaTotal,
        FiltroHistorico.QUALQUER_AUSENCIA in filtrosAtivos,
        HistoryFilterSection.PRINCIPAIS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.COM_PROBLEMAS,
        labelRes = R.string.historico_filtro_ajustes_pendentes,
        emoji = "⚠️",
        count = resumoPeriodo.diasComProblemas,
        isSelected = FiltroHistorico.COM_PROBLEMAS in filtrosAtivos,
        section = HistoryFilterSection.PRINCIPAIS,
    ),
    HistoryFilterOption(
        FiltroHistorico.DECLARACOES,
        R.string.historico_filtro_declaracoes,
        "📄",
        resumoPeriodo.quantidadeDeclaracoes,
        FiltroHistorico.DECLARACOES in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.ATESTADOS,
        R.string.historico_filtro_atestados,
        "🏥",
        resumoPeriodo.quantidadeAtestados,
        FiltroHistorico.ATESTADOS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.FALTAS,
        labelRes = R.string.historico_filtro_faltas,
        emoji = "❌",
        count = resumoPeriodo.diasFaltas,
        isSelected = FiltroHistorico.FALTAS in filtrosAtivos,
        section = HistoryFilterSection.AUSENCIAS,
    ),
    HistoryFilterOption(
        FiltroHistorico.FERIAS,
        R.string.historico_filtro_ferias,
        "🏖️",
        resumoPeriodo.diasFerias,
        FiltroHistorico.FERIAS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.FOLGAS,
        R.string.historico_filtro_folgas,
        "😴",
        resumoPeriodo.diasFolga,
        FiltroHistorico.FOLGAS in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.DESCANSO,
        R.string.historico_filtro_folga_semanal,
        "🛋️",
        resumoPeriodo.diasDescanso,
        FiltroHistorico.DESCANSO in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        FiltroHistorico.DAY_OFF,
        R.string.historico_filtro_day_off,
        "🎁",
        resumoPeriodo.diasFolgaDayOff,
        FiltroHistorico.DAY_OFF in filtrosAtivos,
        HistoryFilterSection.AUSENCIAS
    ),
    HistoryFilterOption(
        filtro = FiltroHistorico.FUTUROS,
        labelRes = R.string.historico_filtro_futuros,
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
