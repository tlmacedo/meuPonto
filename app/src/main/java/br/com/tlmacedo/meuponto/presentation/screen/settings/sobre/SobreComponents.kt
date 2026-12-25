package br.com.tlmacedo.meuponto.presentation.screen.settings.sobre

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario

/**
 * Cartão neutro (60/30/10) que agrupa linhas finas separadas por divisores.
 * Usado por Informações do App e Ajuda e Suporte.
 */
@Composable
internal fun CartaoLinhas(modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(content = conteudo)
    }
}

/** Divisor fino entre as linhas de um [CartaoLinhas]. */
@Composable
internal fun DivisorLinha() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/**
 * Linha fina do cartão: ícone em círculo neutro, conteúdo livre e, se [onClick] existir,
 * um ícone à direita ([indicador]) indicando a ação. O conteúdo ocupa a largura restante,
 * então com fonte grande o texto quebra em linhas em vez de ficar letra por letra.
 */
@Composable
internal fun LinhaCartao(
    icone: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    indicador: ImageVector? = null,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    val clicavel = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(clicavel)
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Icon(
                imageVector = icone,
                contentDescription = null,
                tint = acentoSecundario(),
                modifier = Modifier.padding(8.dp).size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), content = conteudo)
        if (indicador != null) {
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = indicador,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
