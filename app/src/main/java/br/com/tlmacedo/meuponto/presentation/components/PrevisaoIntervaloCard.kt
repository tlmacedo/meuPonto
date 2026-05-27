// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/PrevisaoIntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.ponto.PrevisaoShift
import br.com.tlmacedo.meuponto.presentation.theme.EntradaBg
import br.com.tlmacedo.meuponto.presentation.theme.EntradaColor
import br.com.tlmacedo.meuponto.presentation.theme.SaidaBg
import br.com.tlmacedo.meuponto.presentation.theme.SaidaColor
import java.time.format.DateTimeFormatter

private const val ALPHA_GHOST = 0.45f
private val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Card fantasma que exibe a previsão de um turno futuro (entrada + saída).
 *
 * Somente visual — não representa dados reais e não é interativo.
 * Exibido abaixo dos IntervaloCards registrados na tela Home.
 */
@Composable
fun PrevisaoIntervaloCard(
    previsaoShift: PrevisaoShift,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .alpha(ALPHA_GHOST)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Entrada prevista (esquerda)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp, max = 220.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                PrevisaoPontoContent(
                    isEntrada = true,
                    hora = previsaoShift.horaEntrada.format(formatadorHora),
                    modifier = Modifier
                        .widthIn(min = 0.dp, max = 188.dp)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }

            // Centro: ícone de previsão
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Prev.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }

            // Saída prevista (direita)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp, max = 220.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                PrevisaoPontoContent(
                    isEntrada = false,
                    hora = previsaoShift.horaSaida.format(formatadorHora),
                    modifier = Modifier
                        .widthIn(min = 0.dp, max = 188.dp)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PrevisaoPontoContent(
    isEntrada: Boolean,
    hora: String,
    modifier: Modifier = Modifier
) {
    val corPrimaria = if (isEntrada) EntradaColor else SaidaColor
    val corFundo = if (isEntrada) EntradaBg else SaidaBg
    val icone = if (isEntrada) {
        Icons.AutoMirrored.Filled.Login
    } else {
        Icons.AutoMirrored.Filled.Logout
    }
    val label = if (isEntrada) "Entrada" else "Saída"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(corFundo)
        ) {
            Icon(
                imageVector = icone,
                contentDescription = label,
                tint = corPrimaria,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = corPrimaria
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = hora,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = corPrimaria
        )
    }
}
