package br.com.tlmacedo.meuponto.data.remote.dto.chamado

import com.google.common.truth.Truth.assertThat
import com.google.gson.Gson
import org.junit.Test

class ChamadoContratoV17Test {
    private val gson = Gson()

    @Test
    fun `payload de versao instalada usa appBuild`() {
        val json = gson.toJson(
            VersaoInstaladaChamadoRequest(
                appVersionName = "1.2.3",
                appBuild = 123,
            )
        )

        assertThat(json).contains("\"appVersionName\":\"1.2.3\"")
        assertThat(json).contains("\"appBuild\":123")
    }

    @Test
    fun `payload de cancelamento preserva motivo`() {
        val json = gson.toJson(
            CancelarChamadoRequest(
                motivo = "Solicitação do usuário",
            )
        )

        assertThat(json).contains(
            "\"motivo\":\"Solicitação do usuário\""
        )
    }

    @Test
    fun `resposta idempotente aceita transicao falsa`() {
        val response = gson.fromJson(
            """
            {
              "id": "remote-id",
              "codigoPublico": "CHM-1",
              "status": "AGUARDANDO_VALIDACAO_USUARIO",
              "appBuild": 123,
              "fixedInVersionCode": 100,
              "transicaoRealizada": false,
              "mensagem": "Estado já consolidado"
            }
            """.trimIndent(),
            VersaoInstaladaChamadoResponse::class.java,
        )

        assertThat(response.transicaoRealizada).isFalse()
        assertThat(response.status).isEqualTo(
            "AGUARDANDO_VALIDACAO_USUARIO"
        )
    }
}
