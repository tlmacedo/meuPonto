// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/notificacao/RegrasEscolhaMensagem.kt
package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagem
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import kotlin.random.Random

/**
 * Regras puras de escolha de mensagem. Avisos (ALERTA/CRITICA) podem ter qualquer tom; só o modo
 * [TomMensagensNotificacao.SERIAS] garante texto sério (filtra por [TomMensagem.SERIO]).
 */
object RegrasEscolhaMensagem {
    /** Nos modos Engraçadas e Sarcásticas o peso do tom escolhido é multiplicado por este fator. */
    const val FATOR_ENGRACADA = 4

    /**
     * @param remotas candidatas remotas do tipo, já filtradas por disponibilidade
     * @param embutidas reserva embutida do tipo
     */
    fun candidatas(
        remotas: List<ModeloMensagemNotificacao>,
        embutidas: List<ModeloMensagemNotificacao>,
        tom: TomMensagensNotificacao
    ): List<ModeloMensagemNotificacao> {
        val doRemoto = aplicarTom(remotas, tom)
        if (doRemoto.isNotEmpty()) return doRemoto
        val daReserva = aplicarTom(embutidas, tom)
        return daReserva.ifEmpty { embutidas }
    }

    fun escolherAleatoria(
        candidatas: List<ModeloMensagemNotificacao>,
        random: Random
    ): ModeloMensagemNotificacao {
        val total = candidatas.sumOf { it.peso }
        return percorrer(candidatas, random.nextInt(total))
    }

    /** Estável para a mesma [chave]; independe da ordem da lista (ordena por id). */
    fun escolherEstavel(
        candidatas: List<ModeloMensagemNotificacao>,
        chave: String
    ): ModeloMensagemNotificacao {
        val ordenadas = candidatas.sortedBy { it.id }
        val total = ordenadas.sumOf { it.peso }
        return percorrer(ordenadas, Math.floorMod(chave.hashCode(), total))
    }

    private fun percorrer(lista: List<ModeloMensagemNotificacao>, posicao: Int): ModeloMensagemNotificacao {
        var restante = posicao
        for (mensagem in lista) {
            restante -= mensagem.peso
            if (restante < 0) return mensagem
        }
        return lista.last()
    }

    private fun aplicarTom(
        lista: List<ModeloMensagemNotificacao>,
        tom: TomMensagensNotificacao
    ): List<ModeloMensagemNotificacao> = when (tom) {
        TomMensagensNotificacao.MISTURAR -> lista
        TomMensagensNotificacao.SERIAS -> lista.filter { it.tom == TomMensagem.SERIO }
        TomMensagensNotificacao.ENGRACADAS -> lista.map {
            if (it.tom == TomMensagem.ENGRACADO) it.copy(peso = it.peso * FATOR_ENGRACADA) else it
        }
        TomMensagensNotificacao.SARCASTICAS -> lista.map {
            if (it.tom == TomMensagem.SARCASTICO) it.copy(peso = it.peso * FATOR_ENGRACADA) else it
        }
    }
}
