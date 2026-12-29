package br.com.tlmacedo.meuponto.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.auth.TextoAuth
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber
import androidx.work.ListenableWorker.Result as WorkResult

/**
 * Troca o código OAuth pelo token de acesso rodando como serviço em primeiro plano.
 *
 * Sem isso, essa troca acontecia direto na ViewModel (escopo da Activity) — e o Android
 * pode congelar ou até matar o processo do app assim que ele perde o foco (voltando do
 * Custom Tabs do navegador, tela apagando, trocando de app), interrompendo a troca do
 * código no meio e deixando o login "travado" sem erro nenhum. Rodar via WorkManager com
 * setForeground() dá ao sistema um motivo explícito para não congelar/matar o processo
 * enquanto a requisição está em andamento — o mesmo mecanismo já usado pelos workers de
 * upload de backup.
 */
@HiltWorker
class OAuthTokenExchangeWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val textos: ResolvedorTextos,
    private val dropboxBackupRepository: DropboxBackupRepository,
    private val googleDriveBackupRepository: GoogleDriveBackupRepository,
    private val oneDriveBackupRepository: OneDriveBackupRepository,
    private val sistemaNotificacaoService: SistemaNotificacaoService
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): WorkResult {
        val provider = inputData.getString(KEY_PROVIDER)
        val code = inputData.getString(KEY_CODE)
        val codeVerifier = inputData.getString(KEY_CODE_VERIFIER).orEmpty()

        if (provider == null || code.isNullOrBlank()) {
            return WorkResult.failure(workDataOf(KEY_ERRO to textos.de(TextoAuth.CODIGO_OAUTH_AUSENTE.texto())))
        }

        runCatching { setForeground(criarForegroundInfo(provider)) }
            .onFailure {
                Timber.tag(LOG_TAG_BACKUP_NUVEM).w(
                    it,
                    "evento=backup_nuvem_oauth_worker_foreground_falha provider=%s",
                    provider
                )
            }

        val resultado = when (provider) {
            "DROPBOX" -> dropboxBackupRepository.trocarCodigoPorToken(code, codeVerifier)
            "GOOGLE_DRIVE" -> googleDriveBackupRepository.trocarCodigoPorToken(code, codeVerifier)
            "ONEDRIVE" -> oneDriveBackupRepository.trocarCodigoPorToken(code, codeVerifier)
            else -> TextoAuth.PROVEDOR_OAUTH_DESCONHECIDO.texto(provider).comoFalha<Unit>()
        }

        return resultado.fold(
            onSuccess = { WorkResult.success() },
            onFailure = { e ->
                Timber.tag(LOG_TAG_BACKUP_NUVEM).e(
                    e,
                    "evento=backup_nuvem_oauth_worker_falha provider=%s motivo=%s",
                    provider,
                    e.message
                )
                WorkResult.failure(workDataOf(KEY_ERRO to textos.mensagem(e, R.string.backup_nuvem_erro_desconhecido)))
            }
        )
    }

    private fun criarForegroundInfo(provider: String): ForegroundInfo {
        val nomeAmigavel = when (provider) {
            "DROPBOX" -> textoTecnico("Dropbox")
            "GOOGLE_DRIVE" -> textoTecnico("Google Drive")
            "ONEDRIVE" -> "OneDrive"
            else -> provider
        }
        val notification = sistemaNotificacaoService
            .criarNotificacaoBackupProgresso(applicationContext.getString(R.string.backup_nuvem_conectando, nomeAmigavel))
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                SistemaNotificacaoService.NOTIFICATION_ID_OAUTH_LOGIN,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(SistemaNotificacaoService.NOTIFICATION_ID_OAUTH_LOGIN, notification)
        }
    }

    companion object {
        const val KEY_PROVIDER = "provider"
        const val KEY_CODE = "code"
        const val KEY_CODE_VERIFIER = "code_verifier"
        const val KEY_ERRO = "erro"

        fun workName(provider: String) = "OAuthTokenExchangeWorker_$provider"
    }
}
