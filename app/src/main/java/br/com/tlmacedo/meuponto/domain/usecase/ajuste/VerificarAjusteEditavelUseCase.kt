package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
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
        if (!conciliacaoRepository.existeMovimentoAtivoDoAjuste(ajuste.id)) return Result.success(Unit)
        Timber.i("evento=ajuste_conciliacao_bloqueado ajuste=%d esperado=movimento_revertido recebido=ativo", ajuste.id)
        return Result.failure(IllegalStateException(MENSAGEM_BLOQUEIO))
    }

    companion object {
        const val MENSAGEM_BLOQUEIO =
            "Este ajuste vem de uma conciliação de excedente. Reverta a conciliação para desfazê-lo."
    }
}
