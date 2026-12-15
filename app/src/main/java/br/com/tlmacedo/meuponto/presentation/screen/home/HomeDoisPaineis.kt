// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeDoisPaineis.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

/**
 * Home em tela larga: esquerda 45% (data, resumo e botão sempre à vista; rola por dentro se
 * não couber) e direita 55% (lista do dia, que rola por conta própria).
 *
 * Desvio do spec (0.4/0.6): no aparelho a Home fica limitada a 840dp (MainActivity) menos o
 * padding lateral do ThemedScaffold (2×32dp) = 776dp; tirando o espaço entre os painéis (16dp),
 * 40% dariam 304dp à esquerda, abaixo dos ~320dp de um telefone. Com 45% são ~342dp.
 * Os painéis não reaplicam o padding lateral da tela (já vem do ThemedScaffold).
 */
@Composable
internal fun HomeDoisPaineis(
    esquerda: @Composable ColumnScope.() -> Unit,
    direita: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val espaco = LocalAdaptiveInfo.current.cardSpacing
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(espaco)
    ) {
        Column(
            modifier = Modifier
                .weight(PESO_PAINEL_ESQUERDO)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(espaco),
            content = esquerda
        )
        Box(modifier = Modifier.weight(1f - PESO_PAINEL_ESQUERDO).fillMaxHeight()) { direita() }
    }
}

internal const val PESO_PAINEL_ESQUERDO = 0.45f
