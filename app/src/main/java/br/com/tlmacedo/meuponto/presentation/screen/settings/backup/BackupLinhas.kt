package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.presentation.components.BotaoMaisAcoes
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Data e hora curtas usadas nas listas de arquivos de backup. */
internal val FORMATO_DATA_HORA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

internal fun formatarInstanteBackup(millis: Long, formato: DateTimeFormatter = FORMATO_DATA_HORA_CURTA): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(formato)

/** Linha fina que separa blocos dentro das seções. */
@Composable
internal fun DivisorBackup() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Linha de um arquivo de backup: data, detalhes e o menu ⋮. [itens] recebe a função que fecha o menu. */
@Composable
internal fun LinhaBackupComMenu(
    titulo: String,
    detalhes: List<String>,
    nomeDoMenu: String,
    modifier: Modifier = Modifier,
    itens: @Composable (fechar: () -> Unit) -> Unit,
) {
    var menuAberto by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            detalhes.forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        BotaoMaisAcoes(
            nome = nomeDoMenu,
            aberto = menuAberto,
            onAbrir = { menuAberto = true },
            onFechar = { menuAberto = false },
        ) { itens { menuAberto = false } }
    }
}

/** Itens do menu ⋮ de um backup local (Verificar, Restaurar, Excluir). */
@Composable
internal fun ItensMenuBackupLocal(
    backup: LocalBackupFile,
    fechar: () -> Unit,
    onVerificar: (LocalBackupFile) -> Unit,
    onRestaurar: (LocalBackupFile) -> Unit,
    onExcluir: (LocalBackupFile) -> Unit,
) {
    ItemMenuAcao(stringResource(R.string.backup_verificar), IconesApp.Informacao) { fechar(); onVerificar(backup) }
    ItemMenuAcao(stringResource(R.string.backup_restaurar), IconesApp.Restaurar) { fechar(); onRestaurar(backup) }
    ItemMenuAcao(stringResource(R.string.backup_excluir), IconesApp.Lixeira, erro = true) { fechar(); onExcluir(backup) }
}

/** Botão contornado de largura total (o único botão preenchido da tela é o de exportar). */
@Composable
internal fun BotaoContornadoBackup(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    ocupado: Boolean = false,
    destrutivo: Boolean = false,
) {
    val cores = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        enabled = !ocupado,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (destrutivo) cores.error else cores.onSurface,
        ),
        border = BorderStroke(1.dp, if (destrutivo) cores.error else cores.outlineVariant),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        if (ocupado) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        } else if (icone != null) {
            Icon(imageVector = icone, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = texto, textAlign = TextAlign.Center)
    }
}

/** Coluna com o recuo padrão dos blocos soltos das seções (botões e textos de apoio). */
@Composable
internal fun BlocoBackup(
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { conteudo() }
}
