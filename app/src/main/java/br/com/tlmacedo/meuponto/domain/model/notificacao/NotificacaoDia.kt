package br.com.tlmacedo.meuponto.domain.model.notificacao

import java.time.LocalDate
import java.time.LocalDateTime

enum class TipoNotificacaoDia(val id: String, val titulo: String) {
    INICIO("inicio", "Hora de começar"),
    INTERVALO("intervalo", "Hora do intervalo"),
    RETORNO("retorno", "Hora de retornar"),
    SAIDA("saida", "Hora de ir para casa"),
    TURNO_MAXIMO("turno_maximo", "Turno máximo permitido"),
    JORNADA_MAXIMA("jornada_maxima", "Jornada máxima permitida"),

    /**
     * Aviso único de descanso entre jornadas: o início do dia cai antes de a
     * interjornada mínima se completar. Fica por último para não alterar o
     * ordinal (usado em requestCode/ids de notificação) dos tipos existentes.
     */
    ENTRE_JORNADAS("entre_jornadas", "Descanso entre jornadas")
}

enum class TipoNotificacaoPonto {
    ENTRADA_ANTES,
    ENTRADA_NO_HORARIO,
    ENTRADA_DEPOIS,

    SAIDA_INTERVALO_ANTES,
    SAIDA_INTERVALO_NO_HORARIO,
    SAIDA_INTERVALO_DEPOIS,

    VOLTA_INTERVALO_ANTES,
    VOLTA_INTERVALO_NO_HORARIO,
    VOLTA_INTERVALO_DEPOIS,

    SAIDA_CASA_ANTES,
    SAIDA_CASA_NO_HORARIO,
    SAIDA_CASA_DEPOIS,

    JORNADA_COMPLETA,
    SALDO_POSITIVO,
    SALDO_NEGATIVO,
    TURNO_MAXIMO_SEM_INTERVALO_PROXIMO,
    JORNADA_MAXIMA_PROXIMA,
    ENTRE_JORNADAS
}

enum class SeveridadeNotificacao {
    INFO,
    LEMBRETE,
    ALERTA,
    CRITICA
}

/**
 * Ação oferecida na notificação. O rótulo do botão fica em recurso (`rotuloRes()` em
 * `core/texto/rotulos/RotulosNotificacoesOrquestracao.kt`): o domínio não conhece `R`. A constante é gravada e
 * lida pelo nome (catálogo, alarme e lista do dia); não renomear nem reordenar.
 */
enum class AcaoNotificacao {
    REGISTRAR_ENTRADA,
    REGISTRAR_SAIDA_INTERVALO,
    REGISTRAR_VOLTA_INTERVALO,
    REGISTRAR_SAIDA,
    VER_RESUMO_DIA,
    VER_BANCO_HORAS,
    VER_JORNADA,
    VER_REGRAS,
    JUSTIFICAR,
    ADIAR_LEMBRETE
}

data class ModeloMensagemNotificacao(
    val tipo: TipoNotificacaoPonto,
    val titulo: String,
    val corpo: String,
    val severidade: SeveridadeNotificacao,
    val acaoPrincipal: AcaoNotificacao,
    val acaoSecundaria: AcaoNotificacao? = null,
    val id: String = "",
    val tom: TomMensagem = TomMensagem.SERIO,
    val peso: Int = 1
)

data class VariaveisMensagemNotificacao(
    val nome: String = "Tudo bem",
    val horarioEntrada: String = "--:--",
    val horarioSaidaIntervalo: String = "--:--",
    val horarioVoltaIntervalo: String = "--:--",
    val horarioSaida: String = "--:--",
    val minutos: String = "0 minutos",
    val saldoDia: String = "00h 00min",
    val saldoBanco: String = "00h 00min",
    val tempoTrabalhado: String = "00h 00min",
    val tempoRestante: String = "0 minutos",
    val tempoIntervalo: String = "0 minutos",
    val limiteTurnoSemIntervalo: String = "00h 00min",
    val limiteJornadaDia: String = "00h 00min",
    val tempoDescansoEntreJornadas: String = "00h 00min",
    val proximaEntradaPermitida: String = "--:--",
    val empresaApelido: String = "seu trabalho"
)

data class MensagemNotificacaoRenderizada(
    val tipo: TipoNotificacaoPonto,
    val titulo: String,
    val corpo: String,
    val severidade: SeveridadeNotificacao,
    val acaoPrincipal: AcaoNotificacao,
    val acaoSecundaria: AcaoNotificacao? = null
) {
    val acoes: List<AcaoNotificacao>
        get() = listOfNotNull(acaoPrincipal, acaoSecundaria)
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
    val motivo: String? = null,
    val tipoMensagem: TipoNotificacaoPonto? = null,
    val titulo: String = tipo.titulo,
    val acoes: List<AcaoNotificacao> = emptyList()
)
