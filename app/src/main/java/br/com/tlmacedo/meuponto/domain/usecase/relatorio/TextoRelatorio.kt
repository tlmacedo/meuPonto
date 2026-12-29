package br.com.tlmacedo.meuponto.domain.usecase.relatorio

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos dos relatórios que saem do app (C-88): títulos do espelho, erros de geração, linhas do CSV e o texto de
 * "Compartilhar o dia". A frase de cada chave fica em `res/values/strings_dom_relatorio.xml`, ligada por
 * `TabelaTextosRelatorio`. Separador (`;`), ordem das colunas e codificação do CSV não mudam com o idioma.
 */
enum class TextoRelatorio : ChaveTexto {
    // Títulos do relatório (CSV e PDF)
    TITULO_ESPELHO,
    TITULO_ESPELHO_PERIODO_RH,
    TITULO_ESPELHO_CICLO_BANCO,
    TITULO_RESUMO_PERIODO,

    // Erros ao gerar o relatório
    ERRO_SEM_JORNADA_VIGENTE,
    ERRO_BANCO_NAO_HABILITADO,
    ERRO_INICIO_CICLO_NAO_CONFIGURADO,
    ERRO_PERIODO_CICLO_NAO_CONFIGURADO,
    ERRO_REFERENCIA_ANTES_DO_CICLO,
    ERRO_DATA_FINAL_ANTERIOR,

    // Ocorrências fixas
    /** Dia útil passado sem ponto e sem ausência (saldo neutro, 0h). Usado no CSV e no PDF do espelho. */
    SEM_REGISTRO,
    /** Dia com hora extra sem nenhuma observação nos pontos. */
    SEM_JUSTIFICATIVA,

    // Linhas do CSV (o `;` que separa as colunas faz parte da frase)
    /** Argumento: título do relatório, já escapado. */
    CSV_LINHA_RELATORIO,
    /** Argumento: nome técnico do tipo de relatório (não traduzido). */
    CSV_LINHA_TIPO,
    /** Argumentos: data inicial e data final, já formatadas. */
    CSV_LINHA_PERIODO,
    /** Argumento: data e hora da geração, já formatadas. */
    CSV_LINHA_GERADO_EM,
    CSV_LINHA_CODIFICACAO,
    CSV_LINHA_SEPARADOR,
    /** Cabeçalho das colunas, um texto só com os `;` dentro. */
    CSV_CABECALHO,

    // "Compartilhar o dia"
    COMPARTILHAR_SEM_REGISTROS,
    /** Argumento: descrição da ausência do dia. */
    COMPARTILHAR_DIA,
    /** Argumento: turnos do dia já formatados e unidos. */
    COMPARTILHAR_HORARIOS,
    /** Argumento: duração já formatada. */
    COMPARTILHAR_ABONADO,
    /** Argumento: duração já formatada. */
    COMPARTILHAR_TRABALHADO,
    /** Argumento: saldo com sinal, já formatado. */
    COMPARTILHAR_SALDO_DIA,
    /** Argumento: saldo com sinal, já formatado. */
    COMPARTILHAR_BANCO_HORAS,
    /** Argumentos: data formatada e nome curto do dia da semana. */
    COMPARTILHAR_CABECALHO,
    /** Argumento: duração real do intervalo. */
    COMPARTILHAR_INTERVALO,
    /** Argumentos: duração real e duração considerada do intervalo. */
    COMPARTILHAR_INTERVALO_CONSIDERADO,
    COMPARTILHAR_EM_ANDAMENTO,
}
