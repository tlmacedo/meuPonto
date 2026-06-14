package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.lista.OrdemData
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeriadoFilterBottomSheet(
    tiposSelecionados: Set<TipoFeriado>,
    anosSelecionados: Set<Int>,
    anosDisponiveis: List<Int>,
    ordemData: OrdemData,
    onDismissRequest: () -> Unit,
    onApply: (Set<TipoFeriado>, Set<Int>, OrdemData) -> Unit,
    onClear: () -> Unit
) {
    val anoAtual = LocalDate.now().year

    var draftTipos by remember(tiposSelecionados) {
        mutableStateOf(tiposSelecionados)
    }

    var draftAnos by remember(anosSelecionados) {
        mutableStateOf(
            anosSelecionados.ifEmpty {
                setOf(anoAtual)
            }
        )
    }

    var draftOrdem by remember(ordemData) {
        mutableStateOf(ordemData)
    }

    val temFiltrosAtivos =
        draftTipos.isNotEmpty() ||
                draftAnos != setOf(anoAtual)

    AppFilterBottomSheet(
        title = "Filtros de Feriados",
        subtitle = "Refine a listagem por tipo, ano ou ordenação.",
        clearEnabled = temFiltrosAtivos || draftOrdem != OrdemData.CRESCENTE,
        onDismissRequest = onDismissRequest,
        onClear = {
            draftTipos = emptySet()
            draftAnos = setOf(anoAtual)
            draftOrdem = OrdemData.DECRESCENTE
            onClear()
        },
        onApply = {
            onApply(
                draftTipos,
                draftAnos.ifEmpty { setOf(anoAtual) },
                draftOrdem
            )
        }
    ) {
        // Seção: Ordenação
        AppFilterSection(
            title = "Ordenação",
            subtitle = "Como deseja visualizar a lista"
        ) {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draftOrdem == OrdemData.CRESCENTE,
                    label = "Crescente",
                    onClick = { draftOrdem = OrdemData.CRESCENTE }
                )
                AppFilterChip(
                    selected = draftOrdem == OrdemData.DECRESCENTE,
                    label = "Decrescente",
                    onClick = { draftOrdem = OrdemData.DECRESCENTE }
                )
            }
        }

        // Seção: Tipo de Feriado
        AppFilterSection(
            title = "Tipo de Feriado",
            subtitle = "Selecione um ou mais tipos"
        ) {
            AppFilterChipFlow {
                TipoFeriado.entries.forEach { tipo ->
                    AppFilterChip(
                        selected = tipo in draftTipos,
                        label = "${tipo.emoji} ${tipo.descricao}",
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

        // Seção: anos com seleção múltipla.
        if (anosDisponiveis.isNotEmpty()) {
            AppFilterSection(
                title = "Anos",
                subtitle = "Selecione um ou mais anos"
            ) {
                AppFilterChipFlow {
                    anosDisponiveis.forEach { ano ->
                        AppFilterChip(
                            selected = ano in draftAnos,
                            label = ano.toString(),
                            onClick = {
                                draftAnos = if (ano in draftAnos) {
                                    /*
                                     * O modal permite desmarcar livremente. Ao
                                     * aplicar, uma seleção vazia volta ao ano atual.
                                     */
                                    draftAnos - ano
                                } else {
                                    draftAnos + ano
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
