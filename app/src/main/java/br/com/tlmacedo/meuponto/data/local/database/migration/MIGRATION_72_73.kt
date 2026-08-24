package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adiciona `origem_registro` a `pontos`.
 *
 * CHM-20260823: registros feitos pelo widget 1x1 ou pelo relógio Wear OS (registro
 * rápido, sem UI) não têm tempo hábil para obter um fix de GPS confiável em segundo
 * plano, e por isso não devem gerar a pendência "fora do raio de geofencing" quando
 * a coordenada não é capturada. Para diferenciar esses registros dos manuais, o
 * ponto agora guarda sua origem.
 */
val MIGRATION_72_73 = object : Migration(72, 73) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE pontos ADD COLUMN origem_registro TEXT NOT NULL DEFAULT 'MANUAL'"
        )
    }
}
