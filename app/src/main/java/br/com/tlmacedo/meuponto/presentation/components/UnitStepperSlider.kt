package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import kotlin.math.roundToInt
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Cores neutras do slider (regra 60/30/10): trilho ativo `onSurfaceVariant`, inativo `surfaceContainerHighest`,
 * bolinha `primary` (controle) e marcações de passo invisíveis.
 */
@Composable
fun coresSliderPadrao(): SliderColors = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.onSurfaceVariant,
    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent,
)

@Composable
fun UnitStepperSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    unitStep: Float = 1f,
    colors: SliderColors = coresSliderPadrao()
) {
    fun snap(raw: Float): Float {
        val coerced = raw.coerceIn(valueRange.start, valueRange.endInclusive)
        if (unitStep <= 0f) return coerced
        val offset = coerced - valueRange.start
        return (valueRange.start + (offset / unitStep).roundToInt() * unitStep)
            .coerceIn(valueRange.start, valueRange.endInclusive)
    }

    // Setas neutras: onSurfaceVariant, e a desabilitada com alfa.
    val coresDasSetas = IconButtonDefaults.iconButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = { onValueChange(snap(value - unitStep)) },
            enabled = value > valueRange.start,
            colors = coresDasSetas,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(IconesApp.Anterior, contentDescription = stringResource(R.string.comp_diminuir), modifier = Modifier.size(20.dp))
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { onValueChange(snap(it)) },
            valueRange = valueRange,
            steps = steps,
            colors = colors,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = { onValueChange(snap(value + unitStep)) },
            enabled = value < valueRange.endInclusive,
            colors = coresDasSetas,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(IconesApp.Avancar, contentDescription = stringResource(R.string.comp_aumentar), modifier = Modifier.size(20.dp))
        }
    }
}
