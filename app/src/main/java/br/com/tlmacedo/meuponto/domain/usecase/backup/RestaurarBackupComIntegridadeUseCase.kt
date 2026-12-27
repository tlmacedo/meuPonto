package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.util.RestauracaoNuvemException
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import timber.log.Timber
import javax.inject.Inject

/**
 * Caso de uso orquestrador para restauração de backup com validação de integridade.
 *
 * @author Thiago
 * @since 14.2.0
 */
class RestaurarBackupComIntegridadeUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
    private val googleDriveBackupRepository: GoogleDriveBackupRepository,
    private val testarIntegridadeBackupUseCase: TestarIntegridadeBackupUseCase
) {

    sealed class Resultado {
        object Sucesso : Resultado()
        /** [exigeReinicio]: a falha veio com o banco já fechado, e o app só volta a funcionar reiniciando. */
        data class Erro(val mensagem: String, val exigeReinicio: Boolean = false) : Resultado()
    }

    /**
     * Restaura um backup local ou da nuvem garantindo que o arquivo não está corrompido.
     *
     * @param fileId ID do arquivo na nuvem (opcional)
     * @param localFileName Nome do arquivo local (opcional)
     */
    suspend operator fun invoke(
        fileId: String? = null,
        localFileName: String? = null
    ): Resultado {
        return try {
            if (fileId != null) {
                // Restauração da nuvem
                val res = googleDriveBackupRepository.downloadERestaurarBackup(fileId)
                if (res.isSuccess) Resultado.Sucesso else Resultado.Erro(
                    res.exceptionOrNull()?.message ?: "Erro desconhecido",
                    (res.exceptionOrNull() as? RestauracaoNuvemException)?.bancoFechado == true
                )
            } else if (localFileName != null) {
                // Restauração local
                val res = backupRepository.restaurarBackupLocal(localFileName)
                if (res.isSuccess) Resultado.Sucesso else Resultado.Erro(
                    res.exceptionOrNull()?.message ?: "Erro desconhecido"
                )
            } else {
                Resultado.Erro("Nenhum backup especificado")
            }
        } catch (e: Exception) {
            Timber.e(e, "Falha na restauração assistida de backup")
            Resultado.Erro(e.message ?: "Falha crítica na restauração")
        }
    }
}
