// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/components/BarraFiltrosAusencias.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Barra de filtros da lista de ausências: um chip "Filtros" que abre a folha de filtros e, para cada filtro ativo
 * (tipo ou ano), um chip que se remove ao toque. Chips neutros com borda em Pergaminho (sem verde); o verde fica
 * só no botão principal da tela.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarraFiltrosAusencias(
    tipos: Set<TipoAusencia>,
    ano: Int?,
    onAbrirFiltros: () -> Unit,
    onRemoverTipo: (TipoAusencia) -> Unit,
    onRemoverAno: () -> Unit,
    onLimpar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val acento = acentoSecundario()
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        AssistChip(
            onClick = onAbrirFiltros,
            label = { Text(stringResource(R.string.ausencia_filtros_chip)) },
            leadingIcon = { Icon(IconesApp.Filtro, contentDescription = null, modifier = Modifier.size(18.dp)) },
            // Ícone neutro (o padrão do chip é o verde primário).
            colors = AssistChipDefaults.assistChipColors(leadingIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        tipos.forEach { tipo ->
            ChipFiltroAtivo(texto = stringResource(tipo.rotuloRes()), acento = acento) { onRemoverTipo(tipo) }
        }
        if (ano != null) ChipFiltroAtivo(texto = stringResource(R.string.ausencia_filtros_chip_ano, ano), acento = acento, onRemover = onRemoverAno)
        if (tipos.isNotEmpty() || ano != null) BotaoTexto(texto = stringResource(R.string.btn_limpar), onClick = onLimpar)
    }
}

@Composable
private fun ChipFiltroAtivo(texto: String, acento: Color, onRemover: () -> Unit) {
    FilterChip(
        selected = true,
        onClick = onRemover,
        label = { Text(texto, maxLines = 1) },
        trailingIcon = {
            Icon(IconesApp.Fechar, contentDescription = stringResource(R.string.ausencia_filtros_remover, texto), modifier = Modifier.size(16.dp))
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
            selectedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = true,
            selectedBorderColor = acento,
            selectedBorderWidth = 1.dp
        )
    )
}
