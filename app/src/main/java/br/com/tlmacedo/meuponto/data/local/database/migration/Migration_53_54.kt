// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/migration/Migration_53_54.kt
package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration

/**
 * Adiciona os campos de suporte ao protocolo de sincronização de chamados via ZIP:
 * - [tokenSync]: token HMAC-SHA256 gerado na criação do chamado, usado para validar ZIPs trocados.
 * - [sequenciaSync]: contador de respostas importadas com sucesso (anti-replay).
 *
 * Simples ALTER TABLE — compatível com SQLite mínimo (sem recriação de tabela).
 */
val MIGRATION_53_54 = Migration(53, 54) { db ->
    db.execSQL("ALTER TABLE `chamados` ADD COLUMN `tokenSync` TEXT NOT NULL DEFAULT ''")
    db.execSQL("ALTER TABLE `chamados` ADD COLUMN `sequenciaSync` INTEGER NOT NULL DEFAULT 0")
}
