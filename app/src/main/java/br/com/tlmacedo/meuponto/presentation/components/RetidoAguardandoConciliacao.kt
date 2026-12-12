// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/RetidoAguardandoConciliacao.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import br.com.tlmacedo.meuponto.domain.util.formatarDuracao

/**
 * Texto da linha de horas retidas ("Retido 05h 10min · aguardando conciliação").
 * Devolve null quando não há retido (0 ou negativo): nada deve ser exibido.
 */
internal fun textoRetidoAguardandoConciliacao(retidoMinutos: Int): String? =
    if (retidoMinutos > 0) "Retido ${formatarDuracao(retidoMinutos)} · aguardando conciliação" else null

/**
 * Linha discreta, em cor neutra, que informa as horas retidas do dia (excedente acima do teto diário
 * ainda não conciliado). Não desenha nada quando [retidoMinutos] é 0. Quebra em até 2 linhas para
 * não cortar com fonte grande.
 */
@Composable
internal fun LinhaRetidoAguardandoConciliacao(
    retidoMinutos: Int,
    modifier: Modifier = Modifier,
    // Expõe o layout do texto (usado nos testes de corte com fonte grande).
    onTextLayout: (TextLayoutResult) -> Unit = {}
) {
    val texto = textoRetidoAguardandoConciliacao(retidoMinutos) ?: return
    Text(
        text = texto,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = onTextLayout,
        modifier = modifier.fillMaxWidth()
    )
}
