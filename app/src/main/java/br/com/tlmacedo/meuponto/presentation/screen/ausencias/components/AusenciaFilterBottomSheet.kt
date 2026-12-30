package br.com.tlmacedo.meuponto.presentation.screen.ausencias.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.OrdemData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AusenciaFilterBottomSheet(
    tiposSelecionados: Set<TipoAusencia>,
    anoSelecionado: Int?,
    anosDisponiveis: List<Int>,
    ordemData: OrdemData,
    onDismissRequest: () -> Unit,
    onApply: (Set<TipoAusencia>, Int?, OrdemData) -> Unit,
    onClear: () -> Unit
) {
    var draftTipos by remember(tiposSelecionados) { mutableStateOf(tiposSelecionados) }
    var draftAno by remember(anoSelecionado) { mutableStateOf(anoSelecionado) }
    var draftOrdem by remember(ordemData) { mutableStateOf(ordemData) }

    val temFiltrosAtivos = draftTipos.isNotEmpty() || draftAno != null

    AppFilterBottomSheet(
        title = stringResource(R.string.ausencia_filtros_titulo),
        subtitle = stringResource(R.string.ausencia_filtros_subtitulo),
        clearEnabled = temFiltrosAtivos || draftOrdem != OrdemData.DECRESCENTE,
        onDismissRequest = onDismissRequest,
        onClear = {
            draftTipos = emptySet()
            draftAno = null
            draftOrdem = OrdemData.DECRESCENTE
            onClear()
        },
        onApply = { onApply(draftTipos, draftAno, draftOrdem) }
    ) {
        // Seção: Ordenação
        AppFilterSection(
            title = stringResource(R.string.ausencia_filtros_ordenacao),
            subtitle = stringResource(R.string.ausencia_filtros_ordenacao_desc)
        ) {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draftOrdem == OrdemData.DECRESCENTE,
                    label = stringResource(R.string.ausencia_filtros_datas_decrescentes),
                    onClick = { draftOrdem = OrdemData.DECRESCENTE }
                )
                AppFilterChip(
                    selected = draftOrdem == OrdemData.CRESCENTE,
                    label = stringResource(R.string.ausencia_filtros_datas_crescentes),
                    onClick = { draftOrdem = OrdemData.CRESCENTE }
                )
            }
        }

        // Seção: Tipo de Ausência
        AppFilterSection(
            title = stringResource(R.string.ausencia_tipo),
            subtitle = stringResource(R.string.ausencia_filtros_tipo_desc)
        ) {
            AppFilterChipFlow {
                TipoAusencia.todos.forEach { tipo ->
                    AppFilterChip(
                        selected = tipo in draftTipos,
                        label = "${tipo.emoji} ${stringResource(tipo.rotuloRes())}",
                        onClick = {
                            draftTipos = if (tipo in draftTipos) {
                                draftTipos - tipo
                            } else {
                                draftTipos + tipo
                            }
                        }
                    )
                }
            }
        }

        // Seção: Ano
        if (anosDisponiveis.isNotEmpty()) {
            AppFilterSection(
                title = stringResource(R.string.ausencia_filtros_ano),
                subtitle = stringResource(R.string.ausencia_filtros_ano_desc)
            ) {
                AppFilterChipFlow {
                    anosDisponiveis.forEach { ano ->
                        AppFilterChip(
                            selected = draftAno == ano,
                            label = ano.toString(),
                            onClick = {
                                draftAno = if (draftAno == ano) null else ano
                            }
                        )
                    }
                }
            }
        }
    }
}
