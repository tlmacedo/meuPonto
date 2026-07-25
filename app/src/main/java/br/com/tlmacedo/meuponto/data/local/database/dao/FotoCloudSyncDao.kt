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
}
