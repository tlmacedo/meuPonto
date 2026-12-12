package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

/**
 * Dia que merece atenção na tela de conciliação.
 *
 * - [appMin]: saldo creditado pelo app no dia; [retidoPendenteMin]: retido ainda não conciliado.
 * - [oficialMin] e [diferencaMin] só existem quando há extrato oficial registrado no dia ([temExtrato]);
 *   sem extrato não há com o que comparar e a diferença não é inventada.
 * - [temMovimentos]: há movimento de conciliação ATIVO (não revertido) no dia.
 */
data class DiaParaConciliar(
    val data: LocalDate,
    val retidoPendenteMin: Int,
    val appMin: Int,
    val oficialMin: Int?,
    val diferencaMin: Int?,
    val temMovimentos: Boolean,
    val temExtrato: Boolean
)

/**
 * Lista, num período, SOMENTE os dias com retido pendente, divergência diferente de zero (com extrato)
 * ou movimentos de conciliação ativos. Os números de cada dia vêm de [CalcularDivergenciaDiaUseCase],
 * sem repetir a regra de pendente/divergência.
 */
class ListarDiasParaConciliacaoUseCase @Inject constructor(
    private val repository: ConciliacaoRepository,
    private val calcularDivergencia: CalcularDivergenciaDiaUseCase
) {
    /** Limites inclusivos. Falha de um dia falha a lista inteira (esconder o dia falsearia a conferência). */
    suspend operator fun invoke(empregoId: Long, inicio: LocalDate, fim: LocalDate): Result<List<DiaParaConciliar>> = try {
        require(!fim.isBefore(inicio)) { "O período é inválido: o fim vem antes do início." }
        val diasComMovimento = repository.listarMovimentosPorPeriodo(empregoId, inicio, fim)
            .filter { it.revertidoEm == null }
            .map { it.dataReferencia }
            .toSet()
        val dias = mutableListOf<DiaParaConciliar>()
        var data = inicio
        while (!data.isAfter(fim)) {
            montarDia(empregoId, data, data in diasComMovimento)?.let { dias += it }
            data = data.plusDays(1)
        }
        Timber.i("evento=dias_conciliacao_listados emprego=%d de=%s ate=%s recebido=%d", empregoId, inicio, fim, dias.size)
        Result.success(dias)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: MovimentoConciliacaoDesconhecidoException) {
        Timber.w("evento=dias_conciliacao_recusados esperado=movimentos_conhecidos recebido=enum_desconhecido")
        Result.failure(e)
    } catch (e: Exception) {
        Timber.e(e, "evento=dias_conciliacao_falha emprego=%d de=%s ate=%s", empregoId, inicio, fim)
        Result.failure(Exception("Não foi possível listar os dias para conciliação.", e))
    }

    /** Devolve o dia se ele merece atenção; nulo caso contrário. Propaga a falha do cálculo. */
    private suspend fun montarDia(empregoId: Long, data: LocalDate, temMovimentos: Boolean): DiaParaConciliar? {
        val div = calcularDivergencia(empregoId, data).getOrThrow()
        val temExtrato = repository.listarExtratoDoDia(empregoId, data).isNotEmpty()
        val diferenca = if (temExtrato) div.diferencaMin else null
        val relevante = div.retidoPendenteMin > 0 || (diferenca != null && diferenca != 0) || temMovimentos
        if (!relevante) return null
        return DiaParaConciliar(
            data = data,
            retidoPendenteMin = div.retidoPendenteMin,
            appMin = div.appMin,
            oficialMin = if (temExtrato) div.oficialMin else null,
            diferencaMin = diferenca,
            temMovimentos = temMovimentos,
            temExtrato = temExtrato
        )
    }
}
