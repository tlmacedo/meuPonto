package br.com.tlmacedo.meuponto.util.device

import android.os.Build
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceSerialProvider @Inject constructor() {

    private var cachedSerial: String? = null

    fun currentSerial(): String {
        cachedSerial?.let { return it }

        val serial = readSystemProperty(BOOT_SERIAL_PROPERTY)
            .takeIf { it.isNotBlank() }
            ?: readSystemProperty(BOOT_SERIAL_PROPERTY_ALT)
                .takeIf { it.isNotBlank() }
            ?: getBuildSerial()

        return serial.also {
            cachedSerial = it
            Timber.tag("DEBUG_SERIAL").d("Device Serial detectado: '$it'")
        }
    }

    /**
     * Normaliza saídas textuais de comandos/propriedades do sistema.
     *
     * Mantido como função testável porque alguns dispositivos retornam múltiplas
     * linhas ou espaços extras ao consultar propriedades de serial.
     */
    fun serialFromCommandOutput(output: String?): String {
        return output
            ?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotBlank() }
            .orEmpty()
    }

    private fun getBuildSerial(): String = try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            Build.SERIAL
        } else {
            "UNKNOWN"
        }
    } catch (e: Exception) {
        "UNKNOWN"
    }

    private fun readSystemProperty(propertyName: String): String =
        runCatching {
            val systemClass = Class.forName("android.os.SystemProperties")
            val getMethod = systemClass.getMethod("get", String::class.java)
            val value = getMethod.invoke(null, propertyName) as String
            serialFromCommandOutput(value)
        }.getOrElse {
            ""
        }

    companion object {
        const val BOOT_SERIAL_PROPERTY = "ro.serialno"
        const val BOOT_SERIAL_PROPERTY_ALT = "ro.boot.serialno"
    }
}
