package br.com.tlmacedo.meuponto.presentation.screen.settings.update

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.Text
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoTexto
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.startup.AppUpdateViewModel
import br.com.tlmacedo.meuponto.presentation.util.abrirPlayStore

/**
 * Tela de atualização de software.
 *
 * A checagem manual usa o mesmo fluxo global de update:
 * AppUpdateViewModel -> AppUpdateChecker -> Play Store / Remote Config -> AppUpdateDataStore.
 * O visual fica em [AtualizacaoSoftwareConteudo]; aqui só estado, diálogos e navegação.
 */
@Composable
fun AtualizacaoSoftwareScreen(
    onNavigateBack: () -> Unit,
    viewModel: AppUpdateViewModel = hiltViewModel()
) {
    val manualUpdateCheck = viewModel.manualUpdateCheck.collectAsStateWithLifecycle().value
    val persistedInfo     = viewModel.persistedUpdateInfo.collectAsStateWithLifecycle().value
    val context           = LocalContext.current

    // Exibe os dados da sessão atual se disponíveis; caso contrário usa o valor
    // persistido no DataStore — garante que o card "Última verificação" nunca fique
    // vazio após o primeiro check, mesmo após reiniciar o app.
    val displayCheck = if (manualUpdateCheck.checkedAtMillis != null) manualUpdateCheck
                       else persistedInfo

    manualUpdateCheck.noUpdateMessage?.let { mensagem ->
        ThemedAlertDialog(
            onDismissRequest = viewModel::limparResultadoBuscaManual,
            title = { Text(stringResource(R.string.config_aplicativo_atualizado)) },
            text = { Text(stringResource(R.string.config_ja_esta_na_versao_recente, mensagem)) },
            confirmButton = {
                BotaoPrincipal(texto = stringResource(R.string.config_continuar), onClick = viewModel::limparResultadoBuscaManual)
            }
        )
    }

    manualUpdateCheck.errorMessage?.let { mensagem ->
        ThemedAlertDialog(
            onDismissRequest = viewModel::limparResultadoBuscaManual,
            title = { Text(stringResource(R.string.config_nao_foi_possivel_verificar)) },
            text = { Text(stringResource(R.string.config_tentar_novamente_ou_play_store, mensagem)) },
            confirmButton = {
                if (manualUpdateCheck.canOpenPlayStore) {
                    BotaoPrincipal(texto = stringResource(R.string.config_abrir_play_store), onClick = {
                        abrirPlayStore(context)
                        viewModel.limparResultadoBuscaManual()
                    })
                } else {
                    BotaoPrincipal(texto = stringResource(R.string.config_tentar_depois), onClick = viewModel::limparResultadoBuscaManual)
                }
            },
            dismissButton = {
                if (manualUpdateCheck.canOpenPlayStore) {
                    BotaoTexto(texto = stringResource(R.string.config_fechar), onClick = viewModel::limparResultadoBuscaManual)
                }
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = rememberEmpregoAtivoBarra().logo,
                title = stringResource(R.string.config_atualizacao_de_software_2),
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        AtualizacaoSoftwareConteudo(
            versaoInstalada = BuildConfig.VERSION_NAME,
            buildInstalado = BuildConfig.VERSION_CODE,
            verificacao = displayCheck,
            procurando = manualUpdateCheck.isChecking,
            onProcurar = {
                if (!manualUpdateCheck.isChecking) viewModel.buscarAtualizacaoManual()
            },
            onAbrirLoja = { abrirPlayStore(context) },
            modifier = Modifier.padding(padding)
        )
    }
}
