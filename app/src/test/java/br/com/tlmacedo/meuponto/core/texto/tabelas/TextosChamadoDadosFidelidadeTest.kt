package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.data.service.chamado.ChamadoRespostaParser
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.chamado.TextoChamadoDados
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Fidelidade dos textos da camada de dados do chamado (C-88): cada frase resolvida é igual, caractere a
 * caractere, ao literal que estava em `data/` antes da migração (copiado de `tools/check_textos.sh --listar`).
 * São 18 literais; o comentário de cada asserção diz o arquivo e a linha de origem.
 *
 * As frases do pacote de resposta são geradas pelo próprio [ChamadoRespostaParser], para conferir também a
 * frase composta ("Erro ao ler o arquivo: <causa>") que a pessoa vê.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosChamadoDadosFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosChamadoDados))
    private val parser = ChamadoRespostaParser(context)

    private fun frase(chave: TextoChamadoDados, vararg args: Any): String = textos.de(chave.texto(*args))

    @Test
    fun `limite de anexo`() {
        // ChamadoRepositoryImpl.kt:99 e :100 (dois literais concatenados, uma frase só)
        assertEquals(
            "O anexo \"foto.jpg\" tem 31,5 MB. " + "O limite por arquivo é 25 MB.",
            frase(TextoChamadoDados.ANEXO_ACIMA_DO_LIMITE, "foto.jpg", "31,5 MB")
        )
        // ChamadoRepositoryImpl.kt:114
        assertEquals(
            "O anexo \"foto.jpg\" ultrapassa o limite de 25 MB.",
            frase(TextoChamadoDados.ANEXO_ULTRAPASSA_LIMITE, "foto.jpg")
        )
    }

    @Test
    fun `chamado nao localizado`() {
        // ChamadoRepositoryImpl.kt:155
        assertEquals("Chamado não encontrado", frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_AO_ATUALIZAR))
        // ChamadoRepositoryImpl.kt:176
        assertEquals(
            "Chamado não encontrado após atualização",
            frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_APOS_ATUALIZACAO)
        )
        // ChamadoRepositoryImpl.kt:347
        assertEquals(
            "Chamado não encontrado localmente.",
            frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_LOCALMENTE)
        )
        // ChamadoRepositoryImpl.kt:386
        assertEquals("Chamado não encontrado.", frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO))
        // ChamadoRepositoryImpl.kt:461
        assertEquals(
            "Chamado não encontrado ao aplicar resposta.",
            frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_AO_APLICAR_RESPOSTA)
        )
        // ChamadoRepositoryImpl.kt:566
        assertEquals(
            "Chamado não encontrado após aplicar resposta.",
            frase(TextoChamadoDados.CHAMADO_NAO_ENCONTRADO_APOS_APLICAR_RESPOSTA)
        )
    }

    @Test
    fun `consulta do status no backend`() {
        // ChamadoRepositoryImpl.kt:350
        assertEquals(
            "Chamado ainda não sincronizado com o backend.",
            frase(TextoChamadoDados.CHAMADO_NAO_SINCRONIZADO)
        )
        // ChamadoRepositoryImpl.kt:356 ("Erro HTTP ${response.code()}")
        assertEquals("Erro HTTP 404", frase(TextoChamadoDados.ERRO_HTTP, 404))
    }

    @Test
    fun `arquivo de resposta que nao abre`() {
        // ChamadoRespostaParser.kt:22
        assertEquals(
            "Não foi possível abrir o arquivo selecionado.",
            frase(TextoChamadoDados.ARQUIVO_NAO_ABRIU)
        )
    }

    @Test
    fun `erro ao ler o arquivo com a mensagem crua da excecao`() {
        // ChamadoRespostaParser.kt:28 ("Erro ao ler o arquivo: ${e.message ?: …}", ramo da mensagem)
        val falha = falhaAoParsear(zip("manifest.json" to "{ isto não é json"))
        val causa = falha.cause!!
        assertTrue("a causa deveria ser uma exceção comum, com mensagem", causa !is FalhaDominio && causa.message != null)
        assertEquals("Erro ao ler o arquivo: ${causa.message}", textos.de(falha.texto))
    }

    @Test
    fun `erro ao ler o arquivo sem mensagem mostra o nome da classe`() {
        // Mesmo literal (ChamadoRespostaParser.kt:28), ramo "?: e::class.java.simpleName": não soma na conta.
        val semMensagem = object : InputStream() {
            override fun read(): Int = throw IOException()
        }
        assertEquals("Erro ao ler o arquivo: IOException", textos.de(falhaAoParsear(semMensagem).texto))
    }

    @Test
    fun `pacote acima do tamanho maximo`() {
        // ChamadoRespostaParser.kt:62
        val grande = "a".repeat(10 * 1024 * 1024 + 1)
        assertEquals(
            "Erro ao ler o arquivo: " + "O pacote excede o tamanho máximo permitido.",
            textos.de(falhaAoParsear(zip("notas.txt" to grande)).texto)
        )
    }

    @Test
    fun `pacote sem chamado json nem manifest json`() {
        // ChamadoRespostaParser.kt:91
        assertEquals(
            "Erro ao ler o arquivo: " + "Não foi encontrado chamado.json nem manifest.json no pacote.",
            textos.de(falhaAoParsear(zip("notas.txt" to "sem manifesto")).texto)
        )
    }

    @Test
    fun `pacote com caminho invalido`() {
        val esperado = "Erro ao ler o arquivo: " + "O pacote contém caminhos inválidos e foi bloqueado por segurança."
        // ChamadoRespostaParser.kt:106 (caminho absoluto)
        assertEquals(esperado, textos.de(falhaAoParsear(zip("/manifest.json" to "{}")).texto))
        // ChamadoRespostaParser.kt:109 (letra de unidade)
        assertEquals(esperado, textos.de(falhaAoParsear(zip("C:\\manifest.json" to "{}")).texto))
        // ChamadoRespostaParser.kt:112 (volta de pasta)
        assertEquals(esperado, textos.de(falhaAoParsear(zip("../manifest.json" to "{}")).texto))
    }

    /** Passa o conteúdo pelo parser de verdade, por um `Uri` registrado no `ContentResolver` do Robolectric. */
    private fun falhaAoParsear(conteudo: InputStream): FalhaDominio {
        val uri = Uri.parse("content://teste.chamado/resposta-${System.nanoTime()}.zip")
        shadowOf(context.contentResolver).registerInputStream(uri, conteudo)
        return parser.parsear(uri).exceptionOrNull() as FalhaDominio
    }

    private fun falhaAoParsear(zip: ByteArray): FalhaDominio = falhaAoParsear(ByteArrayInputStream(zip))

    private fun zip(vararg entradas: Pair<String, String>): ByteArray {
        val saida = ByteArrayOutputStream()
        ZipOutputStream(saida).use { zip ->
            entradas.forEach { (nome, conteudo) ->
                zip.putNextEntry(ZipEntry(nome))
                zip.write(conteudo.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return saida.toByteArray()
    }
}
