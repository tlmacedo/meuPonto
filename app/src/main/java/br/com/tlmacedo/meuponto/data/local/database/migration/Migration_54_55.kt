// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/migration/Migration_54_55.kt
package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration

/**
 * Adiciona metadados de versão para alertar o usuário quando uma solução de chamado
 * já estiver disponível na versão instalada.
 */
val MIGRATION_54_55 = Migration(54, 55) { db ->
    db.execSQL("ALTER TABLE `chamados` ADD COLUMN `solucaoDisponivelVersionName` TEXT")
    db.execSQL("ALTER TABLE `chamados` ADD COLUMN `solucaoDisponivelVersionCode` INTEGER")
    db.execSQL("ALTER TABLE `chamados` ADD COLUMN `updateAlertadoEm` TEXT")
}
