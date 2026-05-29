package br.com.tlmacedo.meuponto.util.device

import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceSerialProvider @Inject constructor() {

    fun currentSerial(): String =
        readSystemProperty(BOOT_SERIAL_PROPERTY)

    internal fun serialFromCommandOutput(output: String?): String =
        output.orEmpty().lineSequence().firstOrNull().orEmpty().trim()

    private fun readSystemProperty(propertyName: String): String =
        runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("getprop", propertyName))
            val finished = process.waitFor(1, TimeUnit.SECONDS)
            if (!finished || process.exitValue() != 0) {
                process.destroy()
                return@runCatching ""
            }
            process.inputStream.bufferedReader().use { reader ->
                serialFromCommandOutput(reader.readText())
            }
        }.getOrDefault("")

    companion object {
        const val BOOT_SERIAL_PROPERTY = "serialno"
    }
}
