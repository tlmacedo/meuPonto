// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryResumoGrid.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyStaggeredGridState

@Composable
internal fun ResumoPeriodoMasonryGrid(
    itens: List<ResumoPeriodoCardItem>,
    itensVisiveis: Set<ResumoPeriodoCardItem>,
    ordemGlobalBase: List<ResumoPeriodoCardItem>,
    onPersistOrder: (List<ResumoPeriodoCardItem>) -> Unit,
    cardContent: @Composable (ResumoPeriodoCardItem, Modifier) -> Unit
) {
    val itensOrdenadosBase = remember(itens, itensVisiveis, ordemGlobalBase) {
        val base = itens.ifEmpty { ordemGlobalBase }
        base
            .distinct()
            .filter { it in itensVisiveis }
    }

    if (itensOrdenadosBase.isEmpty()) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    // A altura das células cresce com a fonte do sistema, para o texto dos cartões nunca ser cortado.
    val unidadeAltura = 52.dp * density.fontScale.coerceIn(1f, 1.5f)
    val espacamento = 8.dp

    var itensOrdenados by remember(itensOrdenadosBase) { mutableStateOf(itensOrdenadosBase) }
    val lazyGridState = rememberLazyStaggeredGridState()

    LaunchedEffect(itensOrdenadosBase) {
        itensOrdenados = itensOrdenadosBase
    }

    fun moverItemNaOrdemLocal(origemIndex: Int, destinoIndex: Int) {
        if (origemIndex == destinoIndex) return
        val ordemVisivelAtual = itensOrdenados.toMutableList()
        if (origemIndex !in ordemVisivelAtual.indices) return
        val removido = ordemVisivelAtual.removeAt(origemIndex)
        val indiceAjustado = destinoIndex.coerceIn(0, ordemVisivelAtual.size)
        ordemVisivelAtual.add(indiceAjustado, removido)
        itensOrdenados = ordemVisivelAtual
    }

    fun persistirOrdemAtual() {
        val ordemGlobalFinal = mergeVisibleOrderIntoGlobal(
            baseOrder = ordemGlobalBase
                .distinct()
                .toMutableList()
                .apply {
                    ResumoPeriodoCardItem.entries.forEach { item ->
                        if (!contains(item)) add(item)
                    }
                },
            visibleSet = itensVisiveis,
            visibleOrdered = itensOrdenados
        )
        onPersistOrder(ordemGlobalFinal)
    }

    val reorderableState = rememberReorderableLazyStaggeredGridState(
        lazyStaggeredGridState = lazyGridState,
        scrollThresholdPadding = PaddingValues(vertical = 48.dp),
        onMove = { from, to ->
            moverItemNaOrdemLocal(from.index, to.index)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
    )

    val alturaGrid = remember(itensOrdenados, unidadeAltura, espacamento, density) {
        with(density) {
            val unidadePx = unidadeAltura.roundToPx()
            val espacamentoPx = espacamento.roundToPx()
            val alturasColunas = IntArray(2)

            itensOrdenados.forEach { item ->
                val span = item.resumoPeriodoRowSpan().coerceIn(1, 3)
                val alturaCard = unidadePx * span + espacamentoPx * (span - 1)
                val coluna = if (alturasColunas[0] <= alturasColunas[1]) 0 else 1
                alturasColunas[coluna] += alturaCard + espacamentoPx
            }

            val alturaTotalPx = (alturasColunas.maxOrNull() ?: 0)
                .let { if (it > 0) it - espacamentoPx else unidadePx }
                .coerceAtLeast(unidadePx)

            alturaTotalPx.toDp()
        }
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        state = lazyGridState,
        modifier = Modifier
            .fillMaxWidth()
            .height(alturaGrid),
        userScrollEnabled = false,
        verticalItemSpacing = espacamento,
        horizontalArrangement = Arrangement.spacedBy(espacamento),
    ) {
        items(
            items = itensOrdenados,
            key = { item -> item.name },
        ) { item ->
            ReorderableItem(
                state = reorderableState,
                key = item.name,
            ) { isDragging ->
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.035f else 1f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 540f),
                    label = "dragScale_${item.name}"
                )
                val interactionSource = remember { MutableInteractionSource() }
                val alturaCard = unidadeAltura * item.resumoPeriodoRowSpan() +
                        espacamento * (item.resumoPeriodoRowSpan() - 1)
                val handleModifier = Modifier.draggableHandle(
                    enabled = true,
                    interactionSource = interactionSource,
                    onDragStarted = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDragStopped = {
                        persistirOrdemAtual()
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )

                Box(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .height(alturaCard)
                        .zIndex(if (isDragging) 2f else 0f)
                        .shadow(
                            elevation = if (isDragging) 8.dp else 0.dp,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .scale(scale)
                ) {
                    cardContent(
                        item,
                        Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = {},
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(32.dp)
                            .then(handleModifier)
                    ) {
                        Icon(
                            imageVector = IconesApp.Arrastar,
                            contentDescription = stringResource(R.string.historico_arrastar_card),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDragging) 0.9f else 0.3f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun ResumoPeriodoCardItem.resumoPeriodoRowSpan(): Int = when (this) {
    ResumoPeriodoCardItem.META,
    ResumoPeriodoCardItem.DIAS_UTEIS,
    ResumoPeriodoCardItem.TRABALHADO -> 3

    ResumoPeriodoCardItem.DESCANSO,
    ResumoPeriodoCardItem.AUSENCIAS,
    ResumoPeriodoCardItem.TOLERANCIAS,
    ResumoPeriodoCardItem.SALDO -> 2

    ResumoPeriodoCardItem.BANCO_HORAS,
    ResumoPeriodoCardItem.SALDO_INICIAL -> 1
}

internal fun mergeVisibleOrderIntoGlobal(
    baseOrder: List<ResumoPeriodoCardItem>,
    visibleSet: Set<ResumoPeriodoCardItem>,
    visibleOrdered: List<ResumoPeriodoCardItem>
): List<ResumoPeriodoCardItem> {
    val queue = ArrayDeque(visibleOrdered)
    return baseOrder.map { item ->
        if (item in visibleSet) queue.removeFirstOrNull() ?: item else item
    }
}
