package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Justificativa de um dia útil sem ponto (vale 0h). Uma por emprego e dia;
 * some junto com o emprego (cascata).
 */
@Entity(
    tableName = "justificativas_dia",
    foreignKeys = [
        ForeignKey(
            entity = EmpregoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empregoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["empregoId", "data"], unique = true)]
)
data class JustificativaDiaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val empregoId: Long,
    val data: LocalDate,
    val motivo: String,
    val criadoEm: LocalDateTime
)
