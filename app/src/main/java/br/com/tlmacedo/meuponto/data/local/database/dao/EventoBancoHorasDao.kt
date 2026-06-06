package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.tlmacedo.meuponto.data.local.database.entity.EventoBancoHorasEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface EventoBancoHorasDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(evento: EventoBancoHorasEntity): Long

    @Update
    suspend fun update(evento: EventoBancoHorasEntity)

    @Delete
    suspend fun delete(evento: EventoBancoHorasEntity)

    @Query("SELECT * FROM evento_banco_horas WHERE id = :id")
    suspend fun getById(id: Long): EventoBancoHorasEntity?

    @Query(
        """
        SELECT * FROM evento_banco_horas
        WHERE empregoId = :empregoId
        ORDER BY dataHoraEvento ASC, id ASC
    """
    )
    suspend fun getByEmpregoId(empregoId: Long): List<EventoBancoHorasEntity>

    @Query(
        """
        SELECT * FROM evento_banco_horas
        WHERE empregoId = :empregoId
        ORDER BY dataHoraEvento ASC, id ASC
    """
    )
    fun observeByEmpregoId(empregoId: Long): Flow<List<EventoBancoHorasEntity>>

    @Query(
        """
        SELECT * FROM evento_banco_horas
        WHERE empregoId = :empregoId
          AND dataHoraEvento <= :ateDataHora
        ORDER BY dataHoraEvento ASC, id ASC
    """
    )
    suspend fun getEventosAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ): List<EventoBancoHorasEntity>

    @Query(
        """
        SELECT * FROM evento_banco_horas
        WHERE empregoId = :empregoId
          AND dataHoraEvento <= :ateDataHora
        ORDER BY dataHoraEvento DESC, id DESC
        LIMIT 1
    """
    )
    suspend fun getUltimoEventoAteDataHora(
        empregoId: Long,
        ateDataHora: LocalDateTime
    ): EventoBancoHorasEntity?

    @Query(
        """
        SELECT * FROM evento_banco_horas
        WHERE empregoId = :empregoId
          AND tipoEvento = :tipoEvento
          AND dataHoraEvento <= :ateDataHora
        ORDER BY dataHoraEvento DESC, id DESC
        LIMIT 1
    """
    )
    suspend fun getUltimoEventoDoTipoAteDataHora(
        empregoId: Long,
        tipoEvento: String,
        ateDataHora: LocalDateTime
    ): EventoBancoHorasEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM evento_banco_horas
            WHERE empregoId = :empregoId
              AND dataHoraEvento = :dataHoraEvento
              AND tipoEvento = :tipoEvento
        )
    """
    )
    suspend fun existsEventoNoInstante(
        empregoId: Long,
        dataHoraEvento: LocalDateTime,
        tipoEvento: String
    ): Boolean
}
