// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/FotoCloudSyncEntity.kt
package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "foto_cloud_sync",
    indices = [Index(value = ["entityType", "entityId", "provider"], unique = true)]
)
data class FotoCloudSyncEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val provider: String,
    val cloudFileId: String? = null,
    val sincronizadoEm: Instant = Instant.now()
)
