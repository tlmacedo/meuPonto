package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.di.DefaultDispatcher
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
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

/** Falha de um dia específico; o [texto] já cita o dia e é voltado ao usuário. */
private class FalhaNoDiaException(val texto: TextoDominio, val causa: Throwable) : Exception(causa)

/**
 * Lista, num período, SOMENTE os dias com retido pendente, divergência diferente de zero (com extrato)
 * ou movimentos de conciliação ativos. Os números de cada dia vêm de [CalcularDivergenciaDiaUseCase],
 * sem repetir a regra de pendente/divergência.
 *
 * O cálculo é pesado (um resumo de saldo por dia) e roda em [dispatcher], nunca na thread principal.
 * Por dia são feitas 1 leitura de extrato, 1 de movimentos (estrita) e 1 resumo; as leituras são
 * reaproveitadas entre a divergência e a montagem do [DiaParaConciliar]. Os movimentos NÃO vêm da consulta
 * por período porque ela é tolerante (descarta movimento desconhecido) e falsearia o pendente.
 */
class ListarDiasParaConciliacaoUseCase @Inject constructor(
    private val repository: ConciliacaoRepository,
    private val calcularDivergencia: CalcularDivergenciaDiaUseCase,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher
) {
    /** Limites inclusivos. Falha de um dia falha a lista inteira (esconder o dia falsearia a conferência). */
    suspend operator fun invoke(empregoId: Long, inicio: LocalDate, fim: LocalDate): Result<List<DiaParaConciliar>> {
        if (fim.isBefore(inicio)) {
            return Result.failure(FalhaDominio(TextoConciliacao.PERIODO_INVALIDO.texto()))
        }
        return try {
            val dias = withContext(dispatcher) {
                val lista = mutableListOf<DiaParaConciliar>()
                var data = inicio
                while (!data.isAfter(fim)) {
                    montarDia(empregoId, data)?.let { lista += it }
                    data = data.plusDays(1)
                }
                lista
            }
            Timber.i("evento=dias_conciliacao_listados emprego=%d de=%s ate=%s recebido=%d", empregoId, inicio, fim, dias.size)
            Result.success(dias)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaNoDiaException) {
            Timber.w(e, "evento=dias_conciliacao_falha emprego=%d de=%s ate=%s esperado=dias recebido=falha_no_dia", empregoId, inicio, fim)
            Result.failure(FalhaDominio(e.texto, e.causa))
        } catch (e: Exception) {
            Timber.e(e, "evento=dias_conciliacao_falha emprego=%d de=%s ate=%s", empregoId, inicio, fim)
            Result.failure(FalhaDominio(TextoConciliacao.LISTAGEM_FALHOU.texto(), e))
        }
    }

    /** Devolve o dia se ele merece atenção; nulo caso contrário. Falha de leitura vira [FalhaNoDiaException]. */
    private suspend fun montarDia(empregoId: Long, data: LocalDate): DiaParaConciliar? {
        try {
            val extrato = repository.listarExtratoDoDia(empregoId, data)
            val movimentos = repository.listarMovimentosDoDia(empregoId, data)
            // A mensagem da falha do cálculo já é voltada ao usuário; só acrescentamos o dia.
            val div = calcularDivergencia(empregoId, data, extrato, movimentos).getOrElse { falha ->
                // Com a causa (Throwable) no log: a mensagem do usuário não carrega o detalhe técnico.
                Timber.w(falha, "evento=dias_conciliacao_dia_falha esperado=divergencia recebido=falha data=%s", data)
                throw FalhaNoDiaException(falhaNoDia(data, falha.causaDaFalhaNoDia()), falha)
            }
            val temMovimentos = movimentos.any { it.revertidoEm == null }
            val temExtrato = extrato.isNotEmpty()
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaNoDiaException) {
            throw e
        } catch (e: MovimentoConciliacaoDesconhecidoException) {
            Timber.w(e, "evento=dias_conciliacao_recusados esperado=movimentos_conhecidos recebido=enum_desconhecido data=%s", data)
            throw FalhaNoDiaException(falhaNoDia(data, e.texto), e)
        } catch (e: Exception) {
            // Mensagem crua de repositório/banco não vai ao usuário.
            Timber.e(e, "evento=dias_conciliacao_dia_falha emprego=%d data=%s", empregoId, data)
            throw FalhaNoDiaException(falhaNoDia(data, TextoConciliacao.ERRO_INESPERADO.texto()), e)
        }
    }

    /** "Não foi possível calcular o dia dd/MM: <causa>". */
    private fun falhaNoDia(data: LocalDate, causa: Any): TextoDominio =
        TextoConciliacao.DIA_FALHOU.texto(data.format(FORMATO_DIA), causa)

    private companion object {
        val FORMATO_DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
    }
}
