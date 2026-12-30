package br.com.tlmacedo.meuponto.domain.usecase.emprego

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Textos dos casos de uso de emprego (C-88, PR 22). A frase fica em `strings_dom_emprego.xml`; o domínio só
 * devolve a chave. Todas levam um argumento: a causa da falha (`e.comoArgumento()`).
 */
enum class TextoEmprego : ChaveTexto {
    ARQUIVAR_FALHOU,
    DESARQUIVAR_FALHOU,
    ATUALIZAR_FALHOU,
    CRIAR_FALHOU,
    EXCLUIR_FALHOU,
    OBTER_ATIVO_FALHOU,
    OBTER_FALHOU,
    TROCAR_ATIVO_FALHOU,
}
