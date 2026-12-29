package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos de erro e aviso do ajuste de saldo (C-88). A frase de cada chave fica em `strings_dom_ajuste.xml`,
 * ligada por `TabelaTextosAjuste`.
 */
enum class TextoAjuste : ChaveTexto {
    EXCLUSAO_FALHOU,
    VERIFICACAO_INDISPONIVEL,
    BLOQUEADO_POR_CONCILIACAO,
    VALOR_ZERO,
    JUSTIFICATIVA_OBRIGATORIA,

    /** Argumento: mínimo de caracteres. */
    JUSTIFICATIVA_CURTA,

    /** Argumento: máximo de caracteres. */
    JUSTIFICATIVA_LONGA,
    DATA_FUTURA,

    /** Argumento: limite em horas. */
    VALOR_ACIMA_DO_LIMITE,
    EMPREGO_INVALIDO,

    /** Argumento: a causa (`Throwable.comoArgumento()`). */
    SALDO_INICIAL_FALHOU,
}
