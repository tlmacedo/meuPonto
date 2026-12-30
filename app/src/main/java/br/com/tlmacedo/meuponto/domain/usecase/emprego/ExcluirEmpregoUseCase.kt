// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/emprego/ExcluirEmpregoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import javax.inject.Inject

class ExcluirEmpregoUseCase @Inject constructor(
    private val empregoRepository: EmpregoRepository,
    private val pontoRepository: PontoRepository,
    private val preferenciasRepository: br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
) {
    sealed class Resultado {
        object Sucesso : Resultado()
        data class Erro(val texto: TextoDominio) : Resultado()
        data class NaoEncontrado(val empregoId: Long) : Resultado()
    }

    suspend operator fun invoke(empregoId: Long): Resultado {
        val emprego = empregoRepository.buscarPorId(empregoId)
            ?: return Resultado.NaoEncontrado(empregoId)

        return try {
            empregoRepository.excluir(emprego)

            // Se era o emprego ativo, troca para outro ou limpa
            val empregoAtivoId = preferenciasRepository.obterEmpregoAtivoId()
            if (empregoAtivoId == empregoId) {
                val outrosAtivos = empregoRepository.buscarAtivos()
                if (outrosAtivos.isNotEmpty()) {
                    preferenciasRepository.definirEmpregoAtivoId(outrosAtivos.first().id)
                } else {
                    preferenciasRepository.limparEmpregoAtivo()
                }
            }

            Resultado.Sucesso
        } catch (e: Exception) {
            Resultado.Erro(TextoEmprego.EXCLUIR_FALHOU.texto(e.comoArgumento()))
        }
    }
}
