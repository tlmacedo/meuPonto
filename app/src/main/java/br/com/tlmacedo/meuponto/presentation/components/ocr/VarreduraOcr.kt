// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ocr/VarreduraOcr.kt
package br.com.tlmacedo.meuponto.presentation.components.ocr

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.rememberAnimacoesDesligadas
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/** Linha de varredura sobre a foto enquanto o OCR lê o comprovante; estática se as animações estão desligadas. */
@Composable
fun VarreduraOcr(accentColor: Color, modifier: Modifier = Modifier) {
    val desligadas = rememberAnimacoesDesligadas()
    val transicao = rememberInfiniteTransition(label = "varreduraOcr")
    val animada by transicao.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "posicaoLinha"
    )
    val posicao = if (desligadas) 0.5f else animada
    val descricaoDaVarredura = stringResource(R.string.comp_lendo_o_comprovante)
    BoxWithConstraints(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.40f))
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = descricaoDaVarredura
            }
    ) {
        Box(
            Modifier
                .offset(y = maxHeight * posicao)
                .fillMaxWidth()
                .height(2.dp)
                .background(accentColor)
        )
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.comp_lendo_o_comprovante_2),
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}
