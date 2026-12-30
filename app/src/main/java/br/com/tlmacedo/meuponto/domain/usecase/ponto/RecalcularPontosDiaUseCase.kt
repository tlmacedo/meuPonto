package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.domain.usecase.jornada.ObterContextoJornadaDiaUseCase
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Recalcula a horaConsiderada dos pontos de um dia.
 *
 * Documentação técnica: este caso de uso materializa no ponto a hora que será
 * considerada pelos cálculos. Ele deve preservar a data/hora real do registro,
 * pois o usuário precisa enxergar o que foi batido de fato, enquanto o cálculo
 * usa a horaConsiderada para refletir tolerâncias autorizadas.
 *
 * Ordem dos pontos: competência (`data`) e, dentro dela, o instante real
 * (`dataHora`). O ponto após a meia-noite continua sendo o último do dia do turno.
 *
 * A regra é especialmente sensível para retorno de almoço: a tolerância pode
 * afetar apenas um par elegível por dia, e a atualização da hora considerada
 * deve acompanhar exatamente essa seleção para evitar divergência entre tela,
 * resumo e banco de horas.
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
                    motivo = textoTecnico("Não foi possível obter o contexto da jornada para o dia.")
                )

            val pontos = pontoRepository
                .buscarPorEmpregoEData(empregoId, data)
                .sortedWith(
                    /*
                     * Competência manda (data), e dentro dela vale o instante real
                     * (dataHora). Ordenar por data + hora jogava o ponto da madrugada
                     * (data = dia do turno, hora = 00:33) para o INÍCIO do dia
                     * (CHM-20261114-6DC1A4B5). Equivale a medir os minutos desde o início
                     * da competência (00:33 do dia seguinte = 24:33).
                     */
                    compareBy<Ponto> { it.data }
                        .thenBy { it.dataHora }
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
                mensagem = e.message ?: textoTecnico("Erro ao recalcular hora considerada.")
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
            saidaIntervaloIdeal = contexto.saidaIntervaloIdeal,
            toleranciaAplicadaPrimeiroIntervalo = contexto.toleranciaAplicadaPrimeiroIntervalo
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
        saidaIntervaloIdeal: LocalTime?,
        toleranciaAplicadaPrimeiroIntervalo: Boolean
    ): CandidatoTolerancia? {
        /*
         * SelecionarIntervaloPrincipal.selecionarParaTolerancia já cobre:
         *
         * - mínimo exato ou tolerância desativada -> null (nenhum ajuste);
         * - intervalo principal dentro da tolerância -> ele mesmo;
         * - intervalo principal acima da tolerância -> transfere o abono
         *   para o primeiro par elegível seguinte no mesmo dia (ex.: lanche,
         *   jantar, saída com retorno), aplicado uma única vez por dia.
         */
        val intervaloEscolhido =
            SelecionarIntervaloPrincipal.selecionarParaTolerancia(
                pontos = pontos,
                intervaloMinimoMinutos = intervaloMinimoMinutos,
                toleranciaVoltaIntervaloMinutos = toleranciaVoltaIntervaloMinutos,
                saidaIntervaloIdeal = saidaIntervaloIdeal,
                toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo
            )
                ?: return null

        val horaConsideradaCalculada =
            intervaloEscolhido.saida.dataHoraReal()
                .plusMinutes(
                    intervaloMinimoMinutos.toLong()
                )
                .toLocalTime()

        return CandidatoTolerancia(
            indiceTurnoAtual =
                intervaloEscolhido.indiceRetorno / 2,
            entradaAtual =
                intervaloEscolhido.retorno,
            saidaAnterior =
                intervaloEscolhido.saida,
            intervaloRealMinutos =
                intervaloEscolhido.intervaloRealMinutos,
            distanciaSaidaIdealMinutos =
                intervaloEscolhido
                    .distanciaSaidaIdealMinutos,
            horaConsideradaCalculada =
                horaConsideradaCalculada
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
        return dataHora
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
