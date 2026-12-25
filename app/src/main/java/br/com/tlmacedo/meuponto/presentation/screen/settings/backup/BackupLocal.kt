package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho

/** Quantidade de backups locais exibidos direto na seção; os demais ficam em "Ver todos". */
private const val BACKUPS_LOCAIS_VISIVEIS = 2

/**
 * Seção "Neste aparelho": os últimos backups internos ou, sem nenhum, o convite para escolher a pasta pública
 * (Download/MeuPonto). Sem essa concessão o Android não deixa listar arquivos que o app não criou.
 */
@Composable
internal fun BackupsLocaisConteudo(
    uiState: BackupUiState,
    dialogos: BackupTelaDialogos,
    onEscolherPasta: () -> Unit,
) {
    val backups = uiState.backupsLocais
    if (backups.isEmpty()) {
        ConvitePastaDeBackups(uiState.pastaPublicaConfigurada, onEscolherPasta)
        return
    }
    Column {
        backups.take(BACKUPS_LOCAIS_VISIVEIS).forEachIndexed { indice, backup ->
            // A chave prende o menu ⋮ ao arquivo: se a lista atualizar, ele não passa a agir sobre outro.
            key(backup) {
                if (indice > 0) DivisorBackup()
                val data = formatarInstanteBackup(backup.dataCriacao)
                val tamanho = backup.tamanho.formatarTamanho()
                LinhaBackupComMenu(
                    titulo = data,
                    detalhes = listOf(if (indice == 0) "$tamanho · mais recente" else tamanho),
                    nomeDoMenu = "backup de $data",
                ) { fechar ->
                    ItensMenuBackupLocal(
                        backup = backup,
                        fechar = fechar,
                        onVerificar = { dialogos.backupLocalParaDetalhes = it },
                        onRestaurar = { dialogos.backupLocalParaRestaurar = it },
                        onExcluir = { dialogos.backupLocalParaExcluir = it },
                    )
                }
            }
        }
        DivisorBackup()
        BlocoBackup {
            BotaoContornadoBackup(
                texto = "Ver todos (${backups.size})",
                onClick = { dialogos.showBackupsLocaisModal = true },
            )
            BotaoTexto(
                texto = "Ajuda sobre validação do backup",
                onClick = { dialogos.showAjudaBackupsTooltip = true },
                icone = IconesApp.Informacao,
            )
            if (!uiState.pastaPublicaConfigurada) {
                TextButton(
                    onClick = onEscolherPasta,
                    colors = ButtonDefaults.textButtonColors(contentColor = acentoSecundario()),
                ) {
                    Text("Usar a pasta Download/MeuPonto", textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun ConvitePastaDeBackups(pastaConfigurada: Boolean, onEscolherPasta: () -> Unit) {
    BlocoBackup {
        Text(
            text = if (pastaConfigurada) {
                "Nenhum backup encontrado na pasta configurada."
            } else {
                "Seus backups podem estar na pasta Download/MeuPonto deste aparelho. " +
                    "No seletor que vai abrir, NÃO selecione a pasta Download " +
                    "diretamente — o Android bloqueia esse acesso desde a versão 11 " +
                    "(mensagem \"Para proteger sua privacidade, escolha outra " +
                    "pasta\"). Se a pasta MeuPonto já existe dentro de Download, " +
                    "apenas toque para ABRIR/ENTRAR nela e então toque em \"Usar " +
                    "esta pasta\" (não selecione pelo checkbox/seleção múltipla de " +
                    "fora — é preciso estar com ela aberta, como se fosse navegar " +
                    "para dentro). Se ainda não existir, toque em \"Criar nova " +
                    "pasta\", nomeie como \"MeuPonto\", entre nela e então toque em " +
                    "\"Usar esta pasta\"."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        BotaoContornadoBackup(
            texto = if (pastaConfigurada) "Alterar pasta de backups"
            else "Escolher pasta de backups (Download/MeuPonto)",
            onClick = onEscolherPasta,
            icone = IconesApp.ImportarArquivo,
        )
    }
}
