package br.com.tlmacedo.meuponto.domain.model

enum class AntecedenciaNotificacao(val minutos: Int, val label: String) {
    NAO_NOTIFICAR(-1, "Não notificar"),
    NO_HORARIO(0, "No horário"),
    CINCO(5, "5 minutos antes"),
    DEZ(10, "10 minutos antes"),
    QUINZE(15, "15 minutos antes"),
    VINTE(20, "20 minutos antes"),
    TRINTA(30, "30 minutos antes"),
    SESSENTA(60, "1 hora antes");

    companion object {
        fun fromMinutos(min: Int): AntecedenciaNotificacao =
            entries.find { it.minutos == min } ?: NO_HORARIO
    }
}

enum class AtrasoNotificacao(val minutos: Int, val label: String) {
    NAO_NOTIFICAR(-1, "Não notificar depois"),
    CINCO(5, "5 minutos depois"),
    DEZ(10, "10 minutos depois"),
    QUINZE(15, "15 minutos depois"),
    VINTE(20, "20 minutos depois"),
    TRINTA(30, "30 minutos depois");

    companion object {
        fun fromMinutos(min: Int): AtrasoNotificacao =
            entries.find { it.minutos == min } ?: NAO_NOTIFICAR
    }
}
