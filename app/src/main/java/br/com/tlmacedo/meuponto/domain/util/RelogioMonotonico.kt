package br.com.tlmacedo.meuponto.domain.util

/**
 * Relógio que só anda para a frente, em milissegundos. Mede tempo decorrido sem ser afetado por
 * mudanças na hora do aparelho; não serve para saber que horas são.
 */
fun interface RelogioMonotonico {
    fun agora(): Long
}
