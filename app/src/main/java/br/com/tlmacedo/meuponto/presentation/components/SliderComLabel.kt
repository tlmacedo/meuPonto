package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Slider com rótulo e valor. O rótulo ocupa o espaço que sobra (`weight(1f)`, pode quebrar linha) e o valor fica
 * numa linha só (`onSurface`, não verde), para nunca quebrar em coluna com fonte grande.
 */
@Composable
fun SliderComLabel(
    label: String,
    valor: Int,
    range: ClosedFloatingPointRange<Float>,
    onValorChange: (Float) -> Unit,
    formatar: (Int) -> String,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    unitStep: Float = 1f
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatar(valor),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
        UnitStepperSlider(
            value = valor.toFloat(),
            onValueChange = onValorChange,
            valueRange = range,
            steps = steps,
            unitStep = unitStep,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
