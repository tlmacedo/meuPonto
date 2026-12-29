// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ferias/documentos/DocumentosFeriasUseCases.kt
package br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ferias.TextoFerias
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import br.com.tlmacedo.meuponto.util.foto.ResultadoArmazenamento
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import timber.log.Timber
import javax.inject.Inject

/** Resultado de adicionar um documento à férias. */
sealed interface ResultadoDocumento {
    data class Sucesso(val documento: DocumentoFerias) : ResultadoDocumento
    data class Recusado(val texto: TextoDominio) : ResultadoDocumento
    data class Erro(val texto: TextoDominio) : ResultadoDocumento

    // Transitórios (C-88): o armazenamento ainda devolve a frase pronta; repassada como veio. Somem quando
    // `ResultadoArmazenamento` devolver `TextoDominio` (PR 23) e estes casos virarem [Recusado] e [Erro].
    data class RecusadoPeloArmazenamento(val mensagem: String) : ResultadoDocumento
    data class ErroDoArmazenamento(val mensagem: String) : ResultadoDocumento
}

/** Resultado de excluir um documento da férias. */
sealed interface ResultadoExcluirDocumento {
    data object Sucesso : ResultadoExcluirDocumento
    data class Erro(val texto: TextoDominio) : ResultadoExcluirDocumento
}

/** Importa um arquivo (imagem ou PDF) como documento de uma férias. */
class AdicionarDocumentoFeriasUseCase @Inject constructor(
    private val ausenciaRepository: AusenciaRepository,
    private val documentoRepository: DocumentoFeriasRepository,
    private val storage: DocumentoFeriasStorage
) {
    suspend operator fun invoke(
        ausenciaId: Long,
        tipo: TipoDocumentoFerias,
        nome: String?,
        uri: Uri
    ): ResultadoDocumento {
        val ausencia = try {
            ausenciaRepository.buscarPorId(ausenciaId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Falha ao buscar a férias para anexar documento")
            return ResultadoDocumento.Erro(TextoFerias.DOCUMENTO_SALVAR_FALHOU.texto())
        } ?: return ResultadoDocumento.Recusado(TextoFerias.DOCUMENTO_FERIAS_NAO_ENCONTRADA.texto())
        if (ausencia.tipo != TipoAusencia.Ferias) {
            return ResultadoDocumento.Recusado(TextoFerias.DOCUMENTO_SO_FERIAS.texto())
        }

        val salvo = when (val r = storage.salvar(uri, ausencia.empregoId, ausenciaId)) {
            is ResultadoArmazenamento.Recusado -> return ResultadoDocumento.RecusadoPeloArmazenamento(r.mensagem)
            is ResultadoArmazenamento.Erro -> return ResultadoDocumento.ErroDoArmazenamento(r.mensagem)
            is ResultadoArmazenamento.Salvo -> r
        }

        val novo = DocumentoFerias(
            ausenciaId = ausenciaId,
            tipo = tipo,
            nome = nome?.trim()?.takeIf { it.isNotEmpty() },
            arquivoPath = salvo.relativePath,
            mimeType = salvo.mimeType,
            tamanhoBytes = salvo.tamanhoBytes,
            hash = salvo.hash
        )
        return try {
            val id = documentoRepository.inserir(novo)
            ResultadoDocumento.Sucesso(novo.copy(id = id))
        } catch (e: CancellationException) {
            runCatching { storage.remover(salvo.relativePath) }
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Falha ao gravar documento das férias")
            // Evita arquivo órfão quando a linha não entrou no banco.
            runCatching { storage.remover(salvo.relativePath) }
            ResultadoDocumento.Erro(TextoFerias.DOCUMENTO_SALVAR_FALHOU.texto())
        }
    }
}

/** Exclui um documento: primeiro a linha, depois o arquivo (falha do arquivo só é registrada). */
class ExcluirDocumentoFeriasUseCase @Inject constructor(
    private val documentoRepository: DocumentoFeriasRepository,
    private val storage: DocumentoFeriasStorage
) {
    suspend operator fun invoke(documentoId: Long): ResultadoExcluirDocumento {
        val documento = try {
            documentoRepository.buscarPorId(documentoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Falha ao buscar documento das férias")
            return ResultadoExcluirDocumento.Erro(TextoFerias.DOCUMENTO_EXCLUIR_FALHOU.texto())
        } ?: return ResultadoExcluirDocumento.Erro(TextoFerias.DOCUMENTO_NAO_ENCONTRADO.texto())

        try {
            documentoRepository.excluir(documentoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Falha ao excluir linha do documento das férias")
            return ResultadoExcluirDocumento.Erro(TextoFerias.DOCUMENTO_EXCLUIR_FALHOU.texto())
        }

        try {
            if (!storage.remover(documento.arquivoPath)) {
                Timber.w("Arquivo do documento das férias não foi apagado")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Falha ao apagar arquivo do documento das férias")
        }
        return ResultadoExcluirDocumento.Sucesso
    }
}

/** Observação dos documentos de uma férias e das contagens por férias. */
class ObterDocumentosFeriasUseCase @Inject constructor(
    private val documentoRepository: DocumentoFeriasRepository
) {
    fun observar(ausenciaId: Long): Flow<List<DocumentoFerias>> =
        documentoRepository.observarPorAusencia(ausenciaId)

    fun observarContagem(ausenciaIds: List<Long>): Flow<Map<Long, Int>> =
        documentoRepository.observarContagemPorAusencia(ausenciaIds)
}

/** Quantos documentos a férias tem (0 quando não há nenhum). */
class ContarDocumentosFeriasUseCase @Inject constructor(
    private val documentoRepository: DocumentoFeriasRepository
) {
    suspend operator fun invoke(ausenciaId: Long): Int =
        documentoRepository.listarPorAusencia(ausenciaId).size
}
