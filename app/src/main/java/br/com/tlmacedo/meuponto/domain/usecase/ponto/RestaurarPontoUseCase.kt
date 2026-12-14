// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RestaurarPontoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.foto.ImageTrashManager
import br.com.tlmacedo.meuponto.util.foto.RestoreResult
import com.google.gson.Gson
import timber.log.Timber
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.sync.withLock

/** C-65: o ponto ficaria a menos de 5 minutos de outro e por isso continua na lixeira. */
class RestauracaoEmConflito(val conflito: ConflitoIntervalo) : IllegalStateException(
    "Não restaurado: já há um ponto às " +
        "${conflito.ponto.dataHora.format(DateTimeFormatter.ofPattern("HH:mm"))} " +
        "(menos de ${IntervaloMinimoPontosRegra.MINUTOS_MINIMOS} min)."
)

/** Saldo de uma restauração em lote. */
data class ResultadoRestauracao(val restaurados: Int, val emConflito: Int)

/**
 * Use case para restaurar pontos excluídos (soft delete).
 *
 * Restaura o ponto do estado deletado e recupera a foto da lixeira.
 *
 * @author Thiago
 * @since 11.0.0
 */
class RestaurarPontoUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val auditLogRepository: AuditLogRepository,
    private val imageTrashManager: ImageTrashManager,
    private val gson: Gson
) {
    /**
     * Restaura um ponto específico.
     *
     * @param pontoId ID do ponto a ser restaurado
     * @return Result com o ponto restaurado ou erro
     */
    // Conferir e gravar num passo só, na mesma trava do registro de ponto.
    suspend operator fun invoke(pontoId: Long): Result<Ponto> =
        IntervaloMinimoPontosRegra.gravacao.withLock { restaurar(pontoId) }

    private suspend fun restaurar(pontoId: Long): Result<Ponto> {
        return try {
            Timber.d("Restaurando ponto ID: $pontoId")

            // Busca o ponto (incluindo deletados)
            val ponto = pontoRepository.buscarPorIdIncluindoDeletados(pontoId)
                ?: return Result.failure(IllegalArgumentException("Ponto não encontrado: $pontoId"))

            if (!ponto.isDeleted) {
                return Result.failure(IllegalStateException("Ponto não está na lixeira"))
            }

            // Antes de tirar a foto da lixeira: se houver conflito, nada muda.
            IntervaloMinimoPontosRegra.buscarConflito(
                pontoRepository, ponto.empregoId, ponto.dataHora, ponto.id
            )?.let { return Result.failure(RestauracaoEmConflito(it)) }

            // Restaura a foto da lixeira, se existir
            var fotoRestauradaPath: String? = ponto.fotoComprovantePath
            ponto.fotoComprovantePath?.let { fotoPath ->
                when (val resultado = imageTrashManager.restoreFromTrash(fotoPath)) {
                    is RestoreResult.Success -> {
                        Timber.d("Foto restaurada da lixeira: ${resultado.originalPath}")
                        fotoRestauradaPath = resultado.originalPath
                    }

                    is RestoreResult.FileNotFound -> {
                        Timber.w("Foto não encontrada na lixeira")
                        fotoRestauradaPath = null // Foto perdida
                    }

                    is RestoreResult.InvalidMetadata -> {
                        Timber.w("Metadados inválidos para foto")
                        fotoRestauradaPath = null
                    }

                    is RestoreResult.Error -> {
                        Timber.w("Erro ao restaurar foto")
                        // Mantém o path original, pode ser que a foto ainda exista
                    }
                }
            }

            // Restaura o ponto
            val pontoRestaurado = ponto.copy(
                isDeleted = false,
                deletedAt = null,
                fotoComprovantePath = fotoRestauradaPath,
                atualizadoEm = LocalDateTime.now()
            )

            pontoRepository.atualizar(pontoRestaurado)

            // Registra na auditoria
            val auditLog = AuditLog(
                entidade = "pontos",
                entidadeId = pontoId,
                acao = AcaoAuditoria.RESTORE,
                motivo = "Ponto restaurado da lixeira",
                dadosAnteriores = gson.toJson(ponto.toAuditMap()),
                dadosNovos = gson.toJson(pontoRestaurado.toAuditMap()),
                criadoEm = LocalDateTime.now()
            )
            auditLogRepository.inserir(auditLog)

            Timber.i("Ponto restaurado com sucesso: $pontoId")
            Result.success(pontoRestaurado)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao restaurar ponto")
            Result.failure(e)
        }
    }

    /**
     * Restaura múltiplos pontos.
     *
     * @param pontoIds Lista de IDs dos pontos a restaurar
     * @return Result com os restaurados e os que ficaram na lixeira por conflito de horário
     */
    suspend fun restaurarMultiplos(pontoIds: List<Long>): Result<ResultadoRestauracao> {
        return try {
            var restaurados = 0
            var emConflito = 0

            pontoIds.forEach { pontoId ->
                invoke(pontoId)
                    .onSuccess { restaurados++ }
                    .onFailure { if (it is RestauracaoEmConflito) emConflito++ }
            }

            Timber.i("$restaurados pontos restaurados de ${pontoIds.size}")
            Result.success(ResultadoRestauracao(restaurados, emConflito))
        } catch (e: Exception) {
            Timber.e(e, "Erro ao restaurar múltiplos pontos")
            Result.failure(e)
        }
    }
}
