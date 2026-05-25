package br.com.tlmacedo.meuponto.domain.model.notificacao

import java.time.LocalDate
import java.time.LocalDateTime

enum class TipoNotificacaoDia(val id: String, val titulo: String) {
    INICIO("inicio", "Hora de começar"),
    INTERVALO("intervalo", "Hora do intervalo"),
    RETORNO("retorno", "Hora de retornar"),
    SAIDA("saida", "Hora de ir para casa")
}

enum class StatusNotificacaoDia {
    AGENDADA,
    CANCELADA,
    INDISPONIVEL,
    DISPARADA
}

data class NotificacaoDia(
    val tipo: TipoNotificacaoDia,
    val data: LocalDate,
    val horario: LocalDateTime?,
    val mensagem: String,
    val status: StatusNotificacaoDia,
    val motivo: String? = null
)
