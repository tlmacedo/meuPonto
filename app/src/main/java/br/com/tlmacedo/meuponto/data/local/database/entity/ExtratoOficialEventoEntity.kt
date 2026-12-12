package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

/** Evento do extrato oficial da empresa; some junto com o emprego (cascata). */
@Entity(
    tableName = "extrato_oficial_evento",
    foreignKeys = [
        ForeignKey(
            entity = EmpregoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empregoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["empregoId", "data"])]
)
data class ExtratoOficialEventoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val empregoId: Long,
    val data: LocalDate,
    val codigoEvento: String,
    val descricao: String,
    val minutosCredito: Int,
    val minutosDebito: Int,
    val saldoOficialMin: Int?,
    val statusOficial: String,
    val criadoEm: LocalDateTime
)
