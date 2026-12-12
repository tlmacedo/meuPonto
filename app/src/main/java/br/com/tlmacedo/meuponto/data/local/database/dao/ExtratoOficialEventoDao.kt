package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import br.com.tlmacedo.meuponto.data.local.database.entity.ExtratoOficialEventoEntity
import java.time.LocalDate

@Dao
interface ExtratoOficialEventoDao {

    /** Insere em lote e devolve os ids gerados, na ordem recebida. */
    @Insert
    suspend fun inserirTodos(eventos: List<ExtratoOficialEventoEntity>): List<Long>

    @Query("SELECT * FROM extrato_oficial_evento WHERE empregoId = :empregoId AND data = :data ORDER BY id")
    suspend fun listarPorData(empregoId: Long, data: LocalDate): List<ExtratoOficialEventoEntity>

    /** Limites inclusivos, em ordem de data. */
    @Query(
        "SELECT * FROM extrato_oficial_evento WHERE empregoId = :empregoId " +
            "AND data >= :inicio AND data <= :fim ORDER BY data, id"
    )
    suspend fun listarPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<ExtratoOficialEventoEntity>
}
