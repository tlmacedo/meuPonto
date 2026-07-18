// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/entity/ChamadoSyncOutboxEntity.kt
package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Fila de operações de chamados pendentes de envio ao backend (outbox).
 * Mesmo padrão da cloud_sync_queue: o worker drena em ordem FIFO e remove
 * cada item somente após o backend confirmar a operação.
 */
@Entity(tableName = "chamado_sync_outbox", indices = [Index("estado")])
data class ChamadoSyncOutboxEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val entityType: String = ENTITY_CHAMADO,
    /** id local (Room) do chamado alvo da operação. */
    val chamadoLocalId: Long,
    val operation: String,
    /** JSON adicional da operação (motivo de reabertura, mensagem, validação...). */
    val payload: String? = null,
    /** Chave enviada no header Idempotency-Key: gerada uma vez ao enfileirar. */
    val idempotencyKey: String,
    val tentativas: Int = 0,
    val ultimoErro: String? = null,
    /** PENDING é processável; BLOCKED_SUPPORT aguarda resolução no Backend/Desktop. */
    val estado: String = ESTADO_PENDING,
    val conflitoRemotoId: String? = null,
    val bloqueioCodigo: String? = null,
    val criadoEm: LocalDateTime = LocalDateTime.now()
) {
    companion object {
        const val ENTITY_CHAMADO = "CHAMADO"

        const val OP_CREATE = "CREATE"
        const val OP_ANEXO = "ANEXO"
        const val OP_REABRIR = "REABRIR"
        const val OP_CANCELAR = "CANCELAR"
        const val OP_MENSAGEM = "MENSAGEM"
        const val OP_VALIDACAO = "VALIDACAO"
        const val OP_VERSAO = "VERSAO"

        const val ESTADO_PENDING = "PENDING"
        const val ESTADO_BLOCKED_SUPPORT = "BLOCKED_SUPPORT"
    }
}
