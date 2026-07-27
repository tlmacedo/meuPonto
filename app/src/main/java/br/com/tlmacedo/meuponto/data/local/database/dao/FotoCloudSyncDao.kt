// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/dao/FotoCloudSyncDao.kt
package br.com.tlmacedo.meuponto.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoCloudSyncEntity

@Dao
interface FotoCloudSyncDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun marcarSincronizado(entity: FotoCloudSyncEntity)

    @Query(
        "SELECT EXISTS(SELECT 1 FROM foto_cloud_sync " +
                "WHERE entityType = :entityType AND entityId = :entityId AND provider = :provider)"
    )
    suspend fun jaSincronizado(entityType: String, entityId: Long, provider: String): Boolean

    @Query(
        "SELECT entityId FROM foto_cloud_sync WHERE entityType = :entityType AND provider = :provider"
    )
    suspend fun listarEntityIdsSincronizados(entityType: String, provider: String): List<Long>

    /**
     * Remove todos os marcadores de sincronização de um provedor — usado quando a
     * pasta do app na nuvem foi apagada/recriada pelo usuário (o id da pasta muda),
     * o que invalida os marcadores antigos e força o reenvio de tudo no próximo sync.
     */
    @Query("DELETE FROM foto_cloud_sync WHERE entityType = :entityType AND provider = :provider")
    suspend fun limparProvider(entityType: String, provider: String)

    /**
     * Remove o marcador de uma foto específica de um provedor — usado quando se detecta
     * que o arquivo remoto correspondente não existe mais (ex: usuário apagou uma
     * subpasta de mês manualmente na nuvem), forçando o reenvio só dessa foto.
     */
    @Query(
        "DELETE FROM foto_cloud_sync WHERE entityType = :entityType AND entityId = :entityId AND provider = :provider"
    )
    suspend fun removerMarcador(entityType: String, entityId: Long, provider: String)
}
