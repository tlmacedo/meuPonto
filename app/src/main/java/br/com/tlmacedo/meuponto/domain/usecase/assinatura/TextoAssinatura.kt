package br.com.tlmacedo.meuponto.domain.usecase.assinatura

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases da compra de assinatura mostradas à pessoa (C-88). A frase em si fica em
 * `res/values/strings_dom_assinatura.xml`, ligada pela `TabelaTextosAssinatura`.
 */
enum class TextoAssinatura : ChaveTexto {
    COMPRA_CANCELADA,
    SERVICO_INDISPONIVEL,
    BILLING_INDISPONIVEL,
    PRODUTO_INDISPONIVEL,
    PRODUTO_JA_COMPRADO,
    COMPRA_NAO_ABRIU,
    COMPRA_FALHOU,
}
