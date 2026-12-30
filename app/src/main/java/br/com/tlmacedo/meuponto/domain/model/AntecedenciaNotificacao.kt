package br.com.tlmacedo.meuponto.domain.model

/** Antecedência de um alerta, em minutos. O rótulo de tela fica em `rotuloRes()` (C-88): o domínio não conhece `R`. */
enum class AntecedenciaNotificacao(val minutos: Int) {
    NAO_NOTIFICAR(-1),
    NO_HORARIO(0),
    CINCO(5),
    DEZ(10),
    QUINZE(15),
    VINTE(20),
    TRINTA(30),
    SESSENTA(60);

    companion object {
        fun fromMinutos(min: Int): AntecedenciaNotificacao =
            entries.find { it.minutos == min } ?: NO_HORARIO
    }
}
