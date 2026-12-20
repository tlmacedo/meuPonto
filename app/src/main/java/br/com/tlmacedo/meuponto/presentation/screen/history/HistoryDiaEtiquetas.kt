// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaEtiquetas.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Opacidade do fundo da etiqueta sobre o cartão (tom suave da cor do aviso/categoria). */
private const val ALFA_FUNDO_ETIQUETA = 0.12f

/** Opacidade da borda da etiqueta. */
private const val ALFA_BORDA_ETIQUETA = 0.45f

/**
 * Etiqueta (chip) do dia: texto na [cor], fundo suave e borda fina da mesma cor, com ícone opcional.
 * O texto quebra em quantas linhas precisar (nunca é cortado com reticências), inclusive com fonte grande.
 * Usada nos avisos ("Retorno do intervalo ausente") e nas categorias (Feriado, Férias, Falta) da lista.
 */
@Composable
internal fun EtiquetaDoDia(
    texto: String,
    cor: Color,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = cor.copy(alpha = ALFA_FUNDO_ETIQUETA),
        border = BorderStroke(1.dp, cor.copy(alpha = ALFA_BORDA_ETIQUETA)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            if (icone != null) {
                Icon(imageVector = icone, contentDescription = null, tint = cor, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = cor
            )
        }
    }
}

/** Linha de etiquetas que quebra para a linha de baixo quando não cabem lado a lado. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinhaDeEtiquetas(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) { conteudo() }
}

/** Ícone do estado da pendência do dia: bloqueio em erro, informação neutra, o resto (pendente) em alerta. */
internal fun iconeDaPendencia(status: StatusDiaPonto?): ImageVector = when (status) {
    StatusDiaPonto.BLOQUEADO -> IconesApp.Erro
    StatusDiaPonto.INFO -> IconesApp.Informacao
    else -> IconesApp.Alerta
}
