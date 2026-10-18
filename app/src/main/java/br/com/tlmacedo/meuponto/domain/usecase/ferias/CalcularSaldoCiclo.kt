package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.FaltaDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Saldo e estado de um ciclo de férias (puro). */
object CalcularSaldoCiclo {

    /**
     * Faltas injustificadas ativas que contam no período aquisitivo do [ciclo], uma linha por ausência,
     * recortadas ao período e ordenadas pelo primeiro dia. É a ÚNICA regra da contagem: [contarFaltas]
     * é a soma dos dias desta lista.
     */
    fun faltasDoCiclo(ciclo: CicloFerias, ausencias: List<Ausencia>): List<FaltaDoCiclo> =
        ausencias
            .filter { it.ativo && it.tipo == TipoAusencia.Falta.Injustificada }
            .mapNotNull { a ->
                val ini = maxOf(a.dataInicio, ciclo.inicioAquisitivo)
                val fim = minOf(a.dataFim, ciclo.fimAquisitivo)
                if (fim.isBefore(ini)) null
                else FaltaDoCiclo(
                    ausenciaId = a.id,
                    primeiroDia = ini,
                    ultimoDia = fim,
                    dias = (ChronoUnit.DAYS.between(ini, fim) + 1).toInt(),
                    motivo = a.observacao?.trim()?.takeIf { it.isNotEmpty() }
                )
            }
            .sortedBy { it.primeiroDia }

    /** Dias de falta injustificada dentro do período aquisitivo do ciclo (soma de [faltasDoCiclo]). */
    fun contarFaltas(ciclo: CicloFerias, ausencias: List<Ausencia>): Int =
        faltasDoCiclo(ciclo, ausencias).sumOf { it.dias }

    /**
     * Saldo do [ciclo].
     *
     * ATENÇÃO: o chamador deve passar SÓ as férias do ciclo em [ausenciasFerias]. Esta função não
     * filtra férias pelo período do ciclo; férias de outros ciclos entrariam em gozados/marcados.
     * [ausenciasFaltas] pode conter todas as faltas: a contagem já se restringe ao período aquisitivo
     * (ver [contarFaltas]).
     */
    fun saldo(
        ciclo: CicloFerias,
        ausenciasFerias: List<Ausencia>,
        ausenciasFaltas: List<Ausencia>,
        hoje: LocalDate
    ): SaldoCiclo {
        val faltas = ciclo.faltasAjuste ?: contarFaltas(ciclo, ausenciasFaltas)
        val ativas = ausenciasFerias.filter { it.ativo && it.tipo == TipoAusencia.Ferias }
        var gozados = 0
        var marcados = 0
        ativas.forEach { a ->
            val total = diasNoIntervalo(a.dataInicio, a.dataFim, a.dataInicio, a.dataFim)
            val ateHoje = diasNoIntervalo(a.dataInicio, a.dataFim, LocalDate.MIN, hoje)
            gozados += ateHoje
            marcados += total - ateHoje
        }
        return SaldoCiclo(
            diasDeDireito = RegrasFerias.diasDeDireito(faltas),
            faltasConsideradas = faltas,
            gozados = gozados,
            marcados = marcados,
            vendidos = ciclo.diasVendidos
        )
    }

    fun estado(ciclo: CicloFerias, saldo: SaldoCiclo, hoje: LocalDate): EstadoCiclo = when {
        ciclo.estaIgnorado -> EstadoCiclo.IGNORADO
        !hoje.isAfter(ciclo.fimAquisitivo) -> EstadoCiclo.EM_AQUISICAO
        saldo.diasDeDireito == 0 -> EstadoCiclo.SEM_DIREITO
        saldo.restante == 0 -> EstadoCiclo.QUITADO
        hoje.isAfter(ciclo.fimConcessivo) -> EstadoCiclo.VENCIDO
        saldo.consumidos == 0 -> EstadoCiclo.DISPONIVEL
        else -> EstadoCiclo.PARCIAL
    }

    /** Dias (inclusivos) da interseção de [aIni, aFim] com [bIni, bFim]. */
    private fun diasNoIntervalo(aIni: LocalDate, aFim: LocalDate, bIni: LocalDate, bFim: LocalDate): Int {
        val ini = maxOf(aIni, bIni)
        val fim = minOf(aFim, bFim)
        return if (fim.isBefore(ini)) 0 else (ChronoUnit.DAYS.between(ini, fim) + 1).toInt()
    }
}
