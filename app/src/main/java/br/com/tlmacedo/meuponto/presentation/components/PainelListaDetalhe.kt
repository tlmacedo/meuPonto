package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

enum class ModoPainel { Empilhado, DoisPaineis }

/** Dois painéis só a partir de 840dp e sem fonte muito grande; senão, um de cada vez. */
fun modoPainel(info: AdaptiveInfo): ModoPainel =
    if (info.screenWidthDp >= 840 && !info.isVeryLargeFont) ModoPainel.DoisPaineis
    else ModoPainel.Empilhado

/**
 * Lista-detalhe adaptativo. Em [ModoPainel.DoisPaineis] a lista fica à esquerda (40%) e o detalhe
 * à direita (60%); em [ModoPainel.Empilhado] mostra a lista ou o detalhe, com transição.
 * Quem usa controla [selecionado] e trata o botão voltar (voltar = `selecionado = null`).
 */
@Composable
fun <T : Any> PainelListaDetalhe(
    selecionado: T?,
    lista: @Composable (Modifier) -> Unit,
    detalhe: @Composable (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val desligado = rememberAnimacoesDesligadas()
    when (modoPainel(LocalAdaptiveInfo.current)) {
        ModoPainel.DoisPaineis -> Row(modifier = modifier.fillMaxSize()) {
            lista(Modifier.weight(0.4f).fillMaxHeight().padding(end = 8.dp))
            AnimatedContent(
                targetState = selecionado,
                modifier = Modifier.weight(0.6f).fillMaxHeight(),
                transitionSpec = {
                    fadeIn(MotionSpecs.respeitando(desligado, MotionSpecs.padrao())) togetherWith
                            fadeOut(MotionSpecs.respeitando(desligado, tween(90)))
                },
                label = "detalhePainel"
            ) { alvo -> alvo?.let { detalhe(it) } }
        }

        ModoPainel.Empilhado -> AnimatedContent(
            targetState = selecionado,
            modifier = modifier.fillMaxSize(),
            transitionSpec = {
                val abrindo = targetState != null
                val deslocamento = MotionSpecs.respeitando(desligado, MotionSpecs.padrao(IntOffset.VisibilityThreshold))
                val fade = MotionSpecs.respeitando(desligado, MotionSpecs.padrao<Float>())
                if (abrindo) {
                    (slideInHorizontally(deslocamento) { it / 3 } + fadeIn(fade)) togetherWith
                            (slideOutHorizontally(deslocamento) { -it / 6 } + fadeOut(fade))
                } else {
                    (slideInHorizontally(deslocamento) { -it / 6 } + fadeIn(fade)) togetherWith
                            (slideOutHorizontally(deslocamento) { it / 3 } + fadeOut(fade))
                }
            },
            label = "listaOuDetalhe"
        ) { alvo ->
            if (alvo == null) lista(Modifier.fillMaxSize()) else detalhe(alvo)
        }
    }
}
