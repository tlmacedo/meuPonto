package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/** Documento anexado a uma ausência de férias; some junto com a ausência (cascata). */
@Entity(
    tableName = "documentos_ferias",
    foreignKeys = [
        ForeignKey(
            entity = AusenciaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ausenciaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ausenciaId"])]
)
data class DocumentoFeriasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ausenciaId: Long,
    /** `name` de [br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias]. */
    val tipo: String,
    val nome: String?,
    val arquivoPath: String,
    val mimeType: String,
    val tamanhoBytes: Long,
    val hash: String?,
    val criadoEm: LocalDateTime
)
