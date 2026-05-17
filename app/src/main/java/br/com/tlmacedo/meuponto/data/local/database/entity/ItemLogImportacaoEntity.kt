package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.tlmacedo.meuponto.domain.model.importacao.ItemLogImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoItemLog
import java.time.LocalDate

@Entity(
    tableName = "itens_log_importacao",
    foreignKeys = [
        ForeignKey(
            entity = LogImportacaoEntity::class,
            parentColumns = ["id"],
            childColumns = ["logImportacaoId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["logImportacaoId"])]
)
data class ItemLogImportacaoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val logImportacaoId: Long,
    val data: LocalDate?,
    val descricao: String,
    val tipo: String,
    val subtipo: String?,
)

fun ItemLogImportacaoEntity.toDomain(): ItemLogImportacao = ItemLogImportacao(
    id = id,
    logImportacaoId = logImportacaoId,
    data = data,
    descricao = descricao,
    tipo = runCatching { TipoItemLog.valueOf(tipo) }.getOrDefault(TipoItemLog.ERRO),
    subtipo = subtipo,
)

fun ItemLogImportacao.toEntity(logId: Long): ItemLogImportacaoEntity = ItemLogImportacaoEntity(
    id = id,
    logImportacaoId = logId,
    data = data,
    descricao = descricao,
    tipo = tipo.name,
    subtipo = subtipo,
)
