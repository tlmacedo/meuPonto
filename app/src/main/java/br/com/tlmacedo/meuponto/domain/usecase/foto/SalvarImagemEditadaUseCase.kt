// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/SalvarImagemEditadaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.foto

import android.graphics.Bitmap
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.auditoria.AuditoriaEvento
import br.com.tlmacedo.meuponto.domain.model.auditoria.TipoAuditoria
import br.com.tlmacedo.meuponto.domain.model.imagem.ImagemEdicaoResultado
import br.com.tlmacedo.meuponto.domain.model.imagem.ImagemEditAction
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.auditoria.RegistrarAuditoriaUseCase
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

/**
 * Salva uma versão editada da imagem sem sobrescrever a original.
 *
 * Segurança:
 * - a imagem original é preservada;
 * - a versão editada recebe novo arquivo;
 * - o ponto passa a apontar para a versão editada;
 * - a origem da foto vira EDITADA.
 */
class SalvarImagemEditadaUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val registrarAuditoriaUseCase: RegistrarAuditoriaUseCase
) {

    suspend operator fun invoke(
        pontoId: Long,
        originalFile: File,
        editedBitmap: Bitmap,
        acoes: List<ImagemEditAction>
    ): ImagemEdicaoResultado {
        require(originalFile.exists()) {
            "Imagem original não encontrada: ${originalFile.absolutePath}"
        }

        val editedFile = criarArquivoEditado(originalFile)

        FileOutputStream(editedFile).use { output ->
            editedBitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
        }

        pontoRepository.atualizarFotoComprovante(
            pontoId = pontoId,
            fotoPath = editedFile.path,
            fotoOrigem = FotoOrigem.EDITADA
        )

        registrarAuditoriaUseCase(
            AuditoriaEvento(
                tipo = TipoAuditoria.FOTO_EDITADA,
                entidade = "Ponto",
                entidadeId = pontoId,
                descricao = "Imagem de comprovante editada. Original preservada.",
                valorAnterior = originalFile.path,
                valorNovo = editedFile.path
            )
        )

        return ImagemEdicaoResultado(
            originalPath = originalFile.path,
            editedPath = editedFile.path,
            acoes = acoes
        )
    }

    private fun criarArquivoEditado(originalFile: File): File {
        val nomeSemExtensao = originalFile.nameWithoutExtension
        val extensao = originalFile.extension.ifBlank { "jpg" }
        val novoNome = "${nomeSemExtensao}_editado_${System.currentTimeMillis()}.$extensao"

        return File(originalFile.parentFile, novoNome)
    }
}

