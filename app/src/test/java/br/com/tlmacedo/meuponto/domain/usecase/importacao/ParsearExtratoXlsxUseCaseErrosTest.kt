package br.com.tlmacedo.meuponto.domain.usecase.importacao

import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Erros da leitura do extrato (C-88): o caso de uso devolve a chave e os argumentos; a frase em português é
 * conferida em `TextosImportacaoFidelidadeTest`.
 */
class ParsearExtratoXlsxUseCaseErrosTest {

    private val parsear = ParsearExtratoXlsxUseCase()

    private fun zip(vararg entradas: Pair<String, String>): ByteArrayInputStream {
        val saida = ByteArrayOutputStream()
        ZipOutputStream(saida).use { zip ->
            entradas.forEach { (nome, conteudo) ->
                zip.putNextEntry(ZipEntry(nome))
                zip.write(conteudo.toByteArray())
                zip.closeEntry()
            }
        }
        return ByteArrayInputStream(saida.toByteArray())
    }

    private fun falha(resultado: Result<*>): FalhaDominio {
        val erro = resultado.exceptionOrNull()
        assertTrue("esperava FalhaDominio, veio $erro", erro is FalhaDominio)
        return erro as FalhaDominio
    }

    @Test
    fun `arquivo acima do limite devolve a chave com os tamanhos em MB`() {
        val resultado = parsear(ByteArrayInputStream(ByteArray(0)), fileSizeBytes = 73L * 1024 * 1024)

        assertEquals(TextoImportacao.ARQUIVO_MUITO_GRANDE.texto(73L, 50L), falha(resultado).texto)
    }

    @Test
    fun `ZIP sem sharedStrings devolve a chave com o caminho da entrada`() {
        val resultado = parsear(zip("outro.txt" to "x"))

        assertEquals(
            TextoImportacao.ENTRADA_AUSENTE_NO_ZIP.texto("xl/sharedStrings.xml"),
            falha(resultado).texto
        )
    }

    @Test
    fun `ZIP sem a planilha devolve a chave com o caminho da entrada`() {
        val resultado = parsear(zip("xl/sharedStrings.xml" to "<sst/>"))

        assertEquals(
            TextoImportacao.ENTRADA_AUSENTE_NO_ZIP.texto("xl/worksheets/sheet1.xml"),
            falha(resultado).texto
        )
    }

    @Test
    fun `planilha que nao e do Ponto Facil devolve leitura falhou com a falha de nao reconhecido como causa`() {
        val resultado = parsear(
            zip(
                "xl/sharedStrings.xml" to "<sst/>",
                "xl/worksheets/sheet1.xml" to "<worksheet><sheetData/></worksheet>",
            )
        )

        val erro = falha(resultado)
        assertEquals(
            TextoImportacao.LEITURA_FALHOU.texto(TextoImportacao.ARQUIVO_NAO_RECONHECIDO.texto()),
            erro.texto
        )
        assertTrue(erro.cause is FalhaDominio)
    }

    @Test
    fun `XML invalido devolve leitura falhou com a mensagem crua da excecao`() {
        val resultado = parsear(
            zip(
                "xl/sharedStrings.xml" to "isto não é XML",
                "xl/worksheets/sheet1.xml" to "<worksheet/>",
            )
        )

        val erro = falha(resultado)
        assertEquals(TextoImportacao.LEITURA_FALHOU, erro.texto.chave)
        assertEquals(listOf<Any>(erro.cause!!.message.toString()), erro.texto.args)
    }
}
