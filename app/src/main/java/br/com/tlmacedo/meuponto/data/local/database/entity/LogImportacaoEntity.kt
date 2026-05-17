package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.LogImportacao
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusLogImportacao
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
    tableName = "log_importacoes",
    indices = [
        Index(value = ["empregoId"]),
        Index(value = ["dataHora"]),
    ]
)
data class LogImportacaoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val empregoId: Long,
    val dataHora: LocalDateTime,
    val periodoInicio: LocalDate?,
    val periodoFim: LocalDate?,
    val appOrigem: String,
    val estrategia: String,
    val diasProcessados: Int,
    val pontosImportados: Int,
    val pontosIgnorados: Int,
    val pontosSubstituidos: Int,
    val ausenciasImportadas: Int,
    val ausenciasIgnoradas: Int,
    val totalPendencias: Int,
    val totalErros: Int,
    val status: String,
)

fun LogImportacaoEntity.toDomain(): LogImportacao = LogImportacao(
    id = id,
    empregoId = empregoId,
    dataHora = dataHora,
    periodoInicio = periodoInicio,
    periodoFim = periodoFim,
    appOrigem = appOrigem,
    estrategia = runCatching { EstrategiaConflitoPonto.valueOf(estrategia) }.getOrDefault(EstrategiaConflitoPonto.MANTER_ADICIONANDO),
    diasProcessados = diasProcessados,
    pontosImportados = pontosImportados,
    pontosIgnorados = pontosIgnorados,
    pontosSubstituidos = pontosSubstituidos,
    ausenciasImportadas = ausenciasImportadas,
    ausenciasIgnoradas = ausenciasIgnoradas,
    totalPendencias = totalPendencias,
    totalErros = totalErros,
    status = runCatching { StatusLogImportacao.valueOf(status) }.getOrDefault(StatusLogImportacao.ERRO),
)

fun LogImportacao.toEntity(): LogImportacaoEntity = LogImportacaoEntity(
    id = id,
    empregoId = empregoId,
    dataHora = dataHora,
    periodoInicio = periodoInicio,
    periodoFim = periodoFim,
    appOrigem = appOrigem,
    estrategia = estrategia.name,
    diasProcessados = diasProcessados,
    pontosImportados = pontosImportados,
    pontosIgnorados = pontosIgnorados,
    pontosSubstituidos = pontosSubstituidos,
    ausenciasImportadas = ausenciasImportadas,
    ausenciasIgnoradas = ausenciasIgnoradas,
    totalPendencias = totalPendencias,
    totalErros = totalErros,
    status = status.name,
)
