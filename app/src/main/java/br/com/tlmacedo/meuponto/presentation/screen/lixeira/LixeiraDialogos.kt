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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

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
        title = { Text(stringResource(R.string.lix_restaurar_titulo)) },
        text = {
            Text(stringResource(R.string.lix_restaurar_msg, dataFormatada))
        },
        confirmButton = { BotaoPrincipal(texto = stringResource(R.string.btn_restaurar), onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = stringResource(R.string.btn_cancelar), onClick = onCancelar) }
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
        title = { Text(stringResource(R.string.lix_excluir_titulo)) },
        text = {
            Column {
                Text(stringResource(R.string.lix_excluir_msg, dataFormatada))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.lix_excluir_aviso),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = { BotaoPerigo(texto = stringResource(R.string.btn_excluir), onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = stringResource(R.string.btn_cancelar), onClick = onCancelar) }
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
        title = { Text(stringResource(R.string.lix_esvaziar_titulo)) },
        text = {
            Column {
                Text(pluralStringResource(R.plurals.lix_esvaziar_msg, formaPlural(quantidade), quantidade))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.lix_esvaziar_aviso),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = { BotaoPerigo(texto = stringResource(R.string.lix_esvaziar), onClick = onConfirmar) },
        dismissButton = { BotaoTexto(texto = stringResource(R.string.btn_cancelar), onClick = onCancelar) }
    )
}
