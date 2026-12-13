// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCardBlocosDuracao.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime

@Composable
internal fun DuracaoTurnoBlocoBox(
    intervalo: IntervaloPonto,
    mostrarContadorTempoReal: Boolean,
    modifier: Modifier = Modifier
) {
    val turnoEmAndamento = intervalo.aberto && mostrarContadorTempoReal
    var agoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(turnoEmAndamento, intervalo.entrada.dataHoraEfetiva) {
        if (turnoEmAndamento) {
            while (true) {
                agoraMillis = System.currentTimeMillis()
                delay(1_000)
            }
        }
    }

    val textoValor: String
    val textoRodape: String

    if (turnoEmAndamento) {
        val agora = remember(agoraMillis) { LocalDateTime.now() }
        val duracao = Duration.between(intervalo.entrada.dataHoraEfetiva, agora)
        textoValor = formatarDuracaoTimelineHHMMSS(duracao)
        textoRodape = "Em andamento"
    } else {
        textoValor = intervalo.formatarDuracaoCompacta()
        textoRodape = "Trabalhados"
    }

    val cor = if (turnoEmAndamento) Warning else acentoSecundario()

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Duração do turno",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande),
            color = cor.copy(alpha = 0.08f),
            border = BorderStroke(1.4.dp, cor.copy(alpha = 0.40f))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = textoValor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = cor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = textoRodape,
                    style = MaterialTheme.typography.labelSmall,
                    color = cor.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // Leitura intencional para manter recomposição a cada segundo no turno aberto.
    agoraMillis
}
