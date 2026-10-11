// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/notificacao/TomMensagem.kt
package br.com.tlmacedo.meuponto.domain.model.notificacao

/**
 * Tom de uma mensagem do catálogo. Avisos ([SeveridadeNotificacao.ALERTA] e
 * [SeveridadeNotificacao.CRITICA]) só podem ser [SERIO].
 */
enum class TomMensagem {
    SERIO,
    ENGRACADO;

    companion object {
        fun from(valor: String?): TomMensagem? =
            entries.firstOrNull { it.name.equals(valor?.trim(), ignoreCase = true) }
    }
}

/** Preferência do usuário sobre o estilo das mensagens de lembrete. */
enum class TomMensagensNotificacao {
    SERIAS,
    MISTURAR,
    ENGRACADAS;

    companion object {
        fun from(valor: String?): TomMensagensNotificacao =
            entries.firstOrNull { it.name.equals(valor?.trim(), ignoreCase = true) } ?: MISTURAR
    }
}
