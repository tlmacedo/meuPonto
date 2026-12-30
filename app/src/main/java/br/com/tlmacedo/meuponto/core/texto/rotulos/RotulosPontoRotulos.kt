package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto

/** Rótulo do tipo de ponto (entrada ou saída), no idioma do app (C-88): o domínio não conhece `R`. */
@StringRes
fun TipoPonto.rotuloRes(): Int = when (this) {
    TipoPonto.ENTRADA -> R.string.dom_ponto_rotulos_tipo_entrada
    TipoPonto.SAIDA -> R.string.dom_ponto_rotulos_tipo_saida
}

/** Rótulo do motivo de edição do ponto, no idioma do app (C-88). */
@StringRes
fun MotivoEdicao.rotuloRes(): Int = when (this) {
    MotivoEdicao.NENHUM -> R.string.dom_ponto_rotulos_motivo_nenhum
    MotivoEdicao.ESQUECI_REGISTRAR -> R.string.dom_ponto_rotulos_motivo_esqueci_registrar
    MotivoEdicao.ERRO_HORARIO -> R.string.dom_ponto_rotulos_motivo_erro_horario
    MotivoEdicao.SISTEMA_INDISPONIVEL -> R.string.dom_ponto_rotulos_motivo_sistema_indisponivel
    MotivoEdicao.AJUSTE_AUTORIZADO -> R.string.dom_ponto_rotulos_motivo_ajuste_autorizado
    MotivoEdicao.TRABALHO_EXTERNO -> R.string.dom_ponto_rotulos_motivo_trabalho_externo
    MotivoEdicao.HORARIO_FLEXIVEL -> R.string.dom_ponto_rotulos_motivo_horario_flexivel
    MotivoEdicao.FALTA_JUSTIFICADA -> R.string.dom_ponto_rotulos_motivo_falta_justificada
    MotivoEdicao.ATESTADO_MEDICO -> R.string.dom_ponto_rotulos_motivo_atestado_medico
    MotivoEdicao.AJUSTE_NSR -> R.string.dom_ponto_rotulos_motivo_ajuste_nsr
    MotivoEdicao.OUTRO -> R.string.dom_ponto_rotulos_motivo_outro
}

/** Rótulo do estado consolidado do dia de ponto, no idioma do app (C-88). Só as telas leem. */
@StringRes
fun StatusDiaPonto.rotuloRes(): Int = when (this) {
    StatusDiaPonto.NORMAL -> R.string.dom_ponto_rotulos_status_normal
    StatusDiaPonto.EM_ANDAMENTO -> R.string.dom_ponto_rotulos_status_em_andamento
    StatusDiaPonto.INFO -> R.string.dom_ponto_rotulos_status_info
    StatusDiaPonto.COM_PROBLEMAS -> R.string.dom_ponto_rotulos_status_com_problemas
    StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> R.string.dom_ponto_rotulos_status_pendente_justificativa
    StatusDiaPonto.BLOQUEADO -> R.string.dom_ponto_rotulos_status_bloqueado
}
