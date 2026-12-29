package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.cargo.ObterSalarioVigenteUseCase
import kotlinx.coroutines.CancellationException
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import javax.inject.Inject

/**
 * Resultado da simulação de pagamento de horas extras. É sempre uma ESTIMATIVA ([estimativa]): não
 * substitui o contracheque. Os valores exatos ([valorExtrasExato], [adicionalNoturnoExato]) são
 * [BigDecimal] sem arredondar; [valorExtras] e [adicionalNoturno] são só a versão Double derivada. O
 * arredondamento a centavos (HALF_UP, uma vez só, ao final) fica em [valorExtrasCentavos],
 * [adicionalNoturnoCentavos] e [totalCentavos], usados na apresentação e na comparação com o contracheque.
 */
data class SimulacaoPagamento(
    val valorExtrasExato: BigDecimal,
    val adicionalNoturnoExato: BigDecimal,
    val salarioUsado: Double,
    val divisor: Int,
    val adicionalExtrasPercentual: Int,
    val adicionalNoturnoPercentual: Int,
    val estimativa: Boolean = true
) {
    /** Compatível com a API antiga: valores em Double (convertidos sem perda de representação decimal). */
    constructor(
        valorExtras: Double,
        adicionalNoturno: Double,
        salarioUsado: Double,
        divisor: Int,
        adicionalExtrasPercentual: Int,
        adicionalNoturnoPercentual: Int,
        estimativa: Boolean = true
    ) : this(
        BigDecimal.valueOf(valorExtras), BigDecimal.valueOf(adicionalNoturno), salarioUsado, divisor,
        adicionalExtrasPercentual, adicionalNoturnoPercentual, estimativa
    )

    init {
        require(valorExtrasExato.signum() >= 0 && adicionalNoturnoExato.signum() >= 0) { textoTecnico("Os valores simulados não podem ser negativos.") }
        require(salarioUsado.isFinite() && salarioUsado > 0) { textoTecnico("O salário usado na simulação deve ser maior que zero.") }
        require(divisor > 0) { textoTecnico("O divisor da hora mensal deve ser maior que zero.") }
    }

    /** Valor das extras em Double (derivado do exato; sem arredondar). */
    val valorExtras: Double get() = valorExtrasExato.toDouble()

    /** Adicional noturno em Double (derivado do exato; sem arredondar). */
    val adicionalNoturno: Double get() = adicionalNoturnoExato.toDouble()

    /** Extras mais adicional noturno (Double, sem arredondar). */
    val total: Double get() = (valorExtrasExato + adicionalNoturnoExato).toDouble()

    /** Valor das extras em centavos (HALF_UP). */
    val valorExtrasCentavos: BigDecimal get() = valorExtrasExato.setScale(2, RoundingMode.HALF_UP)

    /** Adicional noturno em centavos (HALF_UP). */
    val adicionalNoturnoCentavos: BigDecimal get() = adicionalNoturnoExato.setScale(2, RoundingMode.HALF_UP)

    /** Total exibido: extras e adicional arredondados separadamente e somados (a tela nunca mostra soma que não fecha). */
    val totalCentavos: BigDecimal get() = valorExtrasCentavos + adicionalNoturnoCentavos

    companion object {
        /** Arredonda a centavos (HALF_UP); só para exibir ou comparar com o contracheque. */
        fun arredondarCentavos(valor: Double): Double =
            BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).toDouble()
    }
}

/**
 * A simulação precisa que o usuário informe o salário (sem cargo/salário na data). Vai como causa da
 * [FalhaDominio] que leva a frase; a UI mostra o campo quando [pedeSalario].
 */
class SalarioNecessarioException : IllegalStateException()

/** A falha da simulação pede que a pessoa informe o salário. */
fun Throwable.pedeSalario(): Boolean = this is SalarioNecessarioException || cause is SalarioNecessarioException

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
 * PREMISSA (estimativa, regra ainda sem decisão do dono, ver C-44): o valor das extras usa os minutos PAGO
 * como estão; o adicional noturno é só o adicional (ex.: 20%) sobre os minutos noturnos convertidos para hora
 * reduzida; a categoria NOTURNA do movimento é tratada como minutos físicos; NÃO soma a hora base da hora
 * noturna reduzida nem reflexos (DSR, férias, 13º). Por isso é estimativa, não o valor do contracheque.
 *
 * Cálculo em [BigDecimal] (um só quociente com [MathContext.DECIMAL128]); o arredondamento a centavos
 * (HALF_UP) acontece só ao final, em [SimulacaoPagamento].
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
            return Result.failure(FalhaDominio(TextoConciliacao.SIMULACAO_MINUTOS_NEGATIVOS.texto()))
        }
        if (salarioInformado != null && (!salarioInformado.isFinite() || salarioInformado <= 0.0)) {
            return Result.failure(FalhaDominio(TextoConciliacao.SIMULACAO_SALARIO_INVALIDO.texto()))
        }
        return try {
            val salario = salarioInformado ?: obterSalarioVigente(empregoId, data)
                ?: return Result.failure(
                    FalhaDominio(
                        TextoConciliacao.SIMULACAO_SEM_CARGO.texto(data.dayOfMonth, data.monthValue, data.year),
                        SalarioNecessarioException()
                    )
                )
            if (!salario.isFinite() || salario <= 0.0) {
                return Result.failure(
                    FalhaDominio(TextoConciliacao.SIMULACAO_SALARIO_ZERADO.texto(), SalarioNecessarioException())
                )
            }
            val versao = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)
                ?: return Result.failure(
                    FalhaDominio(TextoConciliacao.SIMULACAO_SEM_JORNADA.texto())
                )
            if (versao.divisorHoraMensal <= 0) {
                return Result.failure(FalhaDominio(TextoConciliacao.SIMULACAO_DIVISOR_INVALIDO.texto()))
            }
            // Percentual negativo faria o valor sair negativo e estourar o init de SimulacaoPagamento sem explicar o motivo.
            if (versao.adicionalHoraExtraPercentual < 0 || versao.adicionalNoturnoPercentual < 0) {
                return Result.failure(FalhaDominio(TextoConciliacao.SIMULACAO_ADICIONAIS_NEGATIVOS.texto()))
            }
            val salarioBd = BigDecimal.valueOf(salario)
            val denominadorBase = BigDecimal(versao.divisorHoraMensal.toLong() * 100L * 60L)
            // salário × (100 + adicional) × minutos ÷ (divisor × 100 × 60): um único quociente, sem erro de Double.
            fun valor(percentual: Int, minutos: Int): BigDecimal =
                salarioBd.multiply(BigDecimal(percentual.toLong())).multiply(BigDecimal(minutos.toLong()))
                    .divide(denominadorBase, MathContext.DECIMAL128)
            Result.success(
                SimulacaoPagamento(
                    valorExtrasExato = valor(100 + versao.adicionalHoraExtraPercentual, minutosExtrasPagos),
                    adicionalNoturnoExato = valor(versao.adicionalNoturnoPercentual, minutosNoturnosConvertidos),
                    salarioUsado = salario,
                    divisor = versao.divisorHoraMensal,
                    adicionalExtrasPercentual = versao.adicionalHoraExtraPercentual,
                    adicionalNoturnoPercentual = versao.adicionalNoturnoPercentual
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FalhaDominio(TextoConciliacao.SIMULACAO_FALHOU.texto(), e))
        }
    }
}
