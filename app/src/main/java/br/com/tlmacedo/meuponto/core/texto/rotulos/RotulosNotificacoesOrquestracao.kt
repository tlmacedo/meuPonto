package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.notificacao.AcaoNotificacao

/** Rótulo do botão de ação da notificação (C-88, PR 27): o domínio não conhece `R`. */
@StringRes
fun AcaoNotificacao.rotuloRes(): Int = when (this) {
    AcaoNotificacao.REGISTRAR_ENTRADA -> R.string.dom_notificacoes_orquestracao_acao_registrar_entrada
    AcaoNotificacao.REGISTRAR_SAIDA_INTERVALO -> R.string.dom_notificacoes_orquestracao_acao_registrar_saida_intervalo
    AcaoNotificacao.REGISTRAR_VOLTA_INTERVALO -> R.string.dom_notificacoes_orquestracao_acao_registrar_volta_intervalo
    AcaoNotificacao.REGISTRAR_SAIDA -> R.string.dom_notificacoes_orquestracao_acao_registrar_saida
    AcaoNotificacao.VER_RESUMO_DIA -> R.string.dom_notificacoes_orquestracao_acao_ver_resumo_dia
    AcaoNotificacao.VER_BANCO_HORAS -> R.string.dom_notificacoes_orquestracao_acao_ver_banco_horas
    AcaoNotificacao.VER_JORNADA -> R.string.dom_notificacoes_orquestracao_acao_ver_jornada
    AcaoNotificacao.VER_REGRAS -> R.string.dom_notificacoes_orquestracao_acao_ver_regras
    AcaoNotificacao.JUSTIFICAR -> R.string.dom_notificacoes_orquestracao_acao_justificar
    AcaoNotificacao.ADIAR_LEMBRETE -> R.string.dom_notificacoes_orquestracao_acao_adiar_lembrete
}
