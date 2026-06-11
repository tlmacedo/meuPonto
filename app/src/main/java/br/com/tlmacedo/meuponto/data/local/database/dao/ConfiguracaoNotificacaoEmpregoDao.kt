package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoNotificacaoEmpregoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConfiguracaoNotificacaoEmpregoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(configuracao: ConfiguracaoNotificacaoEmpregoEntity): Long

    @Update
    suspend fun atualizar(configuracao: ConfiguracaoNotificacaoEmpregoEntity)

    @Query("SELECT * FROM configuracoes_notificacao_emprego WHERE empregoId = :empregoId LIMIT 1")
    suspend fun buscarPorEmpregoId(empregoId: Long): ConfiguracaoNotificacaoEmpregoEntity?

    @Query("SELECT * FROM configuracoes_notificacao_emprego WHERE empregoId = :empregoId LIMIT 1")
    fun observarPorEmpregoId(empregoId: Long): Flow<ConfiguracaoNotificacaoEmpregoEntity?>

    @Query("SELECT * FROM configuracoes_notificacao_emprego")
    suspend fun listarTodas(): List<ConfiguracaoNotificacaoEmpregoEntity>

    @Query("SELECT COUNT(*) FROM configuracoes_notificacao_emprego WHERE empregoId = :empregoId")
    suspend fun contarPorEmpregoId(empregoId: Long): Int

    @Query("SELECT id FROM empregos WHERE id NOT IN (SELECT empregoId FROM configuracoes_notificacao_emprego)")
    suspend fun listarEmpregosSemConfiguracao(): List<Long>

    @Query("SELECT COUNT(*) FROM empregos WHERE id = :empregoId")
    suspend fun existeEmprego(empregoId: Long): Boolean
}
