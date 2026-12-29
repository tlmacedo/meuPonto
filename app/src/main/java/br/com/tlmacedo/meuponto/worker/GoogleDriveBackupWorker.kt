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
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.service.SistemaNotificacaoService
import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificacaoBackup
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarAtividadeDesdeUltimoBackupUseCase
import br.com.tlmacedo.meuponto.worker.GoogleDriveBackupWorker.Companion.syncMutex
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

@HiltWorker
class GoogleDriveBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val textos: ResolvedorTextos,
    private val googleDriveBackupRepository: GoogleDriveBackupRepository,
    private val sistemaNotificacaoService: SistemaNotificacaoService,
    private val verificarAtividadeDesdeUltimoBackupUseCase: VerificarAtividadeDesdeUltimoBackupUseCase
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Timber.i(
            "evento=google_drive_backup_worker_inicio tentativa=%d",
            runAttemptCount
        )

        val forcarBackup = inputData.getBoolean(INPUT_FORCAR, false)
        val verificacao = try {
            verificarAtividadeDesdeUltimoBackupUseCase.verificar(TipoBackupDestino.GOOGLE_DRIVE, forcarBackup)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(
                e,
                "evento=google_drive_backup_worker_verificacao_atividade_falhou_prosseguindo motivo=%s",
                e.message
            )
            VerificacaoBackup(houveAlteracao = true, impressaoDigital = null)
        }
        if (!verificacao.houveAlteracao) {
            // Sem alteração desde o último backup deste destino: sai em silêncio
            // (sem foreground, sem notificação) e espera o próximo período.
            Timber.i("evento=google_drive_backup_worker_pulado_sem_atividade")
            verificarAtividadeDesdeUltimoBackupUseCase.registrarSemAlteracao(TipoBackupDestino.GOOGLE_DRIVE)
            return Result.success()
        }

        runCatching { setForeground(criarForegroundInfo()) }
            .onFailure {
                Timber.w(
                    it,
                    "evento=google_drive_backup_worker_foreground_falha tentativa=%d motivo=%s",
                    runAttemptCount,
                    it.message
                )
            }
        return try {
            syncMutex.withLock { executarBackup(verificacao) }
        } catch (e: Exception) {
            Timber.e(
                e,
                "evento=google_drive_backup_worker_falha_critica tentativa=%d motivo=%s",
                runAttemptCount,
                e.message
            )
            if (runAttemptCount >= 2) {
                sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_falha_critica, "Google Drive", textos.deFalha(e)))
            }
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    /**
     * Corpo do backup em si, protegido por [syncMutex]: o botão manual e o agendamento
     * periódico enfileiram GoogleDriveBackupWorker sob nomes diferentes (para o toque
     * manual não ficar bloqueado por um ciclo automático em andamento), e podem rodar
     * ao mesmo tempo. Sem essa trava, duas execuções concorrentes poderiam pesquisar
     * "arquivo não existe" ao mesmo tempo e criar duas cópias do mesmo arquivo no
     * Google Drive (ele permite nomes duplicados na mesma pasta, diferente de um
     * sistema de arquivos comum) — o mutex garante que só uma sequência de
     * sincronização roda por vez.
     */
    private suspend fun executarBackup(verificacao: VerificacaoBackup): Result {
        return try {
            if (!googleDriveBackupRepository.isUsuarioAutenticado()) {
                Timber.w(
                    "evento=google_drive_backup_worker_nao_autenticado tentativa=%d",
                    runAttemptCount
                )
                sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_nao_autenticado, "Google Drive"))
                return Result.failure()
            }

            Timber.i("evento=google_drive_backup_worker_fotos_inicio")
            googleDriveBackupRepository.sincronizarFotos()
            Timber.i("evento=google_drive_backup_worker_fotos_fim")

            Timber.i("evento=google_drive_backup_worker_upload_inicio")
            googleDriveBackupRepository.uploadBackup().fold(
                onSuccess = {
                    Timber.i(
                        "evento=google_drive_backup_worker_sucesso tentativa=%d",
                        runAttemptCount
                    )
                    // Salva a impressão calculada ANTES do backup, só em caso de sucesso.
                    verificarAtividadeDesdeUltimoBackupUseCase.registrarSucesso(TipoBackupDestino.GOOGLE_DRIVE, verificacao)
                    Result.success()
                },
                onFailure = { e ->
                    Timber.e(
                        e,
                        "evento=google_drive_backup_worker_upload_falha tentativa=%d motivo=%s",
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
                        sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_falha, "Google Drive", msg))
                    }
                    if (runAttemptCount < 3) Result.retry() else Result.failure()
                }
            )
        } catch (e: Exception) {
            Timber.e(
                e,
                "evento=google_drive_backup_worker_falha_critica tentativa=%d motivo=%s",
                runAttemptCount,
                e.message
            )
            if (runAttemptCount >= 2) {
                sistemaNotificacaoService.notificarErroBackup(applicationContext.getString(R.string.backup_nuvem_falha_critica, "Google Drive", textos.deFalha(e)))
            }
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private fun criarForegroundInfo(): ForegroundInfo {
        val notification = sistemaNotificacaoService
            .criarNotificacaoBackupProgresso(applicationContext.getString(R.string.backup_nuvem_enviando, "Google Drive"))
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
        const val WORK_NAME = "GoogleDriveBackupWorker"
        const val WORK_NAME_MANUAL = "GoogleDriveBackupWorker_manual"
        const val INPUT_FORCAR = "forcar_backup"
        private val syncMutex = Mutex()
    }
}
