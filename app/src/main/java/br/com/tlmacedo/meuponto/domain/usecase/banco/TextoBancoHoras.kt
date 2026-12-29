package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos de erro e aviso do banco de horas (C-88). A frase de cada chave fica em
 * `strings_dom_banco_horas.xml`, ligada por `TabelaTextosBancoHoras`.
 */
enum class TextoBancoHoras : ChaveTexto {
    VERSAO_JORNADA_NAO_ENCONTRADA,
    BANCO_NAO_HABILITADO,
    INICIO_CICLO_NAO_CONFIGURADO,
    FIM_CICLO_NAO_CALCULADO,
    PROXIMO_CICLO_NAO_CALCULADO,
    CICLO_NAO_CONFIGURADO,
    NENHUM_CICLO_RETROATIVO,

    /** Plural. Argumento: quantidade de ciclos criados. */
    CICLOS_RETROATIVOS_CRIADOS,
    ERRO_DESCONHECIDO,

    /** Argumento: a mensagem crua da exceção inesperada, mostrada como hoje (sem frase em volta). */
    ERRO_COM_MENSAGEM,
    CICLO_ENCERROU_ONTEM,

    /** Argumento: dias desde o vencimento. */
    CICLO_ENCERROU_HA_DIAS,
    CICLO_ENCERRA_HOJE,
    CICLO_ENCERRA_AMANHA,

    /** Argumento: dias que faltam. */
    CICLO_ENCERRA_EM_DIAS,
}
