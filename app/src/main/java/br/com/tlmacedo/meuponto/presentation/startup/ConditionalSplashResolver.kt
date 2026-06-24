package br.com.tlmacedo.meuponto.presentation.startup

import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConditionalSplashResolver @Inject constructor() {

    fun shouldShow(
        deviceSerial: String?,
        userNickname: String?,
        splashAtivo: Boolean
    ): Boolean {
        Timber.tag("DEBUG_SPLASH").d("Device Serial detectado: '$deviceSerial'")
        Timber.tag("DEBUG_SPLASH").d("User Nickname detectado: '$userNickname'")
        Timber.tag("DEBUG_SPLASH").d("Preferência exibir tela splash: $splashAtivo")

        /*
         * Regra do chamado CHM-20260623-BFD13717:
         * a tela splash deve estar disponível para todos os usuários. A única
         * condição de exibição passa a ser a preferência global do usuário.
         */
        return splashAtivo
    }

    companion object {
        const val SPLASH_DURATION_MILLIS = 6_000L
    }
}
