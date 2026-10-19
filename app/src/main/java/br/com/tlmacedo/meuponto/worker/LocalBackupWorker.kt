package br.com.tlmacedo.meuponto.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.usecase.backup.TipoBackupDestino
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificacaoBackup
import br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarAtividadeDesdeUltimoBackupUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

/**
 * Worker para realizar backup local do banco de dados automaticamente.
 *
 * @author Thiago
 * @since 14.2.0
 */
@HiltWorker
class LocalBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val backupRepository: BackupRepository,
    private val verificarAtividadeDesdeUltimoBackupUseCase: VerificarAtividadeDesdeUltimoBackupUseCase
) : CoroutineWorker(context, params) {

    companion object {
        const val WORK_NAME = "local_backup_worker"
    }

    override suspend fun doWork(): Result {
        return try {
            Timber.tag("MeuPontoBackup").i(
                "worker_backup_local_inicio tentativa=%d",
                runAttemptCount
            )

            val verificacao = try {
                verificarAtividadeDesdeUltimoBackupUseCase.verificar(TipoBackupDestino.LOCAL)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("MeuPontoBackup").w(
                    e,
                    "worker_backup_local_verificacao_atividade_falhou_prosseguindo motivo=%s",
                    e.message
                )
                VerificacaoBackup(houveAlteracao = true, impressaoDigital = null)
            }

            if (!verificacao.houveAlteracao) {
                Timber.tag("MeuPontoBackup").i("worker_backup_local_pulado_sem_atividade")
                verificarAtividadeDesdeUltimoBackupUseCase.registrarSemAlteracao(TipoBackupDestino.LOCAL)
                return Result.success()
            }

            val res = backupRepository.realizarBackupLocal()

            if (res.isSuccess) {
                Timber.tag("MeuPontoBackup").i("worker_backup_local_concluido")
                verificarAtividadeDesdeUltimoBackupUseCase.registrarSucesso(TipoBackupDestino.LOCAL, verificacao)
                Result.success()
            } else {
                Timber.tag("MeuPontoBackup").w(
                    "worker_backup_local_falha tentativa=%d retry=%s motivo=%s",
                    runAttemptCount,
                    runAttemptCount < 3,
                    res.exceptionOrNull()?.message
                )
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("MeuPontoBackup").e(e, "worker_backup_local_excecao motivo=%s", e.message)
            Result.failure()
        }
    }
}
