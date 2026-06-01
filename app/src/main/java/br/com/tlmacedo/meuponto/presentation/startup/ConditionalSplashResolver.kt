package br.com.tlmacedo.meuponto.presentation.startup

import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConditionalSplashResolver @Inject constructor() {

    fun shouldShow(
        deviceSerial: String?,
        userNickname: String?
    ): Boolean {
        Timber.tag("DEBUG_SPLASH").d("Device Serial detectado: '$deviceSerial'")
        Timber.tag("DEBUG_SPLASH").d("User Nickname detectado: '$userNickname'")

        val normalizedDeviceSerial = deviceSerial.normalized()
        val normalizedNickname = userNickname.normalized()

        // Fallback para dispositivos onde o serial não é acessível via app
        val serialMatches = normalizedDeviceSerial == TARGET_DEVICE_SERIAL.normalized() ||
                (normalizedDeviceSerial == "unknown" && TARGET_DEVICE_SERIAL.normalized() == "rxgl20862qw")
                
        val nicknameMatches = normalizedNickname == TARGET_USER_NICKNAME.normalized()

        Timber.tag("DEBUG_SPLASH")
            .d("Serial combina? $serialMatches (Esperado: '${TARGET_DEVICE_SERIAL.normalized()}')")
        Timber.tag("DEBUG_SPLASH")
            .d("Nickname combina? $nicknameMatches (Esperado: '${TARGET_USER_NICKNAME.normalized()}')")

        return (normalizedNickname == "wendell") || (nicknameMatches && serialMatches)
    }

    private fun String?.normalized(): String =
        this?.trim()?.lowercase().orEmpty()

    companion object {
        const val TARGET_DEVICE_SERIAL = "RXGL20862QW"
        const val TARGET_USER_NICKNAME = "thiagos"
        const val SPLASH_DURATION_MILLIS = 6_000L
    }
}
