package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.Ponto
import java.time.LocalDateTime

/**
 * Regras puras do aviso de descanso entre jornadas (interjornada) nos lembretes do dia.
 */
object CalculoInterjornadaLembrete {

    /** Primeiro instante em que a próxima entrada respeita o descanso mínimo. */
    fun entradaPermitida(ultimaSaida: LocalDateTime, intervaloMinimoMinutos: Int): LocalDateTime =
        ultimaSaida.plusMinutes(intervaloMinimoMinutos.toLong())

    /**
     * Hora efetiva da última SAÍDA registrada antes de [limite] (no orquestrador: o maior entre o
     * início normal do dia e o instante atual, pois uma saída do ciclo anterior depois do
     * início normal também vale), ou null quando não há
     * saída a considerar.
     *
     * - A escolha usa a data/hora REAL do registro ([Ponto.dataHora]), então uma saída do
     *   ciclo de ontem batida depois da meia-noite (data = ontem, dataHora = hoje) é
     *   encontrada normalmente.
     * - O último ponto só conta se for saída: a posição dele na sequência do seu ciclo
     *   (pontos de mesma [Ponto.data]) precisa ser par. Se for entrada sem saída, não há
     *   interjornada a respeitar.
     * - O horário devolvido é o efetivo ([Ponto.dataHoraEfetiva]), como no restante das
     *   notificações.
     */
    fun ultimaSaidaAntesDe(pontos: List<Ponto>, limite: LocalDateTime): LocalDateTime? {
        val validos = pontos.filter { !it.isDeleted }
        val ultimo = validos
            .filter { it.dataHora.isBefore(limite) }
            .maxWithOrNull(compareBy<Ponto> { it.dataHora }.thenBy { it.id })
            ?: return null
        val posicaoNoCiclo = validos.count {
            it.data == ultimo.data && !it.dataHora.isAfter(ultimo.dataHora)
        }
        if (posicaoNoCiclo % 2 != 0) return null
        return ultimo.dataHoraEfetiva
    }
}
