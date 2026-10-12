// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/Motion.kt
package br.com.tlmacedo.meuponto.presentation.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize

/**
 * Indica se o usuário desligou as animações do sistema ("Remover animações").
 * Animações do Compose já respeitam a escala; use isto para sequências com delay
 * e para efeitos contínuos, que devem virar estado estático.
 */
@Composable
fun rememberAnimacoesDesligadas(): Boolean {
    val contexto = LocalContext.current
    return remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Constantes de ritmo do motion (entrada escalonada de listas). */
object MotionTokens {
    /** Só os primeiros itens de uma lista animam a entrada; os demais aparecem direto. */
    const val MAX_ESCALONADOS = 8
    const val PASSO_ESCALONADO_MS = 40L

    fun escalona(indice: Int): Boolean = indice in 0 until MAX_ESCALONADOS

    fun atrasoEscalonado(indice: Int): Long =
        if (escalona(indice)) indice * PASSO_ESCALONADO_MS else 0L
}

/**
 * Três personalidades de spring do app (Material 3 1.3.1 não tem `MotionScheme`).
 * Troque os valores aqui para ajustar o movimento do app inteiro.
 * Em specs de [androidx.compose.ui.unit.IntOffset] passe `IntOffset.VisibilityThreshold`;
 * sem o limiar a cauda da mola corre até 0,01 px e alonga a transição.
 */
object MotionSpecs {
    /** Toque e mudança de estado: curto, seco. */
    fun <T> rapido(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium, visibilityThreshold = visibilityThreshold)

    /** Conteúdo entrando e saindo. */
    fun <T> padrao(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = visibilityThreshold)

    /** Entrada de tela e formas que se transformam: um leve overshoot. */
    fun <T> expressivo(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 300f, visibilityThreshold = visibilityThreshold)

    /** Com "Remover animações" ativo o spec vira troca instantânea. */
    fun <T> respeitando(desligado: Boolean, spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> =
        if (desligado) snap() else spec
}

/**
 * Crossfade rápido para trocar um rótulo curto (data, Entrada↔Saída) no `AnimatedContent`.
 * Com "Remover animações" vira troca instantânea, sem animar o tamanho.
 */
fun <S> AnimatedContentTransitionScope<S>.crossfadeRapido(desligado: Boolean): ContentTransform =
    if (desligado) {
        EnterTransition.None togetherWith ExitTransition.None using null
    } else {
        fadeIn(MotionSpecs.rapido()) togetherWith fadeOut(MotionSpecs.rapido()) using
            SizeTransform(clip = false) { _, _ -> MotionSpecs.rapido(IntSize.VisibilityThreshold) }
    }
