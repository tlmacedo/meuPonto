// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCardComum.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.corSaida
import br.com.tlmacedo.meuponto.presentation.theme.corEntrada
import br.com.tlmacedo.meuponto.presentation.theme.corConcluido
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.EntradaBg
import br.com.tlmacedo.meuponto.presentation.theme.SaidaBg
import br.com.tlmacedo.meuponto.presentation.theme.Warning
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

@Composable
internal fun TurnoNumeroBadge(numero: Int) {
    RotuloBadge(texto = "Turno $numero", cor = acentoSecundario())
}

@Composable
internal fun StatusTurnoBadge(concluido: Boolean) {
    StatusBadge(
        texto = if (concluido) "Concluído" else "Em andamento",
        icone = if (concluido) Icons.Default.CheckCircle else Icons.Default.Timer,
        cor = if (concluido) corConcluido() else Warning
    )
}

/** Pílula de identificação do card ("Turno 1", "Almoço"): mesmo desenho para turnos e intervalos. */
@Composable
internal fun RotuloBadge(texto: String, cor: Color, icone: ImageVector? = null) {
    Surface(
        shape = CircleShape,
        color = cor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.30f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (icone != null) {
                Icon(
                    imageVector = icone,
                    contentDescription = null,
                    tint = cor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Pílula de status do card ("Concluído", "Tolerância aplicada"). */
@Composable
internal fun StatusBadge(texto: String, icone: ImageVector, cor: Color) {
    Surface(
        shape = CircleShape,
        color = cor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.30f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icone,
                contentDescription = null,
                tint = cor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TimelineNodeColumn(
    icon: ImageVector,
    color: Color,
    backgroundColor: Color,
    hasComprovante: Boolean,
    mostrarLinhaSuperior: Boolean,
    mostrarLinhaInferior: Boolean
) {
    // A linha da timeline é desenhada uma única vez no container do IntervaloCard.
    // Estes parâmetros continuam na assinatura para preservar compatibilidade.
    hasComprovante
    mostrarLinhaSuperior
    mostrarLinhaInferior

    val nodeBackground = corFundoTimelineSolida(
        color = color,
        backgroundColor = backgroundColor
    )
    val iconColor = corIconeTimelineContraste(nodeBackground)

    Box(
        modifier = Modifier
            .width(68.dp)
            .height(96.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Halo externo discreto para separar o nó do fundo da tela.
        Surface(
            shape = CircleShape,
            color = color.copy(alpha = 0.18f),
            modifier = Modifier
                .padding(top = 15.dp)
                .size(66.dp)
        ) {}

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 21.dp)
                .size(54.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = nodeBackground,
                border = BorderStroke(2.dp, color.copy(alpha = 1f)),
                modifier = Modifier.size(54.dp),
                tonalElevation = 3.dp,
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun HoraRegistroLinha(
    horaReal: String,
    horaConsiderada: String?,
    ocr: Boolean,
    corDestaque: Color
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (horaConsiderada != null && horaConsiderada != horaReal) {
            Column {
                Text(
                    text = horaReal,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                    textDecoration = TextDecoration.LineThrough,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = horaConsiderada,
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    fontWeight = FontWeight.Black,
                    color = corDestaque,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = horaReal,
                style = MaterialTheme.typography.headlineSmall.tabular(),
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (ocr) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Hora preenchida por OCR",
                tint = acentoSecundario(),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun NsrLinha(
    nsr: String,
    ocr: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "#\u00A0$nsr",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )

        if (ocr) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "NSR preenchido por OCR",
                tint = acentoSecundario(),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
internal fun IntervaloAbertoTimelineCard(
    inicio: LocalDateTime
) {
    var agoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(inicio) {
        while (true) {
            agoraMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val agora = remember(agoraMillis) { LocalDateTime.now() }
    val duracao = Duration.between(inicio, agora)
    val texto = "${formatarDuracaoTimelineHHMMSS(duracao)} - em intervalo"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 92.dp),
        verticalAlignment = Alignment.Top
    ) {
        TimelineNodeColumn(
            icon = Icons.Default.Timer,
            color = acentoSecundario(),
            backgroundColor = acentoSecundario().copy(alpha = 1f),
            hasComprovante = false,
            mostrarLinhaSuperior = true,
            mostrarLinhaInferior = false
        )

        Spacer(modifier = Modifier.width(14.dp))

        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(top = 8.dp, bottom = 12.dp),
            shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
            color = acentoSecundario().copy(alpha = 0.09f),
            border = BorderStroke(1.3.dp, acentoSecundario().copy(alpha = 0.30f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Intervalo em andamento",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = acentoSecundario()
                )

                Text(
                    text = texto,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = acentoSecundario()
                )
            }
        }
    }

    // Leitura intencional para manter recomposição a cada segundo no intervalo aberto.
    agoraMillis
}

internal fun formatarDuracaoTimelineHHMMSS(duration: Duration): String {
    val totalSeconds = duration.seconds.coerceAtLeast(0)
    val horas = totalSeconds / 3600
    val minutos = (totalSeconds % 3600) / 60
    val segundos = totalSeconds % 60

    return String.format(
        Locale.getDefault(),
        "%02d:%02d:%02d",
        horas,
        minutos,
        segundos
    )
}

internal fun normalizarTempoHomeHHMM(valor: String): String {
    val texto = valor.trim()

    Regex("""(\d{1,2})h\s*(\d{1,2})min""").find(texto)?.let { match ->
        val horas = match.groupValues[1].toIntOrNull() ?: 0
        val minutos = match.groupValues[2].toIntOrNull() ?: 0
        return String.format(Locale.getDefault(), "%02d:%02d", horas, minutos)
    }

    Regex("""(\d{1,2})min""").find(texto)?.let { match ->
        val minutos = match.groupValues[1].toIntOrNull() ?: 0
        return String.format(Locale.getDefault(), "00:%02d", minutos)
    }

    Regex("""(\d{1,2}):(\d{2})(?::\d{2})?""").find(texto)?.let { match ->
        val horas = match.groupValues[1].toIntOrNull() ?: 0
        val minutos = match.groupValues[2].toIntOrNull() ?: 0
        return String.format(Locale.getDefault(), "%02d:%02d", horas, minutos)
    }

    return texto
}

private fun corIconeTimelineContraste(
    backgroundColor: Color
): Color {
    val luminance = backgroundColor.copy(alpha = 1f).luminance()

    return if (luminance >= 0.50f) {
        Color.Black.copy(alpha = 0.92f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }
}

private fun corFundoTimelineSolida(
    color: Color,
    backgroundColor: Color
): Color {
    val bg = backgroundColor.copy(alpha = 1f)

    // Quando o fundo veio transparente ou pouco expressivo, usa a cor semântica do evento.
    return if (bg.alpha < 0.90f) {
        color.copy(alpha = 1f)
    } else {
        bg
    }
}

internal enum class TipoRegistroTimeline(
    val label: String,
    val icon: ImageVector,
    val backgroundColor: Color
) {
    Entrada(
        label = "Entrada",
        icon = Icons.AutoMirrored.Filled.Login,
        backgroundColor = EntradaBg
    ),
    Saida(
        label = "Saída",
        icon = Icons.AutoMirrored.Filled.Logout,
        backgroundColor = SaidaBg
    );

    // Getter composable: a cor depende do tema (Escuro 1 usa os tons escuros).
    val color: Color
        @Composable get() = if (this == Entrada) corEntrada() else corSaida()
}
