package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlin.math.abs

/**
 * Recalcula a horaConsiderada dos pontos de um dia.
 */
class RecalcularPontosDiaUseCase @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val obterContextoJornadaDiaUseCase: ObterContextoJornadaDiaUseCase
) {

    suspend operator fun invoke(
        empregoId: Long,
        data: LocalDate
    ): RecalcularPontosResultado {
        return try {
            val contexto = obterContexto(empregoId, data)
                ?: return RecalcularPontosResultado.ContextoNaoEncontrado(
                    empregoId = empregoId,
                    data = data,
                    motivo = "Não foi possível obter o contexto da jornada para o dia."
                )

            val pontos = pontoRepository
                .buscarPorEmpregoEData(empregoId, data)
                .sortedWith(
                    compareBy<Ponto> { it.dataHora }
                        .thenBy { it.id }
                )

            if (pontos.isEmpty()) {
                return RecalcularPontosResultado.SemPontos(
                    empregoId = empregoId,
                    data = data
                )
            }

            val pontosNormalizados = calcularPontosNormalizados(
                pontos = pontos,
                contexto = contexto
            )

            var atualizados = 0
            val detalhes = mutableListOf<RecalcularPontosDetalhe>()

            pontosNormalizados.forEachIndexed { index, normalizado ->
                val ponto = normalizado.ponto
                val novaHoraConsiderada = normalizado.horaConsideradaNova

                val precisaAtualizar = ponto.horaConsiderada != novaHoraConsiderada

                if (precisaAtualizar) {
                    pontoRepository.atualizar(
                        ponto.copy(
                            horaConsiderada = novaHoraConsiderada
                        )
                    )

                    atualizados++
                }

                detalhes.add(
                    RecalcularPontosDetalhe(
                        pontoId = ponto.id,
                        indiceHumano = index + 1,
                        horaReal = ponto.hora,
                        horaConsideradaAnterior = ponto.horaConsiderada,
                        horaConsideradaNova = novaHoraConsiderada,
                        atualizado = precisaAtualizar,
                        recebeuTolerancia = normalizado.recebeuTolerancia
                    )
                )
            }

            val pontoComTolerancia = pontosNormalizados
                .firstOrNull { it.recebeuTolerancia }
                ?.ponto
                ?.id

            Timber.i(
                "Hora considerada recalculada: empregoId=$empregoId, data=$data, " +
                        "pontos=${pontos.size}, atualizados=$atualizados, " +
                        "pontoComTolerancia=$pontoComTolerancia"
            )

            RecalcularPontosResultado.Sucesso(
                empregoId = empregoId,
                data = data,
                totalPontos = pontos.size,
                pontosAtualizados = atualizados,
                pontoComToleranciaId = pontoComTolerancia,
                detalhes = detalhes
            )
        } catch (e: Exception) {
            Timber.e(e, "Erro ao recalcular horaConsiderada dos pontos do dia")
            RecalcularPontosResultado.Erro(
                mensagem = e.message ?: "Erro ao recalcular hora considerada."
            )
        }
    }

    /**
     * Versão pura do cálculo, útil para testes unitários.
     */
    fun calcularSemPersistir(
        pontos: List<Ponto>,
        contexto: ContextoJornadaDia
    ): List<Ponto> {
        return calcularPontosNormalizados(
            pontos = pontos.sortedWith(
                compareBy<Ponto> { it.dataHora }
                    .thenBy { it.id }
            ),
            contexto = contexto
        ).map { normalizado ->
            normalizado.ponto.copy(
                horaConsiderada = normalizado.horaConsideradaNova
            )
        }
    }

    private fun calcularPontosNormalizados(
        pontos: List<Ponto>,
        contexto: ContextoJornadaDia
    ): List<PontoNormalizado> {
        if (pontos.isEmpty()) return emptyList()

        val pontoComTolerancia = selecionarPontoQueRecebeTolerancia(
            pontos = pontos,
            intervaloMinimoMinutos = contexto.intervaloMinimoMinutos,
            toleranciaVoltaIntervaloMinutos = contexto.toleranciaVoltaIntervaloMinutos,
            saidaIntervaloIdeal = contexto.saidaIntervaloIdeal
        )

        return pontos.map { ponto ->
            val recebeuTolerancia = pontoComTolerancia?.entradaAtual?.id == ponto.id

            val novaHoraConsiderada = if (recebeuTolerancia) {
                pontoComTolerancia?.horaConsideradaCalculada ?: ponto.hora
            } else {
                ponto.hora
            }

            PontoNormalizado(
                ponto = ponto,
                horaConsideradaNova = novaHoraConsiderada,
                recebeuTolerancia = recebeuTolerancia
            )
        }
    }

    private fun selecionarPontoQueRecebeTolerancia(
        pontos: List<Ponto>,
        intervaloMinimoMinutos: Int,
        toleranciaVoltaIntervaloMinutos: Int,
        saidaIntervaloIdeal: LocalTime?
    ): CandidatoTolerancia? {
        if (pontos.size < 3) return null
        if (intervaloMinimoMinutos <= 0) return null
        if (toleranciaVoltaIntervaloMinutos <= 0) return null

        val turnos = pontos
            .chunked(2)
            .mapIndexed { indiceTurno, par ->
                TurnoBase(
                    indiceTurno = indiceTurno,
                    entrada = par[0],
                    saida = par.getOrNull(1)
                )
            }

        if (turnos.size < 2) return null

        val limiteComTolerancia = intervaloMinimoMinutos + toleranciaVoltaIntervaloMinutos
        val candidatos = mutableListOf<CandidatoTolerancia>()

        for (indiceTurnoAtual in 1 until turnos.size) {
            val turnoAnterior = turnos[indiceTurnoAtual - 1]
            val turnoAtual = turnos[indiceTurnoAtual]

            val saidaAnterior = turnoAnterior.saida ?: continue
            val entradaAtual = turnoAtual.entrada

            val saidaAnteriorDataHora = saidaAnterior.dataHoraReal()
            val entradaAtualDataHora = entradaAtual.dataHoraReal()

            val intervaloRealMinutos = Duration.between(
                saidaAnteriorDataHora,
                entradaAtualDataHora
            )
                .toMinutes()
                .toInt()

            if (intervaloRealMinutos <= intervaloMinimoMinutos) {
                continue
            }

            if (intervaloRealMinutos > limiteComTolerancia) {
                continue
            }

            val horaConsideradaCalculada = saidaAnteriorDataHora
                .plusMinutes(intervaloMinimoMinutos.toLong())
                .toLocalTime()

            val distanciaSaidaIdeal = calcularDistanciaSaidaIdealMinutos(
                saidaReal = saidaAnterior.hora,
                saidaIdeal = saidaIntervaloIdeal
            )

            candidatos.add(
                CandidatoTolerancia(
                    indiceTurnoAtual = indiceTurnoAtual,
                    entradaAtual = entradaAtual,
                    saidaAnterior = saidaAnterior,
                    intervaloRealMinutos = intervaloRealMinutos,
                    distanciaSaidaIdealMinutos = distanciaSaidaIdeal,
                    horaConsideradaCalculada = horaConsideradaCalculada
                )
            )
        }

        return candidatos.minWithOrNull(
            compareBy<CandidatoTolerancia> { it.distanciaSaidaIdealMinutos }
                .thenBy { it.indiceTurnoAtual }
        )
    }

    private fun calcularDistanciaSaidaIdealMinutos(
        saidaReal: LocalTime,
        saidaIdeal: LocalTime?
    ): Int {
        if (saidaIdeal == null) return 0

        return abs(
            Duration.between(saidaIdeal, saidaReal)
                .toMinutes()
                .toInt()
        )
    }

    private suspend fun obterContexto(
        empregoId: Long,
        data: LocalDate
    ): ContextoJornadaDia? {
        return when (val resultado = obterContextoJornadaDiaUseCase(empregoId, data)) {
            is ObterContextoJornadaDiaUseCase.Resultado.Sucesso -> {
                resultado.contexto
            }

            else -> {
                Timber.w(
                    "Contexto de jornada não encontrado para empregoId=$empregoId, data=$data: $resultado"
                )
                null
            }
        }
    }

    private fun Ponto.dataHoraReal(): LocalDateTime {
        return LocalDateTime.of(data, hora)
    }
}

sealed class RecalcularPontosResultado {
    data class Sucesso(
        val empregoId: Long,
        val data: LocalDate,
        val totalPontos: Int,
        val pontosAtualizados: Int,
        val pontoComToleranciaId: Long?,
        val detalhes: List<RecalcularPontosDetalhe>
    ) : RecalcularPontosResultado()

    data class SemPontos(
        val empregoId: Long,
        val data: LocalDate
    ) : RecalcularPontosResultado()

    data class ContextoNaoEncontrado(
        val empregoId: Long,
        val data: LocalDate,
        val motivo: String
    ) : RecalcularPontosResultado()

    data class Erro(
        val mensagem: String
    ) : RecalcularPontosResultado()
}

data class RecalcularPontosDetalhe(
    val pontoId: Long,
    val indiceHumano: Int,
    val horaReal: LocalTime,
    val horaConsideradaAnterior: LocalTime,
    val horaConsideradaNova: LocalTime,
    val atualizado: Boolean,
    val recebeuTolerancia: Boolean
)

private data class TurnoBase(
    val indiceTurno: Int,
    val entrada: Ponto,
    val saida: Ponto?
)

private data class CandidatoTolerancia(
    val indiceTurnoAtual: Int,
    val entradaAtual: Ponto,
    val saidaAnterior: Ponto,
    val intervaloRealMinutos: Int,
    val distanciaSaidaIdealMinutos: Int,
    val horaConsideradaCalculada: LocalTime
)

private data class PontoNormalizado(
    val ponto: Ponto,
    val horaConsideradaNova: LocalTime,
    val recebeuTolerancia: Boolean
)
