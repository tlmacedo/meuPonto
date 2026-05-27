// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/TimePickerDialog.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.tlmacedo.meuponto.presentation.components.input.TimeCompactField
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.components.theme.adaptiveDialogSize
import br.com.tlmacedo.meuponto.presentation.components.theme.safeDialogBounds
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import java.time.LocalTime

/**
 * Dialog customizado para ajuste de horário de ponto.
 *
 * Mantém a assinatura pública usada pelas telas existentes, mas renderiza
 * o layout próprio do Meu Ponto com campo central HH:mm.
 */
@Composable
fun TimePickerDialog(
    titulo: String,
    horaInicial: LocalTime = LocalTime.now(),
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    var horaTexto by rememberSaveable {
        mutableStateOf(formatarHoraDigitada(horaInicial))
    }

    val horaSelecionada = parseHoraDigitada(horaTexto)
    val baseHora = horaSelecionada ?: horaInicial
    val temErro = horaTexto.isNotBlank() && horaSelecionada == null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        ThemedOutlinedSurface(
            modifier = Modifier
                .fillMaxWidth()
                .adaptiveDialogSize()
                .safeDialogBounds(horizontal = 16.dp, vertical = 16.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(28.dp),
                    clip = false
                ),
            shape = RoundedCornerShape(28.dp),
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            Box(
                modifier = Modifier
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            radius = 640f
                        )
                    )
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Fechar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (adaptive.isLargeFont) 14.dp else 18.dp,
                            top = if (adaptive.isShortHeight) 16.dp else 22.dp,
                            end = if (adaptive.isLargeFont) 14.dp else 18.dp,
                            bottom = if (adaptive.isShortHeight) 14.dp else 18.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimeDialogIcon()

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = titulo,
                        style = (if (adaptive.isLargeFont) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall).copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            space = 6.dp,
                            alignment = Alignment.CenterHorizontally
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeSideButton(
                            icon = Icons.Outlined.Remove,
                            contentDescription = "Diminuir 1 minuto",
                            onClick = {
                                horaTexto = formatarHoraDigitada(
                                    ajustarHoraPorMinuto(baseHora, -1)
                                )
                            }
                        )

                        TimeCompactField(
                            value = horaTexto,
                            onValueChange = { horaTexto = it },
                            enabled = true,
                            isError = temErro,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        TimeSideButton(
                            icon = Icons.Outlined.Add,
                            contentDescription = "Aumentar 1 minuto",
                            onClick = {
                                horaTexto = formatarHoraDigitada(
                                    ajustarHoraPorMinuto(baseHora, 1)
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (temErro) "Use valores de 00:00 até 23:59" else "Formato HH:mm",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (temErro) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (temErro) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            space = 6.dp,
                            alignment = Alignment.CenterHorizontally
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickAdjustButton(
                            modifier = Modifier.weight(1f),
                            label = "-5 min",
                            icon = Icons.Outlined.Schedule,
                            onClick = {
                                horaTexto = formatarHoraDigitada(
                                    ajustarHoraPorMinuto(baseHora, -5)
                                )
                            }
                        )

                        QuickAdjustButton(
                            modifier = Modifier.weight(1f),
                            label = "Agora",
                            icon = Icons.Outlined.Schedule,
                            onClick = {
                                horaTexto = formatarHoraDigitada(LocalTime.now())
                            }
                        )

                        QuickAdjustButton(
                            modifier = Modifier.weight(1f),
                            label = "+5 min",
                            icon = Icons.Outlined.Update,
                            onClick = {
                                horaTexto = formatarHoraDigitada(
                                    ajustarHoraPorMinuto(baseHora, 5)
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (adaptive.isVeryLargeFont || adaptive.screenWidthDp < 360) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    horaSelecionada?.let(onConfirm)
                                },
                                enabled = horaSelecionada != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = 0.35f
                                    ),
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = 0.45f
                                    )
                                )
                            ) {
                                Text(
                                    text = "Confirmar",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                )
                            ) {
                                Text(
                                    text = "Cancelar",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            )
                        ) {
                            Text(
                                text = "Cancelar",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }

                        Button(
                            onClick = {
                                horaSelecionada?.let(onConfirm)
                            },
                            enabled = horaSelecionada != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = 0.35f
                                ),
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.45f
                                )
                            )
                        ) {
                            Text(
                                text = "Confirmar",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeDialogIcon() {
    Box(
        modifier = Modifier
            .size(54.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
                shape = CircleShape
            )
            .background(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.AccessTime,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun TimeSideButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f),
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun QuickAdjustButton(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp)
        )

        Spacer(modifier = Modifier.size(5.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

internal fun formatarHoraDigitada(hora: LocalTime): String =
    "%02d:%02d".format(hora.hour, hora.minute)

internal fun ajustarHoraPorMinuto(hora: LocalTime, deltaMinutos: Long): LocalTime =
    hora.withSecond(0).withNano(0).plusMinutes(deltaMinutos)

internal fun parseHoraDigitada(valor: String): LocalTime? {
    val texto = valor.trim()
    if (texto.isBlank()) return null

    val partes = if (texto.contains(":")) {
        val split = texto.split(":")
        if (split.size != 2) return null
        val hora = split[0]
        val minuto = split[1]
        if (hora.length !in 1..2 || minuto.length != 2) return null
        listOf(hora, minuto)
    } else {
        val digitos = texto.filter(Char::isDigit)
        when (digitos.length) {
            3 -> listOf(digitos.take(1), digitos.takeLast(2))
            4 -> listOf(digitos.take(2), digitos.takeLast(2))
            else -> return null
        }
    }

    val hora = partes[0].toIntOrNull() ?: return null
    val minuto = partes[1].toIntOrNull() ?: return null

    if (hora !in 0..23 || minuto !in 0..59) return null

    return LocalTime.of(hora, minuto)
}
