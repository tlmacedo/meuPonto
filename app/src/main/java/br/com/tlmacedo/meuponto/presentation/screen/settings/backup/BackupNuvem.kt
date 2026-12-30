package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho

private val NOMES_DOS_PROVEDORES = listOf(R.string.backup_google, R.string.backup_dropbox, R.string.backup_onedrive)

/** Quantidade de arquivos da nuvem exibidos na seção. */
private const val ARQUIVOS_VISIVEIS = 5

/** Seção "Nuvem": seletor de provedor (marca no conectado), conta e arquivos do provedor escolhido. */
@Composable
internal fun NuvemConteudo(
    uiState: BackupUiState,
    provedorSelecionado: Int,
    onSelecionarProvedor: (Int) -> Unit,
    dialogos: BackupTelaDialogos,
    onAction: (BackupAction) -> Unit,
) {
    val recursos = LocalContext.current.resources
    val conectados = listOf(uiState.isGoogleAutenticado, uiState.isDropboxAutenticado, uiState.isOneDriveAutenticado)
    val agendamentoResumo = stringResource(R.string.backup_s_as_02d_02d_s).format(
        stringResource(uiState.backupPeriodo.rotuloRes()),
        uiState.backupHora,
        uiState.backupMinuto,
        if (uiState.backupApenasWifi) stringResource(R.string.backup_so_no_wi_fi) else stringResource(R.string.backup_em_qualquer_rede),
    )

    Column {
        SeletorNeutro(
            opcoes = NOMES_DOS_PROVEDORES.indices.toList(),
            selecionada = provedorSelecionado,
            rotuloDaOpcao = { recursos.getString(NOMES_DOS_PROVEDORES[it]) },
            onSelecionar = onSelecionarProvedor,
            marcada = { conectados[it] },
            descricaoDaMarca = stringResource(R.string.backup_conectado_2),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        DivisorBackup()
        when (provedorSelecionado) {
            0 -> {
                ProvedorNuvemConteudo(
                    isAutenticado = uiState.isGoogleAutenticado,
                    verificando = uiState.verificandoGoogle,
                    conta = uiState.contaGoogle,
                    ultimoBackup = uiState.ultimoBackupNuvem,
                    backupAtivo = uiState.backupNuvemAtivo,
                    autenticando = uiState.emOperacao("autenticar_google"),
                    fazendoBackup = uiState.emOperacao("backup_nuvem"),
                    labelConectar = stringResource(R.string.backup_conectar_com_google),
                    descricaoServico = stringResource(R.string.backup_armazene_seu_banco_de_dados),
                    agendamentoResumo = agendamentoResumo,
                    onAutenticar = { onAction(BackupAction.AutenticarGoogle) },
                    onDeslogar = { onAction(BackupAction.DeslogarGoogle) },
                    onBackupAgora = { onAction(BackupAction.BackupNuvemAgora) },
                    onToggleAutomatico = { onAction(BackupAction.ToggleBackupNuvem(it)) },
                )
                if (uiState.isGoogleAutenticado) {
                    ArquivosNaNuvem(
                        titulo = stringResource(R.string.backup_arquivos_no_drive),
                        arquivos = uiState.backupsNuvem,
                        onRestaurar = { dialogos.backupParaRestaurar = it },
                        onExcluir = { dialogos.backupParaExcluirNuvem = it },
                        onLimparTodos = { dialogos.showConfirmExcluirTudoNuvem = true },
                    )
                }
            }

            1 -> {
                ProvedorNuvemConteudo(
                    isAutenticado = uiState.isDropboxAutenticado,
                    verificando = uiState.verificandoDropbox,
                    conta = uiState.contaDropbox,
                    ultimoBackup = uiState.ultimoBackupDropbox,
                    backupAtivo = uiState.backupDropboxAtivo,
                    autenticando = uiState.emOperacao("autenticar_dropbox"),
                    fazendoBackup = uiState.emOperacao("backup_dropbox"),
                    labelConectar = stringResource(R.string.backup_conectar_com_dropbox),
                    descricaoServico = stringResource(R.string.backup_armazene_seu_banco_de_dados_2),
                    agendamentoResumo = agendamentoResumo,
                    onAutenticar = { onAction(BackupAction.AutenticarDropbox) },
                    onDeslogar = { onAction(BackupAction.DeslogarDropbox) },
                    onBackupAgora = { onAction(BackupAction.BackupDropboxAgora) },
                    onToggleAutomatico = { onAction(BackupAction.ToggleBackupDropbox(it)) },
                )
                if (uiState.isDropboxAutenticado) {
                    ArquivosNaNuvem(
                        titulo = stringResource(R.string.backup_arquivos_no_dropbox),
                        arquivos = uiState.backupsDropbox,
                        onRestaurar = { dialogos.backupParaRestaurarDropbox = it },
                        onExcluir = { dialogos.backupParaExcluirDropbox = it },
                        onLimparTodos = { dialogos.showConfirmExcluirTudoDropbox = true },
                    )
                }
            }

            else -> {
                ProvedorNuvemConteudo(
                    isAutenticado = uiState.isOneDriveAutenticado,
                    verificando = uiState.verificandoOneDrive,
                    conta = uiState.contaOneDrive,
                    ultimoBackup = uiState.ultimoBackupOneDrive,
                    backupAtivo = uiState.backupOneDriveAtivo,
                    autenticando = uiState.emOperacao("autenticar_onedrive"),
                    fazendoBackup = uiState.emOperacao("backup_onedrive"),
                    labelConectar = stringResource(R.string.backup_conectar_com_microsoft),
                    descricaoServico = stringResource(R.string.backup_armazene_seu_banco_de_dados_3),
                    agendamentoResumo = agendamentoResumo,
                    onAutenticar = { onAction(BackupAction.AutenticarOneDrive) },
                    onDeslogar = { onAction(BackupAction.DeslogarOneDrive) },
                    onBackupAgora = { onAction(BackupAction.BackupOneDriveAgora) },
                    onToggleAutomatico = { onAction(BackupAction.ToggleBackupOneDrive(it)) },
                )
                if (uiState.isOneDriveAutenticado) {
                    ArquivosNaNuvem(
                        titulo = stringResource(R.string.backup_arquivos_no_onedrive),
                        arquivos = uiState.backupsOneDrive,
                        onRestaurar = { dialogos.backupParaRestaurarOneDrive = it },
                        onExcluir = { dialogos.backupParaExcluirOneDrive = it },
                        onLimparTodos = { dialogos.showConfirmExcluirTudoOneDrive = true },
                    )
                }
            }
        }
    }
}

private fun BackupUiState.emOperacao(operacao: String) = isProcessando && operacaoAtual == operacao

/** Lista dos arquivos no provedor, cada um com menu ⋮; some quando não há arquivos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArquivosNaNuvem(
    titulo: String,
    arquivos: List<CloudFile>,
    onRestaurar: (CloudFile) -> Unit,
    onExcluir: (CloudFile) -> Unit,
    onLimparTodos: () -> Unit,
) {
    if (arquivos.isEmpty()) return
    DivisorBackup()
    // FlowRow: com fonte grande o botão desce para a linha de baixo em vez de espremer o título.
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
        BotaoPerigo(texto = stringResource(R.string.backup_limpar_todos), onClick = onLimparTodos)
    }
    arquivos.take(ARQUIVOS_VISIVEIS).forEachIndexed { indice, arquivo ->
        // A chave prende o menu ⋮ ao arquivo: se a lista atualizar, ele não passa a agir sobre outro.
        key(arquivo) {
            if (indice > 0) DivisorBackup()
            val data = formatarInstanteBackup(arquivo.modifiedTime)
            LinhaBackupComMenu(
                titulo = data,
                detalhes = listOf(arquivo.size.formatarTamanho()),
                nomeDoMenu = stringResource(R.string.backup_backup_de, data),
            ) { fechar ->
                ItemMenuAcao(stringResource(R.string.backup_restaurar), IconesApp.Restaurar) { fechar(); onRestaurar(arquivo) }
                ItemMenuAcao(stringResource(R.string.backup_excluir), IconesApp.Lixeira, erro = true) { fechar(); onExcluir(arquivo) }
            }
        }
    }
}
