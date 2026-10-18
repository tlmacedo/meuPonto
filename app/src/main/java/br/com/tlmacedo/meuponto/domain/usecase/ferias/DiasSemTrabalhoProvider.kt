package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/**
 * Monta o classificador "que tipo de dia sem trabalho é esta data?" usado no descanso das férias.
 *
 * Diferente do [DescansoOuFeriadoProvider] (predicado do art. 134 §3º, que continua como está), este
 * devolve o motivo do dia e considera também as ausências do emprego. Tudo é carregado uma única vez
 * por chamada de [para]; o lambda devolvido não faz consultas.
 *
 * Um dia é "sem trabalho" quando:
 * - um dia da semana está inativo na versão da jornada vigente NAQUELA data;
 * - há feriado ativo aplicável ao emprego (nacional, facultativo, ponte; estadual e municipal só se a UF e o
 *   município do emprego forem conhecidos, o que hoje o app não guarda: ficam de fora, como no resto do app);
 * - uma ausência ativa de Folga, Day off, Férias, Diminuir banco, Falta justificada, Atestado ou Feriado cobre o dia.
 * Falta injustificada, Declaração, Abono e Treinamento são dia de trabalho.
 */
class DiasSemTrabalhoProvider @Inject constructor(
    private val feriadoRepository: FeriadoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository
) {
    /**
     * @param ausencias ausências do emprego (as inativas são ignoradas aqui)
     * @param de primeira data que será consultada com precisão (ausências e feriados fora de [de, ate] são ignorados)
     * @param ate última data consultada com precisão
     */
    suspend fun para(
        empregoId: Long,
        ausencias: List<Ausencia>,
        de: LocalDate,
        ate: LocalDate
    ): (LocalDate) -> TipoDiaDescanso? {
        val porData = HashMap<LocalDate, TipoDiaDescanso>()

        // Feriados entram primeiro; ausências vencem em caso de coincidência pela prioridade.
        carregarFeriados(empregoId, de, ate).forEach { porData[it] = TipoDiaDescanso.FERIADO }
        ausencias.filter { it.ativo }.mapNotNull { a -> tipoDaAusencia(a)?.let { a to it } }
            .forEach { (a, tipo) ->
                var dia = maxOf(a.dataInicio, de)
                val fim = minOf(a.dataFim, ate)
                while (!dia.isAfter(fim)) {
                    val atual = porData[dia]
                    if (atual == null || PRIORIDADE.indexOf(tipo) < PRIORIDADE.indexOf(atual)) porData[dia] = tipo
                    dia = dia.plusDays(1)
                }
            }

        val jornada = carregarJornada(empregoId, de, ate)
        return { data -> porData[data] ?: if (jornada.semExpediente(data)) TipoDiaDescanso.FIM_DE_SEMANA else null }
    }

    private suspend fun carregarFeriados(empregoId: Long, de: LocalDate, ate: LocalDate): Set<LocalDate> =
        feriadoRepository.buscarTodosAtivos()
            .filter { it.ativo && (it.isFolga || it.isPonte) && it.aplicavelPara(empregoId) }
            .flatMap { f -> (de.year..ate.year).mapNotNull { f.getDataParaAno(it) } }
            .filter { !it.isBefore(de) && !it.isAfter(ate) }
            .toSet()

    private suspend fun carregarJornada(empregoId: Long, de: LocalDate, ate: LocalDate): JornadaPorData {
        val relevantes = versaoJornadaRepository.listarPorEmprego(empregoId)
            .filter { !it.dataInicio.isAfter(ate) && (it.dataFim == null || !it.dataFim.isBefore(de)) }
        val semExpedientePorVersao = relevantes.associate { v ->
            val horarios = horarioDiaSemanaRepository.buscarPorVersaoJornada(v.id)
            // Sem horários cadastrados: assume sábado e domingo sem expediente.
            val inativos = if (horarios.isEmpty()) {
                FIM_DE_SEMANA
            } else {
                val comExpediente = horarios.filter { it.ativo && it.cargaHorariaMinutos > 0 }.map { it.diaSemana }.toSet()
                DiaSemana.entries.filter { it !in comExpediente }.map { it.javaDayOfWeek }.toSet()
            }
            v to inativos
        }
        return JornadaPorData(semExpedientePorVersao)
    }

    private class JornadaPorData(private val porVersao: Map<VersaoJornada, Set<DayOfWeek>>) {
        fun semExpediente(data: LocalDate): Boolean {
            val versao = porVersao.keys
                .filter { !it.dataInicio.isAfter(data) && (it.dataFim == null || !it.dataFim.isBefore(data)) }
                .maxByOrNull { it.dataInicio }
            return data.dayOfWeek in (versao?.let { porVersao[it] } ?: FIM_DE_SEMANA)
        }
    }

    private fun tipoDaAusencia(ausencia: Ausencia): TipoDiaDescanso? = when (val tipo = ausencia.tipo) {
        TipoAusencia.Ferias -> TipoDiaDescanso.FERIAS
        TipoAusencia.CompensacaoBanco -> TipoDiaDescanso.BANCO_DE_HORAS
        // Folga de compensação desconta do banco, como em Ausencia.descontaDoBancoEfetivo.
        TipoAusencia.Folga ->
            if (ausencia.descontaDoBancoEfetivo) TipoDiaDescanso.BANCO_DE_HORAS else TipoDiaDescanso.FOLGA
        TipoAusencia.DayOff -> TipoDiaDescanso.FOLGA
        TipoAusencia.Falta.Justificada, TipoAusencia.Atestado -> TipoDiaDescanso.FALTA_JUSTIFICADA
        is TipoAusencia.Feriado -> TipoDiaDescanso.FERIADO
        else -> null
    }

    private companion object {
        val FIM_DE_SEMANA = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

        /** Quando mais de um tipo cobre o dia, vence o primeiro desta lista. */
        val PRIORIDADE = listOf(
            TipoDiaDescanso.FERIAS,
            TipoDiaDescanso.BANCO_DE_HORAS,
            TipoDiaDescanso.FOLGA,
            TipoDiaDescanso.FALTA_JUSTIFICADA,
            TipoDiaDescanso.FERIADO,
            TipoDiaDescanso.FIM_DE_SEMANA
        )
    }
}
