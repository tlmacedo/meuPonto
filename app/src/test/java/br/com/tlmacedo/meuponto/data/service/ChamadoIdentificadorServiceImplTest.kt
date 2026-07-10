package br.com.tlmacedo.meuponto.data.service

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ChamadoIdentificadorServiceImplTest {

    private val service = ChamadoIdentificadorServiceImpl()

    @Test
    fun `gerar mantem formato esperado`() {
        val identificador = service.gerar(
            usuarioEmail = "usuario@teste.com",
            deviceModel = "Pixel 8",
            installationId = "install-123",
        )

        assertThat(identificador).matches("""CHM-\d{8}-[0-9A-F]{8}""")
    }

    @Test
    fun `gerar evita colisao em chamadas sucessivas`() {
        val ids = (1..50).map {
            service.gerar(
                usuarioEmail = "usuario@teste.com",
                deviceModel = "Pixel 8",
                installationId = "install-123",
            )
        }

        assertThat(ids.distinct()).hasSize(ids.size)
    }
}
