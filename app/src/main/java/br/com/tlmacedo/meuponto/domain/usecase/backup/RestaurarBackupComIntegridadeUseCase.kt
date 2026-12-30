package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.util.RestauracaoNuvemException
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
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
        data class Erro(val texto: TextoDominio, val exigeReinicio: Boolean = false) : Resultado()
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
                    textoDaFalha(res.exceptionOrNull(), TextoBackupLocal.ERRO_DESCONHECIDO),
                    (res.exceptionOrNull() as? RestauracaoNuvemException)?.bancoFechado == true
                )
            } else if (localFileName != null) {
                // Restauração local
                val res = backupRepository.restaurarBackupLocal(localFileName)
                if (res.isSuccess) Resultado.Sucesso else Resultado.Erro(
                    textoDaFalha(res.exceptionOrNull(), TextoBackupLocal.ERRO_DESCONHECIDO)
                )
            } else {
                Resultado.Erro(TextoBackupLocal.NENHUM_BACKUP_ESPECIFICADO.texto())
            }
        } catch (e: Exception) {
            Timber.e(e, "Falha na restauração assistida de backup")
            Resultado.Erro(textoDaFalha(e, TextoBackupLocal.RESTAURACAO_FALHA_CRITICA))
        }
    }

    /**
     * Mesma frase de antes: a `FalhaDominio` leva a própria frase (a mensagem dela é só a chave técnica, para
     * log); outra exceção mostra a mensagem crua; sem mensagem, a [reserva].
     */
    private fun textoDaFalha(erro: Throwable?, reserva: TextoBackupLocal): TextoDominio = when {
        erro is FalhaDominio -> erro.texto
        else -> erro?.message?.let { TextoBackupLocal.ERRO_COM_MENSAGEM.texto(it) } ?: reserva.texto()
    }
}
