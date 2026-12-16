// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCardComum.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.corSaida
import br.com.tlmacedo.meuponto.presentation.theme.corEntrada
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.EntradaBg
import br.com.tlmacedo.meuponto.presentation.theme.SaidaBg
import java.time.Duration
import java.util.Locale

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
