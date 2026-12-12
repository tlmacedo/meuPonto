package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.saldo.CalcularSaldoPeriodoUseCase
import java.time.LocalDate
import javax.inject.Inject

/** Números do app para um dia: o que entrou no saldo e o que ficou retido aguardando conciliação. */
data class ResumoConciliacaoDia(val saldoDiaMinutos: Int, val retidoMinutos: Int)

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
     * Saldo atual do banco de horas, em minutos, do ciclo ATUAL. Para um dia de ciclo passado o
     * "antes → depois" da prévia é apenas aproximado: o ajuste vai para o ciclo do dia, não para este.
     */
    suspend fun bancoAtualMinutos(empregoId: Long): Int
}

/**
 * Implementação de produção: o resumo vem de [ObterResumoDiaCompletoUseCase] (saldoDiaMinutos e
 * retidoMinutos) e o banco de [CalcularSaldoPeriodoUseCase.calcularSaldoCicloBancoAtual] (ciclo atual,
 * já somados os ajustes; vazio se o emprego não usa banco de horas).
 */
class ContextoConciliacaoProviderImpl @Inject constructor(
    private val obterResumoDiaCompleto: ObterResumoDiaCompletoUseCase,
    private val calcularSaldoPeriodo: CalcularSaldoPeriodoUseCase
) : ContextoConciliacaoProvider {

    override suspend fun resumoDoDia(empregoId: Long, data: LocalDate): ResumoConciliacaoDia {
        val resumo = obterResumoDiaCompleto(empregoId, data)
        return ResumoConciliacaoDia(resumo.saldoDiaMinutos, resumo.retidoMinutos)
    }

    override suspend fun bancoAtualMinutos(empregoId: Long): Int =
        calcularSaldoPeriodo.calcularSaldoCicloBancoAtual(empregoId).saldoTotalMinutos.toInt()
}
