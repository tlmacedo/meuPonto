package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.database.dao.AuditLogDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PontoDao
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import javax.inject.Inject

enum class TipoBackupDestino {
    LOCAL, GOOGLE_DRIVE, DROPBOX, ONE_DRIVE
}

/**
 * Verifica se houve atividade relevante (registro de ponto, edição/justificativa,
 * ausência, ajuste de saldo ou fechamento de período) desde o último backup
 * bem-sucedido de um destino específico.
 */
class VerificarAtividadeDesdeUltimoBackupUseCase @Inject constructor(
    private val pontoDao: PontoDao,
    private val auditLogDao: AuditLogDao,
    private val preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore
) {

    suspend operator fun invoke(destino: TipoBackupDestino): Boolean {
        val prefs = preferenciasGlobaisDataStore.preferenciasGlobais.first()
        val ultimoBackup = when (destino) {
            TipoBackupDestino.LOCAL -> prefs.ultimoBackupLocal
            TipoBackupDestino.GOOGLE_DRIVE -> prefs.ultimoBackupNuvem
            TipoBackupDestino.DROPBOX -> prefs.ultimoBackupDropbox
            TipoBackupDestino.ONE_DRIVE -> prefs.ultimoBackupOneDrive
        }

        val ultimaAtualizacaoPonto = pontoDao.buscarUltimaAtualizacao() ?: 0L
        val ultimoLogPonto = auditLogDao.buscarLogMaisRecenteRelevanteParaBackup()
        val ultimaAtualizacaoAuditoria = ultimoLogPonto
            ?.criadoEm
            ?.atZone(ZoneId.systemDefault())
            ?.toInstant()
            ?.toEpochMilli() ?: 0L

        val ultimaAtividade = maxOf(ultimaAtualizacaoPonto, ultimaAtualizacaoAuditoria)
        return ultimaAtividade > ultimoBackup
    }
}
