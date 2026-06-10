package br.com.tlmacedo.meuponto.domain.model.importacao

import java.time.LocalDate
import java.time.LocalDateTime

enum class StatusLogImportacao { SUCESSO, PARCIAL, ERRO }

enum class TipoItemLog { PENDENCIA, ERRO, AUDITORIA }

data class LogImportacao(
    val id: Long = 0,
    val empregoId: Long,
    val dataHora: LocalDateTime,
    val periodoInicio: LocalDate?,
    val periodoFim: LocalDate?,
    val appOrigem: String,
    val estrategia: EstrategiaConflitoPonto,
    val diasProcessados: Int,
    val pontosImportados: Int,
    val pontosIgnorados: Int,
    val pontosSubstituidos: Int,
    val ausenciasImportadas: Int,
    val ausenciasIgnoradas: Int,
    val totalPendencias: Int,
    val totalErros: Int,
    val status: StatusLogImportacao,
    val itens: List<ItemLogImportacao> = emptyList(),
)

data class ItemLogImportacao(
    val id: Long = 0,
    val logImportacaoId: Long,
    val data: LocalDate?,
    val descricao: String,
    val tipo: TipoItemLog,
    val subtipo: String?,
)
