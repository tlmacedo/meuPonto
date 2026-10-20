package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.DiaDescanso
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Cálculo puro do descanso de uma férias: caminha para trás a partir do dia anterior ao início e para
 * a frente a partir do dia seguinte ao fim enquanto o dia for "sem trabalho".
 *
 * Quem decide o que é "sem trabalho" é a função recebida (`null` = dia de trabalho, que interrompe a
 * sequência); veja `DiasSemTrabalhoProvider`.
 */
object CalcularDescansoFerias {
    /** Teto por lado: proteção contra laços longos (ex.: jornada sem nenhum dia ativo). */
    const val LIMITE_DIAS_POR_LADO = 60

    fun calcular(
        inicio: LocalDate,
        fim: LocalDate,
        tipoDoDia: (LocalDate) -> TipoDiaDescanso?
    ): DescansoFerias {
        val antes = ArrayList<DiaDescanso>()
        var dia = inicio.minusDays(1)
        while (antes.size < LIMITE_DIAS_POR_LADO) {
            val tipo = tipoDoDia(dia) ?: break
            antes += DiaDescanso(dia, tipo)
            dia = dia.minusDays(1)
        }

        val depois = ArrayList<DiaDescanso>()
        dia = fim.plusDays(1)
        while (depois.size < LIMITE_DIAS_POR_LADO) {
            val tipo = tipoDoDia(dia) ?: break
            depois += DiaDescanso(dia, tipo)
            dia = dia.plusDays(1)
        }

        val diasFerias = (ChronoUnit.DAYS.between(inicio, fim) + 1).toInt()
        val daFerias = (0 until diasFerias).map { DiaDescanso(inicio.plusDays(it.toLong()), TipoDiaDescanso.FERIAS) }
        val faixa = antes.reversed() + daFerias + depois
        return DescansoFerias(
            inicio = inicio,
            fim = fim,
            diasFerias = diasFerias,
            antes = antes.size,
            depois = depois.size,
            dias = faixa
        )
    }

    /** Agrega o descanso das férias de um ciclo (união dos dias; ver [DescansoDoCiclo]). */
    fun doCiclo(ferias: List<DescansoFerias>): DescansoDoCiclo = DescansoDoCiclo(ferias)
}
