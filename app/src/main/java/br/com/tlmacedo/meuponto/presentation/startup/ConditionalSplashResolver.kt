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

        val nicknameMatches = TARGET_USER_NICKNAMES.any { it.normalized() == normalizedNickname }

        Timber.tag("DEBUG_SPLASH")
            .d("Serial combina? $serialMatches (Esperado: '${TARGET_DEVICE_SERIAL.normalized()}')")
        Timber.tag("DEBUG_SPLASH")
            .d("Nickname combina? $nicknameMatches (Esperados: ${TARGET_USER_NICKNAMES.joinToString()})")

        return nicknameMatches && serialMatches
    }

    private fun String?.normalized(): String =
        this?.trim()?.lowercase().orEmpty()

    companion object {
        const val TARGET_DEVICE_SERIAL = "RXGL20862QW"
        val TARGET_USER_NICKNAMES = listOf("thiagoss", "wendell", "diogoss", "odilioss", "renanss")
        const val SPLASH_DURATION_MILLIS = 6_000L
    }
}
