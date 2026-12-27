package br.com.tlmacedo.meuponto.domain.model.privacidade

/** Opções de "Bloquear depois de": quanto tempo fora do app até pedir a confirmação de novo. */
enum class TempoParaBloquear(val millis: Long) {
    IMEDIATAMENTE(0),
    UM_MINUTO(60_000),
    CINCO_MINUTOS(300_000),
    QUINZE_MINUTOS(900_000);

    companion object {
        val PADRAO = UM_MINUTO
    }
}
