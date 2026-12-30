// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/RestaurarPontoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoFalha
import br.com.tlmacedo.meuponto.domain.texto.paraLog
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.util.foto.ImageTrashManager
import br.com.tlmacedo.meuponto.util.foto.RestoreResult
import com.google.gson.Gson
import timber.log.Timber
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.sync.withLock

/**
 * C-65: o ponto ficaria a menos de 5 minutos de outro e por isso continua na lixeira.
 *
 * Continua um tipo próprio porque a Lixeira e a restauração em lote a reconhecem por `is`. A frase para a
 * pessoa é [texto] (C-88); a mensagem da exceção é só para log.
 */
class RestauracaoEmConflito private constructor(
    val conflito: ConflitoIntervalo,
    val texto: TextoDominio
) : IllegalStateException(texto.paraLog()) {
    constructor(conflito: ConflitoIntervalo) : this(
        conflito,
        TextoPonto.RESTAURACAO_EM_CONFLITO.texto(
            conflito.ponto.dataHora.format(DateTimeFormatter.ofPattern("HH:mm")),
            IntervaloMinimoPontosRegra.MINUTOS_MINIMOS
        )
    )
}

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
    private val gson: Gson,
    private val recalcularPontosDiaUseCase: RecalcularPontosDiaUseCase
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
                ?: return TextoPonto.NAO_ENCONTRADO.texto(pontoId).comoFalha()

            if (!ponto.isDeleted) {
                return TextoPonto.NAO_ESTA_NA_LIXEIRA.texto().comoFalha()
            }

            // Antes de tirar a foto da lixeira: se houver conflito, nada muda.
            IntervaloMinimoPontosRegra.buscarConflito(
                pontoRepository, ponto.empregoId, ponto.dataHora, ponto.id
            )?.let { return Result.failure(RestauracaoEmConflito(it)) }

            // O ponto guarda o caminho original; na lixeira o arquivo é o desse caminho e desse id.
            // Se ele existe e não volta, o ponto fica na lixeira junto com a foto.
            var fotoDevolvida: String? = null
            ponto.fotoComprovantePath?.let { caminho ->
                val naLixeira = imageTrashManager.listTrashItems()
                    .firstOrNull { it.pontoId == ponto.id && it.originalPath == caminho }
                    ?: return@let
                val resultado = imageTrashManager.restoreFromTrash(naLixeira.trashFileName)
                if (resultado !is RestoreResult.Success) {
                    Timber.w("Foto do ponto ${ponto.id} não voltou da lixeira: $resultado")
                    return TextoPonto.FOTO_NAO_RECUPERADA.texto().comoFalha()
                }
                fotoDevolvida = caminho
            }

            // Restaura o ponto
            val pontoRestaurado = ponto.copy(
                isDeleted = false,
                deletedAt = null,
                atualizadoEm = LocalDateTime.now()
            )

            try {
                pontoRepository.atualizar(pontoRestaurado)
            } catch (e: Exception) {
                // O ponto segue na lixeira: a foto volta para junto dele.
                fotoDevolvida?.let {
                    imageTrashManager.moveToTrash(it, ponto.id, "Restauração não concluída")
                }
                throw e
            }
            val recalculo = recalcularPontosDiaUseCase(empregoId = ponto.empregoId, data = ponto.data)
            Timber.d("Recálculo do dia após restaurar o ponto $pontoId: $recalculo")

            // Falha na auditoria não desfaz nem esconde a restauração já gravada.
            try {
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
            } catch (e: Exception) {
                Timber.e(e, "Ponto $pontoId restaurado sem registro na auditoria")
            }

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
