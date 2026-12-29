package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

/**
 * Divergência de um dia entre o app e o extrato oficial.
 *
 * - [appMin]: saldo creditado ao banco pelo app no dia (saldoDiaMinutos do resumo do dia).
 * - [oficialMin]: créditos menos débitos do extrato oficial do dia.
 * - [diferencaMin]: oficial − app (positivo = a empresa creditou mais que o app); sempre derivada.
 * - [retidoPendenteMin]: retido do dia ainda não conciliado; nunca negativo.
 * - [ajustesManuaisMin]: soma dos ajustes MANUAIS já lançados no dia; diferente de zero, a tela avisa que
 *   aplicar a conciliação pode duplicar o crédito.
 */
data class DivergenciaDia(
    val data: LocalDate,
    val appMin: Int,
    val oficialMin: Int,
    val retidoPendenteMin: Int,
    val ajustesManuaisMin: Int = 0
) {
    val diferencaMin: Int get() = oficialMin - appMin
}

class CalcularDivergenciaDiaUseCase @Inject constructor(
    private val repository: ConciliacaoRepository,
    private val contexto: ContextoConciliacaoProvider
) {
    /**
     * Pendente = retidoMinutos do resumo do dia − soma dos movimentos NÃO revertidos que consomem
     * retido (PAGO e RESTITUIDO, de qualquer categoria), limitado a zero. Por isso editar um ponto
     * antigo muda a divergência, mas nunca altera os movimentos já gravados.
     */
    suspend operator fun invoke(empregoId: Long, data: LocalDate): Result<DivergenciaDia> =
        calcular(empregoId, data) {
            repository.listarExtratoDoDia(empregoId, data) to repository.listarMovimentosDoDia(empregoId, data)
        }

    /**
     * Mesma conta de [invoke], mas com o extrato e os movimentos do dia já lidos pelo chamador (evita ler
     * duas vezes). Os movimentos devem vir de `listarMovimentosDoDia` (leitura estrita), nunca de uma
     * consulta tolerante, para o pendente não ser falseado por movimento desconhecido.
     */
    suspend operator fun invoke(
        empregoId: Long, data: LocalDate, extrato: List<ExtratoOficialEvento>, movimentos: List<ConciliacaoMovimento>
    ): Result<DivergenciaDia> = calcular(empregoId, data) { extrato to movimentos }

    private suspend fun calcular(
        empregoId: Long, data: LocalDate,
        ler: suspend () -> Pair<List<ExtratoOficialEvento>, List<ConciliacaoMovimento>>
    ): Result<DivergenciaDia> = try {
        val resumo = contexto.resumoDoDia(empregoId, data)
        val (extrato, movimentos) = ler()
        val oficial = extrato.sumOf { it.minutosCredito - it.minutosDebito }
        val consumido = movimentos
            .filter { it.revertidoEm == null && it.tipo.consomeRetido }
            .sumOf { it.minutos }
        val divergencia = DivergenciaDia(
            data = data,
            appMin = resumo.saldoDiaMinutos,
            oficialMin = oficial,
            retidoPendenteMin = (resumo.retidoMinutos - consumido).coerceAtLeast(0),
            ajustesManuaisMin = resumo.ajustesManuaisMinutos
        )
        Timber.i(
            "evento=divergencia_calculada emprego=%d data=%s esperado(oficial)=%d recebido(app)=%d diferenca=%d pendente=%d",
            empregoId, data, oficial, resumo.saldoDiaMinutos, divergencia.diferencaMin, divergencia.retidoPendenteMin
        )
        Result.success(divergencia)
    } catch (e: CancellationException) {
        throw e
    } catch (e: MovimentoConciliacaoDesconhecidoException) {
        // Ignorar o movimento desconhecido falsearia o pendente; recusa com a mensagem ao usuário.
        Timber.w("evento=divergencia_recusada esperado=movimentos_conhecidos recebido=enum_desconhecido data=%s", data)
        Result.failure(e.comoFalha())
    } catch (e: Exception) {
        Timber.e(e, "evento=divergencia_falha emprego=%d data=%s", empregoId, data)
        Result.failure(FalhaDominio(TextoConciliacao.DIVERGENCIA_FALHOU.texto(), e))
    }
}
