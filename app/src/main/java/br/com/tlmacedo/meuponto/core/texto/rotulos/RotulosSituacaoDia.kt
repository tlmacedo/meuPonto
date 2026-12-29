package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosSituacaoDia
import br.com.tlmacedo.meuponto.domain.model.StatusDia
import br.com.tlmacedo.meuponto.domain.model.dia.ClassificacaoDia
import br.com.tlmacedo.meuponto.domain.model.dia.TextoSituacaoDia
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo

/** Rótulo do status de consistência do dia, no idioma do app (C-88). Só as telas leem. */
@StringRes
fun StatusDia.rotuloRes(): Int = when (this) {
    StatusDia.COMPLETO -> R.string.dom_situacao_dia_status_completo
    StatusDia.EM_ANDAMENTO -> R.string.dom_situacao_dia_status_em_andamento
    StatusDia.COMPLETO_SEM_INTERVALO -> R.string.dom_situacao_dia_status_completo_sem_intervalo
    StatusDia.INCOMPLETO -> R.string.dom_situacao_dia_status_incompleto
    StatusDia.SEQUENCIA_INVALIDA -> R.string.dom_situacao_dia_status_sequencia_invalida
    StatusDia.EXCESSO_PONTOS -> R.string.dom_situacao_dia_status_excesso_pontos
    StatusDia.INTERVALO_INSUFICIENTE -> R.string.dom_situacao_dia_status_intervalo_insuficiente
    StatusDia.JORNADA_EXCEDIDA -> R.string.dom_situacao_dia_status_jornada_excedida
    StatusDia.SEM_REGISTRO -> R.string.dom_situacao_dia_status_sem_registro
}

/** Rótulo da situação resumida do dia, no idioma do app (C-88). Só as telas leem. */
@StringRes
fun StatusDiaResumo.rotuloRes(): Int = when (this) {
    StatusDiaResumo.COMPLETO -> R.string.dom_situacao_dia_resumo_completo
    StatusDiaResumo.INCOMPLETO -> R.string.dom_situacao_dia_resumo_incompleto
    StatusDiaResumo.EM_ANDAMENTO -> R.string.dom_situacao_dia_resumo_em_andamento
    StatusDiaResumo.FUTURO -> R.string.dom_situacao_dia_resumo_futuro
    StatusDiaResumo.SEM_REGISTRO -> R.string.dom_situacao_dia_resumo_sem_registro
    StatusDiaResumo.COM_INFORMACOES -> R.string.dom_situacao_dia_resumo_com_informacoes
    StatusDiaResumo.PENDENTE_JUSTIFICATIVA -> R.string.dom_situacao_dia_resumo_pendente_justificativa
    StatusDiaResumo.BLOQUEADO -> R.string.dom_situacao_dia_resumo_bloqueado
    StatusDiaResumo.DESCANSO -> R.string.dom_situacao_dia_resumo_descanso
    StatusDiaResumo.DESCANSO_TRABALHADO -> R.string.dom_situacao_dia_resumo_descanso_trabalhado
    StatusDiaResumo.FOLGA -> R.string.dom_situacao_dia_resumo_folga
    StatusDiaResumo.ABONADO -> R.string.dom_situacao_dia_resumo_abonado
    StatusDiaResumo.FALTA -> R.string.dom_situacao_dia_resumo_falta
    StatusDiaResumo.POSITIVO -> R.string.dom_situacao_dia_resumo_positivo
    StatusDiaResumo.NEGATIVO -> R.string.dom_situacao_dia_resumo_negativo
    StatusDiaResumo.NEUTRO -> R.string.dom_situacao_dia_resumo_neutro
}

/** Rótulo da classificação do dia, no idioma do app (C-88). Só as telas leem. */
@StringRes
fun ClassificacaoDia.rotuloRes(): Int = when (this) {
    ClassificacaoDia.NORMAL -> R.string.dom_situacao_dia_classificacao_normal
    ClassificacaoDia.FOLGA -> R.string.dom_situacao_dia_classificacao_folga
    ClassificacaoDia.DESCANSO -> R.string.dom_situacao_dia_classificacao_descanso
    ClassificacaoDia.AUSENCIA -> R.string.dom_situacao_dia_classificacao_ausencia
}

/**
 * Frase de uma inconsistência de batida do `ResumoDia`, para a tela que resolve com `stringResource` ou
 * `Resources`. É a mesma da tabela: as chaves de inconsistência não levam argumento.
 */
@StringRes
fun TextoSituacaoDia.rotuloRes(): Int = TabelaTextosSituacaoDia.recurso(this)
