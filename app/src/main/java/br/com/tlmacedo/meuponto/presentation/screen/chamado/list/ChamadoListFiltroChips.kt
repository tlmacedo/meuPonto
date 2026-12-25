package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoSelecao
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/**
 * Chip de filtro da folha de Chamados: contorno neutro; selecionado ganha contorno Pergaminho e um check.
 * Variação local de Chamados (o AppFilterChip compartilhado com Histórico e Ausências não é alterado).
 */
@Composable
internal fun ChipFiltroChamado(
    selecionado: Boolean,
    texto: String,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selecionado,
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = if (selecionado) {
            { Icon(imageVector = IconesApp.UsarItem, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
            selectedLeadingIconColor = acentoSecundario(),
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selecionado,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = acentoSecundario(),
            selectedBorderWidth = 1.5.dp,
        ),
    )
}

/** Grupo da folha: título, subtítulo opcional e chips em linhas que quebram. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GrupoChipsChamado(
    titulo: String,
    subtitulo: String? = null,
    conteudoExtra: (@Composable () -> Unit)? = null,
    chips: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitulo.isNullOrBlank()) {
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) { chips() }
        conteudoExtra?.invoke()
    }
}

/** Escolha única em lista: [CampoSelecao] da família que abre um menu com as [opcoes]. */
@Composable
internal fun CampoOpcoesChamado(
    rotulo: String,
    valorExibido: String,
    opcoes: List<String>,
    onEscolher: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        CampoSelecao(valorExibido = valorExibido, onClick = { aberto = true }, rotulo = rotulo)
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEachIndexed { indice, opcao ->
                DropdownMenuItem(
                    text = { Text(opcao) },
                    onClick = {
                        onEscolher(indice)
                        aberto = false
                    },
                )
            }
        }
    }
}
