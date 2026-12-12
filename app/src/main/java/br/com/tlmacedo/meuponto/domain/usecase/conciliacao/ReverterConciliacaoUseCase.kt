package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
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
 * novo ajuste). A chave do movimento revertido é renomeada (`<chave>#rev<id>`) na mesma transação, o que
 * libera a decisão para ser reaplicada e preserva a linha de histórico.
 *
 * Robustez: se o ajuste original do movimento já não existe, o movimento é carimbado como revertido SEM
 * criar inverso (não há o que desfazer) e o fato é registrado em log (esperado × recebido). Movimento
 * criado por versão futura do app falha com mensagem específica em vez de "não encontrado".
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
                        // Ajuste original já não existe: não há o que inverter e travar a reversão para sempre
                        // deixaria o movimento ativo consumindo o pendente. Carimba sem criar inverso.
                        Timber.w(
                            "evento=conciliacao_reversao_sem_ajuste movimento=%d esperado=ajuste_%d_existente recebido=ausente",
                            movimentoId, movimento.ajusteSaldoId
                        )
                        repository.reverterMovimento(movimentoId, LocalDateTime.now(), null)
                        Result.success(Unit)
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
    } catch (e: MovimentoConciliacaoDesconhecidoException) {
        Timber.w("evento=conciliacao_reversao_recusada movimento=%d esperado=enum_conhecido recebido=desconhecido", movimentoId)
        Result.failure(MovimentoConciliacaoDesconhecidoException(MovimentoConciliacaoDesconhecidoException.MENSAGEM_REVERSAO))
    } catch (e: Exception) {
        Timber.e(e, "evento=conciliacao_reverter_falha movimento=%d", movimentoId)
        Result.failure(Exception("Não foi possível reverter a conciliação.", e))
    }
}
