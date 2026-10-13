package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoFeriasEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConfiguracaoFeriasDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvar(entity: ConfiguracaoFeriasEntity)

    @Query("SELECT * FROM configuracao_ferias WHERE empregoId = :empregoId")
    suspend fun buscar(empregoId: Long): ConfiguracaoFeriasEntity?

    @Query("SELECT * FROM configuracao_ferias WHERE empregoId = :empregoId")
    fun observar(empregoId: Long): Flow<ConfiguracaoFeriasEntity?>

    @Query("SELECT * FROM configuracao_ferias")
    suspend fun buscarTodas(): List<ConfiguracaoFeriasEntity>
}
