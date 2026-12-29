package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.ResultadoReversao
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Reverte um movimento de conciliação: cria o ajuste inverso (se o movimento tinha ajuste) e carimba
 * `revertidoEm`. Nada é apagado e o histórico permanece.
 *
 * Desenho: este caso de uso só decide COMO é o inverso ([montarInverso]); quem lê o movimento e o ajuste
 * original é o repositório, dentro da mesma transação que grava o inverso e carimba a reversão. Assim uma
 * reversão concorrente ou repetida nunca grava dois inversos e o valor do inverso vem do ajuste
 * realmente gravado. A chave do movimento revertido é renomeada (`<chave>#rev<id>`), liberando a decisão
 * para ser reaplicada.
 *
 * Resultados (`success` carrega o [ResultadoReversao]; falha só para movimento inexistente e erros):
 * - revertido agora, com ou sem ajuste inverso (ajuste original ausente: carimba sem inverso, com log
 *   esperado x recebido, para não travar a reversão para sempre);
 * - "já revertido" (reversão repetida ou corrida): sucesso EXPLÍCITO, sem novo ajuste e sem log de gravação.
 * Movimento criado por versão futura do app falha com mensagem específica.
 */
class ReverterConciliacaoUseCase @Inject constructor(
    private val repository: ConciliacaoRepository
) {
    suspend operator fun invoke(movimentoId: Long, justificativa: String): Result<ResultadoReversao> = try {
        if (justificativa.isBlank()) {
            Result.failure(FalhaDominio(TextoConciliacao.REVERSAO_SEM_JUSTIFICATIVA.texto()))
        } else {
            // O resultado é devolvido ao chamador: a tela precisa distinguir reverteu, reverteu sem ajuste e já revertido.
            when (val r = repository.reverterMovimento(movimentoId, LocalDateTime.now()) { montarInverso(it, justificativa) }) {
                ResultadoReversao.REVERTIDO -> {
                    Timber.i("evento=conciliacao_revertida movimento=%d esperado=reverter recebido=gravou_inverso", movimentoId)
                    Result.success(r)
                }
                ResultadoReversao.REVERTIDO_SEM_AJUSTE -> {
                    Timber.i("evento=conciliacao_revertida movimento=%d esperado=reverter recebido=sem_inverso", movimentoId)
                    Result.success(r)
                }
                ResultadoReversao.JA_REVERTIDO -> {
                    Timber.i("evento=conciliacao_ja_revertida movimento=%d esperado=nao_revertido recebido=revertido", movimentoId)
                    Result.success(r)
                }
                ResultadoReversao.NAO_ENCONTRADO ->
                    Result.failure(FalhaDominio(TextoConciliacao.MOVIMENTO_NAO_ENCONTRADO.texto()))
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: MovimentoConciliacaoDesconhecidoException) {
        Timber.w("evento=conciliacao_reversao_recusada movimento=%d esperado=enum_conhecido recebido=desconhecido", movimentoId)
        Result.failure(e.comoFalhaDeReversao())
    } catch (e: Exception) {
        Timber.e(e, "evento=conciliacao_reverter_falha movimento=%d", movimentoId)
        Result.failure(FalhaDominio(TextoConciliacao.REVERSAO_FALHOU.texto(), e))
    }

    /** Ajuste inverso: mesmo emprego e data do original, minutos com sinal trocado. */
    private fun montarInverso(original: AjusteSaldo, justificativa: String) = AjusteSaldo(
        empregoId = original.empregoId, data = original.data, minutos = -original.minutos,
        tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE,
        justificativa = "Reversão de conciliação: $justificativa"
    )
}
