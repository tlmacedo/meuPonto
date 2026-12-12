package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import java.time.LocalDate
import java.time.LocalDateTime

/** Acesso ao extrato oficial importado e aos movimentos de conciliação de excedentes. */
interface ConciliacaoRepository {
    /** Grava o movimento; devolve false (sem alterar nada) se a chave de idempotência já existia. */
    suspend fun inserirMovimentoIdempotente(movimento: ConciliacaoMovimento): Boolean
    suspend fun listarMovimentosDoDia(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento>
    /** Limites inclusivos. */
    suspend fun listarMovimentosPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<ConciliacaoMovimento>
    /** Soma de minutos dos movimentos não revertidos do dia na categoria. */
    suspend fun somarNaoRevertidos(empregoId: Long, data: LocalDate, categoria: CategoriaHora): Int
    suspend fun carimbarRevertido(id: Long, revertidoEm: LocalDateTime)
    /** Insere o lote e devolve os eventos já com os ids gerados. */
    suspend fun inserirExtrato(eventos: List<ExtratoOficialEvento>): List<ExtratoOficialEvento>
    suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate): List<ExtratoOficialEvento>

    suspend fun buscarMovimentoPorId(id: Long): ConciliacaoMovimento?

    /**
     * Aplica um movimento e, se houver, o ajuste de saldo dele, de forma atômica (uma transação).
     *
     * Se a chave de idempotência do movimento já existe, não grava nada (nem o ajuste) e devolve false.
     * Caso contrário grava o ajuste, depois o movimento já com o `ajusteSaldoId`, e devolve true.
     * Uma falha no meio desfaz tudo: nunca fica ajuste sem movimento.
     */
    suspend fun aplicarMovimento(movimento: ConciliacaoMovimento, ajuste: AjusteSaldo?): Boolean

    /**
     * Reverte o movimento de forma atômica: grava o ajuste inverso (se houver) e carimba [revertidoEm].
     * Nada é apagado. Devolve false, sem alterar nada, se o movimento já estava revertido.
     */
    suspend fun reverterMovimento(id: Long, revertidoEm: LocalDateTime, ajusteInverso: AjusteSaldo?): Boolean
}
