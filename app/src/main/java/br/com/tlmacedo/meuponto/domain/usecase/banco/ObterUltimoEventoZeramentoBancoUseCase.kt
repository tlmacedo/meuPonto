package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.EventoBancoHoras
import br.com.tlmacedo.meuponto.domain.model.TipoEventoBancoHoras
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Busca o último evento de zeramento do banco de horas até uma data.
 *
 * Regra:
 * - o banco é uma timeline;
 * - o último ZERAMENTO_CICLO define de onde o acumulado atual recomeça;
 * - nada anterior é apagado do histórico, apenas deixa de compor o saldo após o reset.
 */
class ObterUltimoEventoZeramentoBancoUseCase @Inject constructor(
    private val eventoBancoHorasRepository: EventoBancoHorasRepository
) {
    suspend operator fun invoke(
        empregoId: Long,
        ateData: LocalDate
    ): EventoBancoHoras? {
        val ateDataHora = ateData.atTime(23, 59, 59)
        return eventoBancoHorasRepository.buscarUltimoEventoDoTipoAteDataHora(
            empregoId = empregoId,
            tipoEvento = TipoEventoBancoHoras.ZERAMENTO_CICLO,
            ateDataHora = ateDataHora
        )
    }

    suspend fun buscarAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ): EventoBancoHoras? {
        return eventoBancoHorasRepository.buscarUltimoEventoDoTipoAteDataHora(
            empregoId = empregoId,
            tipoEvento = TipoEventoBancoHoras.ZERAMENTO_CICLO,
            ateDataHora = ateDataHora
        )
    }
}
