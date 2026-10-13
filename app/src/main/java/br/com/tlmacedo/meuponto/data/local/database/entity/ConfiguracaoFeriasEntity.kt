package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Configuração de férias por emprego: ponto de corte e avisos (avisos entram na Fase 4). */
@Entity(
    tableName = "configuracao_ferias",
    foreignKeys = [
        ForeignKey(
            entity = EmpregoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empregoId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ConfiguracaoFeriasEntity(
    @PrimaryKey val empregoId: Long,
    val controlarAPartirDe: LocalDate? = null,
    @ColumnInfo(defaultValue = "0") val avisoMarcarFerias: Boolean = false,
    @ColumnInfo(defaultValue = "0") val avisoPrazoVenda: Boolean = false,
    @ColumnInfo(defaultValue = "0") val avisoConcessivoVencendo: Boolean = false,
    @ColumnInfo(defaultValue = "0") val avisoPagamento: Boolean = false,
    @ColumnInfo(defaultValue = "90") val antecedenciaConcessivoDias: Int = 90
)
