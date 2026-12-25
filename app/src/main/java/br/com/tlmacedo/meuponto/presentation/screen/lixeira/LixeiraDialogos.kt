// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/lixeira/LixeiraDialogos.kt
package br.com.tlmacedo.meuponto.presentation.screen.lixeira

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

// =============================================================================
// DIÁLOGOS
// Restaurar usa o botão principal; ações destrutivas usam BotaoPerigo.
// =============================================================================

@Composable
internal fun ConfirmacaoRestaurarDialog(
    dataFormatada: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        icon = {
            Icon(
                imageVector = IconesApp.Restaurar,
                contentDescription = null,
                tint = acentoSecundario()
            )
        },
        title = { Text("Restaurar ponto?") },
        text = {
            Text("O ponto de $dataFormatada será restaurado para a lista principal.")
        },
        confirmButton = { BotaoPrincipal(texto = "Restaurar", onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = "Cancelar", onClick = onCancelar) }
    )
}

@Composable
internal fun ConfirmacaoExcluirDialog(
    dataFormatada: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        icon = {
            Icon(
                imageVector = IconesApp.Lixeira,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Excluir permanentemente?") },
        text = {
            Column {
                Text("O ponto de $dataFormatada será excluído permanentemente.")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Esta ação não pode ser desfeita.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = { BotaoPerigo(texto = "Excluir", onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = "Cancelar", onClick = onCancelar) }
    )
}

@Composable
internal fun ConfirmacaoEsvaziarDialog(
    quantidade: Int,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    ThemedAlertDialog(
        onDismissRequest = onCancelar,
        icon = {
            Icon(
                imageVector = IconesApp.LimparTudo,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Esvaziar lixeira?") },
        text = {
            Column {
                Text(if (quantidade == 1) "O item será excluído permanentemente." else "Todos os $quantidade itens serão excluídos permanentemente.")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Esta ação não pode ser desfeita!",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = { BotaoPerigo(texto = "Esvaziar", onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = "Cancelar", onClick = onCancelar) }
    )
}
