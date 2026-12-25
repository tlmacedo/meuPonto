package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.screen.settings.design.CartaoNeutroPrivacidade
import br.com.tlmacedo.meuponto.presentation.screen.settings.design.SecaoRecolhivelPrivacidade
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.SettingsSearchTargets
import br.com.tlmacedo.meuponto.presentation.screen.settings.search.searchTargetHighlight
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import br.com.tlmacedo.meuponto.util.formatarTamanho
import kotlinx.coroutines.delay

/** Seções recolhíveis do cartão, na ordem em que aparecem. */
internal enum class SecaoBackup { NUVEM, AGENDAMENTO, LOCAIS, RESTAURAR, DADOS, MANUTENCAO }

/**
 * Corpo da tela (sem ViewModel): cartão do último backup e um cartão neutro com as seções recolhíveis.
 * Busca de configurações: ao receber [alvoBusca], abre a seção do alvo e rola até ela; o destaque
 * ([alvoDestacado]) fica na seção (exportar destaca o cartão de topo).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BackupCorpo(
    uiState: BackupUiState,
    dialogos: BackupTelaDialogos,
    onAction: (BackupAction) -> Unit,
    onExportar: () -> Unit,
    onRestaurarDeArquivo: () -> Unit,
    onImportarPontoFacil: () -> Unit,
    onEscolherPasta: () -> Unit,
    modifier: Modifier = Modifier,
    alvoBusca: String? = null,
    alvoDestacado: String? = null,
    abertasDeInicio: Set<SecaoBackup> = emptySet(),
) {
    var nuvemAberta by rememberSaveable { mutableStateOf(SecaoBackup.NUVEM in abertasDeInicio) }
    var agendamentoAberto by rememberSaveable { mutableStateOf(SecaoBackup.AGENDAMENTO in abertasDeInicio) }
    var locaisAberta by rememberSaveable { mutableStateOf(SecaoBackup.LOCAIS in abertasDeInicio) }
    var restaurarAberta by rememberSaveable { mutableStateOf(SecaoBackup.RESTAURAR in abertasDeInicio) }
    var dadosAberta by rememberSaveable { mutableStateOf(SecaoBackup.DADOS in abertasDeInicio) }
    var manutencaoAberta by rememberSaveable { mutableStateOf(SecaoBackup.MANUTENCAO in abertasDeInicio) }

    // Fica fora da seção para a escolha não se perder ao recolher; volta ao conectado quando a conexão muda.
    var provedor by remember(
        uiState.isGoogleAutenticado,
        uiState.isDropboxAutenticado,
        uiState.isOneDriveAutenticado,
    ) {
        mutableIntStateOf(
            when {
                uiState.isGoogleAutenticado -> 0
                uiState.isDropboxAutenticado -> 1
                uiState.isOneDriveAutenticado -> 2
                else -> 0
            }
        )
    }

    val rolagens = remember { mutableMapOf<String, BringIntoViewRequester>() }
    val corDoDestaque = MaterialTheme.colorScheme.primary
    fun alvo(nome: String): Modifier = Modifier
        .bringIntoViewRequester(rolagens.getOrPut(nome) { BringIntoViewRequester() })
        .searchTargetHighlight(alvoDestacado == nome, corDoDestaque)

    LaunchedEffect(alvoBusca) {
        when (alvoBusca) {
            SettingsSearchTargets.BACKUP_NUVEM -> nuvemAberta = true
            SettingsSearchTargets.BACKUP_AGENDAMENTO -> agendamentoAberto = true
            SettingsSearchTargets.BACKUP_LOCAL -> locaisAberta = true
            SettingsSearchTargets.BACKUP_MIGRACAO -> restaurarAberta = true
            SettingsSearchTargets.BACKUP_MANUTENCAO -> manutencaoAberta = true
        }
        val rolagem = rolagens[alvoBusca] ?: return@LaunchedEffect
        delay(100) // espera a seção expandir antes de rolar
        rolagem.bringIntoView()
    }

    val adaptive = LocalAdaptiveInfo.current
    Column(
        verticalArrangement = Arrangement.spacedBy(adaptive.cardSpacing),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = adaptive.screenHorizontalPadding, vertical = adaptive.screenVerticalPadding),
    ) {
        CartaoUltimoBackup(
            uiState = uiState,
            onExportar = onExportar,
            modifier = alvo(SettingsSearchTargets.BACKUP_EXPORTAR),
        )
        CartaoNeutroPrivacidade(modifier = Modifier.padding(bottom = 16.dp)) {
            Column {
                SecaoRecolhivelPrivacidade(
                    titulo = stringResource(R.string.backup_secao_nuvem),
                    icone = IconesApp.BackupNuvem,
                    resumo = resumoNuvem(uiState),
                    expandido = nuvemAberta,
                    onAlternar = { nuvemAberta = !nuvemAberta },
                    modifier = alvo(SettingsSearchTargets.BACKUP_NUVEM),
                ) {
                    NuvemConteudo(uiState, provedor, { provedor = it }, dialogos, onAction)
                }
                DivisorBackup()
                SecaoRecolhivelPrivacidade(
                    titulo = stringResource(R.string.backup_agendamento),
                    icone = IconesApp.Historico,
                    resumo = stringResource(R.string.backup_s_as_02d_02d).format(
                        uiState.backupPeriodo.descricao, uiState.backupHora, uiState.backupMinuto
                    ),
                    expandido = agendamentoAberto,
                    onAlternar = { agendamentoAberto = !agendamentoAberto },
                    modifier = alvo(SettingsSearchTargets.BACKUP_AGENDAMENTO),
                ) {
                    AgendamentoConteudo(uiState, onAction)
                }
                DivisorBackup()
                SecaoRecolhivelPrivacidade(
                    titulo = stringResource(R.string.backup_neste_aparelho),
                    icone = IconesApp.Dados,
                    resumo = resumoLocais(uiState),
                    expandido = locaisAberta,
                    onAlternar = { locaisAberta = !locaisAberta },
                    modifier = alvo(SettingsSearchTargets.BACKUP_LOCAL),
                ) {
                    BackupsLocaisConteudo(uiState, dialogos, onEscolherPasta)
                }
                DivisorBackup()
                SecaoRecolhivelPrivacidade(
                    titulo = stringResource(R.string.backup_restaurar_ou_importar),
                    icone = IconesApp.ImportarArquivo,
                    resumo = stringResource(R.string.backup_arquivo_zip_ou_ponto_facil),
                    expandido = restaurarAberta,
                    onAlternar = { restaurarAberta = !restaurarAberta },
                    modifier = alvo(SettingsSearchTargets.BACKUP_MIGRACAO),
                ) {
                    RestaurarImportarConteudo(
                        importando = uiState.isProcessando && uiState.operacaoAtual == "importar",
                        onRestaurarDeArquivo = onRestaurarDeArquivo,
                        onImportarPontoFacil = onImportarPontoFacil,
                    )
                }
                DivisorBackup()
                SecaoRecolhivelPrivacidade(
                    titulo = stringResource(R.string.backup_dados_no_aparelho),
                    icone = IconesApp.Informacao,
                    resumo = if (uiState.isLoading) {
                        stringResource(R.string.backup_carregando)
                    } else {
                        pluralStringResource(R.plurals.backup_empregos, formaPlural(uiState.totalEmpregos), uiState.totalEmpregos) + " · " +
                            pluralStringResource(R.plurals.backup_registros, formaPlural(uiState.totalPontos), uiState.totalPontos)
                    },
                    expandido = dadosAberta,
                    onAlternar = { dadosAberta = !dadosAberta },
                ) {
                    DadosNoAparelhoConteudo(uiState)
                }
                DivisorBackup()
                SecaoRecolhivelPrivacidade(
                    titulo = stringResource(R.string.backup_manutencao),
                    icone = IconesApp.LimparTudo,
                    resumo = stringResource(R.string.backup_limpar_registros_antigos),
                    expandido = manutencaoAberta,
                    onAlternar = { manutencaoAberta = !manutencaoAberta },
                    modifier = alvo(SettingsSearchTargets.BACKUP_MANUTENCAO),
                ) {
                    ManutencaoConteudo(
                        meses = uiState.mesesParaLimpeza,
                        onAlterarMeses = { onAction(BackupAction.AlterarMesesLimpeza(it)) },
                        onLimpar = { dialogos.showConfirmLimpeza = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun resumoNuvem(uiState: BackupUiState): String {
    val conectados = listOfNotNull(
        stringResource(R.string.backup_google_drive).takeIf { uiState.isGoogleAutenticado },
        stringResource(R.string.backup_dropbox).takeIf { uiState.isDropboxAutenticado },
        stringResource(R.string.backup_onedrive).takeIf { uiState.isOneDriveAutenticado },
    )
    return when {
        conectados.size == 1 -> stringResource(R.string.backup_conectado, conectados.first())
        conectados.size > 1 -> stringResource(R.string.backup_conectados, conectados.joinToString())
        uiState.verificandoGoogle || uiState.verificandoDropbox || uiState.verificandoOneDrive ->
            stringResource(R.string.backup_verificando_conexao)

        else -> stringResource(R.string.backup_nenhum_servico_conectado)
    }
}

@Composable
private fun resumoLocais(uiState: BackupUiState): String {
    val backups = uiState.backupsLocais
    if (backups.isEmpty()) return stringResource(R.string.backup_nenhum_backup_encontrado)
    return pluralStringResource(R.plurals.backup_backups, formaPlural(backups.size), backups.size) + " · " + backups.sumOf { it.tamanho }.formatarTamanho()
}
