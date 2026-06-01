package br.com.tlmacedo.meuponto.util.device

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceSerialProviderTest {

    private val provider = DeviceSerialProvider()

    @Test
    fun `serialFromCommandOutput deve usar primeira linha sem espacos`() {
        val serial = provider.serialFromCommandOutput("  RXGL20862QW  \nignored")

        assertEquals("RXGL20862QW", serial)
    }

    @Test
    fun `serialFromCommandOutput deve retornar vazio para saida nula ou em branco`() {
        assertEquals("", provider.serialFromCommandOutput(null))
        assertEquals("", provider.serialFromCommandOutput("   \n"))
    }
}
