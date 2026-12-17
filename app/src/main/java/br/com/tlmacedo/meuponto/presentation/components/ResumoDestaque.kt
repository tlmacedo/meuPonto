// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoDestaque.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

/** O número grande do resumo: o que ele é, o valor e o texto ao lado. */
internal data class DestaqueResumo(
    val rotulo: String,
    val valor: String,
    val complemento: String? = null,
)

/** Dados já calculados pela Home; aqui só se escolhe o que mostrar (nenhuma regra de cálculo). */
internal data class EntradaDestaque(
    val turnoDesde: LocalDateTime?,
    val intervaloDesde: LocalDateTime?,
    val ausencia: String?,
    val classificacao: String?,
    val temPontos: Boolean,
    val isHoje: Boolean,
    val minutosComputados: Int,
    val jornadaMinutos: Int,
    val saldoMinutos: Int,
    val temAbono: Boolean,
    val calculando: Boolean,
    // C-78: turnos já fechados do dia, somados ao turno em andamento no número grande.
    val turnosFechadosMinutos: Int = 0,
)

private const val DIA_COMUM = "Dia Útil"

internal fun destaqueResumo(e: EntradaDestaque, agora: LocalDateTime): DestaqueResumo {
    // O tipo do dia só aparece quando foge do comum (decisão do dono, 2026-12-14).
    fun comTipo(rotulo: String) =
        e.classificacao?.takeIf { it != DIA_COMUM }?.let { "$rotulo · $it" } ?: rotulo

    return when {
        e.calculando -> DestaqueResumo(comTipo("Trabalhado"), VALOR_CALCULANDO)
        // C-78: total do dia ao vivo (fechados + aberto), sem o texto do turno (escolha do dono).
        e.turnoDesde != null -> DestaqueResumo(
            comTipo("Trabalhado hoje"),
            cronometro(e.turnoDesde, agora, e.turnosFechadosMinutos * 60L)
        )
        e.intervaloDesde != null -> DestaqueResumo(
            comTipo("Em intervalo há"),
            cronometro(e.intervaloDesde, agora),
            "saiu às ${e.intervaloDesde.format(DateFormatters.HORA)}"
        )
        e.ausencia != null -> DestaqueResumo("${e.ausencia} · sem jornada obrigatória", "—")
        !e.temPontos && e.jornadaMinutos > 0 -> DestaqueResumo(
            comTipo(if (e.isHoje) "Jornada de hoje" else "Jornada do dia"),
            formatarMinutos(e.jornadaMinutos)
        )
        else -> DestaqueResumo(
            // Com abono o número inclui horas não trabalhadas.
            comTipo(if (e.temAbono) "Total computado" else "Trabalhado"),
            formatarMinutos(e.minutosComputados),
            when {
                !e.temPontos || e.jornadaMinutos <= 0 || e.temAbono -> null
                e.saldoMinutos < 0 -> "faltam ${formatarMinutos(-e.saldoMinutos)}"
                else -> "jornada completa"
            }
        )
    }
}

internal const val VALOR_CALCULANDO = "--h --min"

/**
 * HH:MM:SS desde [inicio], somado a [jaContados]; o trecho em andamento nunca é negativo, caso a
 * batida esteja à frente do relógio.
 */
private fun cronometro(inicio: LocalDateTime, agora: LocalDateTime, jaContados: Long = 0): String {
    val s = jaContados + Duration.between(inicio, agora).seconds.coerceAtLeast(0)
    return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s % 3600 / 60, s % 60)
}
