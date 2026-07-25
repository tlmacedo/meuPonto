package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Cria a tabela foto_cloud_sync, que rastreia sincronização de comprovantes
 * por provedor de nuvem (entityType + entityId + provider), substituindo o
 * flag global fotos_comprovante.sincronizadoNuvem como fonte de verdade da
 * sincronização — o flag global marcava a foto como enviada assim que
 * qualquer provedor tivesse sucesso, impedindo o envio correto para os
 * demais provedores conectados.
 *
 * Migra os registros já marcados como sincronizados para o provedor DROPBOX,
 * único provedor de backup validado em produção até este momento, evitando
 * reenvio duplicado das fotos que já estão de fato no Dropbox.
 */
val MIGRATION_70_71 = object : Migration(70, 71) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `foto_cloud_sync` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `entityType` TEXT NOT NULL,
                `entityId` INTEGER NOT NULL,
                `provider` TEXT NOT NULL,
                `cloudFileId` TEXT,
                `sincronizadoEm` TEXT NOT NULL
            )
            """.trimIndent()
        )
        database.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_foto_cloud_sync_entityType_entityId_provider` " +
                    "ON `foto_cloud_sync` (`entityType`, `entityId`, `provider`)"
        )
        database.execSQL(
            """
            INSERT INTO foto_cloud_sync (entityType, entityId, provider, cloudFileId, sincronizadoEm)
            SELECT 'FOTO_COMPROVANTE', id, 'DROPBOX', cloudFileId,
                   COALESCE(sincronizadoEm, strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            FROM fotos_comprovante
            WHERE sincronizadoNuvem = 1
            """.trimIndent()
        )
    }
}
