package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.presentation.screen.settings.design.CartaoNeutroPrivacidade
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho
import java.time.format.DateTimeFormatter

/** Backup mais recente mostrado no topo; [tamanho] é nulo quando só há o registro salvo, sem arquivo listado. */
internal data class UltimoBackup(val quando: Long, val origem: String, val tamanho: Long?)

/**
 * O mais recente entre as três nuvens e o local. Quando a origem tem arquivos listados, data e tamanho vêm da
 * própria lista (um arquivo já excluído não pode continuar aparecendo); o registro salvo só vale enquanto a
 * lista está vazia ou ainda não carregou.
 */
internal fun ultimoBackupMaisRecente(uiState: BackupUiState, rotuloLocal: String): UltimoBackup? {
    fun naNuvem(registro: Long?, origem: String, arquivos: List<CloudFile>) =
        arquivos.maxByOrNull { it.modifiedTime }?.let { UltimoBackup(it.modifiedTime, origem, it.size) }
            ?: registro?.let { UltimoBackup(it, origem, null) }

    val local = uiState.backupsLocais.maxByOrNull { it.dataCriacao }
        ?.let { UltimoBackup(it.dataCriacao, rotuloLocal, it.tamanho) }
        ?: uiState.ultimoBackupLocal?.let { UltimoBackup(it, rotuloLocal, null) }

    return listOfNotNull(
        naNuvem(uiState.ultimoBackupNuvem, "Google Drive", uiState.backupsNuvem),
        naNuvem(uiState.ultimoBackupDropbox, "Dropbox", uiState.backupsDropbox),
        naNuvem(uiState.ultimoBackupOneDrive, "OneDrive", uiState.backupsOneDrive),
        local,
    ).maxByOrNull { it.quando }
}

private val FORMATO_DO_TOPO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")

/** Cartão de topo: último backup e o único botão preenchido da tela (exportar o pacote completo). */
@Composable
internal fun CartaoUltimoBackup(
    uiState: BackupUiState,
    onExportar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ultimo = ultimoBackupMaisRecente(uiState, stringResource(R.string.backup_neste_aparelho))
    // Só desabilita durante a própria exportação: isProcessando é compartilhado pela tela toda.
    val exportando = uiState.isProcessando && uiState.operacaoAtual == "exportar"
    CartaoNeutroPrivacidade(modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (ultimo == null) {
                Text(
                    text = stringResource(R.string.backup_nenhum_backup_automatico_ou_na),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(
                    text = stringResource(R.string.backup_ultimo_backup_automatico_ou_na),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatarInstanteBackup(ultimo.quando, FORMATO_DO_TOPO),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = listOfNotNull(ultimo.origem, ultimo.tamanho?.formatarTamanho()).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onExportar,
                enabled = !exportando,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                if (exportando) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(IconesApp.Documento, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(text = stringResource(R.string.backup_exportar_pacote_completo), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
            Text(
                text = stringResource(R.string.backup_arquivo_zip_com_banco_comprovantes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
            )
        }
    }
}
