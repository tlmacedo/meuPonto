package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Rótulo (Entrada/Saída) e menu ⋮: lado a lado quando cabem; senão o menu ganha uma linha própria acima, para o
 * rótulo não ser cortado em fonte normal (a 2.0× ainda corta, ver C-53) (na captura escura da Home o rótulo aparecia como "Entrad"). Usa um Layout próprio
 * (não BoxWithConstraints) porque a linha do turno usa IntrinsicSize.Min, que SubcomposeLayout não suporta.
 * Filhos: menu, rótulo e uma medida de referência invisível (o rótulo mais largo, só para decidir o modo). Entrada: menu à esquerda; Saída ([menuNoFinal]): à direita.
 */
@Composable
internal fun RotuloComMenu(
    menuNoFinal: Boolean,
    forcarEmpilhado: Boolean,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(content = content, modifier = Modifier.fillMaxWidth()) { medidas, restricoes ->
        val solta = restricoes.copy(minWidth = 0, minHeight = 0)
        val menu = medidas[0].measure(solta)
        val rotulo = medidas[1].measure(solta)
        val referencia = medidas[2].measure(solta)
        val minAltura = 36.dp.roundToPx()
        val largura = restricoes.maxWidth
        val lado = !forcarEmpilhado && menu.width + maxOf(rotulo.width, referencia.width) <= largura
        if (lado) {
            val altura = maxOf(minAltura, menu.height, rotulo.height)
            val total = menu.width + rotulo.width
            val inicio = (largura - total) / 2
            layout(largura, altura) {
                val xMenu = if (menuNoFinal) inicio + rotulo.width else inicio
                val xRotulo = if (menuNoFinal) inicio else inicio + menu.width
                menu.place(xMenu, (altura - menu.height) / 2)
                rotulo.place(xRotulo, (altura - rotulo.height) / 2)
            }
        } else {
            val alturaMenu = maxOf(minAltura, menu.height)
            layout(largura, alturaMenu + rotulo.height) {
                menu.place((largura - menu.width) / 2, (alturaMenu - menu.height) / 2)
                rotulo.place((largura - rotulo.width) / 2, alturaMenu)
            }
        }
    }
}
