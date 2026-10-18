package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/**
 * Monta o predicado síncrono "a data é descanso semanal ou feriado?" usado na regra do art. 134 §3º
 * (início das férias nos 2 dias que antecedem descanso/feriado).
 *
 * Os dados são assíncronos; por isso [para] pré-carrega os feriados do ano de referência e dos dois
 * seguintes e os dias de descanso da jornada vigente, e devolve um lambda que fecha sobre os conjuntos.
 * Datas fora dessa janela só são avaliadas pelo descanso semanal.
 */
class DescansoOuFeriadoProvider @Inject constructor(
    private val feriadoRepository: FeriadoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository
) {
    suspend fun para(empregoId: Long, hoje: LocalDate = LocalDate.now()): (LocalDate) -> Boolean {
        val diasDeDescanso = carregarDiasDeDescanso(empregoId, hoje)
        val datasDeFeriado = carregarFeriados(empregoId, hoje)
        return { data -> data.dayOfWeek in diasDeDescanso || data in datasDeFeriado }
    }

    private suspend fun carregarDiasDeDescanso(empregoId: Long, hoje: LocalDate): Set<DayOfWeek> {
        val fimDeSemana = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        val versao = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, hoje) ?: return fimDeSemana
        val horarios = horarioDiaSemanaRepository.buscarPorVersaoJornada(versao.id)
        // Sem horários cadastrados: assume sábado e domingo como descanso.
        if (horarios.isEmpty()) return fimDeSemana
        val comExpediente = horarios.filter { it.ativo && it.cargaHorariaMinutos > 0 }.map { it.diaSemana }.toSet()
        return DiaSemana.entries.filter { it !in comExpediente }.map { it.javaDayOfWeek }.toSet()
    }

    private suspend fun carregarFeriados(empregoId: Long, hoje: LocalDate): Set<LocalDate> {
        val anos = hoje.year..(hoje.year + 2)
        return feriadoRepository.buscarTodosAtivos()
            .filter { it.ativo && (it.isFolga || it.isPonte) && it.aplicavelPara(empregoId) }
            .flatMap { f -> anos.mapNotNull { f.getDataParaAno(it) } }
            .toSet()
    }
}
