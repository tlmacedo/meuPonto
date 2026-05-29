package br.com.tlmacedo.meuponto.util.device

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DeviceSerialProviderTest {

    private val provider = DeviceSerialProvider()

    @Test
    fun `serialFromCommandOutput deve usar primeira linha sem espacos`() {
        val serial = provider.serialFromCommandOutput("  RXGL20862QW  \nignored")

        assertThat(serial).isEqualTo("RXGL20862QW")
    }

    @Test
    fun `serialFromCommandOutput deve retornar vazio para saida nula ou em branco`() {
        assertThat(provider.serialFromCommandOutput(null)).isEmpty()
        assertThat(provider.serialFromCommandOutput("   \n")).isEmpty()
    }
}
