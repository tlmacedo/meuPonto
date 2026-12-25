package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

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
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.presentation.components.ItemMenuAcao
import br.com.tlmacedo.meuponto.presentation.components.SeletorNeutro
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPerigo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho

private val NOMES_DOS_PROVEDORES = listOf("Google", "Dropbox", "OneDrive")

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
    val conectados = listOf(uiState.isGoogleAutenticado, uiState.isDropboxAutenticado, uiState.isOneDriveAutenticado)
    val agendamentoResumo = "%s às %02d:%02d, %s".format(
        uiState.backupPeriodo.descricao,
        uiState.backupHora,
        uiState.backupMinuto,
        if (uiState.backupApenasWifi) "só no Wi-Fi" else "em qualquer rede",
    )

    Column {
        SeletorNeutro(
            opcoes = NOMES_DOS_PROVEDORES.indices.toList(),
            selecionada = provedorSelecionado,
            rotuloDaOpcao = { NOMES_DOS_PROVEDORES[it] },
            onSelecionar = onSelecionarProvedor,
            marcada = { conectados[it] },
            descricaoDaMarca = "Conectado",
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
                    labelConectar = "Conectar com Google",
                    descricaoServico = "Armazene seu banco de dados de forma privada no seu Google Drive.",
                    agendamentoResumo = agendamentoResumo,
                    onAutenticar = { onAction(BackupAction.AutenticarGoogle) },
                    onDeslogar = { onAction(BackupAction.DeslogarGoogle) },
                    onBackupAgora = { onAction(BackupAction.BackupNuvemAgora) },
                    onToggleAutomatico = { onAction(BackupAction.ToggleBackupNuvem(it)) },
                )
                if (uiState.isGoogleAutenticado) {
                    ArquivosNaNuvem(
                        titulo = "Arquivos no Drive",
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
                    labelConectar = "Conectar com Dropbox",
                    descricaoServico = "Armazene seu banco de dados e fotos na sua conta Dropbox.",
                    agendamentoResumo = agendamentoResumo,
                    onAutenticar = { onAction(BackupAction.AutenticarDropbox) },
                    onDeslogar = { onAction(BackupAction.DeslogarDropbox) },
                    onBackupAgora = { onAction(BackupAction.BackupDropboxAgora) },
                    onToggleAutomatico = { onAction(BackupAction.ToggleBackupDropbox(it)) },
                )
                if (uiState.isDropboxAutenticado) {
                    ArquivosNaNuvem(
                        titulo = "Arquivos no Dropbox",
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
                    labelConectar = "Conectar com Microsoft",
                    descricaoServico = "Armazene seu banco de dados e fotos no OneDrive.",
                    agendamentoResumo = agendamentoResumo,
                    onAutenticar = { onAction(BackupAction.AutenticarOneDrive) },
                    onDeslogar = { onAction(BackupAction.DeslogarOneDrive) },
                    onBackupAgora = { onAction(BackupAction.BackupOneDriveAgora) },
                    onToggleAutomatico = { onAction(BackupAction.ToggleBackupOneDrive(it)) },
                )
                if (uiState.isOneDriveAutenticado) {
                    ArquivosNaNuvem(
                        titulo = "Arquivos no OneDrive",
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
        BotaoPerigo(texto = "Limpar todos", onClick = onLimparTodos)
    }
    arquivos.take(ARQUIVOS_VISIVEIS).forEachIndexed { indice, arquivo ->
        // A chave prende o menu ⋮ ao arquivo: se a lista atualizar, ele não passa a agir sobre outro.
        key(arquivo) {
            if (indice > 0) DivisorBackup()
            val data = formatarInstanteBackup(arquivo.modifiedTime)
            LinhaBackupComMenu(
                titulo = data,
                detalhes = listOf(arquivo.size.formatarTamanho()),
                nomeDoMenu = "backup de $data",
            ) { fechar ->
                ItemMenuAcao("Restaurar", IconesApp.Restaurar) { fechar(); onRestaurar(arquivo) }
                ItemMenuAcao("Excluir", IconesApp.Lixeira, erro = true) { fechar(); onExcluir(arquivo) }
            }
        }
    }
}
