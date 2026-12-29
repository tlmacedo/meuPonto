package br.com.tlmacedo.meuponto.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificacaoBackup
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarAtividadeDesdeUltimoBackupUseCase
import br.com.tlmacedo.meuponto.worker.DropboxBackupWorker.Companion.syncMutex
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

@HiltWorker
class DropboxBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val textos: ResolvedorTextos,
    private val dropboxBackupRepository: DropboxBackupRepository,
    private val sistemaNotificacaoService: SistemaNotificacaoService,
    private val verificarAtividadeDesdeUltimoBackupUseCase: VerificarAtividadeDesdeUltimoBackupUseCase
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Timber.i(
            "evento=dropbox_backup_worker_inicio tentativa=%d",
            runAttemptCount
        )

        val forcarBackup = inputData.getBoolean(INPUT_FORCAR, false)
        val verificacao = try {
            verificarAtividadeDesdeUltimoBackupUseCase.verificar(TipoBackupDestino.DROPBOX, forcarBackup)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(
                e,
                "evento=dropbox_backup_worker_verificacao_atividade_falhou_prosseguindo motivo=%s",
                e.message
            )
            VerificacaoBackup(houveAlteracao = true, impressaoDigital = null)
        }
        if (!verificacao.houveAlteracao) {
            // Sem alteração desde o último backup deste destino: sai em silêncio
            // (sem foreground, sem notificação) e espera o próximo período.
            Timber.i("evento=dropbox_backup_worker_pulado_sem_atividade")
            verificarAtividadeDesdeUltimoBackupUseCase.registrarSemAlteracao(TipoBackupDestino.DROPBOX)
            return Result.success()
        }

        runCatching { setForeground(criarForegroundInfo()) }
            .onFailure {
                Timber.w(
                    it,
                    "evento=dropbox_backup_worker_foreground_falha tentativa=%d motivo=%s",
                    runAttemptCount,
                    it.message
                )
            }
        return try {
            syncMutex.withLock { executarBackup(verificacao) }
        } catch (e: Exception) {
            Timber.e(
                e,
                "evento=dropbox_backup_worker_falha_critica tentativa=%d motivo=%s",
                runAttemptCount,
                e.message
            )
            if (runAttemptCount >= 2) {
                sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_falha_critica, "Dropbox", textos.deFalha(e)))
            }
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    /**
     * Corpo do backup em si, protegido por [syncMutex] — mesma razão do
     * GoogleDriveBackupWorker: botão manual e agendamento periódico usam nomes de
     * work diferentes e podem rodar ao mesmo tempo; a trava evita que duas execuções
     * concorrentes disputem a criação/leitura dos mesmos arquivos no Dropbox.
     */
    private suspend fun executarBackup(verificacao: VerificacaoBackup): Result {
        return try {
            if (!dropboxBackupRepository.isUsuarioAutenticado()) {
                Timber.w(
                    "evento=dropbox_backup_worker_nao_autenticado tentativa=%d",
                    runAttemptCount
                )
                sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_nao_autenticado, "Dropbox"))
                return Result.failure()
            }

            Timber.i("evento=dropbox_backup_worker_fotos_inicio")
            dropboxBackupRepository.sincronizarFotos()
            Timber.i("evento=dropbox_backup_worker_fotos_fim")

            Timber.i("evento=dropbox_backup_worker_upload_inicio")
            dropboxBackupRepository.uploadBackup().fold(
                onSuccess = {
                    Timber.i(
                        "evento=dropbox_backup_worker_sucesso tentativa=%d",
                        runAttemptCount
                    )
                    // Salva a impressão calculada ANTES do backup, só em caso de sucesso.
                    verificarAtividadeDesdeUltimoBackupUseCase.registrarSucesso(TipoBackupDestino.DROPBOX, verificacao)
                    Result.success()
                },
                onFailure = { e ->
                    Timber.e(
                        e,
                        "evento=dropbox_backup_worker_upload_falha tentativa=%d motivo=%s",
                        runAttemptCount,
                        e.message
                    )
                    val msg = textos.mensagem(e, R.string.backup_nuvem_erro_desconhecido)
                    // A decisão de não repetir olha o texto técnico da exceção, nunca a frase resolvida: a frase muda
                    // com o idioma e, numa FalhaDominio, não traz o código do erro.
                    val tecnico = e.message.orEmpty()
                    if (tecnico.contains("401") || tecnico.contains("unauthorized", ignoreCase = true)) {
                        return@fold Result.failure()
                    }
                    if (runAttemptCount >= 2) {
                        sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_falha, "Dropbox", msg))
                    }
                    if (runAttemptCount < 3) Result.retry() else Result.failure()
                }
            )
        } catch (e: Exception) {
            Timber.e(
                e,
                "evento=dropbox_backup_worker_falha_critica tentativa=%d motivo=%s",
                runAttemptCount,
                e.message
            )
            if (runAttemptCount >= 2) {
                sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_falha_critica, "Dropbox", textos.deFalha(e)))
            }
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private fun criarForegroundInfo(): ForegroundInfo {
        val notification = sistemaNotificacaoService
            .criarNotificacaoBackupProgresso(applicationContext.getString(R.string.backup_nuvem_enviando, "Dropbox"))
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                SistemaNotificacaoService.NOTIFICATION_ID_BACKUP_PROGRESSO,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(SistemaNotificacaoService.NOTIFICATION_ID_BACKUP_PROGRESSO, notification)
        }
    }

    companion object {
        const val WORK_NAME = "DropboxBackupWorker"
        const val WORK_NAME_MANUAL = "DropboxBackupWorker_manual"
        const val INPUT_FORCAR = "forcar_backup"
        private val syncMutex = Mutex()
    }
}
