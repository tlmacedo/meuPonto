// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/feriados/components/FeriadoDatePicker.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.util.helper.toDatePickerMillis
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import java.time.LocalDate
import java.time.MonthDay

/**
 * DatePicker para seleção de data de feriado.
 * Suporta tanto dia/mês (anual) quanto data completa (único).
 *
 * @author Thiago
 * @since 3.0.0
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeriadoDatePicker(
    recorrencia: RecorrenciaFeriado,
    diaMesAtual: MonthDay?,
    dataAtual: LocalDate?,
    onDiaMesSelected: (MonthDay) -> Unit,
    onDataSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = when (recorrencia) {
        RecorrenciaFeriado.ANUAL -> {
            diaMesAtual?.let {
                LocalDate.now().withMonth(it.monthValue).withDayOfMonth(it.dayOfMonth)
            } ?: LocalDate.now()
        }

        RecorrenciaFeriado.UNICO -> dataAtual ?: LocalDate.now()
    }.toDatePickerMillis()

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    val confirmEnabled by remember {
        derivedStateOf { datePickerState.selectedDateMillis != null }
    }

    ThemedDatePickerDialog(
        state = datePickerState,
        onConfirm = {
            datePickerState.selectedDateMillis?.let { millis ->
                val selectedDate = millis.toLocalDateFromDatePicker()

                when (recorrencia) {
                    RecorrenciaFeriado.ANUAL -> {
                        onDiaMesSelected(
                            MonthDay.of(selectedDate.monthValue, selectedDate.dayOfMonth)
                        )
                    }

                    RecorrenciaFeriado.UNICO -> {
                        onDataSelected(selectedDate)
                    }
                }
            }

            onDismiss()
        },
        onDismiss = onDismiss,
        confirmEnabled = confirmEnabled,
        content = {
            androidx.compose.material3.DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = when (recorrencia) {
                            RecorrenciaFeriado.ANUAL -> stringResource(R.string.config_selecione_o_dia_e_mes)
                            RecorrenciaFeriado.UNICO -> stringResource(R.string.config_selecione_a_data)
                        }
                    )
                }
            )
        }
    )
}
