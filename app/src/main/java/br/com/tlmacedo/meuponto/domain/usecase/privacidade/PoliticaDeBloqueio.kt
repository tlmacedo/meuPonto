package br.com.tlmacedo.meuponto.domain.usecase.privacidade

import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio

/** Decide, sem Android, se o app deve pedir a confirmação (spec da C-100, seção 4.2). */
object PoliticaDeBloqueio {

    /** Até quando a volta de uma saída que o próprio app provocou (câmera, seletor) não bloqueia. */
    const val TOLERANCIA_SAIDA_ESPERANDO_RESULTADO_MS = 300_000L

    /** Processo novo: basta a biometria estar ligada, com ou sem bloqueio automático. */
    fun bloquearAoAbrirProcesso(config: ConfiguracaoBloqueio): Boolean = config.biometria

    /** [saiuEm] nulo = instante desconhecido. */
    fun bloquearAoVoltar(
        config: ConfiguracaoBloqueio,
        saiuEm: Long?,
        agora: Long,
        esperandoResultado: Boolean,
    ): Boolean {
        if (!config.biometria || !config.automatico) return false
        // Sem saber quanto tempo passou (ou com o relógio atrás da saída), protege.
        if (saiuEm == null || agora < saiuEm) return true
        val fora = agora - saiuEm
        if (esperandoResultado && fora < TOLERANCIA_SAIDA_ESPERANDO_RESULTADO_MS) return false
        return fora >= config.tempo.millis
    }
}
