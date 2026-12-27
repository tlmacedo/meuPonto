package br.com.tlmacedo.meuponto.util

/**
 * Falha na restauração da nuvem cuja mensagem já está pronta para o usuário.
 *
 * @property bancoFechado a falha veio depois de o banco ser fechado: o app só volta a funcionar
 * depois de reiniciar, mesmo sem a restauração ter concluído.
 */
class RestauracaoNuvemException(
    message: String,
    cause: Throwable? = null,
    val bancoFechado: Boolean = false,
) : Exception(message, cause)
