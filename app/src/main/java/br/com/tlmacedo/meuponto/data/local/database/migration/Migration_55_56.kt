package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration

/**
 * Cria configurações de notificações por emprego para que backup/restauração
 * preserve preferências de lembretes e alertas.
 */
val MIGRATION_55_56 = Migration(55, 56) { db ->
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `configuracoes_notificacao_emprego` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `empregoId` INTEGER NOT NULL,
            `horaComecaAtivo` INTEGER NOT NULL DEFAULT 1,
            `entradaAntesMinutos` INTEGER NOT NULL DEFAULT 0,
            `entradaNoHorarioAtivo` INTEGER NOT NULL DEFAULT 1,
            `entradaDepoisMinutos` INTEGER NOT NULL DEFAULT 0,
            `horaIntervaloAtivo` INTEGER NOT NULL DEFAULT 0,
            `intervaloAntesMinutos` INTEGER NOT NULL DEFAULT 0,
            `intervaloNoHorarioAtivo` INTEGER NOT NULL DEFAULT 1,
            `intervaloDepoisMinutos` INTEGER NOT NULL DEFAULT 0,
            `horaRetornarAtivo` INTEGER NOT NULL DEFAULT 1,
            `retornoAntesMinutos` INTEGER NOT NULL DEFAULT 10,
            `retornoNoHorarioAtivo` INTEGER NOT NULL DEFAULT 1,
            `retornoDepoisMinutos` INTEGER NOT NULL DEFAULT 0,
            `horaIrCasaAtivo` INTEGER NOT NULL DEFAULT 1,
            `saidaAntesMinutos` INTEGER NOT NULL DEFAULT 10,
            `saidaNoHorarioAtivo` INTEGER NOT NULL DEFAULT 1,
            `saidaDepoisMinutos` INTEGER NOT NULL DEFAULT 0,
            `jornadaCompletaAtivo` INTEGER NOT NULL DEFAULT 1,
            `bancoHorasPositivoAtivo` INTEGER NOT NULL DEFAULT 1,
            `turnoMaximoExcedidoAtivo` INTEGER NOT NULL DEFAULT 1,
            `turnoMaximoAntecedenciaMinutos` INTEGER NOT NULL DEFAULT 20,
            `jornadaMaximaExcedidaAtivo` INTEGER NOT NULL DEFAULT 1,
            `jornadaMaximaAntecedenciaMinutos` INTEGER NOT NULL DEFAULT 20,
            `tocarIncessantemente` INTEGER NOT NULL DEFAULT 0,
            `permitirVerAgendadas` INTEGER NOT NULL DEFAULT 0,
            `criadoEm` TEXT NOT NULL,
            `atualizadoEm` TEXT NOT NULL,
            FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent()
    )
    db.execSQL(
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_configuracoes_notificacao_emprego_empregoId` ON `configuracoes_notificacao_emprego` (`empregoId`)"
    )
}
