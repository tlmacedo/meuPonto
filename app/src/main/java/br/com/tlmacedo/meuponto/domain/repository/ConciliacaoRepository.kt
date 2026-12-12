package br.com.tlmacedo.meuponto.domain.repository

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
}
