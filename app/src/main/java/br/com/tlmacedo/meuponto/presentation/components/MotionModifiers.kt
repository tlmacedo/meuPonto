// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/MotionModifiers.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Entrada de item de lista: sobe 16dp e aparece, com atraso por posição.
 * Só os primeiros [MotionTokens.MAX_ESCALONADOS] itens animam; com "Remover animações"
 * ativo o modificador não faz nada.
 */
@Composable
fun Modifier.entradaEscalonada(indice: Int): Modifier {
    if (rememberAnimacoesDesligadas() || !MotionTokens.escalona(indice)) return this
    val deslocamentoPx = with(LocalDensity.current) { 16.dp.toPx() }
    val progresso = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(MotionTokens.atrasoEscalonado(indice))
        progresso.animateTo(1f, MotionSpecs.padrao())
    }
    return this.graphicsLayer {
        alpha = progresso.value
        translationY = (1f - progresso.value) * deslocamentoPx
    }
}

/** Entrada de um bloco isolado (cartão de destaque, banner): é a posição 0 da cascata. */
@Composable
fun Modifier.aparecer(): Modifier = entradaEscalonada(0)

/**
 * Feedback de toque: o elemento encolhe para 97% enquanto pressionado.
 * Passe o mesmo [interactionSource] usado no `clickable`/botão.
 */
@Composable
fun Modifier.toquePressionado(interactionSource: InteractionSource): Modifier {
    if (rememberAnimacoesDesligadas()) return this
    val pressionado by interactionSource.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (pressionado) 0.97f else 1f,
        animationSpec = MotionSpecs.rapido(),
        label = "escalaToque"
    )
    return this.graphicsLayer {
        scaleX = escala
        scaleY = escala
    }
}
