package br.com.tlmacedo.meuponto.domain.usecase.cargo

import br.com.tlmacedo.meuponto.domain.repository.HistoricoCargoRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/**
 * Responde "qual era o salário bruto do emprego nesta data?".
 *
 * Usa o cargo cujo período contém a data (se houver mais de um, o de início
 * mais recente) e o último ajuste que altera salário até a data; premiações
 * não contam. Devolve nulo quando não há cargo na data — quem chama (ex.:
 * estimativa de férias) deve pedir o salário ao usuário em vez de calcular.
 */
class ObterSalarioVigenteUseCase @Inject constructor(
    private val historicoCargoRepository: HistoricoCargoRepository
) {
    suspend operator fun invoke(empregoId: Long, data: LocalDate): Double? {
        val cargo = historicoCargoRepository.listarPorEmprego(empregoId).first()
            .filter { candidato ->
                val fim = candidato.dataFim
                !candidato.dataInicio.isAfter(data) && (fim == null || !fim.isBefore(data))
            }
            .maxByOrNull { it.dataInicio }
            ?: return null

        val ajustes = historicoCargoRepository.listarAjustes(cargo.id).first()
        return CalculosSalariais.salarioVigente(cargo.salarioInicial, ajustes, data)
    }
}
