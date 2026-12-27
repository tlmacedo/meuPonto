package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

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
    valorAnterior: String? = null,
    // Quando informado, o check deixa de indicar o selecionado e passa a indicar as opções marcadas
    // (ex.: provedores conectados); o selecionado continua destacado pelo fundo.
    marcada: ((T) -> Boolean)? = null,
    descricaoDaMarca: String? = null,
    // Uma opção por linha (lista de rádio) mesmo com fonte normal: para rótulos longos ou muitas opções,
    // que lado a lado quebrariam no meio da palavra.
    empilhado: Boolean = false,
) {
    // Padrão de salvar (C-92): com alteração não salva, mostra "• antes <valor>" abaixo do seletor.
    if (valorAnterior == null) {
        SeletorNeutroSemMarca(
            opcoes, selecionada, rotuloDaOpcao, onSelecionar, modifier, marcada, descricaoDaMarca, empilhado,
        )
        return
    }
    val descricaoDaAlteracao = stringResource(R.string.comp_alterado_antes, valorAnterior)
    Column(modifier = modifier.fillMaxWidth().semantics { stateDescription = descricaoDaAlteracao }) {
        SeletorNeutroSemMarca(
            opcoes, selecionada, rotuloDaOpcao, onSelecionar, Modifier, marcada, descricaoDaMarca, empilhado,
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
            PontoDeNaoSalvo()
            Text(
                text = stringResource(R.string.comp_antes, valorAnterior),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SeletorNeutroSemMarca(
    opcoes: List<T>,
    selecionada: T,
    rotuloDaOpcao: (T) -> String,
    onSelecionar: (T) -> Unit,
    modifier: Modifier,
    marcada: ((T) -> Boolean)?,
    descricaoDaMarca: String?,
    empilhado: Boolean,
) {
    // Com fonte grande os rótulos lado a lado quebram no meio da palavra ("catego|ria"): empilha as opções.
    if (empilhado || LocalDensity.current.fontScale > LIMITE_FONTE_LADO_A_LADO) {
        SeletorNeutroEmpilhado(opcoes, selecionada, rotuloDaOpcao, onSelecionar, modifier, marcada, descricaoDaMarca)
        return
    }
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
                        active = marcada?.invoke(opcao) ?: ativa,
                        activeContent = {
                            Icon(
                                imageVector = IconesApp.Salvar,
                                contentDescription = descricaoDaMarca,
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

/** Acima desta escala de fonte as opções deixam de caber lado a lado em 360dp. */
private const val LIMITE_FONTE_LADO_A_LADO = 1.3f

/** Mesmo seletor neutro, uma opção por linha (fonte grande); cores e check iguais aos da versão lado a lado. */
@Composable
private fun <T> SeletorNeutroEmpilhado(
    opcoes: List<T>,
    selecionada: T,
    rotuloDaOpcao: (T) -> String,
    onSelecionar: (T) -> Unit,
    modifier: Modifier,
    marcada: ((T) -> Boolean)?,
    descricaoDaMarca: String?,
) {
    val cores = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        opcoes.forEach { opcao ->
            val ativa = opcao == selecionada
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (ativa) cores.surfaceContainerHighest else Color.Transparent,
                contentColor = if (ativa) cores.onSurface else cores.onSurfaceVariant,
                border = BorderStroke(1.dp, if (ativa) cores.outline else cores.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = ativa, role = Role.RadioButton, onClick = { onSelecionar(opcao) }),
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (marcada?.invoke(opcao) ?: ativa) {
                        Icon(IconesApp.Salvar, contentDescription = descricaoDaMarca, modifier = Modifier.size(18.dp))
                    }
                    Text(text = rotuloDaOpcao(opcao))
                }
            }
        }
    }
}
