package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.LinhaSwitch
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp

/** Conteúdo de um provedor de nuvem: verificando, desconectado (conectar) ou conectado (conta, automático, backup). */
@Composable
internal fun ProvedorNuvemConteudo(
    isAutenticado: Boolean,
    verificando: Boolean,
    conta: String?,
    ultimoBackup: Long?,
    backupAtivo: Boolean,
    autenticando: Boolean,
    fazendoBackup: Boolean,
    labelConectar: String,
    descricaoServico: String,
    agendamentoResumo: String,
    onAutenticar: () -> Unit,
    onDeslogar: () -> Unit,
    onBackupAgora: () -> Unit,
    onToggleAutomatico: (Boolean) -> Unit,
) {
    // Com token salvo mostra "conectado" já, sem esperar a rede; a revalidação vira só um aviso discreto.
    when {
        verificando && !isAutenticado -> AvisoVerificando(stringResource(R.string.backup_verificando_conexao))
        !isAutenticado -> BlocoBackup {
            Text(
                text = descricaoServico,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            BotaoContornadoBackup(
                texto = labelConectar,
                onClick = onAutenticar,
                icone = IconesApp.Pessoa,
                ocupado = autenticando,
            )
        }

        else -> Column {
            if (verificando) AvisoVerificando(stringResource(R.string.backup_confirmando_sessao_em_segundo_plano))
            ContaConectada(conta, onDeslogar)
            DivisorBackup()
            LinhaSwitch(
                titulo = stringResource(R.string.backup_backup_automatico),
                subtitulo = agendamentoResumo,
                checked = backupAtivo,
                onCheckedChange = onToggleAutomatico,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            DivisorBackup()
            BlocoBackup {
                BotaoContornadoBackup(
                    texto = stringResource(R.string.backup_fazer_backup_agora),
                    onClick = onBackupAgora,
                    icone = IconesApp.Reiniciar,
                    ocupado = fazendoBackup,
                )
                ultimoBackup?.let {
                    Text(
                        text = stringResource(R.string.backup_ultimo_em, formatarInstanteBackup(it)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AvisoVerificando(texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Text(
            text = texto,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Conta conectada e "Sair"; com fonte muito grande o botão vai para a linha de baixo. */
@Composable
private fun ContaConectada(conta: String?, onDeslogar: () -> Unit) {
    val empilhar = LocalAdaptiveInfo.current.isVeryLargeFont
    val texto: @Composable (Modifier) -> Unit = { modificador ->
        Column(modifier = modificador) {
            Text(
                text = stringResource(R.string.backup_conectado_como),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = conta ?: stringResource(R.string.backup_usuario_conectado), style = MaterialTheme.typography.bodyLarge)
        }
    }
    val margem = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
    if (empilhar) {
        Column(modifier = margem) {
            texto(Modifier)
            BotaoPerigo(texto = stringResource(R.string.backup_sair), onClick = onDeslogar)
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = margem) {
            texto(Modifier.weight(1f))
            BotaoPerigo(texto = stringResource(R.string.backup_sair), onClick = onDeslogar)
        }
    }
}
