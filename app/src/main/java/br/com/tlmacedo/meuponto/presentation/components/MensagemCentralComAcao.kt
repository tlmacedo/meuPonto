// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/MensagemCentralComAcao.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Tela cheia com uma mensagem centralizada e um único botão de ação (erro com retorno, item não encontrado). */
@Composable
fun MensagemCentralComAcao(texto: String, acao: String, onAcao: () -> Unit, horizontal: Dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onAcao) { Text(acao) }
    }
}
