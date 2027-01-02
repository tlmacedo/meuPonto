package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog

/**
 * Avisos do bloqueio (C-100), um de cada vez: primeiro o de bloqueio desligado; o das chaves antigas é
 * o último da fila e espera qualquer outro diálogo. Ambos pedem um botão: tocar fora não os consome.
 * Quem chama só compõe com o app aberto.
 */
@Composable
fun AvisosDePrivacidade(
    bloqueioDesligado: Boolean,
    chavesAntigas: Boolean,
    outroDialogoAberto: Boolean,
    onEntendi: () -> Unit,
    onAbrirPrivacidade: () -> Unit,
    onAgoraNao: () -> Unit,
) {
    if (bloqueioDesligado) {
        ThemedAlertDialog(
            onDismissRequest = {},
            text = {
                Text(stringResource(R.string.privacidade_aviso_desligado_texto))
            },
            confirmButton = {
                BotaoTexto(texto = stringResource(R.string.privacidade_aviso_entendi), onClick = onEntendi)
            },
        )
    } else if (chavesAntigas && !outroDialogoAberto) {
        ThemedAlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.privacidade_aviso_chaves_titulo)) },
            text = {
                Text(stringResource(R.string.privacidade_aviso_chaves_texto))
            },
            confirmButton = {
                BotaoTexto(
                    texto = stringResource(R.string.privacidade_aviso_chaves_abrir),
                    onClick = onAbrirPrivacidade,
                )
            },
            dismissButton = {
                BotaoTexto(
                    texto = stringResource(R.string.privacidade_aviso_chaves_agora_nao),
                    onClick = onAgoraNao,
                )
            },
        )
    }
}
