package br.com.tlmacedo.meuponto.domain.texto

/**
 * Texto que o domínio devolve sem conhecer a frase: a chave e os argumentos. A frase é resolvida fora do
 * domínio (C-88), no idioma do app.
 *
 * [args]: String, Int, Long ou outro TextoDominio. [quantidade] preenchida pede plural.
 */
data class TextoDominio(val chave: ChaveTexto, val args: List<Any> = emptyList(), val quantidade: Int? = null)

/** Texto desta chave, com os argumentos na ordem dos marcadores do recurso (`%1$s`, `%2$d`…). */
fun ChaveTexto.texto(vararg args: Any): TextoDominio = TextoDominio(this, args.toList())

/** Texto no plural desta chave: [quantidade] escolhe a forma; os argumentos seguem a ordem do recurso. */
fun ChaveTexto.plural(quantidade: Int, vararg args: Any): TextoDominio = TextoDominio(this, args.toList(), quantidade)

/** Para log: "TextoAjuste.EXCLUSAO_FALHOU[5]". Nunca vai para a tela. */
fun TextoDominio.paraLog(): String {
    val argumentos = args.joinToString(", ") { if (it is TextoDominio) it.paraLog() else it.toString() }
    return "${chave::class.simpleName}.${chave.name}[$argumentos]"
}
