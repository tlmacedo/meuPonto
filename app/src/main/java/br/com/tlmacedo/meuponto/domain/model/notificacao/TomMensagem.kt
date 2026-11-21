// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/notificacao/TomMensagem.kt
package br.com.tlmacedo.meuponto.domain.model.notificacao

/**
 * Tom de uma mensagem do catálogo. Qualquer severidade aceita qualquer tom (decisão do dono em 2026-11-21);
 * quem quer avisos sempre sérios escolhe [TomMensagensNotificacao.SERIAS].
 */
enum class TomMensagem {
    SERIO,
    ENGRACADO,
    SARCASTICO;

    companion object {
        fun from(valor: String?): TomMensagem? =
            entries.firstOrNull { it.name.equals(valor?.trim(), ignoreCase = true) }
    }
}

/** Preferência do usuário sobre o estilo das mensagens de lembrete. */
enum class TomMensagensNotificacao {
    SERIAS,
    MISTURAR,
    ENGRACADAS,
    SARCASTICAS;

    companion object {
        /** Estilo padrão (decisão do dono em 2026-11-21): vale para quem nunca escolheu e para valor inválido. */
        val PADRAO = SARCASTICAS

        fun from(valor: String?): TomMensagensNotificacao =
            entries.firstOrNull { it.name.equals(valor?.trim(), ignoreCase = true) } ?: PADRAO
    }
}
