package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun TimePickerField(
    label: String,
    selectedTime: LocalTime?,
    onTimeSelected: (LocalTime?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "--:--",
    showClearButton: Boolean = false,
) {
    var mostrarDialog by remember { mutableStateOf(false) }

    PickerFieldShell(
        label = label,
        value = selectedTime?.format(timeFormatter).orEmpty(),
        placeholder = placeholder,
        enabled = enabled,
        modifier = modifier,
        onClick = { mostrarDialog = true },
        onClear = if (showClearButton && selectedTime != null) {
            { onTimeSelected(null) }
        } else null
    )

    if (mostrarDialog) {
        TimePickerDialog(
            titulo = label,
            horaInicial = selectedTime ?: LocalTime.of(0, 0),
            onConfirm = {
                onTimeSelected(it)
                mostrarDialog = false
            },
            onDismiss = { mostrarDialog = false },
        )
    }
}

@Composable
fun DurationPickerField(
    label: String,
    selectedDurationMinutes: Long?,
    onDurationSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxHours: Int = 999,
    placeholder: String = "00:00",
) {
    var mostrarDialog by remember { mutableStateOf(false) }
    val totalMinutos = selectedDurationMinutes ?: 0L

    PickerFieldShell(
        label = label,
        value = selectedDurationMinutes?.let(::formatDurationForField).orEmpty(),
        placeholder = placeholder,
        enabled = enabled,
        modifier = modifier,
        onClick = { mostrarDialog = true },
    )

    if (mostrarDialog) {
        TimePickerDialog(
            titulo = label,
            horasIniciais = (totalMinutos / 60L).toInt(),
            minutosIniciais = (totalMinutos % 60L).toInt(),
            maxHoras = maxHours,
            onConfirmDuration = { horas, minutos ->
                onDurationSelected((horas * 60L) + minutos)
                mostrarDialog = false
            },
            onDismiss = { mostrarDialog = false },
        )
    }
}

@Composable
private fun PickerFieldShell(
    label: String,
    value: String,
    placeholder: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        enabled = false,
        singleLine = true,
        label = { Text(label, maxLines = 1) },
        placeholder = { Text(placeholder, maxLines = 1) },
        trailingIcon = {
            if (onClear != null) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = IconesApp.Limpar,
                        contentDescription = stringResource(R.string.comp_limpar),
                    )
                }
            } else {
                Icon(
                    imageVector = IconesApp.Ponto,
                    contentDescription = null,
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (enabled) Modifier.clickable(onClick = onClick, role = Role.Button) else Modifier
            ),
        colors = pickerFieldColors(),
    )
}

@Composable
private fun pickerFieldColors() = OutlinedTextFieldDefaults.colors(
    disabledTextColor = MaterialTheme.colorScheme.onSurface,
    disabledBorderColor = MaterialTheme.colorScheme.outline,
    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
    disabledTrailingIconColor = MaterialTheme.colorScheme.primary,
    disabledContainerColor = Color.Transparent,
)

fun formatDurationForField(totalMinutes: Long): String {
    val horas = totalMinutes / 60L
    val minutos = totalMinutes % 60L
    return "%02d:%02d".format(Locale("pt", "BR"), horas, minutos)
}

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
