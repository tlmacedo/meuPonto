package br.com.tlmacedo.meuponto.domain.model.log

data class LogAlteracao(
    val tipo: String,
    val descricao: String,
    val timestamp: Long
)
