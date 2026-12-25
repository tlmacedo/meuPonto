package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterSection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
internal fun ChamadoFilterBottomSheet(
    filtros: ChamadoListFiltros,
    onDismiss: () -> Unit,
    onApply: (ChamadoListFiltros) -> Unit,
    onClear: () -> Unit
) {
    var draft by remember(filtros) { mutableStateOf(filtros) }

    AppFilterBottomSheet(
        title = "Filtros",
        subtitle = "Refine a lista de chamados sem sair da tela.",
        clearEnabled = draft.podeLimpar,
        onDismissRequest = onDismiss,
        onClear = onClear,
        onApply = { onApply(draft) }
    ) {
        AppFilterSection(
            title = "Ordenar por",
            subtitle = "Escolha sempre um campo e uma direção."
        ) {
            AppFilterChipFlow {
                OrdenacaoCampoChamado.entries.forEach { campo ->
                    AppFilterChip(
                        selected = draft.ordenacao.campo == campo,
                        label = campo.label,
                        onClick = {
                            draft = draft.copy(
                                ordenacao = draft.ordenacao.comCampo(campo)
                            )
                        }
                    )
                }
            }

            AppFilterChipFlow {
                OrdenacaoDirecaoChamado.entries.forEach { direcao ->
                    AppFilterChip(
                        selected = draft.ordenacao.direcao == direcao,
                        label = direcao.label,
                        onClick = {
                            draft = draft.copy(
                                ordenacao = draft.ordenacao.comDirecao(direcao)
                            )
                        }
                    )
                }
            }
        }

        AppFilterSection(
            title = "Status",
            subtitle = "Selecione um ou mais status."
        ) {
            AppFilterChipFlow {
                ChamadoStatusFiltro.entries.forEach { filtro ->
                    AppFilterChip(
                        selected = draft.status.contains(filtro),
                        label = filtro.label,
                        onClick = {
                            draft = draft.copy(
                                status = alternarStatusChamadoFiltro(draft.status, filtro)
                            )
                        }
                    )
                }
            }
        }

        AppFilterSection(title = "Período") {
            AppFilterChipFlow {
                ChamadoPeriodoFiltro.entries.forEach { filtro ->
                    AppFilterChip(
                        selected = draft.periodo == filtro,
                        label = filtro.label,
                        onClick = { draft = draft.copy(periodo = filtro) }
                    )
                }
            }

            if (draft.periodo == ChamadoPeriodoFiltro.PERSONALIZADO) {
                DateRangeFields(
                    dataInicial = draft.dataInicial,
                    dataFinal = draft.dataFinal,
                    onDataInicialChange = { data ->
                        draft = draft.copy(
                            dataInicial = data,
                            periodo = ChamadoPeriodoFiltro.PERSONALIZADO
                        )
                    },
                    onDataFinalChange = { data ->
                        draft = draft.copy(
                            dataFinal = data,
                            periodo = ChamadoPeriodoFiltro.PERSONALIZADO
                        )
                    }
                )
            }
        }

        AppFilterSection(
            title = "Categoria",
            subtitle = "Selecione uma ou mais categorias."
        ) {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draft.categorias.isEmpty(),
                    label = "Todas categorias",
                    onClick = { draft = draft.copy(categorias = emptySet()) }
                )

                CategoriaChamado.entries.forEach { categoria ->
                    AppFilterChip(
                        selected = draft.categorias.contains(categoria),
                        label = categoria.label,
                        onClick = {
                            draft = draft.copy(
                                categorias = alternarCategoriaChamadoFiltro(
                                    draft.categorias,
                                    categoria
                                )
                            )
                        }
                    )
                }
            }
        }

        AppFilterSection(
            title = "Prioridade",
            subtitle = "Selecione uma ou mais prioridades."
        ) {
            AppFilterChipFlow {
                AppFilterChip(
                    selected = draft.prioridades.isEmpty(),
                    label = "Todas prioridades",
                    onClick = { draft = draft.copy(prioridades = emptySet()) }
                )

                PrioridadeChamado.entries.forEach { prioridade ->
                    AppFilterChip(
                        selected = draft.prioridades.contains(prioridade),
                        label = prioridade.label,
                        onClick = {
                            draft = draft.copy(
                                prioridades = alternarPrioridadeChamadoFiltro(
                                    draft.prioridades,
                                    prioridade
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}


@Composable
private fun DateRangeFields(
    dataInicial: LocalDate?,
    dataFinal: LocalDate?,
    onDataInicialChange: (LocalDate?) -> Unit,
    onDataFinalChange: (LocalDate?) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChamadoDatePickerField(
            label = "Inicial",
            value = dataInicial,
            onValueChange = onDataInicialChange,
            modifier = Modifier.weight(1f)
        )

        ChamadoDatePickerField(
            label = "Final",
            value = dataFinal,
            onValueChange = onDataFinalChange,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChamadoDatePickerField(
    label: String,
    value: LocalDate?,
    onValueChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = value?.toEpochMillisChamadoFilter()
    )

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onValueChange(datePickerState.selectedDateMillis?.toLocalDateChamadoFilter())
                        showPicker = false
                    }
                ) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    /*
     * O campo inteiro abre o calendário, evitando depender de toque no texto
     * ou em um ícone pequeno dentro do campo.
     */
    Surface(
        modifier = modifier
            .height(64.dp)
            .clickable(role = Role.Button) { showPicker = true },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.74f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = value?.format(INPUT_DATE_FORMATTER) ?: "Selecionar data",
                style = MaterialTheme.typography.bodyLarge,
                color = if (value == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun LocalDate.toEpochMillisChamadoFilter(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateChamadoFilter(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
