package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

/** Início do título do grupo: ícone de 22dp mais 12dp de espaço. */
private val RECUO_DOS_SUBITENS = 34.dp

/** Centro horizontal do ícone do grupo (22dp), onde passa a linha guia. */
private val CENTRO_DO_ICONE = 11.dp

/** Recuo reduzido com fonte grande, o mesmo degrau dos subitens da tela de Configurações. */
private val RECUO_COM_FONTE_GRANDE = 16.dp

/**
 * Com o recuo reduzido a linha fica no meio dele, contada da borda do contêiner: à esquerda de tudo o que os
 * filhos desenham (fundos de seleção e divisórias começam no recuo), para não ser coberta nem cruzada.
 */
private val LINHA_COM_FONTE_GRANDE = 8.dp

/**
 * Filhos de um grupo recolhível (padrão único do app): recuados até o início do título do cabeçalho, com uma
 * linha guia vertical de 1dp na altura do centro do ícone do grupo. Com fonte grande (1,3× ou mais) o recuo cai
 * para 16dp e a linha acompanha, à esquerda do conteúdo.
 *
 * @param margemDoCabecalho padding horizontal que o cabeçalho aplica por conta própria, quando este contêiner
 * não o tem. Nesse caso os filhos precisam aplicar a mesma margem para o texto alinhar ao título.
 * @param folga espaço sem linha em cima e embaixo, para ela não encostar em divisórias.
 */
@Composable
internal fun SubitensComLinhaGuia(
    modifier: Modifier = Modifier,
    margemDoCabecalho: Dp = 0.dp,
    folga: Dp = 0.dp,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    // A partir de 1,3× o recuo cheio já aperta o conteúdo a 360dp (seletores quebravam no meio da palavra).
    val reduzido = LocalAdaptiveInfo.current.isLargeFont
    val recuo = if (reduzido) RECUO_COM_FONTE_GRANDE else RECUO_DOS_SUBITENS
    Column(
        // A linha vem antes do padding: a posição é medida a partir da borda do contêiner, não do conteúdo.
        modifier = modifier
            .linhaGuiaDosSubitens(margemDoCabecalho = margemDoCabecalho, folga = folga, recuoReduzido = reduzido)
            .padding(start = recuo),
        content = conteudo,
    )
}

/**
 * Só a linha guia de [SubitensComLinhaGuia], para o grupo que já recua os próprios filhos (linhas clicáveis de
 * ponta a ponta, como as seções da tela de Configurações). Mesma posição, cor e espessura.
 *
 * Desenhada por drawBehind (sem medidas intrínsecas, que sliders e campos não suportam).
 */
@Composable
internal fun Modifier.linhaGuiaDosSubitens(
    margemDoCabecalho: Dp = 0.dp,
    folga: Dp = 0.dp,
    recuoReduzido: Boolean = LocalAdaptiveInfo.current.isVeryLargeFont,
): Modifier {
    val posicaoDaLinha = if (recuoReduzido) LINHA_COM_FONTE_GRANDE else margemDoCabecalho + CENTRO_DO_ICONE
    val corDaGuia = MaterialTheme.colorScheme.outlineVariant
    return drawBehind {
        // O recuo espelha em idiomas da direita para a esquerda; a linha acompanha.
        val x = posicaoDaLinha.toPx().let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }
        drawLine(
            color = corDaGuia,
            start = Offset(x, folga.toPx()),
            end = Offset(x, size.height - folga.toPx()),
            strokeWidth = 1.dp.toPx(),
        )
    }
}
