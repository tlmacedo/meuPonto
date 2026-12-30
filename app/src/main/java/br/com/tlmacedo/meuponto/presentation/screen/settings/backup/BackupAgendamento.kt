package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo
import br.com.tlmacedo.meuponto.presentation.components.ItemDeChave
import br.com.tlmacedo.meuponto.presentation.components.ItemDeGrupo
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.campos.CampoHora
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalTime

/**
 * Configuração global do agendamento do backup automático (período + horário), aplicada a todos os destinos
 * automáticos ativos (local e/ou nuvem). O switch de backup local é independente dos da nuvem.
 */
@Composable
internal fun AgendamentoConteudo(
    uiState: BackupUiState,
    onAction: (BackupAction) -> Unit,
) {
    val recursos = LocalContext.current.resources
    fun alterar(periodo: BackupPeriodo, hora: Int, minuto: Int) =
        onAction(BackupAction.AlterarAgendamentoBackup(periodo, hora, minuto))

    Column {
        ItemDeChave(
            titulo = stringResource(R.string.backup_backup_local_automatico),
            icone = IconesApp.BackupLocal,
            descricao = stringResource(R.string.backup_salva_um_pacote_no_aparelho),
            checked = uiState.backupAutomaticoLocalAtivo,
            onCheckedChange = { onAction(BackupAction.ToggleBackupAutomaticoLocal(it)) },
        )
        DivisorBackup()
        ItemDeGrupo(titulo = stringResource(R.string.backup_repetir), icone = IconesApp.Recorrente)
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SeletorNeutro(
                opcoes = BackupPeriodo.entries,
                selecionada = uiState.backupPeriodo,
                rotuloDaOpcao = { recursos.getString(it.rotuloRes()) },
                onSelecionar = { alterar(it, uiState.backupHora, uiState.backupMinuto) },
            )
            CampoHora(
                hora = LocalTime.of(uiState.backupHora, uiState.backupMinuto),
                onHoraChange = { alterar(uiState.backupPeriodo, it.hour, it.minute) },
                rotulo = stringResource(R.string.backup_horario),
                tituloDoSeletor = stringResource(R.string.backup_horario_do_backup_automatico),
            )
            Text(
                text = stringResource(R.string.backup_vale_para_o_backup_local),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
