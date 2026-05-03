package br.com.tlmacedo.meuponto.domain.model.auditoria

/**
 * Evento de auditoria genérico.
 *
 * Mantém rastreabilidade sem acoplar a auditoria a uma tela específica.
 */
data class AuditoriaEvento(
    val id: Long = 0L,
    val tipo: TipoAuditoria,
    val entidade: String,
    val entidadeId: Long?,
    val descricao: String,
    val valorAnterior: String? = null,
    val valorNovo: String? = null,
    val criadoEmMillis: Long = System.currentTimeMillis()
)

