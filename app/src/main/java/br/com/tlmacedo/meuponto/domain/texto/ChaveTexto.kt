package br.com.tlmacedo.meuponto.domain.texto

/** Identifica um texto mostrado à pessoa. Cada assunto declara o seu `enum class … : ChaveTexto`. */
interface ChaveTexto {
    val name: String
}
