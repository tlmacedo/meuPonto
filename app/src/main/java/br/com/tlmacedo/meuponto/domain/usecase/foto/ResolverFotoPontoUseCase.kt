// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/ResolverFotoPontoUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.foto

import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolve o caminho da foto de comprovante de um ponto consultando o banco primeiro
 * e varrendo o filesystem como fallback.
 *
 * Quando um arquivo é encontrado apenas no disco (banco sem path), o banco é
 * atualizado silenciosamente para que cargas futuras não precisem de varredura.
 */
@Singleton
class ResolverFotoPontoUseCase @Inject constructor(
    private val storage: ComprovanteImageStorage,
    private val pontoRepository: PontoRepository
) {
    /**
     * Retorna o caminho relativo da foto do ponto, ou null se não houver imagem.
     *
     * Ordem de resolução:
     * 1. Campo `fotoComprovantePath` no banco — se não nulo e arquivo existir, retorna.
     * 2. Varredura do diretório `emprego_{id}/YYYY/MM/` por `ponto_{id}_*.jpg`.
     * 3. Se encontrado no disco, persiste o path no banco e retorna.
     */
    suspend operator fun invoke(ponto: Ponto): String? {
        val dbPath = ponto.fotoComprovantePath
        if (!dbPath.isNullOrBlank()) {
            if (storage.exists(dbPath)) return dbPath
            // Arquivo removido do disco — limpar path obsoleto do banco
            try {
                pontoRepository.atualizarFotoComprovante(ponto.id, null, FotoOrigem.NENHUMA)
                Timber.d("Path obsoleto limpo para pontoId=${ponto.id}")
            } catch (e: Exception) {
                Timber.e(e, "Falha ao limpar path obsoleto para pontoId=${ponto.id}")
            }
        }

        val fsPath = storage.findImageForPonto(ponto.empregoId, ponto.id, ponto.data)
            ?: return null

        try {
            val origemFinal =
                if (ponto.fotoOrigem != FotoOrigem.NENHUMA) ponto.fotoOrigem else FotoOrigem.CAMERA
            pontoRepository.atualizarFotoComprovante(ponto.id, fsPath, origemFinal)
            Timber.d("Foto reconciliada do filesystem para pontoId=${ponto.id}: $fsPath")
        } catch (e: Exception) {
            Timber.e(e, "Falha ao persistir path da foto reconciliada para pontoId=${ponto.id}")
        }

        return fsPath
    }
}
