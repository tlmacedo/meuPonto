package br.com.tlmacedo.meuponto.presentation.components.botoes

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Altura mínima de toque dos botões padrão (acessibilidade e fonte grande: o botão cresce, nunca corta). */
private val ALTURA_MINIMA = 48.dp

/** Conteúdo comum: ícone opcional de 18dp antes do texto. */
@Composable
private fun RowScope.ConteudoDoBotao(texto: String, icone: ImageVector?, ocupado: Boolean = false) {
    if (ocupado) {
        CircularProgressIndicator(color = LocalContentColor.current, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
    } else if (icone != null) {
        Icon(imageVector = icone, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
    }
    Text(text = texto)
}

/**
 * Botão principal (padrão de botões do app): cheio, `primary`/`onPrimary`. É o ÚNICO verde da tela (regra do acento
 * único): uma ação em destaque por tela. Usa a forma padrão do tema.
 *
 * @param ocupado a ação já começou (C-122, P35): não aceita toque, e um indicador ocupa o lugar do ícone
 */
@Composable
fun BotaoPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icone: ImageVector? = null,
    ocupado: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !ocupado,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            // Ocupado não é indisponível: mantém a própria cor, esmaecida.
            disabledContainerColor = if (ocupado) MaterialTheme.colorScheme.primary else Color.Unspecified,
            disabledContentColor = if (ocupado) MaterialTheme.colorScheme.onPrimary else Color.Unspecified,
        ),
        modifier = (if (ocupado) modifier.alpha(0.45f) else modifier).defaultMinSize(minHeight = ALTURA_MINIMA),
    ) { ConteudoDoBotao(texto, icone, ocupado) }
}

/**
 * Botão secundário: tonal neutro (`surfaceContainerHighest` com texto `onSurface`), sem cor de marca. Para a ação
 * alternativa que não deve disputar atenção com o [BotaoPrincipal].
 */
@Composable
fun BotaoSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icone: ImageVector? = null,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier.defaultMinSize(minHeight = ALTURA_MINIMA),
    ) { ConteudoDoBotao(texto, icone) }
}

/** Botão de texto neutro (texto `onSurface`): ações de baixa ênfase, como "Descartar" e "Cancelar". */
@Composable
fun BotaoTexto(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icone: ImageVector? = null,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        modifier = modifier.defaultMinSize(minHeight = ALTURA_MINIMA),
    ) { ConteudoDoBotao(texto, icone) }
}

/** Botão de texto de ação destrutiva (texto `error`): excluir, descartar alterações. */
@Composable
fun BotaoPerigo(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icone: ImageVector? = null,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = modifier.defaultMinSize(minHeight = ALTURA_MINIMA),
    ) { ConteudoDoBotao(texto, icone) }
}
