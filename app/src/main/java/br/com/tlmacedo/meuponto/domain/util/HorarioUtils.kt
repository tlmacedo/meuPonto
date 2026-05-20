package br.com.tlmacedo.meuponto.domain.util

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val FORMATO_PONTOS = DateTimeFormatter.ofPattern("HH:mm")

fun parsePontosHorarios(json: String): List<LocalTime?> =
    json.split(",").map { if (it == "null") null else LocalTime.parse(it, FORMATO_PONTOS) }

fun serializePontosHorarios(pontos: List<LocalTime?>): String =
    pontos.joinToString(",") { it?.format(FORMATO_PONTOS) ?: "null" }

fun calcularCargaMinutos(pontos: List<LocalTime?>): Int {
    val valid = pontos.filterNotNull()
    var total = 0
    for (i in 0 until valid.size - 1 step 2) {
        val diff = ChronoUnit.MINUTES.between(valid[i], valid[i + 1])
        if (diff > 0) total += diff.toInt()
    }
    return total
}

fun ajustarUltimaSaida(pontos: List<LocalTime?>, targetMinutos: Int): List<LocalTime?> {
    if (pontos.size < 2) return pontos
    val valid = pontos.filterNotNull()
    if (valid.size < 2) return pontos
    var cargaExcetoUltimo = 0
    for (i in 0 until valid.size - 2 step 2) {
        val diff = ChronoUnit.MINUTES.between(valid[i], valid[i + 1])
        if (diff > 0) cargaExcetoUltimo += diff.toInt()
    }
    val ultimaEntrada = valid.getOrNull(valid.size - 2) ?: return pontos
    val minutosUltimoTurno = maxOf(0, targetMinutos - cargaExcetoUltimo)
    val novaSaida = ultimaEntrada.plusMinutes(minutosUltimoTurno.toLong())
    val result = pontos.toMutableList()
    val lastNonNullIndex = result.indexOfLast { it != null }
    if (lastNonNullIndex >= 0) result[lastNonNullIndex] = novaSaida
    return result
}
