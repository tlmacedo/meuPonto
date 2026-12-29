package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import javax.inject.Inject

/**
 * Decide se um ajuste de saldo pode ser editado ou excluído pela tela de ajustes.
 *
 * Ajuste CONCILIACAO_EXCEDENTE referenciado por movimento de conciliação ATIVO (não revertido) é
 * bloqueado: alterá-lo deixaria o movimento apontando para um ajuste inexistente ou com outro valor e a
 * reversão passaria a falhar. O caminho certo é reverter a conciliação. Se o movimento já foi revertido, o
 * ajuste pode ser alterado (o inverso da reversão é outro ajuste, sem movimento).
 */
class VerificarAjusteEditavelUseCase @Inject constructor(
    private val conciliacaoRepository: ConciliacaoRepository
) {
    suspend operator fun invoke(ajuste: AjusteSaldo): Result<Unit> {
        if (ajuste.tipo != TipoAjusteSaldo.CONCILIACAO_EXCEDENTE) return Result.success(Unit)
        val ativo = try {
            conciliacaoRepository.existeMovimentoAtivoDoAjuste(ajuste.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Falha fechada: sem conseguir consultar, NÃO libera a edição (nunca trata erro como "editável").
            Timber.e(e, "evento=ajuste_conciliacao_verificacao_falha ajuste=%d", ajuste.id)
            return Result.failure(FalhaDominio(TextoAjuste.VERIFICACAO_INDISPONIVEL.texto(), e))
        }
        if (!ativo) return Result.success(Unit)
        Timber.i("evento=ajuste_conciliacao_bloqueado ajuste=%d esperado=movimento_revertido recebido=ativo", ajuste.id)
        return Result.failure(FalhaDominio(TextoAjuste.BLOQUEADO_POR_CONCILIACAO.texto()))
    }

    /**
     * Motivo do bloqueio para a UI (a frase é resolvida fora do domínio), ou nulo se pode alterar. Qualquer
     * exceção (inclusive de um colaborador que lance direto) vira bloqueio com
     * [TextoAjuste.VERIFICACAO_INDISPONIVEL] e `Timber.e`: nunca libera a edição nem derruba a tela.
     */
    suspend fun motivoDoBloqueio(ajuste: AjusteSaldo): TextoDominio? = try {
        invoke(ajuste).exceptionOrNull()?.let {
            (it as? FalhaDominio)?.texto ?: TextoAjuste.BLOQUEADO_POR_CONCILIACAO.texto()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, "evento=ajuste_conciliacao_verificacao_falha ajuste=%d", ajuste.id)
        TextoAjuste.VERIFICACAO_INDISPONIVEL.texto()
    }
}
