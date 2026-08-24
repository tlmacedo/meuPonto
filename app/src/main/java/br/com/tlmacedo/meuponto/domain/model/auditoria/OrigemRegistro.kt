package br.com.tlmacedo.meuponto.domain.model.auditoria

enum class OrigemRegistro {
    MANUAL,
    ATALHO_ANDROID,
    WIDGET,
    WEAR,
    NOTIFICACAO,
    OCR,
    IMPORTACAO,
    SINCRONIZACAO;

    /**
     * Registro rápido: feito sem UI guiada (widget 1x1 ou relógio Wear OS), sem tempo
     * hábil para obter um fix de GPS confiável em segundo plano.
     */
    val isRegistroRapido: Boolean
        get() = this == WIDGET || this == WEAR
}