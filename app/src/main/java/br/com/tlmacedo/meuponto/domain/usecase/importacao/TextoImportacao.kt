package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos de erro da leitura do extrato do Ponto Fácil (C-88). A frase de cada chave fica em
 * `strings_dom_importacao.xml`, ligada por `TabelaTextosImportacao`.
 *
 * Descrições de pendência, observações e motivos da importação assistida não estão aqui: são gravados no
 * log de importação e no banco, e ficam como texto fixo até o plano dos textos gravados.
 */
enum class TextoImportacao : ChaveTexto {
    /** Argumentos: tamanho do arquivo em MB e limite em MB. */
    ARQUIVO_MUITO_GRANDE,

    /** Argumento: caminho da entrada que falta dentro do ZIP. */
    ENTRADA_AUSENTE_NO_ZIP,

    /** Argumento: a causa (`Throwable.comoArgumento()`). */
    LEITURA_FALHOU,
    ARQUIVO_NAO_RECONHECIDO,
}
