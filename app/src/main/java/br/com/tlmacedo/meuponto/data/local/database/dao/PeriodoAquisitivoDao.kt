package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.tlmacedo.meuponto.data.local.database.entity.PeriodoAquisitivoEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PeriodoAquisitivoDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(entity: PeriodoAquisitivoEntity): Long

    @Update
    suspend fun atualizar(entity: PeriodoAquisitivoEntity)

    @Query("SELECT * FROM periodos_aquisitivos WHERE id = :id")
    suspend fun buscarPorId(id: Long): PeriodoAquisitivoEntity?

    @Query("SELECT * FROM periodos_aquisitivos WHERE empregoId = :empregoId AND dataInicio = :dataInicio AND ativo = 1")
    suspend fun buscarPorInicio(empregoId: Long, dataInicio: LocalDate): PeriodoAquisitivoEntity?

    @Query("SELECT * FROM periodos_aquisitivos WHERE empregoId = :empregoId AND ativo = 1 ORDER BY dataInicio")
    suspend fun buscarAtivosPorEmprego(empregoId: Long): List<PeriodoAquisitivoEntity>

    @Query("SELECT * FROM periodos_aquisitivos WHERE empregoId = :empregoId AND ativo = 1 ORDER BY dataInicio")
    fun observarAtivosPorEmprego(empregoId: Long): Flow<List<PeriodoAquisitivoEntity>>

    @Query("SELECT * FROM periodos_aquisitivos")
    suspend fun buscarTodos(): List<PeriodoAquisitivoEntity>
}
