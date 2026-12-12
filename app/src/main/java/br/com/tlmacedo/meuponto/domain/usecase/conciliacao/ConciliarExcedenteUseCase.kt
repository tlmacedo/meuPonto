package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/** Decisão do usuário sobre o excedente retido de um dia. [minutos] é sempre positivo. */
data class DecisaoConciliacao(
    val categoria: CategoriaHora,
    val tipo: TipoMovimentoConciliacao,
    val minutos: Int,
    val justificativa: String,
    val competencia: String? = null
)

/**
 * Prévia da conciliação: [movimentos] que seriam (ou já foram) gravados, banco antes e depois e se
 * tudo já estava aplicado. Montada por [ConciliarExcedenteUseCase.previa], sem gravar nada.
 */
data class PreviaConciliacao(
    val movimentos: List<ConciliacaoMovimento>,
    val bancoAntesMin: Int,
    val bancoDepoisMin: Int,
    val jaAplicado: Boolean
)

/**
 * Concilia o excedente retido de um dia com decisões do usuário, de forma idempotente.
 *
 * - RESTITUIDO soma minutos ao banco e TOLERANCIA_REVERTIDA subtrai (ambos geram um
 *   [AjusteSaldo] CONCILIACAO_EXCEDENTE); PAGO e PENDENTE não geram ajuste.
 * - Chave de idempotência: `"$empregoId|$data|$categoria|$tipo|$origem"`, com
 *   `origem = "${competencia ?: "sem-competencia"}:$minutos"`. Reaplicar a mesma decisão colide e
 *   não duplica; decisões que diferem em competência ou minutos (ex.: dois pagamentos parciais de
 *   valores diferentes) não colidem. Limite conhecido: dois pagamentos idênticos (mesma competência
 *   e mesmos minutos) no mesmo dia contam como a mesma decisão.
 * - Atomicidade: ajuste e movimento são gravados numa única transação do repositório.
 */
class ConciliarExcedenteUseCase @Inject constructor(
    private val repository: ConciliacaoRepository,
    private val contexto: ContextoConciliacaoProvider
) {
    /**
     * Monta a prévia sem gravar nada. Falha se alguma decisão for inválida (minutos <= 0, justificativa
     * vazia) ou se as decisões NOVAS que consomem retido (PAGO/RESTITUIDO) somarem mais que o pendente.
     * Decisões cuja chave já existe são devolvidas como estão gravadas e não contam contra o pendente.
     * Banco depois = banco antes + soma dos ajustes das decisões ainda não aplicadas (o banco é lido do
     * [ContextoConciliacaoProvider]; calcular o ciclo inteiro duas vezes não é necessário).
     */
    suspend fun previa(
        empregoId: Long,
        data: LocalDate,
        decisoes: List<DecisaoConciliacao>
    ): Result<PreviaConciliacao> {
        return try {
            decisoes.firstNotNullOfOrNull(::validar)?.let { return Result.failure(IllegalArgumentException(it)) }

            val existentes = repository.listarMovimentosDoDia(empregoId, data).associateBy { it.chaveIdempotencia }
            val agora = LocalDateTime.now()
            val movimentos = decisoes.map { d ->
                val chave = chave(empregoId, data, d)
                existentes[chave] ?: ConciliacaoMovimento(
                    empregoId = empregoId, dataReferencia = data, categoria = d.categoria, tipo = d.tipo,
                    minutos = d.minutos, chaveIdempotencia = chave, extratoEventoId = null,
                    competencia = d.competencia, justificativa = d.justificativa, ajusteSaldoId = null,
                    criadoEm = agora, revertidoEm = null
                )
        }
        val novos = decisoes.filter { chave(empregoId, data, it) !in existentes }

        val pedido = novos.filter { it.tipo in TIPOS_QUE_CONSOMEM_RETIDO }.sumOf { it.minutos }
        if (pedido > 0) {
            val pendente = (contexto.resumoDoDia(empregoId, data).retidoMinutos -
                existentes.values.filter { it.revertidoEm == null && it.tipo in TIPOS_QUE_CONSOMEM_RETIDO }
                    .sumOf { it.minutos }).coerceAtLeast(0)
            if (pedido > pendente) {
                Timber.w("evento=conciliacao_recusada emprego=%d data=%s esperado(max)=%d recebido=%d", empregoId, data, pendente, pedido)
                return Result.failure(
                    IllegalArgumentException(
                        "A decisão ($pedido min) é maior que o excedente pendente do dia ($pendente min)."
                    )
                )
            }
        }

        val banco = contexto.bancoAtualMinutos(empregoId)
        val delta = novos.sumOf { deltaAjuste(it.tipo, it.minutos) }
        val previa = PreviaConciliacao(movimentos, banco, banco + delta, jaAplicado = novos.isEmpty())
        Timber.i(
            "evento=conciliacao_previa emprego=%d data=%s esperado(decisoes)=%d recebido(novas)=%d bancoAntes=%d bancoDepois=%d",
            empregoId, data, decisoes.size, novos.size, previa.bancoAntesMin, previa.bancoDepoisMin
        )
            Result.success(previa)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "evento=conciliacao_previa_falha emprego=%d data=%s", empregoId, data)
            Result.failure(Exception("Não foi possível calcular a prévia da conciliação.", e))
        }
    }

    /**
     * Grava os movimentos da prévia (e seus ajustes). Idempotente: movimento cuja chave já existe é
     * ignorado, sem novo ajuste. Devolve sucesso também quando tudo já estava aplicado.
     */
    suspend fun aplicar(previa: PreviaConciliacao): Result<Unit> = try {
        var gravados = 0
        previa.movimentos.forEach { m ->
            if (repository.aplicarMovimento(m, ajusteDoMovimento(m))) gravados++
        }
        Timber.i("evento=conciliacao_aplicada esperado=%d recebido=%d", previa.movimentos.size, gravados)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, "evento=conciliacao_aplicar_falha esperado=%d", previa.movimentos.size)
        Result.failure(Exception("Não foi possível aplicar a conciliação.", e))
    }

    private fun validar(d: DecisaoConciliacao): String? = when {
        d.minutos <= 0 -> "Os minutos da decisão devem ser maiores que zero."
        d.justificativa.isBlank() -> "Informe a justificativa da decisão."
        else -> null
    }

    private fun chave(empregoId: Long, data: LocalDate, d: DecisaoConciliacao): String {
        val origem = "${d.competencia ?: "sem-competencia"}:${d.minutos}"
        return "$empregoId|$data|${d.categoria}|${d.tipo}|$origem"
    }

    private fun deltaAjuste(tipo: TipoMovimentoConciliacao, minutos: Int): Int = when (tipo) {
        TipoMovimentoConciliacao.RESTITUIDO -> minutos
        TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA -> -minutos
        else -> 0
    }

    private fun ajusteDoMovimento(m: ConciliacaoMovimento): AjusteSaldo? {
        val delta = deltaAjuste(m.tipo, m.minutos)
        if (delta == 0) return null
        return AjusteSaldo(
            empregoId = m.empregoId, data = m.dataReferencia, minutos = delta,
            tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE,
            justificativa = "Conciliação (${m.tipo.name.lowercase()}): ${m.justificativa}"
        )
    }
}
