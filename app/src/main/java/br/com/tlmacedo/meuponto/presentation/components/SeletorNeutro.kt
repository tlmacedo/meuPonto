package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Cores neutras do seletor: selecionado em `surfaceContainerHighest` com texto `onSurface`; sem verde. */
@Composable
private fun coresSeletorNeutro(): SegmentedButtonColors = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    activeContentColor = MaterialTheme.colorScheme.onSurface,
    activeBorderColor = MaterialTheme.colorScheme.outline,
    inactiveContainerColor = Color.Transparent,
    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

/**
 * Seletor de escolha única com poucas opções (hoje duas: Crédito/Débito, formato do NSR), neutro: o selecionado
 * ganha fundo `surfaceContainerHighest` e um check; os demais ficam com texto `onSurfaceVariant`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SeletorNeutro(
    opcoes: List<T>,
    selecionada: T,
    rotuloDaOpcao: (T) -> String,
    onSelecionar: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        opcoes.forEachIndexed { indice, opcao ->
            val ativa = opcao == selecionada
            SegmentedButton(
                selected = ativa,
                onClick = { onSelecionar(opcao) },
                shape = SegmentedButtonDefaults.itemShape(index = indice, count = opcoes.size),
                colors = coresSeletorNeutro(),
                icon = {
                    SegmentedButtonDefaults.Icon(
                        active = ativa,
                        activeContent = {
                            Icon(
                                imageVector = IconesApp.Salvar,
                                contentDescription = null,
                                modifier = Modifier.size(SegmentedButtonDefaults.IconSize),
                            )
                        },
                    )
                },
            ) {
                // Rótulo pode quebrar em 2 linhas com fonte grande, em vez de cortar.
                Text(text = rotuloDaOpcao(opcao), maxLines = 2, textAlign = TextAlign.Center)
            }
        }
    }
}
