// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/TimePickerDialog.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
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
import timber.log.Timber
import java.time.LocalTime
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

private enum class TimePickerTipo {
    HORARIO,
    DURACAO
}

private enum class CampoTempoFocado {
    HORA,
    MINUTO,
    NENHUM
}

private data class DuracaoSelecionada(
    val horas: Int,
    val minutos: Int
)

/**
 * Dialog customizado para ajuste de horário de ponto.
 *
 * Mantém a assinatura pública original para não quebrar as telas existentes.
 * Regras:
 * - hora: 00 até 23;
 * - minuto: 00 até 59;
 * - retorno: LocalTime.
 */
@Composable
fun TimePickerDialog(
    titulo: String,
    horaInicial: LocalTime = LocalTime.now(),
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    TimePickerDialogContent(
        titulo = titulo,
        valorInicial = formatarHoraDigitada(horaInicial),
        tipo = TimePickerTipo.HORARIO,
        maxHoras = 23,
        maxDigitosHora = 2,
        helperText = stringResource(R.string.comp_formato_hh_mm),
        errorText = stringResource(R.string.comp_use_valores_de_00_00_ate),
        onConfirmText = { texto ->
            parseHoraDigitada(texto)?.let(onConfirm)
        },
        onDismiss = onDismiss
    )
}

/**
 * Sobrecarga para duração, usada em saldo inicial de banco de horas.
 *
 * Regras:
 * - horas: 0 até maxHoras;
 * - minutos: 0 até 59;
 * - retorno: horas e minutos separados.
 */
@Composable
fun TimePickerDialog(
    titulo: String,
    horasIniciais: Int,
    minutosIniciais: Int,
    maxHoras: Int = 999,
    emSegundos: Boolean = false, // reaproveita h:mm como min:ss (hora noturna)
    onConfirmDuration: (horas: Int, minutos: Int) -> Unit,
    onDismiss: () -> Unit
) {
    TimePickerDialogContent(
        titulo = titulo,
        valorInicial = formatarDuracaoDigitada(
            horas = horasIniciais,
            minutos = minutosIniciais,
            maxHoras = maxHoras
        ),
        tipo = TimePickerTipo.DURACAO,
        maxHoras = maxHoras,
        maxDigitosHora = maxHoras.toString().length.coerceAtLeast(2),
        helperText = if (emSegundos) stringResource(R.string.comp_formato_minutos_segundos) else stringResource(R.string.comp_formato_horas_minutos),
        errorText = if (emSegundos) stringResource(R.string.comp_use_minutos_de_0_ate_e, maxHoras)
        else stringResource(R.string.comp_use_horas_de_0_ate_e, maxHoras),
        unidadeAjuste = if (emSegundos) "s" else "min",
        onConfirmText = { texto ->
            parseDuracaoDigitada(texto, maxHoras)?.let {
                onConfirmDuration(it.horas, it.minutos)
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun TimePickerDialogContent(
    titulo: String,
    valorInicial: String,
    tipo: TimePickerTipo,
    maxHoras: Int,
    maxDigitosHora: Int,
    helperText: String,
    errorText: String,
    unidadeAjuste: String = "min",
    onConfirmText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val adaptive = LocalAdaptiveInfo.current
    val focusManager = LocalFocusManager.current

    var horaTexto by rememberSaveable(valorInicial) {
        mutableStateOf(valorInicial)
    }

    var campoTempoFocado by rememberSaveable { mutableStateOf(CampoTempoFocado.NENHUM) }

    // Chamado: dígito único ("0") digitado em hora/minuto só é arredondado para
    // "00" quando o campo de texto perde o foco de fato (ver TimeCompactField).
    // Os botões deste diálogo não tiram o foco do teclado ao serem tocados, então
    // sem isso o "0" pendente nunca chegava a horaTexto e o Confirmar reaplicava
    // o valor anterior.
    //
    // Tentativa anterior: chamar clearFocus() e esperar o evento de perda de
    // foco antes de ler horaTexto. Descartada — medido via log real de
    // dispositivo, esse evento está atrelado à animação de fechamento do
    // teclado e pode levar quase 700ms, o que deixava o botão "Confirmar" com
    // uma demora perceptível (sensação de travamento).
    //
    // Solução atual: TimeCompactField expõe (via aoValorEfetivoDisponivel) uma
    // função síncrona que já devolve o dígito pendente arredondado, sem
    // depender de nenhum evento de foco/teclado. Confirmar fica instantâneo.
    var obterValorEfetivo by remember { mutableStateOf({ horaTexto }) }

    fun confirmar() {
        focusManager.clearFocus(force = true)
        val valorFinal = obterValorEfetivo()
        Timber.i("evento=time_picker_confirmar func=confirmar valorFinal=%s", valorFinal)
        onConfirmText(valorFinal)
    }

    val valorValido = when (tipo) {
        TimePickerTipo.HORARIO -> parseHoraDigitada(horaTexto) != null
        TimePickerTipo.DURACAO -> parseDuracaoDigitada(horaTexto, maxHoras) != null
    }

    val temErro = horaTexto.isNotBlank() && !valorValido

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
            Box {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                ) {
                    Icon(
                        imageVector = IconesApp.Fechar,
                        contentDescription = stringResource(R.string.comp_fechar),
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
                    TimeDialogIcon(
                        // Chamado CHM-20260808-A285980A: ícone vira atalho para "hora atual",
                        // reaproveitando a mesma lógica do chip "Agora" (só se aplica a HORARIO).
                        clicavel = tipo == TimePickerTipo.HORARIO,
                        onClick = {
                            Timber.i(
                                "evento=time_picker_icone_hora_atual_click func=TimeDialogIcon horaAnterior=%s",
                                horaTexto
                            )
                            horaTexto = formatarHoraDigitada(LocalTime.now())
                        }
                    )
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
                            icon = IconesApp.Remover,
                            contentDescription = when (campoTempoFocado) {
                                CampoTempoFocado.HORA -> if (unidadeAjuste == "s") stringResource(R.string.comp_diminuir_minutos) else stringResource(R.string.comp_diminuir_horas)
                                CampoTempoFocado.MINUTO -> if (unidadeAjuste == "s") stringResource(R.string.comp_diminuir_segundos) else stringResource(R.string.comp_diminuir_minutos)
                                CampoTempoFocado.NENHUM -> if (unidadeAjuste == "s") stringResource(R.string.comp_diminuir_1_segundo) else stringResource(R.string.comp_diminuir_1_minuto)
                            },
                            onClick = {
                                horaTexto = ajustarCampo(
                                    valorAtual = horaTexto,
                                    tipo = tipo,
                                    maxHoras = maxHoras,
                                    campoTempoFocado = campoTempoFocado,
                                    delta = -1
                                )
                            }
                        )

                        TimeCompactField(
                            value = horaTexto,
                            onValueChange = { horaTexto = it },
                            enabled = true,
                            isError = temErro,
                            maxHora = maxHoras,
                            maxDigitosHora = maxDigitosHora,
                            maxMinuto = 59,
                            onHoraFocused = { campoTempoFocado = CampoTempoFocado.HORA },
                            onMinutoFocused = { campoTempoFocado = CampoTempoFocado.MINUTO },
                            onFocusCleared = { campoTempoFocado = CampoTempoFocado.NENHUM },
                            aoValorEfetivoDisponivel = { getter -> obterValorEfetivo = getter },
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        TimeSideButton(
                            icon = IconesApp.Adicionar,
                            contentDescription = when (campoTempoFocado) {
                                CampoTempoFocado.HORA -> if (unidadeAjuste == "s") stringResource(R.string.comp_aumentar_minutos) else stringResource(R.string.comp_aumentar_horas)
                                CampoTempoFocado.MINUTO -> if (unidadeAjuste == "s") stringResource(R.string.comp_aumentar_segundos) else stringResource(R.string.comp_aumentar_minutos)
                                CampoTempoFocado.NENHUM -> if (unidadeAjuste == "s") stringResource(R.string.comp_aumentar_1_segundo) else stringResource(R.string.comp_aumentar_1_minuto)
                            },
                            onClick = {
                                horaTexto = ajustarCampo(
                                    valorAtual = horaTexto,
                                    tipo = tipo,
                                    maxHoras = maxHoras,
                                    campoTempoFocado = campoTempoFocado,
                                    delta = 1
                                )
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (temErro) errorText else helperText,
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
                            label = "-5 $unidadeAjuste",
                            icon = IconesApp.Ponto,
                            onClick = {
                                horaTexto = ajustarMinutosRapido(
                                    valorAtual = horaTexto,
                                    tipo = tipo,
                                    maxHoras = maxHoras,
                                    deltaMinutos = -5
                                )
                            }
                        )

                        QuickAdjustButton(
                            modifier = Modifier.weight(1f),
                            label = if (tipo == TimePickerTipo.HORARIO) stringResource(R.string.comp_agora) else stringResource(R.string.comp_zerar),
                            icon = IconesApp.Ponto,
                            onClick = {
                                horaTexto = if (tipo == TimePickerTipo.HORARIO) {
                                    formatarHoraDigitada(LocalTime.now())
                                } else {
                                    formatarDuracaoDigitada(0, 0, maxHoras)
                                }
                            }
                        )

                        QuickAdjustButton(
                            modifier = Modifier.weight(1f),
                            label = "+5 $unidadeAjuste",
                            icon = IconesApp.Reiniciar,
                            onClick = {
                                horaTexto = ajustarMinutosRapido(
                                    valorAtual = horaTexto,
                                    tipo = tipo,
                                    maxHoras = maxHoras,
                                    deltaMinutos = 5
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
                            ConfirmButton(
                                enabled = valorValido,
                                onClick = { confirmar() },
                                modifier = Modifier.fillMaxWidth()
                            )

                            CancelButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CancelButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            )

                            ConfirmButton(
                                enabled = valorValido,
                                onClick = { confirmar() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Text(
            text = stringResource(R.string.comp_confirmar),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun CancelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Text(
            text = stringResource(R.string.comp_cancelar),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun TimeDialogIcon(
    clicavel: Boolean,
    onClick: () -> Unit
) {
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
            )
            .then(
                if (clicavel) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.comp_usar_hora_atual),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IconesApp.Ponto,
            contentDescription = if (clicavel) stringResource(R.string.comp_usar_hora_atual) else null,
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
        modifier = Modifier.size(48.dp),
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
        modifier = modifier.defaultMinSize(minHeight = 42.dp),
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

private fun ajustarCampo(
    valorAtual: String,
    tipo: TimePickerTipo,
    maxHoras: Int,
    campoTempoFocado: CampoTempoFocado,
    delta: Int
): String {
    return when (tipo) {
        TimePickerTipo.HORARIO -> {
            val base = parseHoraDigitada(valorAtual) ?: LocalTime.now().withSecond(0).withNano(0)

            when (campoTempoFocado) {
                CampoTempoFocado.HORA -> {
                    formatarHoraDigitada(ajustarCampoHora(base, delta, maxHoras))
                }

                CampoTempoFocado.MINUTO -> {
                    formatarHoraDigitada(ajustarCampoMinuto(base, delta))
                }

                CampoTempoFocado.NENHUM -> {
                    formatarHoraDigitada(ajustarHoraPorMinuto(base, delta.toLong()))
                }
            }
        }

        TimePickerTipo.DURACAO -> {
            val base = parseDuracaoDigitada(valorAtual, maxHoras) ?: DuracaoSelecionada(0, 0)

            when (campoTempoFocado) {
                CampoTempoFocado.HORA -> {
                    formatarDuracaoDigitada(
                        horas = (base.horas + delta).coerceIn(0, maxHoras),
                        minutos = base.minutos,
                        maxHoras = maxHoras
                    )
                }

                CampoTempoFocado.MINUTO -> {
                    formatarDuracaoDigitada(
                        horas = base.horas,
                        minutos = (base.minutos + delta).coerceIn(0, 59),
                        maxHoras = maxHoras
                    )
                }

                CampoTempoFocado.NENHUM -> {
                    val total = (base.horas * 60 + base.minutos + delta)
                        .coerceIn(0, maxHoras * 60 + 59)

                    formatarDuracaoDigitada(
                        horas = total / 60,
                        minutos = total % 60,
                        maxHoras = maxHoras
                    )
                }
            }
        }
    }
}

private fun ajustarMinutosRapido(
    valorAtual: String,
    tipo: TimePickerTipo,
    maxHoras: Int,
    deltaMinutos: Int
): String {
    return when (tipo) {
        TimePickerTipo.HORARIO -> {
            val base = parseHoraDigitada(valorAtual) ?: LocalTime.now().withSecond(0).withNano(0)
            formatarHoraDigitada(ajustarHoraPorMinuto(base, deltaMinutos.toLong()))
        }

        TimePickerTipo.DURACAO -> {
            val base = parseDuracaoDigitada(valorAtual, maxHoras) ?: DuracaoSelecionada(0, 0)
            val total = (base.horas * 60 + base.minutos + deltaMinutos)
                .coerceIn(0, maxHoras * 60 + 59)

            formatarDuracaoDigitada(
                horas = total / 60,
                minutos = total % 60,
                maxHoras = maxHoras
            )
        }
    }
}

internal fun formatarHoraDigitada(hora: LocalTime): String =
    "%02d:%02d".format(hora.hour, hora.minute)

private fun formatarDuracaoDigitada(
    horas: Int,
    minutos: Int,
    maxHoras: Int
): String {
    val h = horas.coerceIn(0, maxHoras)
    val m = minutos.coerceIn(0, 59)

    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}

internal fun ajustarHoraPorMinuto(hora: LocalTime, deltaMinutos: Long): LocalTime =
    hora.withSecond(0).withNano(0).plusMinutes(deltaMinutos)

internal fun ajustarCampoHora(
    hora: LocalTime,
    deltaHoras: Int,
    maxHoras: Int = 23
): LocalTime {
    val novaHora = (hora.hour + deltaHoras).coerceIn(0, maxHoras.coerceAtMost(23))
    return hora.withSecond(0).withNano(0).withHour(novaHora)
}

internal fun ajustarCampoMinuto(hora: LocalTime, deltaMinutos: Int): LocalTime {
    val novoMinuto = (hora.minute + deltaMinutos).coerceIn(0, 59)
    return hora.withSecond(0).withNano(0).withMinute(novoMinuto)
}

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

private fun parseDuracaoDigitada(
    valor: String,
    maxHoras: Int
): DuracaoSelecionada? {
    val texto = valor.trim()
    if (texto.isBlank()) return null

    val split = texto.split(":")
    if (split.size != 2) return null

    val horas = split[0].filter(Char::isDigit).toIntOrNull() ?: return null
    val minutos = split[1].filter(Char::isDigit).toIntOrNull() ?: return null

    if (horas !in 0..maxHoras || minutos !in 0..59) return null

    return DuracaoSelecionada(
        horas = horas,
        minutos = minutos
    )
}
