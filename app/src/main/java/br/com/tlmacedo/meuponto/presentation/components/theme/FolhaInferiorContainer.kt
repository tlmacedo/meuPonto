// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/theme/FolhaInferiorContainer.kt
package br.com.tlmacedo.meuponto.presentation.components.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

/**
 * Corpo de uma folha inferior ([ThemedModalBottomSheet]) com cabeçalho fixo, conteúdo rolável e
 * rodapé de ações fixo — o equivalente de [AdaptiveModalContainer] sem o cartão e o limite de
 * tamanho do diálogo central (a folha já tem o próprio contorno, a alça e os insets do sistema).
 *
 * O conteúdo rola dentro do espaço que sobra, então o rodapé (botão de confirmar) continua
 * alcançável com o polegar mesmo com teclado aberto ou fonte grande.
 */
@Composable
fun FolhaInferiorContainer(
    header: @Composable ColumnScope.() -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val espaco = if (adaptive.isShortHeight) 12.dp else 18.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (adaptive.isVeryLargeFont) 14.dp else 20.dp)
            .padding(bottom = 16.dp)
    ) {
        header()

        Spacer(modifier = Modifier.height(espaco))

        // fill = false: o conteúdo ocupa só o que precisa e rola quando passa da altura da folha.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            content = content
        )

        Spacer(modifier = Modifier.height(espaco))

        footer()
    }
}
