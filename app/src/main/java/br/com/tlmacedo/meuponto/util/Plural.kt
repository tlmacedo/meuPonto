// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/util/Plural.kt
package br.com.tlmacedo.meuponto.util

/** "1 cargo" / "2 cargos": número e palavra concordam, sem o "cargo(s)" genérico. */
fun pluralizar(quantidade: Long, singular: String, plural: String): String =
    "$quantidade ${if (quantidade == 1L) singular else plural}"

fun pluralizar(quantidade: Int, singular: String, plural: String): String =
    pluralizar(quantidade.toLong(), singular, plural)
