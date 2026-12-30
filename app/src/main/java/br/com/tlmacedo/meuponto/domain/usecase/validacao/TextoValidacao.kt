package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/** Frases da validação mostradas à pessoa (C-88). Hoje: os erros do nome do emprego (`ValidarEmpregoUseCase`). */
enum class TextoValidacao : ChaveTexto {
    EMPREGO_NOME_OBRIGATORIO,
    EMPREGO_NOME_CURTO,
    EMPREGO_NOME_LONGO,

    /** Argumento: o nome digitado. */
    EMPREGO_NOME_DUPLICADO,
}
