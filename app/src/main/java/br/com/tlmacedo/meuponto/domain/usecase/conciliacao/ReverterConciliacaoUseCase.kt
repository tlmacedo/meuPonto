package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Reverte um movimento de conciliação: cria o ajuste inverso (se o movimento tinha ajuste) e carimba
 * `revertidoEm`. Nada é apagado e o histórico permanece. Reverter de novo é idempotente (sucesso sem
 * novo ajuste). Atenção: a chave do movimento revertido continua ocupada, então reaplicar a mesma
 * decisão (mesma competência e minutos) no mesmo dia não gera um novo movimento.
 */
class ReverterConciliacaoUseCase @Inject constructor(
    private val repository: ConciliacaoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository
) {
    suspend operator fun invoke(movimentoId: Long, justificativa: String): Result<Unit> = try {
        if (justificativa.isBlank()) {
            Result.failure(IllegalArgumentException("Informe a justificativa da reversão."))
        } else {
            val movimento = repository.buscarMovimentoPorId(movimentoId)
            when {
                movimento == null -> Result.failure(IllegalArgumentException("Movimento de conciliação não encontrado."))
                movimento.revertidoEm != null -> {
                    Timber.i("evento=conciliacao_ja_revertida movimento=%d esperado=nao_revertido recebido=revertido", movimentoId)
                    Result.success(Unit)
                }
                else -> {
                    val original = movimento.ajusteSaldoId?.let { ajusteSaldoRepository.buscarPorId(it) }
                    if (movimento.ajusteSaldoId != null && original == null) {
                        Result.failure(IllegalStateException("O ajuste de saldo deste movimento não foi encontrado."))
                    } else {
                        val inverso = original?.let {
                            AjusteSaldo(
                                empregoId = it.empregoId, data = it.data, minutos = -it.minutos,
                                tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE,
                                justificativa = "Reversão de conciliação: $justificativa"
                            )
                        }
                        val feito = repository.reverterMovimento(movimentoId, LocalDateTime.now(), inverso)
                        Timber.i(
                            "evento=conciliacao_revertida movimento=%d esperado(ajuste)=%s recebido(gravou)=%s",
                            movimentoId, inverso?.minutos, feito
                        )
                        Result.success(Unit)
                    }
                }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, "evento=conciliacao_reverter_falha movimento=%d", movimentoId)
        Result.failure(Exception("Não foi possível reverter a conciliação.", e))
    }
}
