package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import br.com.tlmacedo.meuponto.presentation.components.campos.PontoDeNaoSalvo
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Cores únicas dos switches do app: ligado com trilho escuro ([primaryContainer][androidx.compose.material3.ColorScheme.primaryContainer],
 * no Escuro 1 o verde #0F3A26), bolinha em `primary` (a cor de controle ligado, regra 60/30/10) e borda sutil;
 * desligado como o Material neutro.
 */
@Composable
fun coresSwitchPadrao(): SwitchColors = SwitchDefaults.colors(
    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
    checkedThumbColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

/** Switch com as cores padrão ([coresSwitchPadrao]). */
@Composable
fun SwitchPadrao(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = coresSwitchPadrao(),
        modifier = modifier,
    )
}

/**
 * Linha de switch: texto (e [subtitulo] opcional) em `weight(1f)` com 16dp de espaço antes do switch, para o texto
 * nunca passar por baixo dele. A linha inteira é clicável (um só nó de acessibilidade, papel Switch).
 *
 * [valorAnterior] ("ligado"/"desligado", o valor salvo) marca a linha como alteração não salva (C-92).
 */
@Composable
fun LinhaSwitch(
    titulo: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    enabled: Boolean = true,
    valorAnterior: String? = null,
) {
    // Padrão de salvar (C-92): com alteração não salva, ponto antes do título, título em onSurface e "antes ..." abaixo.
    val descricaoDaAlteracao = descricaoDaAlteracao(checked, valorAnterior)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { descricaoDaAlteracao?.let { stateDescription = it } },
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (valorAnterior != null) PontoDeNaoSalvo()
                Text(text = titulo, style = MaterialTheme.typography.bodyLarge)
            }
            if (subtitulo != null) {
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (valorAnterior != null) {
                Text(
                    text = stringResource(R.string.comp_antes, valorAnterior),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SwitchPadrao(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * Chave dentro de um grupo recolhível: um [ItemDeGrupo] em que a linha inteira alterna (um só nó de
 * acessibilidade, papel Switch). Fora de grupos, use [LinhaSwitch].
 */
@Composable
internal fun ItemDeChave(
    titulo: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icone: ImageVector,
    modifier: Modifier = Modifier,
    descricao: String? = null,
    enabled: Boolean = true,
    valorAnterior: String? = null,
) {
    val descricaoDaAlteracao = descricaoDaAlteracao(checked, valorAnterior)
    ItemDeGrupo(
        titulo = titulo,
        modifier = modifier
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { descricaoDaAlteracao?.let { stateDescription = it } },
        descricao = descricao,
        icone = icone,
        enabled = enabled,
        valorAnterior = valorAnterior,
    ) {
        SwitchPadrao(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** Estado lido pelo leitor de tela quando a chave tem alteração não salva; `null` sem alteração. */
@Composable
private fun descricaoDaAlteracao(checked: Boolean, valorAnterior: String?): String? = valorAnterior?.let {
    stringResource(if (checked) R.string.comp_ligado else R.string.comp_desligado) +
        stringResource(R.string.comp_alterado_antes_2, it)
}
