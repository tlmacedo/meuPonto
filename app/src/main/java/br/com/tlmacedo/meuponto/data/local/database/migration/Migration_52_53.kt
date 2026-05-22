// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/migration/Migration_52_53.kt
package br.com.tlmacedo.meuponto.data.local.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_52_53 = object : Migration(52, 53) {
    override fun migrate(db: SupportSQLiteDatabase) {

        // ── Novas colunas em chamados ────────────────────────────────────────
        db.execSQL("ALTER TABLE chamados ADD COLUMN severidade TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN area TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN responsavelQA TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN responsavelDev TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN buildEncontrado TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN buildAlvo TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN resultadoAtual TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN resultadoEsperado TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN hipoteseInicial TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN causaRaiz TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN solucaoAplicada TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN criteriosAceite TEXT")
        db.execSQL("ALTER TABLE chamados ADD COLUMN versaoCorrigida TEXT")

        // ── Migrar tipo (coluna "categoria") para TipoChamado ────────────────
        db.execSQL(
            """
            UPDATE chamados SET categoria = CASE categoria
                WHEN 'SUGESTAO'       THEN 'FEATURE'
                WHEN 'DUVIDA'         THEN 'SUPORTE'
                WHEN 'SUPORTE_TECNICO' THEN 'SUPORTE'
                WHEN 'OUTRO'          THEN 'SUPORTE'
                WHEN 'DESEMPENHO'     THEN 'PERFORMANCE'
                ELSE categoria
            END
            """.trimIndent()
        )

        // ── Migrar prioridade para P0–P4 ─────────────────────────────────────
        db.execSQL(
            """
            UPDATE chamados SET prioridade = CASE prioridade
                WHEN 'CRITICA' THEN 'P0_AGORA'
                WHEN 'ALTA'    THEN 'P1_PROXIMA_BUILD'
                WHEN 'MEDIA'   THEN 'P2_BACKLOG_CURTO'
                WHEN 'BAIXA'   THEN 'P3_BACKLOG'
                WHEN 'NORMAL'  THEN 'P3_BACKLOG'
                ELSE 'P3_BACKLOG'
            END
            """.trimIndent()
        )

        // ── Migrar status legados para novos equivalentes ─────────────────────
        db.execSQL(
            """
            UPDATE chamados SET status = CASE status
                WHEN 'EM_PROGRESSO'      THEN 'EM_DESENVOLVIMENTO'
                WHEN 'EM_ANALISE'        THEN 'EM_TRIAGEM_QA'
                WHEN 'AGUARDANDO_USUARIO' THEN 'PRECISA_EVIDENCIAS'
                WHEN 'RESOLVIDO'         THEN 'VALIDADO'
                WHEN 'FECHADO'           THEN 'CONCLUIDO'
                ELSE status
            END
            """.trimIndent()
        )

        // ── Migrar status no histórico de chamados também ─────────────────────
        db.execSQL(
            """
            UPDATE historico_chamados SET statusNovo = CASE statusNovo
                WHEN 'EM_PROGRESSO'      THEN 'EM_DESENVOLVIMENTO'
                WHEN 'EM_ANALISE'        THEN 'EM_TRIAGEM_QA'
                WHEN 'AGUARDANDO_USUARIO' THEN 'PRECISA_EVIDENCIAS'
                WHEN 'RESOLVIDO'         THEN 'VALIDADO'
                WHEN 'FECHADO'           THEN 'CONCLUIDO'
                ELSE statusNovo
            END
            """.trimIndent()
        )

        db.execSQL(
            """
            UPDATE historico_chamados SET statusAnterior = CASE statusAnterior
                WHEN 'EM_PROGRESSO'      THEN 'EM_DESENVOLVIMENTO'
                WHEN 'EM_ANALISE'        THEN 'EM_TRIAGEM_QA'
                WHEN 'AGUARDANDO_USUARIO' THEN 'PRECISA_EVIDENCIAS'
                WHEN 'RESOLVIDO'         THEN 'VALIDADO'
                WHEN 'FECHADO'           THEN 'CONCLUIDO'
                ELSE statusAnterior
            END WHERE statusAnterior IS NOT NULL
            """.trimIndent()
        )
    }
}
