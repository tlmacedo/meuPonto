package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import java.time.LocalDate
import javax.inject.Inject

/**
 * Números do app para um dia: o que entrou no saldo e o que ficou retido aguardando conciliação.
 *
 * [ajustesManuaisMinutos] é a soma dos ajustes de saldo MANUAIS já lançados no dia (CHM-3F748AF8): se o
 * dono já acertou o dia à mão, aplicar a conciliação duplicaria o crédito; a tela usa isto para avisar.
 */
data class ResumoConciliacaoDia(
    val saldoDiaMinutos: Int,
    val retidoMinutos: Int,
    val ajustesManuaisMinutos: Int = 0
)

/**
 * Abstração fina sobre os cálculos já existentes (resumo do dia e banco de horas).
 *
 * Existe para os casos de uso de conciliação reaproveitarem a regra do motor sem duplicá-la e para
 * os testes poderem trocar os números do dia (por exemplo, simular a edição de um ponto antigo)
 * sem montar pontos, jornada e feriados.
 */
interface ContextoConciliacaoProvider {
    suspend fun resumoDoDia(empregoId: Long, data: LocalDate): ResumoConciliacaoDia

    /**
     * Saldo atual do banco de horas, em minutos: o MESMO número que a Home mostra (último fechamento
     * como base). Para um dia de ciclo passado o "antes → depois" da prévia é apenas aproximado.
     */
    suspend fun bancoAtualMinutos(empregoId: Long): Int
}

/**
 * Implementação de produção: o resumo vem de [ObterResumoDiaCompletoUseCase] (saldoDiaMinutos e
 * retidoMinutos) e o banco de [CalcularBancoHorasUseCase.calcularBancoHistoricoAteData] até hoje, o mesmo
 * cálculo da Home. Antes usava só o saldo do ciclo atual, que divergia da Home (−65h02 × +04h53 no teste
 * no aparelho, 2026-12-12) e enganava o "antes → depois" da prévia.
 */
class ContextoConciliacaoProviderImpl @Inject constructor(
    private val obterResumoDiaCompleto: ObterResumoDiaCompletoUseCase,
    private val calcularBancoHoras: CalcularBancoHorasUseCase,
    private val ajusteSaldoRepository: AjusteSaldoRepository
) : ContextoConciliacaoProvider {

    override suspend fun resumoDoDia(empregoId: Long, data: LocalDate): ResumoConciliacaoDia {
        val resumo = obterResumoDiaCompleto(empregoId, data)
        val manuais = ajusteSaldoRepository.buscarPorData(empregoId, data)
            .filter { it.tipo == TipoAjusteSaldo.MANUAL }
            .sumOf { it.minutos }
        return ResumoConciliacaoDia(resumo.saldoDiaMinutos, resumo.retidoMinutos, manuais)
    }

    override suspend fun bancoAtualMinutos(empregoId: Long): Int =
        calcularBancoHoras.calcularBancoHistoricoAteData(empregoId, LocalDate.now())
}
