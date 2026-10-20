package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.DocumentoFeriasDao
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DocumentoFeriasRepositoryImpl @Inject constructor(
    private val dao: DocumentoFeriasDao
) : DocumentoFeriasRepository {

    override suspend fun inserir(doc: DocumentoFerias): Long = dao.inserir(doc.toEntity())

    override suspend fun excluir(id: Long) = dao.excluir(id)

    override suspend fun buscarPorId(id: Long): DocumentoFerias? = dao.buscarPorId(id)?.toDomain()

    override fun observarPorAusencia(ausenciaId: Long): Flow<List<DocumentoFerias>> =
        dao.observarPorAusencia(ausenciaId).map { lista -> lista.map { it.toDomain() } }

    override suspend fun listarPorAusencia(ausenciaId: Long): List<DocumentoFerias> =
        dao.listarPorAusencia(ausenciaId).map { it.toDomain() }

    override fun observarContagemPorAusencia(ausenciaIds: List<Long>): Flow<Map<Long, Int>> =
        dao.observarContagemPorAusencia(ausenciaIds).map { linhas ->
            val porId = linhas.associate { it.ausenciaId to it.total }
            ausenciaIds.associateWith { porId[it] ?: 0 }
        }

    override suspend fun listarTodos(): List<DocumentoFerias> = dao.listarTodos().map { it.toDomain() }
}
