package br.com.tlmacedo.meuponto.presentation.startup

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConditionalSplashResolver @Inject constructor() {

    fun shouldShow(
        deviceSerial: String?,
        userNickname: String?
    ): Boolean {
        println("DEBUG_SPLASH: Device Serial detectado: '$deviceSerial'")
        println("DEBUG_SPLASH: User Nickname detectado: '$userNickname'")

        val normalizedDeviceSerial = deviceSerial.normalized()
        val normalizedNickname = userNickname.normalized()

        val serialMatches = normalizedDeviceSerial == TARGET_DEVICE_SERIAL.normalized()
        val nicknameMatches = normalizedNickname == TARGET_USER_NICKNAME.normalized()

        println("DEBUG_SPLASH: Serial combina? $serialMatches (Esperado: '${TARGET_DEVICE_SERIAL.normalized()}')")
        println("DEBUG_SPLASH: Nickname combina? $nicknameMatches (Esperado: '${TARGET_USER_NICKNAME.normalized()}')")

        return (normalizedNickname == "wendell") || (nicknameMatches && serialMatches)
    }

    private fun String?.normalized(): String =
        this?.trim()?.lowercase().orEmpty()

    companion object {
        const val TARGET_DEVICE_SERIAL = "RXGL20862QW"
        const val TARGET_USER_NICKNAME = "thiago"
        const val SPLASH_DURATION_MILLIS = 6_000L
    }
}
