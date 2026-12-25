// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosControles.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

@Composable
fun GraficosModeToggle(
    state: GraficosUiState,
    onSelecionarModo: (ModoPeriodoGraficoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.bancoHorasHabilitado) return

    val isBanco = state.modoPeriodo == ModoPeriodoGraficoUi.CICLO_BANCO

    Surface(
        onClick = {
            onSelecionarModo(
                if (isBanco) ModoPeriodoGraficoUi.MES_RH
                else ModoPeriodoGraficoUi.CICLO_BANCO
            )
        },
        shape = RoundedCornerShape(20.dp),
        color = if (isBanco) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (isBanco) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = if (isBanco) 4.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isBanco) IconesApp.Dinheiro else IconesApp.Ponto,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isBanco) "Ciclo Banco" else "Mês RH",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraficosTipoDropdown(
    selecionado: TipoGraficoUi,
    onSelecionar: (TipoGraficoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selecionado.titulo,
            onValueChange = {},
            readOnly = true,
            label = { Text("Tipo de informação") },
            leadingIcon = {
                Icon(imageVector = selecionado.icon(), contentDescription = null)
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            TipoGraficoUi.entries.forEach { tipo ->
                DropdownMenuItem(
                    text = { Text(tipo.titulo) },
                    onClick = {
                        onSelecionar(tipo)
                        expanded = false
                    },
                    leadingIcon = {
                        Icon(imageVector = tipo.icon(), contentDescription = null)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
