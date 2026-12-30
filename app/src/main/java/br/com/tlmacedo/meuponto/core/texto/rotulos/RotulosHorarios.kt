package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.AntecedenciaNotificacao
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo

/**
 * Nome completo do dia da semana, no idioma do app (C-88): o domínio não conhece `R`. `DiaSemana.descricao`
 * continua em português fixo, só para o registro de auditoria gravado.
 */
@StringRes
fun DiaSemana.rotuloRes(): Int = when (this) {
    DiaSemana.DOMINGO -> R.string.dom_horarios_dia_domingo
    DiaSemana.SEGUNDA -> R.string.dom_horarios_dia_segunda
    DiaSemana.TERCA -> R.string.dom_horarios_dia_terca
    DiaSemana.QUARTA -> R.string.dom_horarios_dia_quarta
    DiaSemana.QUINTA -> R.string.dom_horarios_dia_quinta
    DiaSemana.SEXTA -> R.string.dom_horarios_dia_sexta
    DiaSemana.SABADO -> R.string.dom_horarios_dia_sabado
}

/** Abreviação de três letras do dia da semana, no idioma do app. */
@StringRes
fun DiaSemana.rotuloCurtoRes(): Int = when (this) {
    DiaSemana.DOMINGO -> R.string.dom_horarios_dia_curto_domingo
    DiaSemana.SEGUNDA -> R.string.dom_horarios_dia_curto_segunda
    DiaSemana.TERCA -> R.string.dom_horarios_dia_curto_terca
    DiaSemana.QUARTA -> R.string.dom_horarios_dia_curto_quarta
    DiaSemana.QUINTA -> R.string.dom_horarios_dia_curto_quinta
    DiaSemana.SEXTA -> R.string.dom_horarios_dia_curto_sexta
    DiaSemana.SABADO -> R.string.dom_horarios_dia_curto_sabado
}

/** Rótulo da antecedência de um alerta ("Alertar em", nas Notificações). */
@StringRes
fun AntecedenciaNotificacao.rotuloRes(): Int = when (this) {
    AntecedenciaNotificacao.NAO_NOTIFICAR -> R.string.dom_horarios_antecedencia_nao_notificar
    AntecedenciaNotificacao.NO_HORARIO -> R.string.dom_horarios_antecedencia_no_horario
    AntecedenciaNotificacao.CINCO -> R.string.dom_horarios_antecedencia_5_minutos
    AntecedenciaNotificacao.DEZ -> R.string.dom_horarios_antecedencia_10_minutos
    AntecedenciaNotificacao.QUINZE -> R.string.dom_horarios_antecedencia_15_minutos
    AntecedenciaNotificacao.VINTE -> R.string.dom_horarios_antecedencia_20_minutos
    AntecedenciaNotificacao.TRINTA -> R.string.dom_horarios_antecedencia_30_minutos
    AntecedenciaNotificacao.SESSENTA -> R.string.dom_horarios_antecedencia_1_hora
}

/** Rótulo do período do backup automático. */
@StringRes
fun BackupPeriodo.rotuloRes(): Int = when (this) {
    BackupPeriodo.DIARIO -> R.string.dom_horarios_backup_periodo_diario
    BackupPeriodo.SEMANAL -> R.string.dom_horarios_backup_periodo_semanal
    BackupPeriodo.MENSAL -> R.string.dom_horarios_backup_periodo_mensal
}
