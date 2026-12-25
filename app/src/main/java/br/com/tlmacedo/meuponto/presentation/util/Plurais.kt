package br.com.tlmacedo.meuponto.presentation.util

/**
 * Quantidade a passar ao escolher a forma de um `plurals`: só 1 é singular. Sem isso, o Android trata o
 * zero como singular em pt-BR ("0 backup"), e o app sempre mostrou "0 backups".
 */
fun formaPlural(quantidade: Int): Int = if (quantidade == 1) 1 else 2
