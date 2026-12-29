package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import android.content.res.Resources
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SimulacaoPagamento
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SimularPagamentoHorasExtrasUseCase
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SalarioNecessarioException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context

/**
 * Ponto ÚNICO que liga a simulação de pagamento. Só em debug: o valor em R$ depende da regra C-44, ainda sem
 * decisão do dono, e não deve chegar ao usuário final. A UI ([ConciliacaoUiState.exibirSimulacao]) e o
 * coletor ([coletarSimulacao]) leem daqui; em release o coletor nem calcula.
 */
internal val SIMULACAO_HABILITADA: Boolean = BuildConfig.DEBUG

/**
 * Minutos PAGOS do dia que alimentam a simulação: [totalMin] (todas as categorias, base do valor das extras)
 * e [noturnoMin] (só a categoria NOTURNA, base do adicional noturno).
 */
data class MinutosPagos(val totalMin: Int, val noturnoMin: Int) {
    val vazio: Boolean get() = totalMin <= 0
}

/**
 * Soma os minutos PAGO do dia: movimentos ativos já gravados + decisões PAGO válidas do formulário.
 * A prévia é derivada das decisões do formulário, então NÃO é somada de novo. Decisões repetidas (mesma
 * categoria, competência e minutos: a chave de idempotência) contam uma só vez, como o domínio faz, e as que
 * repetem um movimento ativo já estão contadas nele. Linhas cujo texto não converte são ignoradas.
 */
internal fun ConciliacaoUiState.minutosPagosParaSimular(): MinutosPagos {
    data class Chave(val categoria: CategoriaHora, val competencia: String?, val minutos: Int)
    val ativos = movimentosAtivos.filter { it.tipo == TipoMovimentoConciliacao.PAGO }
    val jaContados = ativos.map { Chave(it.categoria, it.competencia, it.minutos) }.toSet()
    val doFormulario = decisoesForm
        .filter { it.tipo == TipoMovimentoConciliacao.PAGO }
        .mapNotNull { f ->
            val min = TextoMinutos.analisar(f.minutos)?.takeIf { it > 0 } ?: return@mapNotNull null
            Chave(f.categoria, f.competencia.trim().ifBlank { null }, min)
        }
        .distinct()
        .filter { it !in jaContados }
    val total = ativos.sumOf { it.minutos } + doFormulario.sumOf { it.minutos }
    val noturno = ativos.filter { it.categoria == CategoriaHora.NOTURNA }.sumOf { it.minutos } +
        doFormulario.filter { it.categoria == CategoriaHora.NOTURNA }.sumOf { it.minutos }
    return MinutosPagos(total, noturno)
}

/**
 * Converte minutos físicos noturnos em minutos de hora noturna reduzida: `min × 3600 ÷ horaNoturnaSegundos`,
 * arredondado ao minuto mais próximo (metade para cima), em aritmética `Long`. Sem duração válida
 * (nula ou ≤ 0) não converte e devolve os minutos físicos. ESTIMATIVA: a categoria NOTURNA do movimento
 * é tratada como minutos físicos.
 */
internal fun converterNoturnoParaHoraReduzida(minutosFisicos: Int, horaNoturnaSegundos: Int?): Int {
    if (minutosFisicos <= 0 || horaNoturnaSegundos == null || horaNoturnaSegundos <= 0) return maxOf(minutosFisicos, 0)
    val seg = horaNoturnaSegundos.toLong()
    return ((minutosFisicos * 3600L * 2 + seg) / (2 * seg)).toInt()
}

/**
 * Prepara e roda a simulação do dia: converte os minutos noturnos pela hora noturna da versão de jornada
 * vigente na data e chama [SimularPagamentoHorasExtrasUseCase]. Só calcula; nunca grava.
 */
class SimuladorDoDia @Inject constructor(
    @ApplicationContext private val context: Context,
    internal val textos: ResolvedorTextos,
    private val simular: SimularPagamentoHorasExtrasUseCase,
    private val versaoJornadaRepository: VersaoJornadaRepository
) {
    /** Textos do app para as mensagens da simulação (também usados por [coletarSimulacao]). */
    internal val recursos: Resources get() = context.resources

    internal suspend fun simular(
        empregoId: Long,
        data: LocalDate,
        pagos: MinutosPagos,
        salario: Double?
    ): Result<SimulacaoPagamento> {
        // Sem ler a versão não dá para converter a hora noturna, e seguir sem converter SUBESTIMARIA o adicional
        // noturno sem avisar: a falha da leitura vira falha da simulação (versão ausente não é falha: o domínio
        // devolve a mensagem "sem versão vigente").
        val horaNoturnaSeg = try {
            versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)?.horaNoturnaSegundos
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(
                e, "evento=conciliacao_simulacao_leitura_versao_falha esperado=versao_jornada recebido=excecao empregoId=%d data=%s",
                empregoId, data
            )
            return Result.failure(IllegalStateException(recursos.getString(R.string.conc_erro_ler_jornada), e))
        }
        return simular(
            empregoId, data, pagos.totalMin,
            converterNoturnoParaHoraReduzida(pagos.noturnoMin, horaNoturnaSeg), salario
        )
    }
}

/**
 * Valor monetário digitado em pt-BR: "1.234,56", "1234,5", "1.234" (= mil duzentos e trinta e quatro),
 * "R$ 50,00". Recusa vazio, lixo, sinal negativo, "1234.56" (ponto decimal é ambíguo com milhar), notação
 * científica, NaN e valores acima de [MAXIMO]. Converte por [BigDecimal], nunca por `toDouble()` do texto.
 */
internal object ValorMonetario {
    const val MAXIMO = 10_000_000.0

    private val padrao = Regex("""^(\d{1,3}(\.\d{3})+|\d+)(,\d{1,2})?$""")

    /** Nulo se inválido; [permitirZero] vale para o contracheque (o salário exige maior que zero). */
    fun analisar(texto: String, permitirZero: Boolean = false): Double? {
        val limpo = texto.trim().removePrefix("R$").trim()
        if (!padrao.matches(limpo)) return null
        val valor = BigDecimal(limpo.replace(".", "").replace(',', '.'))
        if (valor.signum() == 0 && !permitirZero) return null
        if (valor > BigDecimal.valueOf(MAXIMO)) return null
        return valor.toDouble()
    }

    /**
     * Ponte do estado em texto ("1.234,56") para o campo de moeda padrão, que trabalha em centavos. Vazio ou
     * ilegível vira nulo (campo vazio); a validade continua sendo julgada por [analisar] sobre o texto do estado.
     */
    fun centavosDoTexto(texto: String): Long? {
        val limpo = texto.trim().removePrefix("R$").trim()
        if (!padrao.matches(limpo)) return null
        // Sem o teto de MAXIMO: um valor acima dele precisa continuar visível no campo junto do erro
        // "Valor inválido" (quem julga a validade é analisar); o campo de moeda aceita até 12 dígitos.
        return BigDecimal(limpo.replace(".", "").replace(',', '.')).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    /** Ponte inversa: centavos do campo de moeda de volta ao texto do estado ("1.234,56"; nulo = vazio). */
    fun textoDosCentavos(centavos: Long?): String =
        centavos?.let { MascaraCampo.formatarMoeda(it).removePrefix("R$").trim() }.orEmpty()

    /** "R$ 1.234,56" com símbolos pt-BR explícitos (não depende do idioma do aparelho). */
    fun formatar(valor: Double): String = formatar(BigDecimal.valueOf(valor))

    /** Mesmo formato a partir de [BigDecimal] (arredonda a centavos, HALF_UP). */
    fun formatar(valor: BigDecimal): String =
        MascaraCampo.formatarMoeda(valor.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact())
}

/** O que alimenta a simulação; quando não muda, a simulação não é recalculada. */
data class ChaveSimulacao(val dia: LocalDate?, val pagos: MinutosPagos, val salario: Double?)

internal fun ConciliacaoUiState.chaveSimulacao() = ChaveSimulacao(
    dia = diaSelecionado,
    pagos = minutosPagosParaSimular(),
    salario = ValorMonetario.analisar(salarioTexto)
)

/**
 * Coletor da simulação: a cada mudança de [ChaveSimulacao] recalcula e escreve o resultado só se a geração do
 * dia ainda for a mesma ([escrever] confere). Só calcula: não grava nada nem toca em `ocupado`.
 */
internal suspend fun Flow<ConciliacaoUiState>.coletarSimulacao(
    simulador: SimuladorDoDia,
    empregoDoDia: () -> Long?,
    geracaoAtual: () -> Long,
    escrever: (Long, (ConciliacaoUiState) -> ConciliacaoUiState) -> Boolean,
    habilitada: Boolean = SIMULACAO_HABILITADA
) {
    // Release: nem calcula (a UI também não mostra; ver SIMULACAO_HABILITADA).
    if (!habilitada) return
    map { it.chaveSimulacao() }.distinctUntilChanged().collectLatest { chave ->
        val geracao = geracaoAtual()
        val emprego = empregoDoDia()
        // Chave nova: a simulação anterior sai na hora (nunca comparar contracheque com resultado de outra chave).
        escrever(geracao) { it.copy(simulacao = null, chaveDaSimulacao = null, erroSimulacao = null) }
        if (chave.dia == null || chave.pagos.vazio) return@collectLatest
        if (emprego == null) {
            // Há minutos PAGO mas o emprego do dia não foi identificado: avisar em vez de deixar o bloco vazio.
            Timber.w(
                "evento=conciliacao_simulacao_sem_emprego esperado=empregoId recebido=nulo data=%s totalMin=%d noturnoMin=%d",
                chave.dia, chave.pagos.totalMin, chave.pagos.noturnoMin
            )
            escrever(geracao) { it.copy(erroSimulacao = simulador.recursos.getString(R.string.conc_erro_sem_emprego_simular)) }
            return@collectLatest
        }
        simulador.simular(emprego, chave.dia, chave.pagos, chave.salario)
            .onSuccess { sim -> escrever(geracao) { it.copy(simulacao = sim, chaveDaSimulacao = chave, erroSimulacao = null) } }
            .onFailure { e ->
                if (e is CancellationException) throw e
                val pedeSalario = e is SalarioNecessarioException
                if (!pedeSalario) Timber.w(
                    e, "evento=conciliacao_simulacao_falha esperado=simulacao recebido=falha empregoId=%d data=%s totalMin=%d noturnoMin=%d",
                    emprego, chave.dia, chave.pagos.totalMin, chave.pagos.noturnoMin
                )
                escrever(geracao) {
                    it.copy(
                        simulacao = null, erroSimulacao = simulador.textos.deFalha(e) ?: simulador.recursos.getString(R.string.conc_erro_simular),
                        pedeSalario = it.pedeSalario || pedeSalario
                    )
                }
            }
    }
}
