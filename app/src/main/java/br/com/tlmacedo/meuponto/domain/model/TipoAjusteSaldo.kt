// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/TipoAjusteSaldo.kt
package br.com.tlmacedo.meuponto.domain.model

/**
 * Enum que representa os tipos de ajuste de saldo no banco de horas.
 *
 * @property descricao Descrição legível do tipo
 * @property emoji Emoji representativo para UI
 *
 * @author Thiago
 * @since 11.0.0
 */
enum class TipoAjusteSaldo(
    val descricao: String,
    val emoji: String
) {
    /** Ajuste manual feito pelo usuário */
    MANUAL("Ajuste Manual", "✏️"),

    /** Correção de erro em registro anterior */
    CORRECAO("Correção", "🔧"),

    /** Migração de dados de outro sistema/app */
    MIGRACAO("Migração", "📦"),

    /** Saldo inicial ao cadastrar emprego */
    SALDO_INICIAL("Saldo Inicial", "🏁"),

    /** Zeramento legado do banco de horas, mantido por compatibilidade com registros antigos */
    ZERAR_BANCO("Zerar Banco", "♻️"),

    /** Zeramento automático do banco de horas gerado no fechamento de ciclo */
    ZERAR_BANCO_AUTOMATICO("Zerar Banco Automático", "♻️"),

    /** Zeramento manual do banco de horas feito pelo usuário com justificativa */
    ZERAR_BANCO_MANUAL("Zerar Banco Manual", "🧹"),

    /** Compensação de banco de horas */
    COMPENSACAO("Compensação", "⚖️"),

    /** Abono/bonificação */
    ABONO("Abono", "🎁"),

    /** Desconto/penalidade */
    DESCONTO("Desconto", "➖"),

    /** Registro informativo de importação ou anotação sem impacto no saldo */
    INFORMATIVO("Informativo", "ℹ️"),

    /** Ajuste gerado pela conciliação de excedentes com o extrato oficial */
    CONCILIACAO_EXCEDENTE("Conciliação de excedente", "⚖️"),

    /** Outros ajustes não categorizados */
    OUTRO("Outro", "📝");

    companion object {
        /**
         * Retorna o tipo pelo nome, com fallback para MANUAL.
         */
        fun fromName(name: String?): TipoAjusteSaldo =
            when (name) {
                // Compatibilidade com registros antigos salvos antes da separação
                "ZERAR_BANCO" -> ZERAR_BANCO_AUTOMATICO
                else -> entries.find { it.name == name } ?: MANUAL
            }

        /**
         * Tipos disponíveis para seleção manual pelo usuário.
         */
        val disponiveisParaUsuario: List<TipoAjusteSaldo>
            get() = listOf(
                SALDO_INICIAL,
                ZERAR_BANCO_MANUAL,
                MANUAL,
                CORRECAO,
                COMPENSACAO,
                ABONO,
                DESCONTO,
                OUTRO
            )
    }
}
