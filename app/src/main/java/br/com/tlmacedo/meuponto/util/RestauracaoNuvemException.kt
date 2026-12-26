package br.com.tlmacedo.meuponto.util

/** Falha na restauração da nuvem cuja mensagem já está pronta para o usuário. */
class RestauracaoNuvemException(message: String, cause: Throwable? = null) : Exception(message, cause)
