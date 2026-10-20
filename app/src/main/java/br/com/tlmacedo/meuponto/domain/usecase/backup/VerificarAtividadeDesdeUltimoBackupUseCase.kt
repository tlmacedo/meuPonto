package br.com.tlmacedo.meuponto.domain.usecase.backup

import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import kotlinx.coroutines.CancellationException
import timber.log.Timber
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
    val impressaoDigital: String?,
    /** Valor do contador de checkpoints bloqueados quando a verificação começou. */
    val checkpointsOcupadosNoInicio: Long = 0L
)

/**
 * Decide se o backup automático de um destino precisa rodar: só quando o conteúdo
 * que o backup guarda (ver [ImpressaoDigitalDadosBackup]) mudou desde o último
 * backup bem-sucedido DAQUELE destino.
 *
 * Sem impressão salva para o destino (primeira checagem após atualizar o app, login novo,
 * restauração...) sempre há alteração: custa um backup a mais, uma única vez, mas nunca
 * deixa edições fora do backup. Falha ao calcular a impressão também conta como alteração.
 * O destino LOCAL inclui as preferências (DataStore) no cálculo, pois o zip local as guarda.
 */
class VerificarAtividadeDesdeUltimoBackupUseCase @Inject constructor(
    private val preferenciasGlobaisDataStore: PreferenciasGlobaisDataStore,
    private val impressaoDigital: ImpressaoDigitalDadosBackup,
    private val checkpointManager: DatabaseCheckpointManager
) {

    /** Atalho: apenas se houve alteração (sem guardar a impressão calculada). */
    suspend operator fun invoke(destino: TipoBackupDestino): Boolean =
        verificar(destino).houveAlteracao

    /**
     * @param forcar backup manual/forçado: ignora a checagem (sempre roda), mas
     * ainda calcula a impressão para ser salva se o backup der certo.
     */
    suspend fun verificar(destino: TipoBackupDestino, forcar: Boolean = false): VerificacaoBackup {
        // Contador compartilhado entre workers paralelos: captura o valor de agora; só bloqueios
        // posteriores (durante o backup deste destino) impedem salvar a impressão.
        val ocupadosNoInicio = checkpointManager.checkpointsDeBackupOcupados
        val atual = calcularImpressaoOuNulo(destino)
        if (forcar || atual == null) return VerificacaoBackup(true, atual, ocupadosNoInicio)

        val salva = preferenciasGlobaisDataStore.obterImpressaoDigitalBackup(destino)
        return VerificacaoBackup(
            houveAlteracao = salva == null || salva != atual,
            impressaoDigital = atual,
            checkpointsOcupadosNoInicio = ocupadosNoInicio
        )
    }

    /** Chamar só quando o backup terminou COM SUCESSO, com a verificação feita antes dele. */
    suspend fun registrarSucesso(destino: TipoBackupDestino, verificacao: VerificacaoBackup) {
        val impressao = verificacao.impressaoDigital ?: return
        if (checkpointManager.checkpointsDeBackupOcupados > verificacao.checkpointsOcupadosNoInicio) {
            // O checkpoint do WAL ficou bloqueado: o .db copiado pode estar sem as últimas
            // linhas, então o backup não é dado como confirmado (o próximo ciclo refaz).
            Timber.w("backup_impressao_digital_nao_salva_checkpoint_ocupado destino=%s", destino)
            return
        }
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

    private suspend fun calcularImpressaoOuNulo(destino: TipoBackupDestino): String? = try {
        impressaoDigital.calcular(incluirDataStores = destino == TipoBackupDestino.LOCAL)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.w(e, "backup_impressao_digital_falhou_assumindo_alteracao")
        null
    }
}
