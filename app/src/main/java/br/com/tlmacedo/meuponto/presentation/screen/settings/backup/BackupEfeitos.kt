package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.presentation.MainViewModel
import br.com.tlmacedo.meuponto.presentation.components.ads.rememberAdsInterstitialManager
import br.com.tlmacedo.meuponto.presentation.util.reiniciarAplicativoAposRestauracao
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDateTime
import kotlinx.coroutines.flow.collectLatest
import timber.log.Timber

/**
 * Coleta os eventos únicos do [BackupViewModel] (mensagens, SAF, Custom Tabs de OAuth,
 * reinício do app). Os `code_verifier` ficam em `rememberSaveable` na tela; aqui só são
 * gravados por callback.
 */
@Composable
internal fun BackupEventosEffect(
    viewModel: BackupViewModel,
    snackbarHostState: SnackbarHostState,
    exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
    importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    definirCodeVerifierGoogleDrive: (String) -> Unit,
    definirCodeVerifierDropbox: (String) -> Unit,
    definirCodeVerifierOneDrive: (String) -> Unit
) {
    val context = LocalContext.current
    val (interstitialManager, podeExibirInterstitial) = rememberAdsInterstitialManager()
    val interstitialManagerAtual by rememberUpdatedState(interstitialManager)
    val podeExibirAtual by rememberUpdatedState(podeExibirInterstitial)

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is BackupEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                is BackupEvent.ExportacaoConcluida -> {
                    interstitialManagerAtual?.tentarExibir(
                        motivo = "backup_concluido",
                        podeExibirAnuncios = podeExibirAtual
                    )
                    snackbarHostState.showSnackbar(context.getString(R.string.backup_pacote_completo_exportado_com_sucesso))
                }

                is BackupEvent.ImportacaoConcluida -> snackbarHostState.showSnackbar(context.getString(R.string.backup_pacote_completo_importado_com_sucesso))
                is BackupEvent.ReiniciarApp -> {
                    context.reiniciarAplicativoAposRestauracao()
                }

                is BackupEvent.LimpezaConcluida -> snackbarHostState.showSnackbar(context.getString(
                    R.string.backup_registros_removidos_com_sucesso,
                    evento.registrosRemovidos,
                ))
                is BackupEvent.SolicitarDestinoExportacao -> {
                    val fileName =
                        "meuponto_back_${LocalDateTime.now().format(DateFormatters.ARQUIVO)}.zip"
                    exportLauncher.launch(fileName)
                }

                is BackupEvent.SolicitarOrigemImportacao -> importLauncher.launch(
                    arrayOf(
                        "application/zip",
                        "application/octet-stream",
                        "*/*"
                    )
                )

                is BackupEvent.SolicitarAutenticacaoGoogleDrive -> {
                    definirCodeVerifierGoogleDrive(evento.codeVerifier)
                    val intent = CustomTabsIntent.Builder().build()
                    intent.launchUrl(context, Uri.parse(evento.authUrl))
                }

                is BackupEvent.SolicitarAutenticacaoDropbox -> {
                    definirCodeVerifierDropbox(evento.codeVerifier)
                    val intent = CustomTabsIntent.Builder().build()
                    intent.launchUrl(context, Uri.parse(evento.authUrl))
                }

                is BackupEvent.SolicitarAutenticacaoOneDrive -> {
                    definirCodeVerifierOneDrive(evento.codeVerifier)
                    val intent = CustomTabsIntent.Builder().build()
                    intent.launchUrl(context, Uri.parse(evento.authUrl))
                }
            }
        }
    }
}

/**
 * Recebe o redirecionamento OAuth (deep link) e entrega o código ao provedor certo. Os
 * `code_verifier` chegam como lambdas para ler sempre o valor atual (o efeito não reinicia).
 */
@Composable
internal fun BackupOAuthDeepLinkEffect(
    viewModel: BackupViewModel,
    mainViewModel: MainViewModel,
    dropboxCodeVerifier: () -> String,
    oneDriveCodeVerifier: () -> String,
    googleDriveCodeVerifier: () -> String
) {
    LaunchedEffect(mainViewModel) {
        mainViewModel.oauthDeepLink.collectLatest { uri ->
            val code = uri.getQueryParameter("code")
            val erroOAuth = uri.getQueryParameter("error")
            Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                "evento=backup_nuvem_deeplink_recebido host=%s path=%s codePresente=%s erro=%s",
                uri.host, uri.path, (!code.isNullOrBlank()).toString(), erroOAuth
            )
            when {
                uri.host == "dropbox-auth" -> {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_deeplink_match provider=DROPBOX codeVerifierPresente=%s",
                        dropboxCodeVerifier().isNotBlank().toString()
                    )
                    viewModel.onDropboxAuthResult(code, dropboxCodeVerifier())
                }

                uri.host == "onedrive-auth" -> {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_deeplink_match provider=ONEDRIVE codeVerifierPresente=%s",
                        oneDriveCodeVerifier().isNotBlank().toString()
                    )
                    viewModel.onOneDriveAuthResult(code, oneDriveCodeVerifier())
                }

                uri.path == "/oauth2redirect" -> {
                    Timber.tag(LOG_TAG_BACKUP_NUVEM).i(
                        "evento=backup_nuvem_deeplink_match provider=GOOGLE_DRIVE codeVerifierPresente=%s",
                        googleDriveCodeVerifier().isNotBlank().toString()
                    )
                    viewModel.onGoogleDriveAuthResult(code, googleDriveCodeVerifier())
                }

                else -> Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    "evento=backup_nuvem_deeplink_sem_match host=%s path=%s", uri.host, uri.path
                )
            }
        }
    }
}
