package br.com.tlmacedo.meuponto.core.texto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guardas de fonte dos textos do domínio (C-88). Leem `src/main/java`, sem compilar nada: pegam o esquecimento
 * que o compilador não vê (chave sem tabela registrada, ponte pt-BR fora do lugar, Android em `domain/texto/`).
 */
class GuardasTextoTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")
    private val fontes: List<File> by lazy { raiz.walkTopDown().filter { it.extension == "kt" }.toList() }

    private fun caminho(arquivo: File): String = arquivo.relativeTo(raiz).invariantSeparatorsPath

    @Test
    fun `todo tipo que implementa ChaveTexto tem tabela registrada com IntoSet em core texto tabelas`() {
        assertTrue("fontes não encontradas: o caminho do teste mudou?", fontes.size > 100)
        val chaves = fontes.flatMap { tiposQueImplementamChaveTexto(it.readText()) }.toSet()
        val tabelas = fontes
            .filter { caminho(it).startsWith("core/texto/tabelas/") }
            .flatMap { tiposComTabelaRegistrada(it.readText()) }
            .toSet()

        assertEquals("Tipos ChaveTexto sem TabelaTextos com @IntoSet", emptySet<String>(), chaves - tabelas)
    }

    @Test
    fun `os leitores de fonte reconhecem a declaracao de chave e a tabela registrada`() {
        val chave = """
            enum class TextoExemplo : ChaveTexto { A, B }
            enum class TipoExemplo(
                val emoji: String
            ) : Outra, ChaveTexto {
                A("x")
            }
            class NaoChave : Outra { val x: ChaveTexto? = null }
        """.trimIndent()
        assertEquals(listOf("TextoExemplo", "TipoExemplo"), tiposQueImplementamChaveTexto(chave))

        val registrada = """
            object TabelaTextosExemplo : TabelaTextos<TextoExemplo>(TextoExemplo::class) { }
            object TabelaSolta : TabelaTextos<TipoExemplo>(TipoExemplo::class) { }
            @Module
            object TabelaTextosExemploModule {
                @Provides @IntoSet
                fun tabela(): TabelaTextos<*> = TabelaTextosExemplo
            }
        """.trimIndent()
        assertEquals(listOf("TextoExemplo"), tiposComTabelaRegistrada(registrada))
    }

    @Test
    fun `PtBrFixo so aparece em data, di e domain texto`() {
        // Ponte temporária para registro gravado. Exceção entra aqui com o motivo ao lado.
        // Arquivo → quantas vezes a anotação pode aparecer nele. Um uso a mais falha o teste.
        val permitidosForaDaRegra = mapOf(
            // Uma injeção: grava a mensagem do erro na coluna ultimoErro da fila de sincronização (registro gravado).
            "worker/CloudSyncQueueWorker.kt" to 1,
            // Uma injeção: o motivo da edição entra na observação gravada do ponto ("[Editado: …]"), montada na Home.
            "presentation/screen/home/HomeViewModel.kt" to 1,
        )
        val foraDoLugar = fontes
            .map { caminho(it) to Regex("@PtBrFixo\\b").findAll(it.readText()).count() }
            .filter { (_, vezes) -> vezes > 0 }
            .filterNot { (arquivo, _) ->
                arquivo.startsWith("data/") || arquivo.startsWith("di/") || arquivo.startsWith("domain/texto/")
            }
            .filter { (arquivo, vezes) -> vezes > (permitidosForaDaRegra[arquivo] ?: 0) }
            .map { (arquivo, vezes) -> "$arquivo ($vezes)" }

        assertEquals("@PtBrFixo fora de data/, di/ e domain/texto/", emptyList<String>(), foraDoLugar)
    }

    @Test
    fun `nenhum arquivo de domain texto importa Android`() {
        val arquivos = fontes.filter { caminho(it).startsWith("domain/texto/") }
        assertTrue("domain/texto/ não encontrado", arquivos.isNotEmpty())
        val comAndroid = arquivos
            .filter { f -> f.readLines().any { IMPORT_ANDROID.containsMatchIn(it) } }
            .map(::caminho)

        assertEquals("domain/texto/ precisa continuar puro", emptyList<String>(), comAndroid)
    }

    private companion object {
        // Supertipos: do ":" até a "{" do corpo, sem atravessar outra declaração.
        val DECLARACAO = Regex(
            """(?:enum\s+class|class|object)\s+(\w+)\s*(?:\([^)]*\))?\s*:\s*((?:(?!\b(?:fun|class|object|val|var)\b)[^{])*)\{"""
        )
        val TABELA = Regex("""object\s+(\w+)\s*:\s*TabelaTextos<(\w+)>""")
        val IMPORT_ANDROID = Regex("""^\s*import\s+(android|androidx)\.""")

        /** Nomes dos tipos cuja lista de supertipos cita `ChaveTexto`. */
        fun tiposQueImplementamChaveTexto(fonte: String): List<String> =
            DECLARACAO.findAll(fonte)
                .filter { Regex("""\bChaveTexto\b""").containsMatchIn(it.groupValues[2]) }
                .map { it.groupValues[1] }
                .toList()

        /** Tipos de chave com `object X : TabelaTextos<Tipo>` devolvido por uma função `@IntoSet` do arquivo. */
        fun tiposComTabelaRegistrada(fonte: String): List<String> =
            TABELA.findAll(fonte)
                .filter { Regex("""@IntoSet[^=]*=\s*${it.groupValues[1]}\b""").containsMatchIn(fonte) }
                .map { it.groupValues[2] }
                .toList()
    }
}
