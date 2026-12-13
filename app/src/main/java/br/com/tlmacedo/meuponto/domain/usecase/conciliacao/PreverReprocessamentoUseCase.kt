package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.di.DefaultDispatcher
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Dia cujo retido derivado pela regra vigente ([retidoAtualMin]) difere do retido que os movimentos de
 * conciliação já gravados refletem ([retidoGravadoMin]). [diferencaMin] = atual − gravado: positivo quando
 * a regra atual retém mais do que foi decidido; negativo quando as decisões gravadas já passam do retido.
 */
data class DiaReprocessado(
    val data: LocalDate,
    val retidoGravadoMin: Int,
    val retidoAtualMin: Int
) {
    val diferencaMin: Int get() = retidoAtualMin - retidoGravadoMin
}

/** Falha de um dia específico; a mensagem já cita o dia e é voltada ao usuário. */
private class FalhaNoDiaReprocessamentoException(mensagem: String, causa: Throwable) : Exception(mensagem, causa)

/**
 * Prévia do reprocessamento seguro (spec 7.7): depois de mudar a regra/versão ou de editar um ponto antigo,
 * lista os dias do período cujo retido derivado hoje difere do que as decisões gravadas refletem.
 *
 * - SOMENTE LEITURA: não grava nada e nunca altera movimento existente. Ajustar um dia acontece só pelo
 *   fluxo de conciliação (prévia + aplicar de [ConciliarExcedenteUseCase]), sob confirmação do usuário e
 *   idempotente pela chave do movimento; aqui não existe baixa automática.
 * - Retido gravado = soma dos movimentos ATIVOS (não revertidos) PAGO, RESTITUIDO e PENDENTE do dia, isto é,
 *   o quanto do retido o usuário já decidiu (ou deixou registrado como pendente). TOLERANCIA_REVERTIDA só
 *   mexe no saldo e não entra. Dia sem nenhuma decisão ativa fica de fora: ainda não há o que reprocessar
 *   (o retido pendente dele já aparece na lista normal de conciliação).
 * - Um dia parcialmente decidido (parte paga, resto sem decisão) também aparece, pois o gravado é menor que
 *   o retido; a tela mostra os dois números e o usuário decide.
 * - Retido atual vem de [ContextoConciliacaoProvider.resumoDoDia] (o mesmo motor da Home), só calculado nos
 *   dias que têm decisão, por ser a parte cara.
 * - A falha de um dia falha a lista inteira (esconder o dia falsearia a conferência).
 */
class PreverReprocessamentoUseCase @Inject constructor(
    private val repository: ConciliacaoRepository,
    private val contexto: ContextoConciliacaoProvider,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher
) {
    /** Limites inclusivos; período de até [LIMITE_DIAS] dias, para o cálculo não travar o aparelho. */
    suspend operator fun invoke(empregoId: Long, de: LocalDate, ate: LocalDate): Result<List<DiaReprocessado>> {
        if (ate.isBefore(de)) {
            return Result.failure(IllegalArgumentException("O período é inválido: o fim vem antes do início."))
        }
        if (ChronoUnit.DAYS.between(de, ate) + 1 > LIMITE_DIAS) {
            return Result.failure(IllegalArgumentException("O período é longo demais: escolha no máximo $LIMITE_DIAS dias."))
        }
        return try {
            val afetados = withContext(dispatcher) {
                val lista = mutableListOf<DiaReprocessado>()
                var data = de
                while (!data.isAfter(ate)) {
                    avaliarDia(empregoId, data)?.let { lista += it }
                    data = data.plusDays(1)
                }
                lista
            }
            Timber.i("evento=reprocessamento_previa emprego=%d de=%s ate=%s recebido=%d", empregoId, de, ate, afetados.size)
            Result.success(afetados)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaNoDiaReprocessamentoException) {
            Timber.w(e, "evento=reprocessamento_previa_falha emprego=%d de=%s ate=%s recebido=falha_no_dia", empregoId, de, ate)
            Result.failure(e)
        } catch (e: Exception) {
            Timber.e(e, "evento=reprocessamento_previa_falha emprego=%d de=%s ate=%s", empregoId, de, ate)
            Result.failure(Exception("Não foi possível calcular a prévia do reprocessamento.", e))
        }
    }

    /** Devolve o dia se o retido atual difere do gravado; nulo se não há decisão ativa ou se são iguais. */
    private suspend fun avaliarDia(empregoId: Long, data: LocalDate): DiaReprocessado? {
        try {
            val decisoes = repository.listarMovimentosDoDia(empregoId, data).filter(::refleteRetido)
            if (decisoes.isEmpty()) return null
            val gravado = decisoes.sumOf { it.minutos }
            val atual = contexto.resumoDoDia(empregoId, data).retidoMinutos
            return if (atual != gravado) DiaReprocessado(data, gravado, atual) else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: MovimentoConciliacaoDesconhecidoException) {
            Timber.w(e, "evento=reprocessamento_recusado esperado=movimentos_conhecidos recebido=enum_desconhecido data=%s", data)
            throw FalhaNoDiaReprocessamentoException("${prefixo(data)}${e.message}", e)
        } catch (e: Exception) {
            Timber.e(e, "evento=reprocessamento_dia_falha emprego=%d data=%s", empregoId, data)
            throw FalhaNoDiaReprocessamentoException("${prefixo(data)}erro inesperado.", e)
        }
    }

    private fun refleteRetido(m: ConciliacaoMovimento): Boolean =
        m.revertidoEm == null && m.tipo != TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA

    private fun prefixo(data: LocalDate) = "Não foi possível reprocessar o dia ${data.format(FORMATO_DIA)}: "

    companion object {
        const val LIMITE_DIAS = 366L
        private val FORMATO_DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
    }
}
