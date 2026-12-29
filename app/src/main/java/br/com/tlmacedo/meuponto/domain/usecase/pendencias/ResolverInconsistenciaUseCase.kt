// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ResolverInconsistenciaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Salva uma justificativa de inconsistência em todos os pontos de um dia.
 *
 * Busca todos os pontos ativos do dia e atualiza o campo
 * [Ponto.justificativaInconsistencia] com o texto fornecido.
 * Quando [justificativa] é null ou em branco, limpa a justificativa existente.
 *
 * Em dia sem nenhum ponto, a justificativa vai para [JustificativaDiaRepository]:
 * texto não vazio (após `trim`) salva (ou substitui) o motivo e devolve `Sucesso(1)`;
 * texto nulo ou em branco desfaz a justificativa e devolve `Sucesso(0)`.
 *
 * @since 14.0.0
 */
class ResolverInconsistenciaUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val justificativaDiaRepository: JustificativaDiaRepository
) {
    sealed class Resultado {
        data class Sucesso(val pontosAtualizados: Int) : Resultado()
        data class Erro(val texto: TextoDominio) : Resultado()
    }

    suspend operator fun invoke(
        empregoId: Long,
        data: LocalDate,
        justificativa: String?
    ): Resultado {
        return try {
            val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)

            val textoJustificativa = justificativa?.trim()?.ifBlank { null }

            if (pontos.isEmpty()) {
                return if (textoJustificativa != null) {
                    justificativaDiaRepository.salvar(empregoId, data, textoJustificativa)
                    Resultado.Sucesso(1)
                } else {
                    justificativaDiaRepository.desfazer(empregoId, data)
                    Resultado.Sucesso(0)
                }
            }

            pontos.forEach { ponto ->
                pontoRepository.atualizar(ponto.copy(justificativaInconsistencia = textoJustificativa))
            }

            Resultado.Sucesso(pontos.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Resultado.Erro(TextoPendencias.JUSTIFICATIVA_NAO_SALVA.texto())
        }
    }
}
