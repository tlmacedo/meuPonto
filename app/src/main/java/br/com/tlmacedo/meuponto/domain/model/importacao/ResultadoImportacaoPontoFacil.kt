package br.com.tlmacedo.meuponto.domain.model.importacao

import java.time.LocalDate
import java.time.LocalTime

data class ResultadoImportacaoPontoFacil(
    val diasProcessados: Int,
    val pontosImportados: Int,
    val pontosIgnorados: Int,
    val pontosSubstituidos: Int = 0,
    val ausenciasImportadas: Int,
    val ausenciasIgnoradas: Int,
    val eventosBancoImportados: Int = 0,
    val anotacoesImportadas: Int = 0,
    val pendenciasResolvidas: Int = 0,
    val itensIgnoradosPeloUsuario: Int = 0,
    val pendencias: List<PendenciaImportacao>,
    val erros: List<ErroImportacao>,
    val auditoria: List<AuditoriaDecisaoImportacaoPontoFacil> = emptyList(),
    val periodoInicio: LocalDate?,
    val periodoFim: LocalDate?,
    val appOrigem: String,
    val geradoEm: String,
    val diasRecalculados: Int = 0,
    val pontosRecalculados: Int = 0,
    val pontosComHoraConsideradaAtualizada: Int = 0,
) {
    val totalImportados get() = pontosImportados + ausenciasImportadas + eventosBancoImportados + anotacoesImportadas
    val totalIgnorados get() = pontosIgnorados + ausenciasIgnoradas
    val temPendencias get() = pendencias.isNotEmpty()
    val temErros get() = erros.isNotEmpty()
    val sucesso get() = totalImportados > 0 || (diasProcessados > 0 && !temErros)
}

data class PendenciaImportacao(
    val data: LocalDate,
    val descricao: String,
    val tipo: TipoPendenciaImportacao,
    val horarioExistente: LocalTime? = null,
    val horarioImportado: LocalTime? = null,
)

data class ErroImportacao(
    val data: LocalDate?,
    val descricao: String,
)

enum class TipoPendenciaImportacao {
    AJUSTE_MANUAL,
    BANCO_ZERADO,
    BATIDA_IMPAR,
    EVENTO_DESCONHECIDO,
    DUPLICATA_PROXIMA,
}
