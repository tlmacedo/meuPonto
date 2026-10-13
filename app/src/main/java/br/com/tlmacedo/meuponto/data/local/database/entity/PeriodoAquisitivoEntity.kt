package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

/** Ciclo de férias (período aquisitivo + concessivo) de um emprego. */
@Entity(
    tableName = "periodos_aquisitivos",
    foreignKeys = [
        ForeignKey(
            entity = EmpregoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empregoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["empregoId", "dataInicio"], unique = true),
        Index(value = ["empregoId", "ignorado", "ativo"])
    ]
)
data class PeriodoAquisitivoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val empregoId: Long,
    val dataInicio: LocalDate,
    val dataFim: LocalDate,
    val dataFimConcessivo: LocalDate,
    val faltasInjustificadasAjuste: Int? = null,
    @ColumnInfo(defaultValue = "0") val ignorado: Boolean = false,
    val motivoIgnorado: String? = null,
    @ColumnInfo(defaultValue = "'AUTOMATICO'") val origem: String = "AUTOMATICO",
    @ColumnInfo(defaultValue = "0") val diasVendidos: Int = 0,
    val vendaSolicitadaEm: LocalDate? = null,
    // Reservados para a Fase 2 (valores); nascem agora para evitar uma segunda migração.
    val baseRemuneracao: Double? = null,
    val feriasValorBrutoRecebido: Double? = null,
    val abonoValorBrutoRecebido: Double? = null,
    val observacao: String? = null,
    @ColumnInfo(defaultValue = "1") val ativo: Boolean = true,
    val criadoEm: LocalDateTime = LocalDateTime.now(),
    val atualizadoEm: LocalDateTime = LocalDateTime.now()
)
