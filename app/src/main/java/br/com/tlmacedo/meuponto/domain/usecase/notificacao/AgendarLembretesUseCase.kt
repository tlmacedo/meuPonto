package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import javax.inject.Inject

class AgendarLembretesUseCase @Inject constructor(
    private val orquestrarLembretesDia: OrquestrarLembretesDiaUseCase
) {
    suspend operator fun invoke() {
        orquestrarLembretesDia()
    }
}
