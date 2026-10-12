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
 * Home em tela larga: esquerda 40% (data, resumo e botão sempre à vista; rola por dentro se
 * não couber) e direita 60% (lista do dia, que rola por conta própria).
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
                .weight(0.4f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(espaco),
            content = esquerda
        )
        Box(modifier = Modifier.weight(0.6f).fillMaxHeight()) { direita() }
    }
}
