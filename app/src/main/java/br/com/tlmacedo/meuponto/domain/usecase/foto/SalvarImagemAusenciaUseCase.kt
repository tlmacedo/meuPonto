// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/foto/SalvarImagemAusenciaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.foto

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.util.foto.AusenciaImageStorage
import javax.inject.Inject

/**
 * Salva a imagem de comprovante de uma ausência via pipeline profissional
 * (resize, compressão JPEG, diretório organizado por emprego/ano/mês).
 *
 * Retorna o caminho relativo salvo ou null em caso de erro.
 */
class SalvarImagemAusenciaUseCase @Inject constructor(
    private val ausenciaImageStorage: AusenciaImageStorage
) {
    suspend operator fun invoke(uri: Uri, ausencia: Ausencia): String? =
        ausenciaImageStorage.saveFromUri(
            uri = uri,
            empregoId = ausencia.empregoId,
            ausenciaId = ausencia.id,
            data = ausencia.dataInicio
        )
}
