package br.com.tlmacedo.meuponto.domain.texto

/**
 * Falha do domínio com frase própria. A mensagem da exceção é só para log ([paraLog]); quem mostra o erro
 * resolve [texto] no primeiro ponto em que ele vira `String`.
 */
class FalhaDominio(val texto: TextoDominio, cause: Throwable? = null) : Exception(texto.paraLog(), cause)

/** `Result.failure` com uma [FalhaDominio] deste texto. */
fun <T> TextoDominio.comoFalha(causa: Throwable? = null): Result<T> = Result.failure(FalhaDominio(this, causa))

/** Argumento para "Não foi possível X: <causa>": o TextoDominio da falha, ou `message.toString()` (como hoje). */
fun Throwable.comoArgumento(): Any = if (this is FalhaDominio) texto else message.toString()
