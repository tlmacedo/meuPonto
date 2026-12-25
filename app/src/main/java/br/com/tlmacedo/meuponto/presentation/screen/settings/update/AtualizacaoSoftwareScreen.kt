package br.com.tlmacedo.meuponto.presentation.screen.settings.update

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.Text
import br.com.tlmacedo.meuponto.BuildConfig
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
            title = { Text("Aplicativo atualizado") },
            text = { Text("Você já está usando a versão mais recente.\n\n$mensagem") },
            confirmButton = {
                BotaoPrincipal(texto = "Continuar", onClick = viewModel::limparResultadoBuscaManual)
            }
        )
    }

    manualUpdateCheck.errorMessage?.let { mensagem ->
        ThemedAlertDialog(
            onDismissRequest = viewModel::limparResultadoBuscaManual,
            title = { Text("Não foi possível verificar agora") },
            text = { Text("$mensagem\n\nVocê pode tentar novamente ou abrir a Play Store para conferir manualmente.") },
            confirmButton = {
                if (manualUpdateCheck.canOpenPlayStore) {
                    BotaoPrincipal(texto = "Abrir Play Store", onClick = {
                        abrirPlayStore(context)
                        viewModel.limparResultadoBuscaManual()
                    })
                } else {
                    BotaoPrincipal(texto = "Tentar depois", onClick = viewModel::limparResultadoBuscaManual)
                }
            },
            dismissButton = {
                if (manualUpdateCheck.canOpenPlayStore) {
                    BotaoTexto(texto = "Fechar", onClick = viewModel::limparResultadoBuscaManual)
                }
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = rememberEmpregoAtivoBarra().logo,
                title = "Atualização de software",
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
