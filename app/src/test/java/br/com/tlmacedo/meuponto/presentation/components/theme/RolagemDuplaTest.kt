package br.com.tlmacedo.meuponto.presentation.components.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guarda de fonte da C-155. O corpo da [ThemedAlertDialog] já rola; outra rolagem vertical dentro dele, sem teto de
 * altura, derruba o app ao abrir a janela. Quem tem lista ou rolagem própria no corpo passa `corpoRola = false`.
 *
 * Limite da guarda: só vê o que está escrito na própria chamada. Rolagem dentro de uma função chamada pelo corpo passa.
 */
class RolagemDuplaTest {

    private val raiz = File("src/main/java/br/com/tlmacedo/meuponto")

    @Test
    fun `nenhuma janela padrao tem rolagem propria sem corpoRola falso`() {
        val porArquivo = raiz.walkTopDown()
            .filter { it.extension == "kt" }
            .associate { it.relativeTo(raiz).invariantSeparatorsPath to chamadas(it.readText()) }

        assertTrue("chamadas não encontradas: o caminho do teste mudou?", porArquivo.values.sumOf { it.size } > 50)
        assertEquals(
            "Rolagem dentro de rolagem derruba o app: tire a do corpo ou passe corpoRola = false",
            emptyList<String>(),
            porArquivo.flatMap { (arquivo, lista) -> lista.filter(::temRolagemDupla).map { arquivo } }
        )
    }

    @Test
    fun `o leitor separa a rolagem dupla do uso correto`() {
        fun janela(corpo: String, extra: String = "") =
            "fun a() {\n ThemedAlertDialog(\n title = { Text(\"a ) b\") },\n text = { $corpo },\n $extra\n )\n}\nfun b() { LazyColumn { } }"

        fun acusa(fonte: String) = chamadas(fonte).single().let(::temRolagemDupla)

        assertTrue(acusa(janela("Column(Modifier.verticalScroll(rememberScrollState())) { }")))
        assertTrue(acusa(janela("LazyColumn { }")))
        assertTrue(acusa(janela("LazyColumn { }", "// corpoRola = false")))
        assertEquals(false, acusa(janela("LazyColumn { }", "corpoRola = false")))
        assertEquals(false, acusa(janela("Text(\"x\") /* verticalScroll */")))
        // A declaração do componente não é uma chamada.
        assertEquals(emptyList<String>(), chamadas("fun ThemedAlertDialog(a: Int) { }"))
    }

    private companion object {
        val COMENTARIO = Regex("""/\*[\s\S]*?\*/|(?<!:)//.*""")
        val LITERAL = Regex(""""(?:\\.|[^"\\\n])*"""")
        val CHAMADA = Regex("""(?<!fun )\bThemedAlertDialog\s*\(""")
        val ROLAGEM = Regex("""\b(?:verticalScroll|LazyColumn|LazyVerticalGrid|LazyVerticalStaggeredGrid)\b""")
        val CORPO_NAO_ROLA = Regex("""\bcorpoRola\s*=\s*false\b""")

        fun temRolagemDupla(chamada: String) =
            ROLAGEM.containsMatchIn(chamada) && !CORPO_NAO_ROLA.containsMatchIn(chamada)

        /** Texto de cada chamada, do nome ao `)` que a fecha, sem comentários nem literais. */
        fun chamadas(fonte: String): List<String> {
            val s = fonte.replace(COMENTARIO, "").replace(LITERAL, "\"\"")
            return CHAMADA.findAll(s).map { inicio ->
                var nivel = 0
                var fim = inicio.range.last
                do {
                    if (s[fim] == '(') nivel++
                    if (s[fim] == ')') nivel--
                    fim++
                } while (nivel > 0 && fim < s.length)
                s.substring(inicio.range.first, fim)
            }.toList()
        }
    }
}
