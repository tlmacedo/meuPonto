package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
    tableName = "evento_banco_horas",
    foreignKeys = [
        ForeignKey(
            entity = EmpregoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empregoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("empregoId"),
        Index("dataHoraEvento"),
        Index(value = ["empregoId", "dataHoraEvento"]),
        Index(value = ["empregoId", "tipoEvento"])
    ]
)
data class EventoBancoHorasEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val empregoId: Long,
    val dataHoraEvento: LocalDateTime,
    val tipoEvento: String,
    val saldoAnteriorMinutos: Int,
    val saldoNovoMinutos: Int,
    val motivo: String,
    val observacao: String? = null,
    val referenciaCicloInicio: LocalDate? = null,
    val referenciaCicloFim: LocalDate? = null,
    val automatico: Boolean = false,
    val criadoEm: LocalDateTime = LocalDateTime.now(),
    val atualizadoEm: LocalDateTime = LocalDateTime.now()
)
