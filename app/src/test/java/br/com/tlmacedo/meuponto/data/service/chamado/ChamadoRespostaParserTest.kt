package br.com.tlmacedo.meuponto.data.service.chamado

import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamadoDados
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ChamadoRespostaParserTest {

    @Test
    fun `parseZip deve ler pacote V2 com chamado e retorno`() {
        val zip = zipBytes(
            "chamado.json" to """
                {
                  "schemaVersion": 2,
                  "tipoPacote": "RETORNO_CHAMADO",
                  "chamadoId": "CHM-20260602-6826BB56",
                  "titulo": "notificacao de ausencia nao aparece",
                  "slug": "notificacao_de_ausencia_nao_aparece",
                  "packageRevision": 4,
                  "geradoEm": "2026-06-03T15:40:00",
                  "origem": "APP_DESKTOP",
                  "destino": "APP_MOBILE",
                  "app": {
                    "nome": "Meu Ponto",
                    "packageName": "br.com.tlmacedo.meuponto",
                    "versaoOrigem": "1.2.16",
                    "codigoVersaoOrigem": 16
                  },
                  "compatibilidade": {
                    "mobileManifestV1": true,
                    "desktopV2": true
                  },
                  "payload": {
                    "arquivoPrincipal": "retorno_chamado.json",
                    "documentoHumano": "documento.md",
                    "historico": "historico.json"
                  }
                }
            """.trimIndent(),
            "retorno_chamado.json" to """
                {
                  "chamadoId": "CHM-20260602-6826BB56",
                  "packageRevision": 4,
                  "supportRevision": 2,
                  "tokenSync": "TOKEN_SYNC_TESTE",
                  "supportStatus": "RESOLVIDO_AGUARDANDO_VERSAO",
                  "respondidoPor": "Equipe de Solucoes",
                  "respondidoEm": "2026-06-03T15:40:00"
                }
            """.trimIndent(),
            "documento.md" to "# Atendimento\n\nCorreção validada pela equipe.",
            "manifest.json" to """{"tokenSync":"TOKEN_SYNC_TESTE"}"""
        )

        val resultado = ChamadoRespostaParser.parseZip(ByteArrayInputStream(zip))

        assertThat(resultado.isSuccess).isTrue()
        val pacote = resultado.getOrThrow()
        assertThat(pacote.envelopeV2?.tipoPacote).isEqualTo("RETORNO_CHAMADO")
        assertThat(pacote.retornoV2?.supportStatus).isEqualTo("RESOLVIDO_AGUARDANDO_VERSAO")
        assertThat(pacote.retornoV2?.tokenSync).isEqualTo("TOKEN_SYNC_TESTE")
        assertThat(pacote.documentoHumano).contains("Correção validada")
        assertThat(pacote.manifestEntrada?.tokenSync).isEqualTo("TOKEN_SYNC_TESTE")
    }

    @Test
    fun `parseZip deve fazer fallback para manifest legado`() {
        val zip = zipBytes(
            "manifest.json" to """
                {
                  "versao": 2,
                  "tipo": "RESPOSTA_SUPORTE",
                  "identificador": "CHM-20260523-ABCD1234",
                  "sequencia": 2,
                  "tokenSync": "TOKEN_SYNC_TESTE",
                  "novoStatus": "AGUARDANDO_USUARIO"
                }
            """.trimIndent()
        )

        val resultado = ChamadoRespostaParser.parseZip(ByteArrayInputStream(zip))

        assertThat(resultado.isSuccess).isTrue()
        val pacote = resultado.getOrThrow()
        assertThat(pacote.envelopeV2).isNull()
        assertThat(pacote.manifestEntrada?.tipo).isEqualTo("RESPOSTA_SUPORTE")
    }

    @Test
    fun `parseZip deve bloquear path traversal`() {
        val zip = zipBytes("../manifest.json" to """{"tipo":"RESPOSTA_SUPORTE"}""")

        val resultado = ChamadoRespostaParser.parseZip(ByteArrayInputStream(zip))

        assertThat(resultado.isFailure).isTrue()
        // A frase em português é conferida em TextosChamadoDadosFidelidadeTest; aqui, a chave.
        val falha = resultado.exceptionOrNull() as FalhaDominio
        assertThat(falha.texto.chave).isEqualTo(TextoChamadoDados.PACOTE_CAMINHO_INVALIDO)
    }

    private fun zipBytes(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
