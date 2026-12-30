// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/ResolverDiasEmLoteUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Forma como os dias sem registro foram resolvidos em lote. */
enum class ModoLote { JUSTIFICATIVA, AUSENCIA }

/**
 * Resultado de uma resolução em lote.
 *
 * @property aplicados datas efetivamente resolvidas
 * @property pulados dias do intervalo que não precisavam de ação (exclui os recusados)
 * @property ausenciasCriadas ids das ausências criadas (modo [ModoLote.AUSENCIA])
 * @property erro texto da validação, quando nada foi feito
 * @property recusados dias de trechos cuja ausência foi recusada na criação
 * @property motivoRecusa texto da primeira recusa, quando houver (por chave; a tela resolve)
 */
data class ResultadoLote(
    val modo: ModoLote,
    val aplicados: List<LocalDate>,
    val pulados: Int,
    val ausenciasCriadas: List<Long>,
    val erro: TextoDominio? = null,
    val recusados: Int = 0,
    val motivoRecusa: TextoDominio? = null
)

/**
 * Resolve vários dias sem registro de uma vez, só nos dias elegíveis
 * (falta sem justificativa devolvida pela listagem de pendências).
 */
class ResolverDiasEmLoteUseCase @Inject constructor(
    private val listarPendencias: ListarPendenciasPontoUseCase,
    private val justificativaRepository: JustificativaDiaRepository,
    private val criarAusencia: CriarAusenciaUseCase,
    private val ausenciaRepository: AusenciaRepository
) {

    /** Grava uma justificativa por dia elegível do intervalo. */
    suspend fun justificar(
        empregoId: Long,
        inicio: LocalDate,
        fim: LocalDate,
        motivo: String
    ): ResultadoLote {
        val total = totalDias(inicio, fim)
        validar(ModoLote.JUSTIFICATIVA, motivo, total)?.let { return it }
        val elegiveis = elegiveis(empregoId, inicio, fim)
        val motivoLimpo = motivo.trim()
        elegiveis.forEach { justificativaRepository.salvar(empregoId, it, motivoLimpo) }
        return ResultadoLote(ModoLote.JUSTIFICATIVA, elegiveis, total - elegiveis.size, emptyList())
    }

    /** Cria uma falta justificada por trecho de dias elegíveis. */
    suspend fun registrarAusencia(
        empregoId: Long,
        inicio: LocalDate,
        fim: LocalDate,
        motivo: String
    ): ResultadoLote {
        val total = totalDias(inicio, fim)
        validar(ModoLote.AUSENCIA, motivo, total)?.let { return it }
        val motivoLimpo = motivo.trim()
        val aplicados = mutableListOf<LocalDate>()
        val ids = mutableListOf<Long>()
        var recusados = 0
        var motivoRecusa: TextoDominio? = null
        for (trecho in agruparEmTrechos(elegiveis(empregoId, inicio, fim))) {
            val ausencia = Ausencia.criarFaltaJustificada(
                empregoId = empregoId,
                dataInicio = trecho.first(),
                dataFim = trecho.last(),
                motivo = motivoLimpo
            )
            val resultado = criarAusencia(ausencia)
            if (resultado is ResultadoCriarAusencia.Sucesso) {
                ids.add(resultado.ausencia.id)
                // Só os dias elegíveis do trecho contam; fins de semana no meio ficam cobertos pela ausência.
                aplicados.addAll(trecho)
            } else if (resultado is ResultadoCriarAusencia.Erro) {
                recusados += trecho.size
                if (motivoRecusa == null) motivoRecusa = resultado.texto
            }
        }
        return ResultadoLote(
            ModoLote.AUSENCIA, aplicados, total - aplicados.size - recusados, ids,
            recusados = recusados, motivoRecusa = motivoRecusa
        )
    }

    /** Desfaz o que o lote aplicou: justificativas nas datas aplicadas ou as ausências criadas. */
    suspend fun desfazer(empregoId: Long, resultado: ResultadoLote) {
        when (resultado.modo) {
            ModoLote.JUSTIFICATIVA ->
                resultado.aplicados.forEach { justificativaRepository.desfazer(empregoId, it) }
            ModoLote.AUSENCIA ->
                resultado.ausenciasCriadas.forEach { ausenciaRepository.excluirPorId(it) }
        }
    }

    private fun totalDias(inicio: LocalDate, fim: LocalDate): Int =
        if (fim < inicio) 0 else (ChronoUnit.DAYS.between(inicio, fim) + 1).toInt()

    private fun validar(modo: ModoLote, motivo: String, total: Int): ResultadoLote? = when {
        motivo.trim().isEmpty() -> ResultadoLote(
            modo, emptyList(), total, emptyList(), TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO.texto()
        )
        total == 0 -> ResultadoLote(modo, emptyList(), 0, emptyList())
        else -> null
    }

    private suspend fun elegiveis(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<LocalDate> =
        listarPendencias(empregoId, inicio, fim).pendentes
            .filter { p ->
                !p.temJustificativa &&
                    p.inconsistencias.any { it.inconsistencia == Inconsistencia.FALTA_SEM_JUSTIFICATIVA }
            }
            .map { it.data }
            .filter { it in inicio..fim }
            .distinct()
            .sorted()

    /**
     * Agrupa dias elegíveis consecutivos. Um intervalo composto só de sábado/domingo
     * entre dois elegíveis não quebra o trecho; qualquer outro dia no meio quebra.
     */
    private fun agruparEmTrechos(dias: List<LocalDate>): List<List<LocalDate>> {
        val trechos = mutableListOf<MutableList<LocalDate>>()
        for (dia in dias) {
            val atual = trechos.lastOrNull()
            if (atual != null && soFimDeSemanaEntre(atual.last(), dia)) atual.add(dia)
            else trechos.add(mutableListOf(dia))
        }
        return trechos
    }

    private fun soFimDeSemanaEntre(anterior: LocalDate, proximo: LocalDate): Boolean {
        var d = anterior.plusDays(1)
        while (d < proximo) {
            if (d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY) return false
            d = d.plusDays(1)
        }
        return true
    }
}
