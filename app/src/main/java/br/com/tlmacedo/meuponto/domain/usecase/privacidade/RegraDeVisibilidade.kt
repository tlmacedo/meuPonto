// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/privacidade/RegraDeVisibilidade.kt
package br.com.tlmacedo.meuponto.domain.usecase.privacidade

import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoVisibilidade

/**
 * O que aplicar na janela de uma tela (C-100).
 *
 * @property flagSecure prints e gravação saem pretos e o conteúdo some dos recentes.
 * @property miniaturaNosRecentes `false` esconde só a miniatura dos recentes (Android 13+).
 */
data class VisibilidadeDaJanela(val flagSecure: Boolean, val miniaturaNosRecentes: Boolean)

/** Decisão pura de visibilidade: recebe o nível do Android para o teste cobrir os dois lados. */
object RegraDeVisibilidade {

    /** Primeiro Android (13) que separa esconder a miniatura dos recentes de bloquear o print. */
    private const val SDK_MINIATURA_SEPARADA = 33

    /** [biometriaLigada] esconde a miniatura dos recentes onde o Android permite sem bloquear o print. */
    fun calcular(
        sdk: Int,
        config: ConfiguracaoVisibilidade,
        biometriaLigada: Boolean
    ): VisibilidadeDaJanela {
        val separaMiniatura = sdk >= SDK_MINIATURA_SEPARADA
        return VisibilidadeDaJanela(
            flagSecure = config.bloquearCaptura || (!separaMiniatura && config.ocultarRecentes),
            miniaturaNosRecentes = !(separaMiniatura && (config.ocultarRecentes || biometriaLigada))
        )
    }
}
