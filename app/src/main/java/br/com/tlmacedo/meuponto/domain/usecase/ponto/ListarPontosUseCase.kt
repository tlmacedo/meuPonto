package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class ListarPontosUseCase @Inject constructor(
    private val pontoRepository: PontoRepository
) {
    data class PontoComDetalhes(
        val ponto: Ponto,
        val indice: Int,
        val duracaoDesdeAnteriorMinutos: Long?,
        val isEntrada: Boolean,
        val isUltimoDoDia: Boolean
    )

    data class DiaComPontos(
        val data: LocalDate,
        val pontos: List<PontoComDetalhes>,
        val totalTrabalhadoMinutos: Long,
        val isCompleto: Boolean
    ) {
        val totalTrabalhadoFormatado: String
            get() = totalTrabalhadoMinutos.minutosParaHoraMinuto()
    }

    fun observarPorData(empregoId: Long, data: LocalDate): Flow<DiaComPontos> {
        return pontoRepository.observarPorEmpregoEData(empregoId, data)
            .map { pontos -> processarPontosDoDia(data, pontos) }
    }

    fun observarPorPeriodo(
        empregoId: Long,
        dataInicio: LocalDate,
        dataFim: LocalDate
    ): Flow<List<DiaComPontos>> {
        return pontoRepository.observarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim)
            .map { pontos ->
                pontos.groupBy { it.data }
                    .map { (data, pontosDoDia) -> processarPontosDoDia(data, pontosDoDia) }
                    .sortedByDescending { it.data }
            }
    }

    suspend fun buscarPorData(empregoId: Long, data: LocalDate): DiaComPontos {
        val pontos = pontoRepository.buscarPorEmpregoEData(empregoId, data)
        return processarPontosDoDia(data, pontos)
    }

    private fun processarPontosDoDia(data: LocalDate, pontos: List<Ponto>): DiaComPontos {
        val pontosOrdenados = pontos.sortedBy { it.dataHora }
        val pontosComDetalhes = pontosOrdenados.mapIndexed { index, ponto ->
            val duracaoDesdeAnterior = if (index > 0) {
                ChronoUnit.MINUTES.between(
                    pontosOrdenados[index - 1].dataHoraEfetiva,
                    ponto.dataHoraEfetiva
                )
            } else null

            val isEntrada = index % 2 == 0

            PontoComDetalhes(
                ponto = ponto,
                indice = index,
                duracaoDesdeAnteriorMinutos = duracaoDesdeAnterior,
                isEntrada = isEntrada,
                isUltimoDoDia = index == pontosOrdenados.lastIndex
            )
        }

        val totalTrabalhado = calcularTempoTrabalhado(pontosOrdenados)
        val isCompleto = pontosOrdenados.size >= 2 && pontosOrdenados.size % 2 == 0

        return DiaComPontos(
            data = data,
            pontos = pontosComDetalhes,
            totalTrabalhadoMinutos = totalTrabalhado,
            isCompleto = isCompleto
        )
    }

    private fun calcularTempoTrabalhado(pontos: List<Ponto>): Long {
        if (pontos.size < 2) return 0L

        var totalMinutos = 0L
        var i = 0

        while (i < pontos.size - 1) {
            val entrada = pontos[i]
            val saida = pontos[i + 1]
            totalMinutos += ChronoUnit.MINUTES.between(
                entrada.dataHoraEfetiva,
                saida.dataHoraEfetiva
            )
            i += 2
        }

        return totalMinutos
    }
}
