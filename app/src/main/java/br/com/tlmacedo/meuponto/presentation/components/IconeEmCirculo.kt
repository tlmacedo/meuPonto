// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IconeEmCirculo.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ícone dentro de um círculo neutro com contorno fino (sem preenchimento de marca), usado à esquerda das linhas
 * de opções e dos cartões das folhas. O ícone é decorativo: o texto ao lado é quem descreve a ação.
 */
@Composable
fun IconeEmCirculo(
    icone: ImageVector,
    modifier: Modifier = Modifier,
    tamanho: Dp = 44.dp,
    tamanhoIcone: Dp = 22.dp,
    cor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier.size(tamanho),
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = cor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icone, contentDescription = null, modifier = Modifier.size(tamanhoIcone))
        }
    }
}
