package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import java.time.LocalDate

/** Deriva os ciclos de férias a partir da admissão e mescla com os ciclos já gravados. */
object GerarCiclosFerias {

    fun gerar(
        empregoId: Long,
        admissao: LocalDate?,
        hoje: LocalDate,
        persistidos: List<CicloFerias>,
        controlarAPartirDe: LocalDate?
    ): List<CicloFerias> {
        val porInicio = persistidos.associateBy { it.inicioAquisitivo }
        val derivados = mutableListOf<CicloFerias>()
        if (admissao != null && !admissao.isAfter(hoje)) {
            var n = 1
            while (true) {
                val inicio = admissao.plusYears(n - 1L)
                if (inicio.isAfter(hoje)) break
                val fimAq = admissao.plusYears(n.toLong()).minusDays(1)
                val base = porInicio[inicio] ?: CicloFerias(
                    id = null, empregoId = empregoId, numero = n,
                    inicioAquisitivo = inicio, fimAquisitivo = fimAq,
                    // Concessivo derivado da admissão (não de fimAq + 1 ano), para não encurtar em fevereiro bissexto.
                    fimConcessivo = admissao.plusYears(n + 1L).minusDays(1)
                )
                derivados += base.copy(numero = n)
                n++
            }
        }
        val inicios = derivados.map { it.inicioAquisitivo }.toSet()
        val extras = persistidos.filter { it.inicioAquisitivo !in inicios }
        return (derivados + extras)
            .sortedBy { it.inicioAquisitivo }
            .mapIndexed { i, c -> c.copy(numero = i + 1) } // numeração única pela ordem de início (inclui ciclos manuais)
            .map { c ->
                c.copy(ignoradoPorCorte = controlarAPartirDe != null && c.inicioAquisitivo.isBefore(controlarAPartirDe))
            }
    }
}
