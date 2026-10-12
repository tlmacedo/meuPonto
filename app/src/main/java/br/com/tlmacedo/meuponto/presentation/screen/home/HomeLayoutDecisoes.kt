// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeLayoutDecisoes.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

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
