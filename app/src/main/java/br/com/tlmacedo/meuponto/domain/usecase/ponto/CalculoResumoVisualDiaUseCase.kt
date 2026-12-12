// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/CalculoResumoVisualDiaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Cálculo "visual" do resumo do dia: trabalhado, saldo e banco de horas
 * projetados em tempo real quando há um turno aberto (entrada sem saída).
 *
 * O "Trabalhado" vem de [horasTrabalhadasPorIntervalosMinutos] (mesma fonte dos
 * cards de turno); a versão por pontos é só fallback enquanto o resumo completo
 * não carregou (CHM-20261114-6DC1A4B5).
 *
 * Extraído de HomeUiState (CHM-20260728-67A880BB) para ser a fonte única de
 * verdade entre a HomeScreen (que chama passando o relógio do próprio state,
 * atualizado a cada segundo) e o WidgetUpdateWorker (que chama passando
 * LocalTime.now() em cada execução). Antes dessa extração, o widget usava um
 * use case diferente (CalcularSaldoDiaUseCase) que não somava abono e usava
 * outra origem de banco de horas, causando divergência de valores com a Home.
 */
object CalculoResumoVisualDiaUseCase {

    /**
     * true quando a data de referência é hoje e há uma quantidade ímpar de
     * pontos no dia (última ação foi uma entrada, sem saída correspondente).
     */
    fun temTurnoAberto(
        quantidadePontos: Int,
        dataReferencia: LocalDate,
        hoje: LocalDate = LocalDate.now()
    ): Boolean =
        dataReferencia == hoje && quantidadePontos % 2 != 0

    /**
     * Total trabalhado visual a partir dos [IntervaloPonto] do dia (mesma fonte dos cards).
     *
     * CHM-20261114-6DC1A4B5: a versão por pontos usa a hora considerada GRAVADA,
     * que pode estar desatualizada (tolerância de volta do almoço não persistida),
     * enquanto os cards de turno usam [IntervaloPonto.duracaoTurnoMinutos], que
     * deriva a tolerância na hora. Somar os mesmos intervalos garante que o
     * "Trabalhado" seja sempre a soma dos cards, inclusive em turnos que cruzam a
     * meia-noite (a duração é entre instantes completos, data + hora considerada,
     * e não entre horas do relógio).
     *
     * Turno aberto só é projetado quando [dataReferencia] é hoje, como na versão
     * por pontos.
     */
    fun horasTrabalhadasPorIntervalosMinutos(
        intervalos: List<IntervaloPonto>,
        dataReferencia: LocalDate,
        agora: LocalTime,
        hoje: LocalDate = LocalDate.now()
    ): Int {
        var totalMinutos = 0
        intervalos.forEach { intervalo ->
            if (intervalo.aberto) {
                if (dataReferencia == hoje) {
                    totalMinutos += Duration
                        .between(intervalo.entradaParaCalculo, LocalDateTime.of(hoje, agora))
                        .toMinutes()
                        .coerceAtLeast(0)
                        .toInt()
                }
            } else {
                totalMinutos += intervalo.duracaoTurnoMinutos
            }
        }
        return totalMinutos
    }

    /**
     * Total trabalhado visual: soma os turnos completos do dia e, se houver
     * turno aberto em hoje, projeta o tempo corrido até [agora].
     *
     * Usa a hora considerada GRAVADA, que pode estar defasada (tolerância não
     * persistida). Preferir [horasTrabalhadasPorIntervalosMinutos]; esta versão
     * é só fallback.
     */
    fun horasTrabalhadasVisualMinutos(
        pontos: List<Ponto>,
        dataReferencia: LocalDate,
        agora: LocalTime,
        hoje: LocalDate = LocalDate.now()
    ): Int {
        val pontosOrdenados = pontos.sortedBy { it.dataHora }
        if (pontosOrdenados.isEmpty()) return 0

        var totalMinutos = 0
        var index = 0

        while (index + 1 < pontosOrdenados.size) {
            val entrada = pontosOrdenados[index]
            val saida = pontosOrdenados[index + 1]

            totalMinutos += Duration
                .between(entrada.dataHoraEfetiva, saida.dataHoraEfetiva)
                .toMinutes()
                .coerceAtLeast(0)
                .toInt()

            index += 2
        }

        val temPontoAberto = index < pontosOrdenados.size
        if (temPontoAberto && dataReferencia == hoje) {
            val pontoAberto = pontosOrdenados.last()
            val inicioTurnoAberto = pontoAberto.dataHoraEfetiva
            val fimTurnoAberto = LocalDateTime.of(hoje, agora)

            totalMinutos += Duration
                .between(inicioTurnoAberto, fimTurnoAberto)
                .toMinutes()
                .coerceAtLeast(0)
                .toInt()
        }

        return totalMinutos
    }

    /**
     * Saldo visual do dia: trabalhado (+ abono) − jornada efetiva do dia.
     * Com turno aberto, usa o trabalhado visual (projetado até [agora]).
     *
     * [limiteParaSaldoMinutos] (CHM-20261130-3F748AF8, C-07): teto diário vigente; quando
     * informado, limita o trabalhado projetado do turno aberto, para o card coincidir com o
     * banco. No modo POR_CATEGORIA a projeção é aproximada (usa o teto global sobre o
     * trabalhado físico); o valor exato só existe com o dia fechado.
     */
    fun saldoDiaVisualMinutos(
        temTurnoAberto: Boolean,
        horasTrabalhadasVisualMinutos: Int,
        horasTrabalhadasConsolidadasMinutos: Int,
        tempoAbonadoMinutos: Int,
        cargaHorariaEfetivaMinutos: Int,
        limiteParaSaldoMinutos: Int? = null
    ): Int {
        val trabalhadoBase =
            if (temTurnoAberto) horasTrabalhadasVisualMinutos else horasTrabalhadasConsolidadasMinutos
        val trabalhado = if (temTurnoAberto && limiteParaSaldoMinutos != null) {
            trabalhadoBase.coerceAtMost(limiteParaSaldoMinutos)
        } else {
            trabalhadoBase
        }
        return trabalhado + tempoAbonadoMinutos - cargaHorariaEfetivaMinutos
    }

    /**
     * Banco de horas visual: fora de turno aberto é o próprio banco do ciclo
     * até a data de referência; com turno aberto, projeta a partir do banco
     * até a véspera + o saldo visual de hoje (que já corre em tempo real).
     */
    fun bancoHorasVisualMinutos(
        temTurnoAberto: Boolean,
        bancoAteDataReferenciaMinutos: Int,
        bancoAteVesperaMinutos: Int,
        saldoDiaVisualMinutos: Int
    ): Int {
        if (!temTurnoAberto) return bancoAteDataReferenciaMinutos
        return bancoAteVesperaMinutos + saldoDiaVisualMinutos
    }
}
