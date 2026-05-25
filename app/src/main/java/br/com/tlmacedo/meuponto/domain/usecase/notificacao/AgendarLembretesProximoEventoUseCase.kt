package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

class AgendarLembretesProximoEventoUseCase @Inject constructor(
    private val orquestrarLembretesDia: OrquestrarLembretesDiaUseCase
) {
    suspend operator fun invoke(
        empregoId: Long? = null,
        dataHoraRegistrada: LocalDateTime = LocalDateTime.now()
    ) {
        val data = dataHoraRegistrada.toLocalDate()
        if (data == LocalDate.now()) {
            orquestrarLembretesDia(empregoId = empregoId, data = data)
        }
    }
}
