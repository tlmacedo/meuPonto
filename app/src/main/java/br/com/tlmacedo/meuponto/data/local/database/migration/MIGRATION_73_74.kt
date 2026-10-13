package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Férias por ciclo (Fase 1): cria `periodos_aquisitivos` e `configuracao_ferias`, adiciona o vínculo
 * `ausencias.periodoAquisitivoId` e liga as férias existentes ao ciclo pelo par de datas do período
 * aquisitivo. Não apaga nem reescreve nenhum dado existente. Férias inativas ou sem datas ficam sem vínculo.
 */
val MIGRATION_73_74 = object : Migration(73, 74) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `periodos_aquisitivos` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `empregoId` INTEGER NOT NULL,
                `dataInicio` TEXT NOT NULL,
                `dataFim` TEXT NOT NULL,
                `dataFimConcessivo` TEXT NOT NULL,
                `faltasInjustificadasAjuste` INTEGER,
                `ignorado` INTEGER NOT NULL DEFAULT 0,
                `motivoIgnorado` TEXT,
                `origem` TEXT NOT NULL DEFAULT 'AUTOMATICO',
                `diasVendidos` INTEGER NOT NULL DEFAULT 0,
                `vendaSolicitadaEm` TEXT,
                `baseRemuneracao` REAL,
                `feriasValorBrutoRecebido` REAL,
                `abonoValorBrutoRecebido` REAL,
                `observacao` TEXT,
                `ativo` INTEGER NOT NULL DEFAULT 1,
                `criadoEm` TEXT NOT NULL,
                `atualizadoEm` TEXT NOT NULL,
                FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        database.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_periodos_aquisitivos_empregoId_dataInicio` " +
                    "ON `periodos_aquisitivos` (`empregoId`, `dataInicio`)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_periodos_aquisitivos_empregoId_ignorado_ativo` " +
                    "ON `periodos_aquisitivos` (`empregoId`, `ignorado`, `ativo`)"
        )
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `configuracao_ferias` (
                `empregoId` INTEGER PRIMARY KEY NOT NULL,
                `controlarAPartirDe` TEXT,
                `avisoMarcarFerias` INTEGER NOT NULL DEFAULT 0,
                `avisoPrazoVenda` INTEGER NOT NULL DEFAULT 0,
                `avisoConcessivoVencendo` INTEGER NOT NULL DEFAULT 0,
                `avisoPagamento` INTEGER NOT NULL DEFAULT 0,
                `antecedenciaConcessivoDias` INTEGER NOT NULL DEFAULT 90,
                FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        database.execSQL(
            "ALTER TABLE `ausencias` ADD COLUMN `periodoAquisitivoId` INTEGER " +
                    "REFERENCES `periodos_aquisitivos`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_ausencias_periodoAquisitivoId` ON `ausencias` (`periodoAquisitivoId`)"
        )

        // Um ciclo por (emprego, par de datas do período aquisitivo) das férias ativas com datas válidas.
        database.execSQL(
            """
            INSERT INTO periodos_aquisitivos
                (empregoId, dataInicio, dataFim, dataFimConcessivo, origem, criadoEm, atualizadoEm)
            SELECT empregoId,
                   dataInicioPeriodoAquisitivo,
                   dataFimPeriodoAquisitivo,
                   date(dataFimPeriodoAquisitivo, '+1 year'),
                   'AUTOMATICO',
                   strftime('%Y-%m-%dT%H:%M:%S', 'now'),
                   strftime('%Y-%m-%dT%H:%M:%S', 'now')
            FROM ausencias
            WHERE tipo = 'FERIAS'
              AND ativo = 1
              AND dataInicioPeriodoAquisitivo IS NOT NULL
              AND dataFimPeriodoAquisitivo IS NOT NULL
              AND dataInicioPeriodoAquisitivo <= dataFimPeriodoAquisitivo
            GROUP BY empregoId, dataInicioPeriodoAquisitivo, dataFimPeriodoAquisitivo
            """.trimIndent()
        )
        database.execSQL(
            """
            UPDATE ausencias
            SET periodoAquisitivoId = (
                SELECT p.id FROM periodos_aquisitivos p
                WHERE p.empregoId = ausencias.empregoId
                  AND p.dataInicio = ausencias.dataInicioPeriodoAquisitivo
                  AND p.dataFim = ausencias.dataFimPeriodoAquisitivo
            )
            WHERE tipo = 'FERIAS'
              AND ativo = 1
              AND dataInicioPeriodoAquisitivo IS NOT NULL
              AND dataFimPeriodoAquisitivo IS NOT NULL
              AND dataInicioPeriodoAquisitivo <= dataFimPeriodoAquisitivo
            """.trimIndent()
        )
    }
}
