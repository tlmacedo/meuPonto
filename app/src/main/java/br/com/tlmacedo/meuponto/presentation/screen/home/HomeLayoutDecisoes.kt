// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeLayoutDecisoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.animation.core.FiniteAnimationSpec
import br.com.tlmacedo.meuponto.presentation.components.MotionSpecs
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveInfo
import java.time.LocalDate

/** Home em dois painéis só em tela larga e sem fonte muito grande; senão, a coluna atual. */
enum class ModoPainelHome { UmaColuna, DoisPaineis }

fun modoPainelHome(adaptive: AdaptiveInfo): ModoPainelHome =
    if (adaptive.screenWidthDp >= 840 && !adaptive.isVeryLargeFont) ModoPainelHome.DoisPaineis
    else ModoPainelHome.UmaColuna

/** Em dois painéis o resumo e o botão ficam sempre fixos; fora deles vale a regra atual. */
fun resumoEBotaoFixos(preferencia: Boolean, adaptive: AdaptiveInfo): Boolean =
    modoPainelHome(adaptive) == ModoPainelHome.DoisPaineis ||
        (preferencia && !adaptive.isCompactHeight)

enum class DirecaoDia { Anterior, Proximo, Nenhuma }

fun direcaoTrocaDia(anterior: LocalDate, nova: LocalDate): DirecaoDia = when {
    nova.isAfter(anterior) -> DirecaoDia.Proximo
    nova.isBefore(anterior) -> DirecaoDia.Anterior
    else -> DirecaoDia.Nenhuma
}

/** Salto de página do pager: spring `padrao`, ou instantâneo com "Remover animações". */
fun <T> especTrocaDia(desligado: Boolean, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
    MotionSpecs.respeitando(desligado, MotionSpecs.padrao(visibilityThreshold))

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
