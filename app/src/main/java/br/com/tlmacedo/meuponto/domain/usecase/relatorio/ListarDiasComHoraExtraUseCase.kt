package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import java.time.LocalDate
import javax.inject.Inject

data class DiaComHoraExtra(
    val data: LocalDate,
    val saldoMinutos: Int,
    val justificativa: String
)

/**
 * Lista os dias, dentro de um período, em que o saldo do dia atingiu ou
 * ultrapassou o limite de hora extra sem comentário configurado em
 * "Opções de Registro" (ConfiguracaoEmprego.limiteHoraExtraSemComentario).
 */
class ListarDiasComHoraExtraUseCase @Inject constructor(
    private val obterResumoPeriodoCompletoUseCase: ObterResumoPeriodoCompletoUseCase,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository
) {

    companion object {
        private const val SEM_JUSTIFICATIVA = "Sem justificativa"
        private const val SEPARADOR_JUSTIFICATIVAS = " | "
    }

    suspend operator fun invoke(
        empregoId: Long,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): List<DiaComHoraExtra> {
        val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            ?: throw IllegalStateException("Configuração não encontrada para empregoId=$empregoId.")

        val resumoPeriodo = obterResumoPeriodoCompletoUseCase(empregoId, dataInicio, dataFim)

        return resumoPeriodo.resumos
            // Garante que apenas dias com saldo positivo sejam considerados hora extra,
            // evitando que o limite padrão (0) marque dias de saldo zero (folgas, feriados,
            // dias perfeitamente batidos) como falsa hora extra.
            .filter { it.saldoDiaMinutos > 0 && it.saldoDiaMinutos >= configuracao.limiteHoraExtraSemComentario }
            .map { resumoDia ->
                val observacoes = resumoDia.pontos.mapNotNull { ponto ->
                    ponto.observacao?.takeIf { it.isNotBlank() }
                }
                DiaComHoraExtra(
                    data = resumoDia.data,
                    saldoMinutos = resumoDia.saldoDiaMinutos,
                    justificativa = if (observacoes.isEmpty()) {
                        SEM_JUSTIFICATIVA
                    } else {
                        observacoes.joinToString(separator = SEPARADOR_JUSTIFICATIVAS)
                    }
                )
            }
            .sortedBy { it.data }
    }
}
