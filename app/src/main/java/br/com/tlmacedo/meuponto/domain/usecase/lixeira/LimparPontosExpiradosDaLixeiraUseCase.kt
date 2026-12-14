// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/lixeira/LimparPontosExpiradosDaLixeiraUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.lixeira

import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoPermanenteUseCase
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** C-68: apaga de vez os pontos (e fotos) com mais de 30 dias na lixeira. */
class LimparPontosExpiradosDaLixeiraUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val excluirDeVez: ExcluirPontoPermanenteUseCase
) {
    /** @return quantos pontos foram apagados. */
    suspend operator fun invoke(agora: Long = System.currentTimeMillis()): Int {
        val limite = agora - TimeUnit.DAYS.toMillis(DIAS_DE_RETENCAO)
        return pontoRepository.listarDeletados()
            .filter { ponto -> ponto.deletedAt?.let { it < limite } == true }
            .count { excluirDeVez(it.id).isSuccess }
    }

    private companion object {
        const val DIAS_DE_RETENCAO = 30L
    }
}
