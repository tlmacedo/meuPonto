// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/TipoAjusteSaldo.kt
package br.com.tlmacedo.meuponto.domain.model

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Enum que representa os tipos de ajuste de saldo no banco de horas.
 *
 * O rótulo não fica aqui (C-88): a constante é a própria chave do texto. A tela usa `rotuloRes()`; documento
 * gerado e registro gravado resolvem `tipo.texto()` pela porta `Textos`.
 *
 * @property emoji Emoji representativo para UI
 *
 * @author Thiago
 * @since 11.0.0
 */
enum class TipoAjusteSaldo(
    val emoji: String
) : ChaveTexto {
    /** Ajuste manual feito pelo usuário */
    MANUAL("✏️"),

    /** Correção de erro em registro anterior */
    CORRECAO("🔧"),

    /** Migração de dados de outro sistema/app */
    MIGRACAO("📦"),

    /** Saldo inicial ao cadastrar emprego */
    SALDO_INICIAL("🏁"),

    /** Zeramento legado do banco de horas, mantido por compatibilidade com registros antigos */
    ZERAR_BANCO("♻️"),

    /** Zeramento automático do banco de horas gerado no fechamento de ciclo */
    ZERAR_BANCO_AUTOMATICO("♻️"),

    /** Zeramento manual do banco de horas feito pelo usuário com justificativa */
    ZERAR_BANCO_MANUAL("🧹"),

    /** Compensação de banco de horas */
    COMPENSACAO("⚖️"),

    /** Abono/bonificação */
    ABONO("🎁"),

    /** Desconto/penalidade */
    DESCONTO("➖"),

    /** Registro informativo de importação ou anotação sem impacto no saldo */
    INFORMATIVO("ℹ️"),

    /** Ajuste gerado pela conciliação de excedentes com o extrato oficial */
    CONCILIACAO_EXCEDENTE("⚖️"),

    /** Outros ajustes não categorizados */
    OUTRO("📝");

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
