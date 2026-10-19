package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.database.dao.AuditLogDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PontoDao
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.ZoneId
import javax.inject.Inject

enum class TipoBackupDestino {
    LOCAL, GOOGLE_DRIVE, DROPBOX, ONE_DRIVE
}

/**
 * Resultado da checagem feita antes de um backup automático.
 *
 * @property houveAlteracao se o backup deve rodar.
 * @property impressaoDigital impressão do conteúdo calculada ANTES do backup (a que
 * deve ser salva se ele der certo, para não perder alteração feita durante o envio);
 * nula quando o cálculo falhou.
 */
data class VerificacaoBackup(
    val houveAlteracao: Boolean,
    val impressaoDigital: String?
)

/**
 * Decide se o backup automático de um destino precisa rodar: só quando o conteúdo
 * que o backup guarda (ver [ImpressaoDigitalDadosBackup]) mudou desde o último
 * backup bem-sucedido DAQUELE destino.
 *
 * Compatibilidade: sem impressão digital salva (primeira checagem após atualizar o
 * app) vale a regra antiga por data — atividade em pontos/auditoria depois do
 * último backup. Falha ao calcular a impressão conta como "houve alteração":
 * na dúvida, protege o dado.
 */
class VerificarAtividadeDesdeUltimoBackupUseCase @Inject constructor(
    private val pontoDao: PontoDao,
    private val auditLogDao: AuditLogDao,
    private val preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore,
    private val impressaoDigital: ImpressaoDigitalDadosBackup
) {

    /** Atalho: apenas se houve alteração (sem guardar a impressão calculada). */
    suspend operator fun invoke(destino: TipoBackupDestino): Boolean =
        verificar(destino).houveAlteracao

    /**
     * @param forcar backup manual/forçado: ignora a checagem (sempre roda), mas
     * ainda calcula a impressão para ser salva se o backup der certo.
     */
    suspend fun verificar(destino: TipoBackupDestino, forcar: Boolean = false): VerificacaoBackup {
        val atual = calcularImpressaoOuNulo()
        if (forcar || atual == null) return VerificacaoBackup(true, atual)

        val salva = preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(destino)
        val houve = if (salva != null) salva != atual else houveAtividadePorData(destino)
        return VerificacaoBackup(houve, atual)
    }

    /** Chamar só quando o backup terminou COM SUCESSO, com a verificação feita antes dele. */
    suspend fun registrarSucesso(destino: TipoBackupDestino, verificacao: VerificacaoBackup) {
        val impressao = verificacao.impressaoDigital ?: return
        try {
            preferenciasGlobaisDataStore.salvarImpressaoDigitalBackup(destino, impressao)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Pior caso: o próximo ciclo refaz o backup. Nunca derruba um backup que deu certo.
            Timber.w(e, "backup_impressao_digital_nao_salva destino=%s", destino)
        }
    }

    /** Chamar quando o backup foi pulado por falta de alteração (evita alerta de backup atrasado). */
    suspend fun registrarSemAlteracao(destino: TipoBackupDestino) {
        try {
            preferenciasGlobaisDataStore.registrarBackupEmDia(destino)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "backup_em_dia_nao_registrado destino=%s", destino)
        }
    }

    private suspend fun calcularImpressaoOuNulo(): String? = try {
        impressaoDigital.calcular()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.w(e, "backup_impressao_digital_falhou_assumindo_alteracao")
        null
    }

    /** Regra antiga: atividade em pontos/auditoria depois do último backup do destino. */
    private suspend fun houveAtividadePorData(destino: TipoBackupDestino): Boolean {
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

        return maxOf(ultimaAtualizacaoPonto, ultimaAtualizacaoAuditoria) > ultimoBackup
    }
}
