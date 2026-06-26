package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.splash.RemoteSplashPlayback

interface RemoteSplashRepository {
    /**
     * Atualiza o cache em segundo plano. Essa chamada nunca deve bloquear a
     * abertura do app nem impedir a splash local de funcionar.
     */
    suspend fun sincronizarCache()

    /**
     * Retorna apenas vídeos já baixados e verificados.
     *
     * @param exibirSplashNormal preferência do usuário para splashes normais.
     */
    suspend fun obterSplashParaExibicao(exibirSplashNormal: Boolean): RemoteSplashPlayback?

    /**
     * Registra uma visualização concluída, usada principalmente por campanhas
     * obrigatórias com maxViews/cooldownHours.
     */
    suspend fun registrarExibicao(splashId: String)
}
