package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.di.DefaultDispatcher
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Como o retido atual de um dia se compara ao que o usuário já decidiu (só PAGO e RESTITUIDO ativos).
 * Sem migração não há retrato do retido no momento da decisão; por isso só uma das classes é segura.
 */
enum class ClasseReprocessamento {
    /** Certa: decidido > retido atual. A regra vigente passou a reter MENOS do que o usuário decidiu. */
    RETIDO_MENOR_QUE_DECIDIDO,

    /**
     * Incerta: decidido < retido atual. Pode ser regra nova que reteve mais, mas também uma decisão
     * incompleta (parte do retido nunca foi decidida); sem o retrato do retido não dá para distinguir.
     */
    RETIDO_MAIOR_QUE_DECIDIDO
}

/**
 * Dia em que o retido derivado pela regra vigente ([retidoAtualMin]) difere do que o usuário já decidiu
 * ([decididoMin] = soma dos movimentos PAGO e RESTITUIDO ativos). [diferencaMin] = atual − decidido.
 */
data class DiaReprocessado(
    val data: LocalDate,
    val decididoMin: Int,
    val retidoAtualMin: Int
) {
    val diferencaMin: Int get() = retidoAtualMin - decididoMin

    /** Derivada dos números (nunca fica inconsistente com eles). Só existe no dia em que os dois diferem. */
    val classe: ClasseReprocessamento
        get() = if (retidoAtualMin < decididoMin) {
            ClasseReprocessamento.RETIDO_MENOR_QUE_DECIDIDO
        } else {
            ClasseReprocessamento.RETIDO_MAIOR_QUE_DECIDIDO
        }
}

/** Falha de um dia específico; o [texto] já cita o dia e é voltado ao usuário. */
private class FalhaNoDiaReprocessamentoException(val texto: TextoDominio, val causa: Throwable) : Exception(causa)

/**
 * Prévia do reprocessamento seguro (spec 7.7): depois de mudar a regra/versão ou de editar um ponto antigo,
 * lista os dias do período em que o retido derivado hoje difere do que o usuário já decidiu.
 *
 * - SOMENTE LEITURA: não grava nada e nunca altera movimento existente. Ajustar um dia acontece só pelo
 *   fluxo de conciliação (prévia + aplicar de [ConciliarExcedenteUseCase]), sob confirmação do usuário e
 *   idempotente pela chave do movimento; aqui não existe baixa automática.
 * - Decidido = soma dos movimentos ATIVOS (não revertidos) PAGO e RESTITUIDO do dia, a mesma noção de
 *   "decidido" de [ConciliarExcedenteUseCase] e [CalcularDivergenciaDiaUseCase]. PENDENTE (retido ainda sem
 *   decisão) e TOLERANCIA_REVERTIDA (só mexe no saldo) não entram. Só se consideram dias com pelo menos um
 *   movimento ativo PAGO/RESTITUIDO; dia sem decisão não tem o que reprocessar (o pendente dele já aparece
 *   na lista normal de conciliação).
 * - Duas classes ([ClasseReprocessamento]), ordenadas com a certa primeiro e depois por data: decidido maior
 *   que o retido atual (a regra reduziu o retido: certa) e decidido menor (incerta).
 * - LIMITAÇÃO: não há retrato do retido no momento da decisão (exigiria migração; fica registrado como C-49
 *   no plano de correções). Por isso, no retido maior que o decidido não se distingue "regra nova que reteve
 *   mais" de "decisão incompleta"; a tela diz isso ao usuário em vez de afirmar uma causa.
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
            return Result.failure(FalhaDominio(TextoConciliacao.PERIODO_INVALIDO.texto()))
        }
        if (ChronoUnit.DAYS.between(de, ate) + 1 > LIMITE_DIAS) {
            return Result.failure(FalhaDominio(TextoConciliacao.PERIODO_LONGO.texto(LIMITE_DIAS)))
        }
        return try {
            val afetados = withContext(dispatcher) {
                val lista = mutableListOf<DiaReprocessado>()
                var data = de
                while (!data.isAfter(ate)) {
                    ensureActive() // cancelamento interrompe o laço entre dias (a prévia pode ter 366)
                    avaliarDia(empregoId, data)?.let { lista += it }
                    data = data.plusDays(1)
                }
                // Certa (retido caiu) antes da incerta; sortedBy é estável, então cada classe segue a data.
                lista.sortedBy { it.classe.ordinal }
            }
            Timber.i("evento=reprocessamento_previa emprego=%d de=%s ate=%s recebido=%d", empregoId, de, ate, afetados.size)
            Result.success(afetados)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaNoDiaReprocessamentoException) {
            Timber.w(e, "evento=reprocessamento_previa_falha emprego=%d de=%s ate=%s recebido=falha_no_dia", empregoId, de, ate)
            Result.failure(FalhaDominio(e.texto, e.causa))
        } catch (e: Exception) {
            Timber.e(e, "evento=reprocessamento_previa_falha emprego=%d de=%s ate=%s", empregoId, de, ate)
            Result.failure(FalhaDominio(TextoConciliacao.REPROCESSAMENTO_FALHOU.texto(), e))
        }
    }

    /** Devolve o dia se o retido atual difere do decidido; nulo se não há decisão ativa ou se são iguais. */
    private suspend fun avaliarDia(empregoId: Long, data: LocalDate): DiaReprocessado? {
        try {
            val decisoes = repository.listarMovimentosDoDia(empregoId, data).filter(::contaComoDecidido)
            if (decisoes.isEmpty()) return null
            val decidido = decisoes.sumOf { it.minutos }
            val atual = contexto.resumoDoDia(empregoId, data).retidoMinutos
            return if (atual != decidido) DiaReprocessado(data, decidido, atual) else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: MovimentoConciliacaoDesconhecidoException) {
            Timber.w(e, "evento=reprocessamento_recusado esperado=movimentos_conhecidos recebido=enum_desconhecido data=%s", data)
            throw FalhaNoDiaReprocessamentoException(falhaNoDia(data, e.texto), e)
        } catch (e: Exception) {
            Timber.e(e, "evento=reprocessamento_dia_falha emprego=%d data=%s", empregoId, data)
            throw FalhaNoDiaReprocessamentoException(falhaNoDia(data, TextoConciliacao.ERRO_INESPERADO.texto()), e)
        }
    }

    private fun contaComoDecidido(m: ConciliacaoMovimento): Boolean =
        m.revertidoEm == null &&
            (m.tipo == TipoMovimentoConciliacao.PAGO || m.tipo == TipoMovimentoConciliacao.RESTITUIDO)

    /** "Não foi possível reprocessar o dia dd/MM: <causa>". */
    private fun falhaNoDia(data: LocalDate, causa: TextoDominio): TextoDominio =
        TextoConciliacao.REPROCESSAMENTO_DIA_FALHOU.texto(data.format(FORMATO_DIA), causa)

    companion object {
        const val LIMITE_DIAS = 366L
        private val FORMATO_DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
    }
}
