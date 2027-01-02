package br.com.tlmacedo.meuponto.presentation.restauracao

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.restauracao.AvisoDaRestauracao
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog

/**
 * "Backup restaurado" ou "A restauração não foi concluída", sobre a primeira tela (C-122, spec §14). Só fecha no
 * "Entendi": é ele que apaga a pasta do estado, e um preparo novo usa a mesma pasta.
 */
@Composable
internal fun AvisoRestauracao(aviso: AvisoDaRestauracao, onEntendi: () -> Unit) {
    ThemedAlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                stringResource(
                    if (aviso.concluida) R.string.backup_aviso_restaurado_titulo else R.string.backup_aviso_nao_concluida_titulo
                ),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            // Rola para o botão nunca sair da tela com fonte grande.
            Text(
                text = stringResource(
                    if (aviso.concluida) R.string.backup_aviso_restaurado_texto else R.string.backup_aviso_nao_concluida_texto
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            BotaoPrincipal(
                texto = stringResource(if (aviso.concluindo) R.string.backup_aviso_concluindo else R.string.backup_entendi),
                onClick = onEntendi,
                ocupado = aviso.concluindo,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}
