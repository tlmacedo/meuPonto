// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeLayoutDecisoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.animation.core.FiniteAnimationSpec
import br.com.tlmacedo.meuponto.presentation.components.MotionSpecs
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import kotlin.math.abs

/** Home em dois painéis só em tela larga e sem fonte muito grande; senão, a coluna atual. */
enum class ModoPainelHome { UmaColuna, DoisPaineis }

fun modoPainelHome(adaptive: AdaptiveInfo): ModoPainelHome =
    if (adaptive.screenWidthDp >= 840 && !adaptive.isVeryLargeFont) ModoPainelHome.DoisPaineis
    else ModoPainelHome.UmaColuna

/**
 * O resumo fica fixo no alto pela preferência (alfinete). Em dois painéis, sempre; deitado ou com fonte
 * muito grande, nunca: ele tomaria a tela e rola com a lista.
 */
fun resumoFixo(preferencia: Boolean, adaptive: AdaptiveInfo): Boolean =
    modoPainelHome(adaptive) == ModoPainelHome.DoisPaineis ||
        (preferencia && !adaptive.isCompactHeight && !adaptive.isVeryLargeFont)

/** A barra de ações fica fixa no pé, menos com o telefone deitado (lá o botão rola junto do resumo). */
fun barraDeAcoesFixa(adaptive: AdaptiveInfo): Boolean =
    modoPainelHome(adaptive) == ModoPainelHome.DoisPaineis || !adaptive.isCompactHeight

/** Salto de página do pager: spring `padrao`, ou instantâneo com "Remover animações". */
fun <T> especTrocaDia(desligado: Boolean, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
    MotionSpecs.respeitando(desligado, MotionSpecs.padrao(visibilityThreshold))

/** Total de páginas do carrossel de dias da Home (~370 anos a partir de HOME_PAGER_EPOCH). */
internal const val HOME_PAGER_PAGE_COUNT = 135_000

/** Acima disto o salto por botão/calendário não varre as páginas do meio. */
const val MAX_PAGINAS_SALTO_ANIMADO = 3

/**
 * Página de onde o salto animado parte: a atual em saltos curtos; em saltos longos
 * (ex.: data escolhida no calendário) a vizinha do alvo, para animar só a última página.
 */
fun paginaDePartidaDoSalto(atual: Int, alvo: Int): Int = when {
    alvo - atual > MAX_PAGINAS_SALTO_ANIMADO -> alvo - 1
    atual - alvo > MAX_PAGINAS_SALTO_ANIMADO -> alvo + 1
    else -> atual
}

/**
 * O salto programático do pager anima? Só em saltos de 2+ páginas (calendário, "Ir para hoje",
 * busca). "Próximo"/"Anterior" (1 página) e o alinhamento na própria página são instantâneos,
 * como em master: o cabeçalho de data está dentro da página, e uma mola de ~0,5 s faria o
 * toque seguinte em "Próximo" cair no conteúdo em movimento. Nunca anima com "Remover animações".
 */
fun deveAnimarSalto(paginaAtual: Int, paginaAlvo: Int, desligado: Boolean): Boolean =
    !desligado && abs(paginaAlvo - paginaAtual) >= 2
