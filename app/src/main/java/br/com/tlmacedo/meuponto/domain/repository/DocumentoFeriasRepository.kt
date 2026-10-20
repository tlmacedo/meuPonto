package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import kotlinx.coroutines.flow.Flow

interface DocumentoFeriasRepository {
    suspend fun inserir(doc: DocumentoFerias): Long
    /** Remove só a linha; apagar o arquivo é responsabilidade de quem chama. */
    suspend fun excluir(id: Long)
    suspend fun buscarPorId(id: Long): DocumentoFerias?
    /** Documentos da ausência, o mais recente primeiro. */
    fun observarPorAusencia(ausenciaId: Long): Flow<List<DocumentoFerias>>
    suspend fun listarPorAusencia(ausenciaId: Long): List<DocumentoFerias>
    /** Todo id pedido aparece no mapa, com 0 quando não há documentos. */
    fun observarContagemPorAusencia(ausenciaIds: List<Long>): Flow<Map<Long, Int>>
    suspend fun listarTodos(): List<DocumentoFerias>
}
