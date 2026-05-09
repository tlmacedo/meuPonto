package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migração da versão 45 para 46:
 * - Remove as colunas legadas `intervaloMinimoMinutos` e `toleranciaIntervaloMaisMinutos`
 *   da tabela `horarios_dia_semana`.
 * - Essas colunas eram duplicatas da fonte de verdade em `versoes_jornada` e nunca
 *   foram mais escritas após a migração para VersaoJornada (Fase 1.3B).
 */
val MIGRATION_45_46 = object : Migration(45, 46) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `horarios_dia_semana_new`")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `horarios_dia_semana_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `empregoId` INTEGER NOT NULL,
                `versaoJornadaId` INTEGER,
                `diaSemana` TEXT NOT NULL,
                `ativo` INTEGER NOT NULL,
                `cargaHorariaMinutos` INTEGER NOT NULL,
                `entradaIdeal` TEXT,
                `saidaIntervaloIdeal` TEXT,
                `voltaIntervaloIdeal` TEXT,
                `saidaIdeal` TEXT,
                `criadoEm` TEXT NOT NULL,
                `atualizadoEm` TEXT NOT NULL,
                FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`versaoJornadaId`) REFERENCES `versoes_jornada`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `horarios_dia_semana_new` (
                id, empregoId, versaoJornadaId, diaSemana, ativo, cargaHorariaMinutos,
                entradaIdeal, saidaIntervaloIdeal, voltaIntervaloIdeal, saidaIdeal,
                criadoEm, atualizadoEm
            )
            SELECT
                id, empregoId, versaoJornadaId, diaSemana, ativo, cargaHorariaMinutos,
                entradaIdeal, saidaIntervaloIdeal, voltaIntervaloIdeal, saidaIdeal,
                criadoEm, atualizadoEm
            FROM `horarios_dia_semana`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `horarios_dia_semana`")
        db.execSQL("ALTER TABLE `horarios_dia_semana_new` RENAME TO `horarios_dia_semana`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_horarios_dia_semana_empregoId` ON `horarios_dia_semana` (`empregoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_horarios_dia_semana_versaoJornadaId` ON `horarios_dia_semana` (`versaoJornadaId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_horarios_dia_semana_versaoJornadaId_diaSemana` ON `horarios_dia_semana` (`versaoJornadaId`, `diaSemana`)")
    }
}
