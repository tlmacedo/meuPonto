package br.com.tlmacedo.meuponto.domain.model.dia

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases da situação do dia que o `ResumoDia` devolve (C-88): tipo do dia, subtítulo e inconsistências de
 * batida. A frase de cada chave fica em `res/values/strings_dom_situacao_dia.xml`, ligada por
 * `TabelaTextosSituacaoDia`.
 */
enum class TextoSituacaoDia : ChaveTexto {
    // Tipo do dia (descricaoTipoDia e tituloResumo)
    DIA_NORMAL,

    /**
     * Rótulo da ausência do dia, recebido pronto como argumento (`TipoAusencia.descricao`). Ponte até o PR 15
     * do C-88 (rótulos de ausência), que troca o argumento pelo texto do próprio tipo.
     */
    ROTULO_DA_AUSENCIA,

    // Subtítulo do resumo (subtituloResumo)
    FOLGA_SEMANAL,
    NENHUM_PONTO_REGISTRADO,
    JORNADA_REGISTRADA,
    PERIODO_DE_FERIAS,
    FERIADO,
    AUSENCIA_POR_ATESTADO,
    AUSENCIA_PARCIAL_POR_DECLARACAO,
    DAY_OFF_ABONADO,
    COMPENSACAO_COM_BANCO,
    FALTA_JUSTIFICADA,
    FALTA_INJUSTIFICADA,

    // Inconsistências de batida (listaInconsistencias)
    ENTRADA_AUSENTE,
    RETORNO_INTERVALO_AUSENTE,
    SAIDA_INTERVALO_AUSENTE,
    SAIDA_AUSENTE,
    INTERVALO_INVERTIDO,
}
