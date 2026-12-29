package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos fixos do espelho de ponto em PDF (C-88): cabeçalho, cartões do resumo, tabela de dias e selos de motivo.
 * A frase de cada chave fica em `res/values/strings_dom_pdf_espelho.xml`, ligada por `TabelaTextosPdfEspelho`.
 */
enum class TextoPdfEspelho : ChaveTexto {
    // Cabeçalho da página
    /** Argumento: nome do emprego, como a pessoa digitou. */
    EMPRESA,
    STATUS_CONSOLIDADO,
    STATUS_NAO_CONSOLIDADO,
    /** Argumento: número da página (Int). */
    PAGINA,

    // Cartões do resumo do período
    HORAS_PERIODO,
    HORAS_TRABALHADAS,
    AUSENCIAS,
    TOLERANCIAS,
    BANCO_INICIAL,
    SALDO_MES,
    BANCO_FINAL,

    // Eventos de saldo do banco de horas
    EVENTOS_SALDO_TITULO,
    EVENTO_REINICIO,
    /** Plural. Argumento: quantos eventos não couberam na lista (Int). */
    EVENTOS_A_MAIS,

    // Cabeçalho da tabela de dias
    COLUNA_DATA,
    COLUNA_ENTRADA,
    COLUNA_SAIDA,
    COLUNA_TRABALHADO,
    COLUNA_SALDO,
    COLUNA_BANCO,

    // Bloco do dia
    SEM_MARCACOES,
    /** Argumento: tempo abonado já formatado. */
    ABONO,
    RESUMO,
    /** Argumentos: sinal ("+" ou "-") e duração compacta já formatada. */
    TOLERANCIA_TURNO,

    // Selo de motivo do dia
    MOTIVO_DIA_FUTURO,
    MOTIVO_FERIAS,
    MOTIVO_ATESTADO,
    MOTIVO_DAY_OFF,
    MOTIVO_FALTA_JUSTIFICADA,
    MOTIVO_FALTA_INJUSTIFICADA,
    /** Argumento: nome do feriado. */
    MOTIVO_FERIADO,
    MOTIVO_FOLGA_SEMANAL,
}
