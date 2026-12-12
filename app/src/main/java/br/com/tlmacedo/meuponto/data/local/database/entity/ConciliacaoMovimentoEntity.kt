package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Movimento de conciliação de excedente. [categoria] e [tipo] guardam o nome do enum de domínio.
 * A chave de idempotência é única; some junto com o emprego (cascata).
 */
@Entity(
    tableName = "conciliacao_movimento",
    foreignKeys = [
        ForeignKey(
            entity = EmpregoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empregoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["chaveIdempotencia"], unique = true),
        Index(value = ["empregoId", "dataReferencia"])
    ]
)
data class ConciliacaoMovimentoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val empregoId: Long,
    val dataReferencia: LocalDate,
    val categoria: String,
    val tipo: String,
    val minutos: Int,
    val chaveIdempotencia: String,
    val extratoEventoId: Long?,
    val competencia: String?,
    val justificativa: String,
    val ajusteSaldoId: Long?,
    val criadoEm: LocalDateTime,
    val revertidoEm: LocalDateTime?
)
