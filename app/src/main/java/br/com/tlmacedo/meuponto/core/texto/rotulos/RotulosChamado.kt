package br.com.tlmacedo.meuponto.core.texto.rotulos

import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.chamado.CategoriaChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado

/** Rótulo da categoria do chamado (C-88): o domínio não conhece `R`. */
@StringRes
fun CategoriaChamado.rotuloRes(): Int = when (this) {
    CategoriaChamado.BUG -> R.string.dom_chamado_categoria_bug
    CategoriaChamado.SUGESTAO -> R.string.dom_chamado_categoria_sugestao
    CategoriaChamado.SUPORTE -> R.string.dom_chamado_categoria_suporte
    CategoriaChamado.DUVIDA -> R.string.dom_chamado_categoria_duvida
    CategoriaChamado.DESEMPENHO -> R.string.dom_chamado_categoria_desempenho
    CategoriaChamado.OUTRO -> R.string.dom_chamado_categoria_outro
    CategoriaChamado.SUPORTE_TECNICO -> R.string.dom_chamado_categoria_suporte_tecnico
}

/** Rótulo da prioridade do chamado (C-88). */
@StringRes
fun PrioridadeChamado.rotuloRes(): Int = when (this) {
    PrioridadeChamado.BAIXA -> R.string.dom_chamado_prioridade_baixa
    PrioridadeChamado.MEDIA -> R.string.dom_chamado_prioridade_media
    PrioridadeChamado.ALTA -> R.string.dom_chamado_prioridade_alta
    PrioridadeChamado.CRITICA -> R.string.dom_chamado_prioridade_critica
}

/** Rótulo do status do chamado (C-88). */
@StringRes
fun StatusChamado.rotuloRes(): Int = when (this) {
    StatusChamado.ABERTO -> R.string.dom_chamado_status_aberto
    StatusChamado.PACOTE_EXPORTADO -> R.string.dom_chamado_status_pacote_exportado
    StatusChamado.ENVIADO_PARA_EQUIPE -> R.string.dom_chamado_status_enviado_para_equipe
    StatusChamado.EM_ANALISE -> R.string.dom_chamado_status_em_analise
    StatusChamado.AGUARDANDO_USUARIO -> R.string.dom_chamado_status_aguardando_usuario
    StatusChamado.RESPONDIDO_PELO_USUARIO -> R.string.dom_chamado_status_respondido_pelo_usuario
    StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO -> R.string.dom_chamado_status_resolvido_aguardando_versao
    StatusChamado.AGUARDANDO_VALIDACAO_USUARIO -> R.string.dom_chamado_status_aguardando_validacao_usuario
    StatusChamado.REABERTO -> R.string.dom_chamado_status_reaberto
    StatusChamado.RESOLVIDO -> R.string.dom_chamado_status_resolvido
    StatusChamado.CANCELADO -> R.string.dom_chamado_status_cancelado
}
