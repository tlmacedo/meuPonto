package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Férias por ciclo (Fase 1): cria `periodos_aquisitivos` e `configuracao_ferias`, adiciona o vínculo
 * `ausencias.periodoAquisitivoId` e liga as férias existentes ao ciclo pelo par de datas do período
 * aquisitivo. Não apaga nem reescreve nenhum dado existente. Férias inativas ou sem datas ficam sem vínculo.
 */
val MIGRATION_74_75 = object : Migration(74, 75) {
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

        // Um ciclo por (emprego, início do PA) das férias ativas com datas ISO válidas. Fins divergentes para o
        // mesmo início (índice único é empregoId+dataInicio) consolidam no MAIOR fim. Datas vazias ou fora do
        // ISO (date(x) <> x) são ignoradas: a linha de `ausencias` fica intacta, apenas sem vínculo.
        // Concessivo = fim + 1 ano; 29/02 vira 28/02 (igual ao LocalDate.plusYears), não 01/03 do SQLite.
        database.execSQL(
            """
            INSERT INTO periodos_aquisitivos
                (empregoId, dataInicio, dataFim, dataFimConcessivo, origem, criadoEm, atualizadoEm)
            SELECT empregoId,
                   dataInicioPeriodoAquisitivo,
                   MAX(dataFimPeriodoAquisitivo),
                   CASE WHEN strftime('%m-%d', MAX(dataFimPeriodoAquisitivo)) = '02-29'
                        THEN strftime('%Y', MAX(dataFimPeriodoAquisitivo), '+1 year') || '-02-28'
                        ELSE date(MAX(dataFimPeriodoAquisitivo), '+1 year') END,
                   'AUTOMATICO',
                   strftime('%Y-%m-%dT%H:%M:%S', 'now'),
                   strftime('%Y-%m-%dT%H:%M:%S', 'now')
            FROM ausencias
            WHERE tipo = 'FERIAS'
              AND ativo = 1
              AND dataInicioPeriodoAquisitivo IS NOT NULL
              AND dataFimPeriodoAquisitivo IS NOT NULL
              AND date(dataInicioPeriodoAquisitivo) = dataInicioPeriodoAquisitivo
              AND date(dataFimPeriodoAquisitivo) = dataFimPeriodoAquisitivo
              AND dataInicioPeriodoAquisitivo <= dataFimPeriodoAquisitivo
            GROUP BY empregoId, dataInicioPeriodoAquisitivo
            """.trimIndent()
        )
        database.execSQL(
            """
            UPDATE ausencias
            SET periodoAquisitivoId = (
                SELECT p.id FROM periodos_aquisitivos p
                WHERE p.empregoId = ausencias.empregoId
                  AND p.dataInicio = ausencias.dataInicioPeriodoAquisitivo
            )
            WHERE tipo = 'FERIAS'
              AND ativo = 1
              AND dataInicioPeriodoAquisitivo IS NOT NULL
              AND dataFimPeriodoAquisitivo IS NOT NULL
              AND date(dataInicioPeriodoAquisitivo) = dataInicioPeriodoAquisitivo
              AND date(dataFimPeriodoAquisitivo) = dataFimPeriodoAquisitivo
              AND dataInicioPeriodoAquisitivo <= dataFimPeriodoAquisitivo
            """.trimIndent()
        )
    }
}
