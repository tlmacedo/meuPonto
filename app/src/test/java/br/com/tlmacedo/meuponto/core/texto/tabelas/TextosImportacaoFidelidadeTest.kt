package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.importacao.TextoImportacao
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos da importação do Ponto Fácil (C-88): cada frase resolvida é igual, caractere a
 * caractere, ao literal que estava em `ParsearExtratoXlsxUseCase` antes da migração (copiado de
 * `tools/check_textos.sh --listar`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosImportacaoFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosImportacao))

    @Test
    fun `arquivo muito grande`() {
        // Linha 67. Os argumentos são Long, como na conta do caso de uso (bytes / 1_048_576).
        assertEquals(
            "Arquivo muito grande (73 MB). O limite é 50 MB.",
            textos.de(TextoImportacao.ARQUIVO_MUITO_GRANDE.texto(73L, 50L))
        )
        assertEquals(
            "Arquivo muito grande (2048 MB). O limite é 50 MB.",
            textos.de(TextoImportacao.ARQUIVO_MUITO_GRANDE.texto(2048L, 50L))
        )
    }

    @Test
    fun `entrada ausente no ZIP`() {
        // Linhas 85 e 87: a mesma frase, com o caminho da entrada.
        assertEquals(
            "Arquivo não reconhecido como extrato do Ponto Fácil: entrada 'xl/sharedStrings.xml' ausente no ZIP.",
            textos.de(TextoImportacao.ENTRADA_AUSENTE_NO_ZIP.texto("xl/sharedStrings.xml"))
        )
        assertEquals(
            "Arquivo não reconhecido como extrato do Ponto Fácil: entrada 'xl/worksheets/sheet1.xml' ausente no ZIP.",
            textos.de(TextoImportacao.ENTRADA_AUSENTE_NO_ZIP.texto("xl/worksheets/sheet1.xml"))
        )
    }

    @Test
    fun `leitura falhou com a mensagem crua da excecao`() {
        // Linha 103, com exceção comum: a mensagem entra como estava (inclusive "null" quando não há mensagem).
        assertEquals(
            "Não foi possível ler o arquivo: Unexpected end of ZLIB input stream",
            textos.de(
                TextoImportacao.LEITURA_FALHOU.texto(
                    RuntimeException("Unexpected end of ZLIB input stream").comoArgumento()
                )
            )
        )
        assertEquals(
            "Não foi possível ler o arquivo: null",
            textos.de(TextoImportacao.LEITURA_FALHOU.texto(RuntimeException().comoArgumento()))
        )
    }

    @Test
    fun `arquivo nao reconhecido, sozinho e dentro da falha de leitura`() {
        // Linha 159.
        assertEquals(
            "Arquivo não reconhecido como extrato do Ponto Fácil. Exporte novamente pelo app.",
            textos.de(TextoImportacao.ARQUIVO_NAO_RECONHECIDO.texto())
        )
        // A 159 é lançada dentro do try e reembrulhada pela 103: a frase final é a de antes.
        val causa = FalhaDominio(TextoImportacao.ARQUIVO_NAO_RECONHECIDO.texto())
        assertEquals(
            "Não foi possível ler o arquivo: Arquivo não reconhecido como extrato do Ponto Fácil. " +
                "Exporte novamente pelo app.",
            textos.de(TextoImportacao.LEITURA_FALHOU.texto(causa.comoArgumento()))
        )
    }
}
