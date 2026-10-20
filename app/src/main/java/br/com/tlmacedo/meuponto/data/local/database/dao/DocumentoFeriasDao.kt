package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.tlmacedo.meuponto.data.local.database.entity.DocumentoFeriasEntity
import kotlinx.coroutines.flow.Flow

/** Linha de contagem de documentos por ausência. */
data class ContagemDocumentosAusencia(val ausenciaId: Long, val total: Int)

@Dao
interface DocumentoFeriasDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(entity: DocumentoFeriasEntity): Long

    @Query("DELETE FROM documentos_ferias WHERE id = :id")
    suspend fun excluir(id: Long)

    @Query("SELECT * FROM documentos_ferias WHERE id = :id")
    suspend fun buscarPorId(id: Long): DocumentoFeriasEntity?

    @Query("SELECT * FROM documentos_ferias WHERE ausenciaId = :ausenciaId ORDER BY criadoEm DESC, id DESC")
    fun observarPorAusencia(ausenciaId: Long): Flow<List<DocumentoFeriasEntity>>

    @Query("SELECT * FROM documentos_ferias WHERE ausenciaId = :ausenciaId ORDER BY criadoEm DESC, id DESC")
    suspend fun listarPorAusencia(ausenciaId: Long): List<DocumentoFeriasEntity>

    @Query(
        "SELECT ausenciaId, COUNT(*) AS total FROM documentos_ferias " +
            "WHERE ausenciaId IN (:ausenciaIds) GROUP BY ausenciaId"
    )
    fun observarContagemPorAusencia(ausenciaIds: List<Long>): Flow<List<ContagemDocumentosAusencia>>

    @Query("SELECT * FROM documentos_ferias ORDER BY id")
    suspend fun listarTodos(): List<DocumentoFeriasEntity>
}
