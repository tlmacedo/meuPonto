// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ajuste/ExcluirAjusteUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import javax.inject.Inject

class ExcluirAjusteUseCase @Inject constructor(
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val verificarAjusteEditavel: VerificarAjusteEditavelUseCase
) {
    companion object {
        const val MENSAGEM_FALHA = "Não foi possível excluir o ajuste. Tente novamente."
    }

    sealed class Resultado {
        object Sucesso : Resultado()
        data class Erro(val mensagem: String) : Resultado()
        data class NaoEncontrado(val ajusteId: Long) : Resultado()
    }

    suspend operator fun invoke(ajusteId: Long): Resultado {
        val ajuste = ajusteSaldoRepository.buscarPorId(ajusteId)
            ?: return Resultado.NaoEncontrado(ajusteId)

        verificarAjusteEditavel.motivoDoBloqueio(ajuste)?.let { return Resultado.Erro(it) }

        return try {
            ajusteSaldoRepository.excluir(ajuste)
            Resultado.Sucesso
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Mensagem fixa: e.message pode trazer detalhe interno (SQL, caminho) que não é para o usuário.
            Timber.e(e, "evento=ajuste_exclusao_falha ajuste=%d", ajusteId)
            Resultado.Erro(MENSAGEM_FALHA)
        }
    }
}
