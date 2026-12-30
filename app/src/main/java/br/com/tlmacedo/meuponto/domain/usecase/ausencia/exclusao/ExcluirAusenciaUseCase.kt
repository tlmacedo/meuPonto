// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/ExcluirAusenciaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import javax.inject.Inject

/**
 * Resultado da exclusão de ausência.
 */
sealed class ResultadoExcluirAusencia {
    data object Sucesso : ResultadoExcluirAusencia()
    /** [texto]: a frase do erro, por chave (C-88); quem mostra resolve no idioma do app. */
    data class Erro(val texto: TextoDominio) : ResultadoExcluirAusencia()
}

/**
 * Caso de uso para excluir uma ausência.
 *
 * Se for uma férias com documentos, as linhas somem por cascata no banco e os arquivos são
 * apagados aqui, depois da exclusão. Falha ao listar ou apagar arquivos nunca impede a exclusão.
 *
 * @author Thiago
 * @since 4.0.0
 */
class ExcluirAusenciaUseCase @Inject constructor(
    private val ausenciaRepository: AusenciaRepository,
    private val documentoFeriasRepository: DocumentoFeriasRepository,
    private val documentoFeriasStorage: DocumentoFeriasStorage
) {

    /**
     * Exclui uma ausência por ID.
     *
     * @param id ID da ausência
     * @return Resultado da operação
     */
    suspend operator fun invoke(id: Long): ResultadoExcluirAusencia {
        if (id <= 0) {
            return ResultadoExcluirAusencia.Erro(TextoAusencia.ID_INVALIDO.texto())
        }

        // Lista antes: depois da exclusão a cascata já levou as linhas.
        val caminhos = try {
            documentoFeriasRepository.listarPorAusencia(id).map { it.arquivoPath }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Falha ao listar documentos da férias antes de excluir")
            emptyList()
        }

        return try {
            ausenciaRepository.excluirPorId(id)
            removerArquivos(caminhos)
            ResultadoExcluirAusencia.Sucesso
        } catch (e: Exception) {
            ResultadoExcluirAusencia.Erro(TextoAusencia.EXCLUIR_FALHOU.texto(e.comoArgumento()))
        }
    }

    /**
     * Exclui uma ausência.
     *
     * @param ausencia Ausência a ser excluída
     * @return Resultado da operação
     */
    suspend operator fun invoke(ausencia: Ausencia): ResultadoExcluirAusencia {
        return invoke(ausencia.id)
    }

    /** Apaga os arquivos dos documentos; qualquer falha é só registrada. */
    private suspend fun removerArquivos(caminhos: List<String>) {
        caminhos.forEach { caminho ->
            try {
                if (!documentoFeriasStorage.remover(caminho)) {
                    Timber.w("Arquivo de documento da férias não apagado")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Falha ao apagar arquivo de documento da férias")
            }
        }
    }
}
