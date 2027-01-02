// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryResumoConfig.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun ResumoPeriodoConfigDialog(
    itensSelecionados: Set<ResumoPeriodoCardItem>,
    ordemSelecionada: List<ResumoPeriodoCardItem>,
    onSaveItems: (Set<ResumoPeriodoCardItem>, List<ResumoPeriodoCardItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val ordemInicial = remember(ordemSelecionada) {
        ordemSelecionada.distinct().toMutableList().apply {
            ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
        }.toList()
    }
    var itensRascunho by rememberSaveable(
        itensSelecionados,
        stateSaver = listSaver(
            save = { set -> set.map { it.name } },
            restore = { saved ->
                saved.mapNotNull { name -> ResumoPeriodoCardItem.entries.firstOrNull { it.name == name } }
                    .toSet()
            }
        )
    ) { mutableStateOf(itensSelecionados) }
    var ordemRascunho by rememberSaveable(
        ordemInicial,
        stateSaver = listSaver(
            save = { lista -> lista.map { it.name } },
            restore = { saved ->
                saved.mapNotNull { name ->
                    ResumoPeriodoCardItem.entries.firstOrNull { it.name == name }
                }.distinct().toMutableList().apply {
                    ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
                }.toList()
            }
        )
    ) { mutableStateOf(ordemInicial) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var dragAccumulatedY by remember { mutableStateOf(0f) }

    fun toggleItem(item: ResumoPeriodoCardItem) {
        itensRascunho = if (item in itensRascunho) {
            if (itensRascunho.size == 1) itensRascunho else itensRascunho - item
        } else {
            itensRascunho + item
        }
    }

    fun moveItem(from: Int, to: Int) {
        if (from == to || from !in ordemRascunho.indices || to !in ordemRascunho.indices) return
        val mutable = ordemRascunho.toMutableList()
        val moved = mutable.removeAt(from)
        mutable.add(to, moved)
        ordemRascunho = mutable
    }

    val presetSelecionado = ResumoPeriodoPreset.entries.firstOrNull { it.itens == itensRascunho }
    val isPersonalizado = presetSelecionado == null
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        corpoRola = false, // a LazyColumn do corpo rola e arrasta para ordenar
        title = { Text(stringResource(R.string.historico_personalizar_resumo_periodo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.historico_aplicar_ao_concluir),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoPeriodoPreset.entries.forEach { preset ->
                        AssistChip(
                            onClick = { itensRascunho = preset.itens },
                            label = { Text(stringResource(preset.tituloRes)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (presetSelecionado == preset) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                        )
                    }
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = { Text(stringResource(R.string.historico_preset_personalizado)) },
                        colors = AssistChipDefaults.assistChipColors(
                            disabledContainerColor = if (isPersonalizado) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            disabledLabelColor = if (isPersonalizado) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    )
                }

                LazyColumn(
                    modifier = Modifier.heightIn(
                        max = if (adaptive.isShortHeight || adaptive.isVeryLargeFont) 300.dp else 420.dp
                    )
                ) {
                    itemsIndexed(ordemRascunho, key = { _, item -> item.name }) { index, item ->
                        val selecionado = item in itensRascunho
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { toggleItem(item) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selecionado,
                                onCheckedChange = { toggleItem(item) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(item.tituloRes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = IconesApp.Arrastar,
                                contentDescription = stringResource(R.string.historico_arrastar_item, stringResource(item.tituloRes)),
                                tint = if (dragIndex == index) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .pointerInput(ordemRascunho, index) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                dragIndex = index
                                                dragAccumulatedY = 0f
                                            },
                                            onDragCancel = {
                                                dragIndex = null
                                                dragAccumulatedY = 0f
                                            },
                                            onDragEnd = {
                                                dragIndex = null
                                                dragAccumulatedY = 0f
                                            }
                                        ) { change, dragAmount ->
                                            val current =
                                                dragIndex ?: return@detectDragGesturesAfterLongPress
                                            dragAccumulatedY += dragAmount.y
                                            val threshold = 36.dp.toPx()
                                            when {
                                                dragAccumulatedY >= threshold && current < ordemRascunho.lastIndex -> {
                                                    moveItem(current, current + 1)
                                                    dragIndex = current + 1
                                                    dragAccumulatedY = 0f
                                                }

                                                dragAccumulatedY <= -threshold && current > 0 -> {
                                                    moveItem(current, current - 1)
                                                    dragIndex = current - 1
                                                    dragAccumulatedY = 0f
                                                }
                                            }
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSaveItems(itensRascunho, ordemRascunho)
                    onDismiss()
                }
            ) { Text(stringResource(R.string.historico_concluir)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancelar)) } }
    )
}
