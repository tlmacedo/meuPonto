package br.com.tlmacedo.meuponto.data.service.chamado

import br.com.tlmacedo.meuponto.data.remote.dto.chamado.AppInfoSyncDto
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.CriarChamadoSyncRequest
import br.com.tlmacedo.meuponto.data.remote.dto.chamado.DispositivoInfoSyncDto
import com.google.common.truth.Truth.assertThat
import com.google.gson.Gson
import com.google.gson.JsonObject
import org.junit.Test

class ChamadoIntegridadeV2Test {
    private val service = ChamadoIntegridadeV2(Gson())

    @Test
    fun `vetor oficial backend sem anexo produz hash esperado`() {
        val diagnostico = JsonObject().apply {
            addProperty("fabricante", "Samsung")
            addProperty("modelo", "Galaxy")
        }
        val request = CriarChamadoSyncRequest(
            codigoLocal = "CHM-LOCAL-001",
            protocoloVersao = 3,
            titulo = "Falha no registro",
            descricao = "O botão não responde.",
            categoria = "ERRO",
            prioridade = "ALTA",
            app = AppInfoSyncDto("2.0.0", 200),
            dispositivo = DispositivoInfoSyncDto(
                idLocal = "device-001",
                modelo = "Galaxy",
                android = "16",
            ),
            diagnostico = diagnostico,
        )

        val json = service.serializarPacote(request, emptyList())
        val hash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(json.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        assertThat(hash).isEqualTo(
            "7429a336b6635ad4350d3bea6370282ac5a4c719f145991d416351e6e309abc6"
        )
    }

    @Test
    fun `diagnostico nulo difere de objeto vazio`() {
        val base = CriarChamadoSyncRequest(
            codigoLocal = "X",
            titulo = "T",
            descricao = "D",
            categoria = "ERRO",
            prioridade = "ALTA",
            dispositivo = DispositivoInfoSyncDto("device"),
            diagnostico = null,
        )
        val vazio = base.copy(diagnostico = JsonObject())

        assertThat(service.serializarPacote(base, emptyList()))
            .isNotEqualTo(service.serializarPacote(vazio, emptyList()))
    }
}
