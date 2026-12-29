package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class DiaComHoraExtra(
    val data: LocalDate,
    val saldoMinutos: Int,
    val justificativa: String,
    // Horas reais dos pontos do dia em ordem cronológica (CHM-20261116-866C2756). Mostra ao
    // usuário em que horários ele bateu o ponto, junto da justificativa da hora extra.
    val horarios: List<LocalTime> = emptyList()
)

/**
 * Lista os dias, dentro de um período, em que o saldo do dia atingiu ou
 * ultrapassou o limite de hora extra sem comentário configurado em
 * "Opções de Registro" (ConfiguracaoEmprego.limiteHoraExtraSemComentario).
 */
class ListarDiasComHoraExtraUseCase @Inject constructor(
    private val obterResumoPeriodoCompletoUseCase: ObterResumoPeriodoCompletoUseCase,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val textos: Textos
) {

    companion object {
        private const val SEPARADOR_JUSTIFICATIVAS = " | "
    }

    suspend operator fun invoke(
        empregoId: Long,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): List<DiaComHoraExtra> {
        val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            ?: throw IllegalStateException(textoTecnico("Configuração não encontrada para empregoId=$empregoId."))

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
                    // Ordena por data/hora real (e não por hora): ponto após a meia-noite vem por último.
                    horarios = resumoDia.pontos.sortedBy { it.dataHora }.map { it.hora },
                    justificativa = if (observacoes.isEmpty()) {
                        // Frase fixa no idioma do app; a observação digitada sai como a pessoa escreveu.
                        textos.de(TextoRelatorio.SEM_JUSTIFICATIVA.texto())
                    } else {
                        observacoes.joinToString(separator = SEPARADOR_JUSTIFICATIVAS)
                    }
                )
            }
            .sortedBy { it.data }
    }
}
