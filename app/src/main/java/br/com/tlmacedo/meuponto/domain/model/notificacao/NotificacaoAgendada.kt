package br.com.tlmacedo.meuponto.domain.model.notificacao

import java.time.LocalDate
import java.time.LocalDateTime

data class NotificacaoAgendada(
    val tipo: TipoNotificacaoDia,
    val data: LocalDate,
    val horarioBase: LocalDateTime,
    val offsetMinutos: Int,
    val horarioNotificacao: LocalDateTime,
    val mensagem: String,
    val status: StatusNotificacaoAgendada
)

enum class StatusNotificacaoAgendada {
    AGENDADA,
    DISPARADA,
    CANCELADA,
    INDISPONIVEL
}
