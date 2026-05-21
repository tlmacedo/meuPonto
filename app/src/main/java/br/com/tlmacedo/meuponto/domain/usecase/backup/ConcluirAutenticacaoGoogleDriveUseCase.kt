package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.CloudBackupRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ConcluirAutenticacaoGoogleDriveUseCase @Inject constructor(
    private val cloudBackupRepository: CloudBackupRepository,
    private val preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore
) {
    sealed interface Resultado {
        data class Sucesso(val conta: String) : Resultado
        data class Erro(val causa: Throwable) : Resultado
    }

    suspend operator fun invoke(accessToken: String?): Resultado {
        if (accessToken.isNullOrBlank()) {
            return Resultado.Erro(IllegalStateException("Autorização Google sem access token"))
        }

        return runCatching {
            val conta = cloudBackupRepository.obterEmailContaAutenticada(accessToken)
                ?: CONTA_AUTORIZADA_PADRAO
            val prefs = preferenciasGlobaisDataStore.preferenciasGlobais.first()

            preferenciasGlobaisDataStore.salvarBackup(
                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                backupNuvemAtivo = prefs.backupNuvemAtivo,
                contaGoogle = conta
            )

            Resultado.Sucesso(conta)
        }.getOrElse { Resultado.Erro(it) }
    }

    private companion object {
        const val CONTA_AUTORIZADA_PADRAO = "Google Drive autorizado"
    }
}
