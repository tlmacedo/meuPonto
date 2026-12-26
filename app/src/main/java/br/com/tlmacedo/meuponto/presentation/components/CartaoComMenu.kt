// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CartaoComMenu.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Superfície neutra comum das listas com cartões (Empregos, Cargos, Versões de jornada): fundo
 * `surfaceContainerHigh`, borda 1dp `outlineVariant`, forma `large`. Sem verde: o verde fica só no botão principal.
 * O [conteudo] é uma linha, para o ⋮ ([BotaoMaisAcoes]) ficar à direita.
 */
@Composable
fun CartaoNeutro(
    modifier: Modifier = Modifier,
    atenuado: Boolean = false,
    selecionado: Boolean = false,
    // Quando informado, o cartão inteiro vira um botão acessível (papel e área de toque corretos).
    onClick: (() -> Unit)? = null,
    conteudo: @Composable RowScope.() -> Unit
) {
    val cor = if (selecionado) MaterialTheme.colorScheme.surfaceContainerHighest
    else MaterialTheme.colorScheme.surfaceContainerHigh
    // Selecionado (modo de seleção): borda de 2dp em Pergaminho, sem verde.
    val borda = if (selecionado) BorderStroke(2.dp, acentoSecundario())
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val moldura = modifier.fillMaxWidth().alpha(if (atenuado) 0.85f else 1f)
    val linha: @Composable () -> Unit = { Row(verticalAlignment = Alignment.CenterVertically, content = conteudo) }
    if (onClick != null) {
        Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = cor, border = borda, modifier = moldura, content = linha)
    } else {
        Surface(shape = MaterialTheme.shapes.large, color = cor, border = borda, modifier = moldura, content = linha)
    }
}

/** Botão ⋮ (alvo de 48dp) com o menu suspenso do cartão; [itens] são [ItemMenuAcao]. */
@Composable
fun BotaoMaisAcoes(
    nome: String,
    aberto: Boolean,
    onAbrir: () -> Unit,
    onFechar: () -> Unit,
    itens: @Composable () -> Unit
) {
    Box {
        IconButton(onClick = onAbrir, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(
                imageVector = IconesApp.MaisAcoes,
                contentDescription = stringResource(R.string.comp_mais_acoes_de, nome),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        DropdownMenu(expanded = aberto, onDismissRequest = onFechar) { itens() }
    }
}

/** Item do menu ⋮: ícone neutro (`onSurfaceVariant`); `erro` usa a cor de erro (ação destrutiva). */
@Composable
fun ItemMenuAcao(texto: String, icone: ImageVector, erro: Boolean = false, onClick: () -> Unit) {
    val cor = if (erro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val corIcone = if (erro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    DropdownMenuItem(
        text = { Text(texto, color = cor) },
        leadingIcon = { Icon(icone, contentDescription = null, tint = corIcone, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
        colors = MenuDefaults.itemColors(textColor = cor, leadingIconColor = corIcone)
    )
}

/**
 * Etiqueta de estado ("Em uso", "Atual", "Vigente"): texto e borda em `acentoSecundario()` (Pergaminho), sem fundo
 * preenchido, para o verde ficar só no botão principal da tela.
 */
@Composable
fun EtiquetaAcento(texto: String, modifier: Modifier = Modifier) {
    val cor = acentoSecundario()
    Surface(shape = CircleShape, color = Color.Transparent, border = BorderStroke(1.dp, cor), modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(cor))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = texto, style = MaterialTheme.typography.labelMedium, color = cor)
        }
    }
}
