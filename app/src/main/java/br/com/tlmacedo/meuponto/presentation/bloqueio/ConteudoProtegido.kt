package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * Enquanto o app não está aberto, o conteúdo continua composto (navegação e coletores de eventos
 * preservados), mas não é desenhado, não recebe toque nem é lido pelo leitor de tela (C-100). Janelas próprias (diálogos,
 * folhas) não são cobertas aqui: quem as cobre é a `BloqueioActivity`.
 */
@Composable
fun ConteudoProtegido(
    aberto: Boolean,
    modifier: Modifier = Modifier,
    conteudo: @Composable BoxScope.() -> Unit,
) {
    val escondido = Modifier
        .drawWithContent { }
        .clearAndSetSemantics { }
        // Entre o bloqueio e a tela de bloqueio cobrir o app, nenhum toque chega ao conteúdo escondido.
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        }
    Box(
        modifier = modifier.fillMaxSize().then(if (aberto) Modifier else escondido),
        content = conteudo,
    )
}
