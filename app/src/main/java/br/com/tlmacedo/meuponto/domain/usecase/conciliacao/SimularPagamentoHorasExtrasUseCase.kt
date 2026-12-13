package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.cargo.ObterSalarioVigenteUseCase
import kotlinx.coroutines.CancellationException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import javax.inject.Inject

/**
 * Resultado da simulação de pagamento de horas extras. É sempre uma ESTIMATIVA ([estimativa]): não
 * substitui o contracheque. Os valores NÃO são arredondados aqui; use [arredondarCentavos] só na
 * apresentação.
 */
data class SimulacaoPagamento(
    val valorExtras: Double,
    val adicionalNoturno: Double,
    val salarioUsado: Double,
    val divisor: Int,
    val adicionalExtrasPercentual: Int,
    val adicionalNoturnoPercentual: Int,
    val estimativa: Boolean = true
) {
    init {
        require(valorExtras >= 0 && adicionalNoturno >= 0) { "Os valores simulados não podem ser negativos." }
        require(salarioUsado > 0) { "O salário usado na simulação deve ser maior que zero." }
        require(divisor > 0) { "O divisor da hora mensal deve ser maior que zero." }
    }

    /** Extras mais adicional noturno (sem arredondar). */
    val total: Double get() = valorExtras + adicionalNoturno

    companion object {
        /** Arredonda a centavos (HALF_UP); só para exibir ou comparar com o contracheque. */
        fun arredondarCentavos(valor: Double): Double =
            BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).toDouble()
    }
}

/** A simulação precisa que o usuário informe o salário (sem cargo/salário na data). A UI mostra o campo. */
class SalarioNecessarioException(mensagem: String) : IllegalStateException(mensagem)

/**
 * Simula quanto as horas extras PAGAS valeriam em folha. Estimativa: não grava nada e não decide nada.
 *
 * Fórmula (sem arredondar internamente):
 * - valorHora = salário ÷ divisor da hora mensal;
 * - valorExtras = valorHora × (1 + adicional de HE ÷ 100) × [minutosExtrasPagos] ÷ 60;
 * - adicionalNoturno = valorHora × (adicional noturno ÷ 100) × [minutosNoturnosConvertidos] ÷ 60
 *   (só o ADICIONAL: a hora base já está em [minutosExtrasPagos], então não é somada de novo).
 *
 * [minutosExtrasPagos] é o TOTAL de minutos de extras pagas (todas as categorias): é a base do valor das
 * extras. [minutosNoturnosConvertidos] são os minutos da parte noturna já convertidos pela hora noturna
 * reduzida, base do adicional noturno.
 *
 * Salário: [salarioInformado], se vier; senão o salário vigente do cargo na [data] (um reajuste
 * retroativo muda só a simulação, nunca dados gravados). Divisor e adicionais vêm da versão de jornada
 * vigente do emprego na data.
 */
class SimularPagamentoHorasExtrasUseCase @Inject constructor(
    private val obterSalarioVigente: ObterSalarioVigenteUseCase,
    private val versaoJornadaRepository: VersaoJornadaRepository
) {
    suspend operator fun invoke(
        empregoId: Long,
        data: LocalDate,
        minutosExtrasPagos: Int,
        minutosNoturnosConvertidos: Int,
        salarioInformado: Double? = null
    ): Result<SimulacaoPagamento> {
        if (minutosExtrasPagos < 0 || minutosNoturnosConvertidos < 0) {
            return Result.failure(IllegalArgumentException("Os minutos da simulação não podem ser negativos."))
        }
        if (salarioInformado != null && (!salarioInformado.isFinite() || salarioInformado <= 0.0)) {
            return Result.failure(IllegalArgumentException("Informe um salário maior que zero para simular."))
        }
        return try {
            val salario = salarioInformado ?: obterSalarioVigente(empregoId, data)
                ?: return Result.failure(
                    SalarioNecessarioException("Informe o salário para simular: não há cargo cadastrado para ${data.dayOfMonth}/${data.monthValue}/${data.year}.")
                )
            if (!salario.isFinite() || salario <= 0.0) {
                return Result.failure(SalarioNecessarioException("Informe o salário para simular: o salário do cargo está zerado."))
            }
            val versao = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)
                ?: return Result.failure(
                    IllegalStateException("Não há versão de jornada vigente nesta data para simular o pagamento.")
                )
            if (versao.divisorHoraMensal <= 0) {
                return Result.failure(IllegalStateException("O divisor da hora mensal da jornada deve ser maior que zero."))
            }
            val valorHora = salario / versao.divisorHoraMensal
            Result.success(
                SimulacaoPagamento(
                    valorExtras = valorHora * (1 + versao.adicionalHoraExtraPercentual / 100.0) * minutosExtrasPagos / 60.0,
                    adicionalNoturno = valorHora * (versao.adicionalNoturnoPercentual / 100.0) * minutosNoturnosConvertidos / 60.0,
                    salarioUsado = salario,
                    divisor = versao.divisorHoraMensal,
                    adicionalExtrasPercentual = versao.adicionalHoraExtraPercentual,
                    adicionalNoturnoPercentual = versao.adicionalNoturnoPercentual
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Não foi possível simular o pagamento.", e))
        }
    }
}
