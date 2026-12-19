package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CicloBancoSlider(
    valorProgresso: Float,
    labelCiclo: String,
    onProgressoChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                "Ciclo do Banco",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = labelCiclo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
        UnitStepperSlider(
            value = valorProgresso,
            onValueChange = onProgressoChange,
            valueRange = 0f..20f,
            steps = 19,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("1 dia", style = MaterialTheme.typography.labelSmall)
            Text("1 ano", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Posições do ciclo do banco (0 a 20): 1 a 6 dias, 1 a 3 semanas, 1 a 11 meses e 1 ano. Mesmas do slider. */
val OPCOES_CICLO_BANCO: List<Int> = (0..20).toList()

/** Rótulo de uma posição do ciclo do banco; igual ao `labelCicloBanco` do estado da edição de versão. */
fun rotuloDoCicloBanco(posicao: Int): String = when {
    posicao <= 5 -> (posicao + 1).let { if (it == 1) "1 Dia" else "$it Dias" }
    posicao <= 8 -> (posicao - 5).let { if (it == 1) "1 Semana" else "$it Semanas" }
    posicao <= 19 -> (posicao - 8).let { if (it == 1) "1 Mês" else "$it Meses" }
    else -> "1 Ano"
}
