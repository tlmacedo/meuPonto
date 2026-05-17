package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.tlmacedo.meuponto.data.local.database.entity.ItemLogImportacaoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.LogImportacaoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LogImportacaoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(log: LogImportacaoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirItens(itens: List<ItemLogImportacaoEntity>): List<Long>

    @Query("SELECT * FROM log_importacoes WHERE empregoId = :empregoId ORDER BY dataHora DESC")
    fun observarPorEmprego(empregoId: Long): Flow<List<LogImportacaoEntity>>

    @Query("SELECT * FROM itens_log_importacao WHERE logImportacaoId = :logId ORDER BY id ASC")
    suspend fun buscarItensPorLog(logId: Long): List<ItemLogImportacaoEntity>

    @Query("SELECT * FROM log_importacoes ORDER BY dataHora DESC LIMIT :limite")
    suspend fun buscarUltimos(limite: Int): List<LogImportacaoEntity>

    @Query("DELETE FROM log_importacoes WHERE id = :id")
    suspend fun excluir(id: Long)
}
