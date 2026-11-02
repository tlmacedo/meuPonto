package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.tlmacedo.meuponto.data.local.database.entity.JustificativaDiaEntity
import java.time.LocalDate

@Dao
interface JustificativaDiaDao {

    /** Grava a justificativa; no mesmo emprego e dia, substitui a anterior (índice único). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvar(e: JustificativaDiaEntity)

    @Query("DELETE FROM justificativas_dia WHERE empregoId = :empregoId AND data = :data")
    suspend fun excluir(empregoId: Long, data: LocalDate)

    @Query("SELECT * FROM justificativas_dia WHERE empregoId = :empregoId AND data = :data")
    suspend fun buscar(empregoId: Long, data: LocalDate): JustificativaDiaEntity?

    /** Limites inclusivos, em ordem de data. */
    @Query(
        "SELECT * FROM justificativas_dia WHERE empregoId = :empregoId " +
            "AND data >= :inicio AND data <= :fim ORDER BY data"
    )
    suspend fun listarPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<JustificativaDiaEntity>

    @Query("SELECT * FROM justificativas_dia ORDER BY id")
    suspend fun listarTodas(): List<JustificativaDiaEntity>
}
