package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.CartaoNeutro
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo

/**
 * Cartão único do dia aberto (padrão neutro das listas): as seções entram em coluna e são separadas por um
 * divisor fino, o mesmo padrão das listas em seções de Configurações. Nada em linha, para caber com fonte 2.0×.
 */
@Composable
internal fun CartaoSecoes(conteudo: @Composable ColumnScope.() -> Unit) {
    CartaoNeutro {
        Column(modifier = Modifier.weight(1f), content = conteudo)
    }
}

/**
 * Seção dentro do [CartaoSecoes]: título e conteúdo em coluna. Todas, menos a primeira ([comDivisor] = false),
 * começam com um divisor fino (a ordem das seções muda conforme o estado do dia, então o divisor vai sempre
 * no topo da seção).
 */
@Composable
internal fun SecaoCard(
    titulo: String,
    modifier: Modifier = Modifier,
    comDivisor: Boolean = true,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (comDivisor) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier.padding(LocalAdaptiveInfo.current.cardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            conteudo()
        }
    }
}

/**
 * Rótulo à esquerda e valor à direita (em negrito). Os dois textos quebram de linha (sem maxLines), então nada
 * é cortado mesmo em 328dp com fonte 2.0×. [corValor] colore só o valor (ex.: cor de saldo da diferença).
 */
@Composable
internal fun LinhaValor(
    rotulo: String,
    valor: String,
    destaque: Boolean = false,
    corValor: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = corValor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Aviso curto em pílula com contorno fino, sem fundo e sem cor de marca (o verde fica só no botão principal). */
@Composable
internal fun EtiquetaAviso(texto: String, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}
