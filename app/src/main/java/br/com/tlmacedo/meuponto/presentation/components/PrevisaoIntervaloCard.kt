// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/PrevisaoIntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.usecase.ponto.PrevisaoShift
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatadorHoraPrevisao = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Card de um turno previsto (próximos pontos), com o mesmo estilo visual
 * ([EstiloVisualizacaoTurno]) escolhido pelo usuário para os turnos reais
 * ([IntervaloCard]) — evita a divergência de layout entre a seção de
 * registros já feitos e a seção de previsão.
 *
 * Somente visual:
 * - não representa ponto real;
 * - não é interativo;
 * - não altera cálculo, mapper, use case ou persistência.
 */
@Composable
fun PrevisaoIntervaloCard(
    previsaoShift: PrevisaoShift,
    modifier: Modifier = Modifier,
    isPrimeiroDaTimeline: Boolean = false,
    isUltimoDaTimeline: Boolean = false,
    estilo: EstiloVisualizacaoTurno = EstiloVisualizacaoTurno.TIMELINE,
    numeroTurno: Int = 1
) {
    when (estilo) {
        EstiloVisualizacaoTurno.TIMELINE -> PrevisaoIntervaloCardTimeline(
            previsaoShift = previsaoShift,
            modifier = modifier,
            isPrimeiroDaTimeline = isPrimeiroDaTimeline,
            isUltimoDaTimeline = isUltimoDaTimeline
        )

        EstiloVisualizacaoTurno.BLOCOS -> PrevisaoIntervaloCardBloco(
            previsaoShift = previsaoShift,
            numeroTurno = numeroTurno,
            modifier = modifier
        )
    }
}

@Composable
private fun PrevisaoIntervaloCardTimeline(
    previsaoShift: PrevisaoShift,
    modifier: Modifier = Modifier,
    isPrimeiroDaTimeline: Boolean = false,
    isUltimoDaTimeline: Boolean = false
) {
    val timelineLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val eixoX = 34.dp.toPx()
                val centroNoPx = 48.dp.toPx()
                val overlapPx = 14.dp.toPx()

                val inicioY = if (isPrimeiroDaTimeline) {
                    centroNoPx
                } else {
                    -overlapPx
                }

                val fimY = if (isUltimoDaTimeline) {
                    (size.height - centroNoPx).coerceAtLeast(inicioY)
                } else {
                    size.height + overlapPx
                }

                drawLine(
                    color = timelineLineColor,
                    start = Offset(eixoX, inicioY),
                    end = Offset(eixoX, fimY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            PrevisaoTimelineItem(
                titulo = "Entrada prevista",
                hora = previsaoShift.horaEntrada.format(formatadorHoraPrevisao),
                icon = Icons.AutoMirrored.Filled.Login,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
            )

            PrevisaoDuracaoMarcador(
                minutos = Duration.between(
                    previsaoShift.horaEntrada,
                    previsaoShift.horaSaida
                ).toMinutes().toInt().coerceAtLeast(0)
            )

            PrevisaoTimelineItem(
                titulo = "Saída prevista",
                hora = previsaoShift.horaSaida.format(formatadorHoraPrevisao),
                icon = Icons.AutoMirrored.Filled.Logout,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
private fun PrevisaoTimelineItem(
    titulo: String,
    hora: String,
    icon: ImageVector,
    color: androidx.compose.ui.graphics.Color,
    backgroundColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 96.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(96.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = CircleShape,
                color = backgroundColor.copy(alpha = 0.55f),
                border = BorderStroke(1.5.dp, color.copy(alpha = 0.55f)),
                modifier = Modifier
                    .padding(top = 20.dp)
                    .size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = titulo,
                        tint = color.copy(alpha = 0.72f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 18.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = CircleShape,
                    color = color.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = "previsto",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.64f),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = hora,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
            )

            Text(
                text = "Registro estimado pela jornada planejada",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun PrevisaoDuracaoMarcador(
    minutos: Int
) {
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val texto = formatarMinutosPrevisao(minutos)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(52.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(34.dp)
                    .height(2.dp)
                    .background(lineColor, CircleShape)
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.54f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )

                Text(
                    text = "$texto - previsto",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
        }
    }
}

/**
 * Estilo "Blocos" da previsão: mesma estrutura visual de [IntervaloCardBloco]
 * (cabeçalho "Turno N" + status, entrada à esquerda, duração ao centro,
 * saída à direita), mas com badge "Previsto" e sem ações (editar/excluir/
 * foto/localização), já que [PrevisaoShift] não representa um [Ponto] real.
 */
@Composable
private fun PrevisaoIntervaloCardBloco(
    previsaoShift: PrevisaoShift,
    numeroTurno: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrevisaoTurnoNumeroBadge(numero = numeroTurno)
                Spacer(modifier = Modifier.weight(1f))
                PrevisaoStatusBadge()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top
            ) {
                PrevisaoRegistroBlocoColuna(
                    titulo = "Entrada prevista",
                    hora = previsaoShift.horaEntrada.format(formatadorHoraPrevisao),
                    modifier = Modifier.weight(1f)
                )

                PrevisaoDuracaoBlocoBox(
                    minutos = Duration.between(
                        previsaoShift.horaEntrada,
                        previsaoShift.horaSaida
                    ).toMinutes().toInt().coerceAtLeast(0),
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .align(Alignment.CenterVertically)
                )

                PrevisaoRegistroBlocoColuna(
                    titulo = "Saída prevista",
                    hora = previsaoShift.horaSaida.format(formatadorHoraPrevisao),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PrevisaoTurnoNumeroBadge(numero: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f))
    ) {
        Text(
            text = "Turno $numero",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PrevisaoStatusBadge() {
    val cor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = CircleShape,
        color = cor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.24f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = cor.copy(alpha = 0.72f),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Previsto",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cor.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun PrevisaoRegistroBlocoColuna(
    titulo: String,
    hora: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            textAlign = TextAlign.Center
        )
        Text(
            text = hora,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PrevisaoDuracaoBlocoBox(
    minutos: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Duração prevista",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f),
            border = BorderStroke(
                1.4.dp,
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
            )
        ) {
            Text(
                text = formatarMinutosPrevisao(minutos),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

private fun formatarMinutosPrevisao(minutos: Int): String {
    val horas = minutos / 60
    val restoMinutos = minutos % 60

    return String.format(
        Locale.getDefault(),
        "%02d:%02d",
        horas,
        restoMinutos
    )
}
