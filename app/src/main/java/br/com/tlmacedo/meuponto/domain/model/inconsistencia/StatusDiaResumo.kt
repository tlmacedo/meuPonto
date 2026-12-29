package br.com.tlmacedo.meuponto.domain.model.inconsistencia

/** Situação resumida do dia. O rótulo fica em `RotulosSituacaoDia` (`rotuloRes()`), fora do domínio (C-88). */
enum class StatusDiaResumo(val isConsistente: Boolean) {
    COMPLETO(true),
    INCOMPLETO(false),
    EM_ANDAMENTO(true),
    FUTURO(true),
    SEM_REGISTRO(true),
    COM_INFORMACOES(true),
    PENDENTE_JUSTIFICATIVA(false),
    BLOQUEADO(false),
    DESCANSO(true),
    DESCANSO_TRABALHADO(true),
    FOLGA(true),
    ABONADO(true),
    FALTA(false),
    POSITIVO(true),
    NEGATIVO(true),
    NEUTRO(true)
}