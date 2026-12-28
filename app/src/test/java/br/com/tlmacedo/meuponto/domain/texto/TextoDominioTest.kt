package br.com.tlmacedo.meuponto.domain.texto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tipos puros de texto do domínio (C-88): chave com argumentos, falha com frase e marca de texto técnico. */
class TextoDominioTest {

    private enum class TextoExemplo : ChaveTexto { SIMPLES, COM_ARGUMENTOS, CONTAGEM }

    @Test
    fun `texto guarda os argumentos na ordem`() {
        val texto = TextoExemplo.COM_ARGUMENTOS.texto("a", 2, 3L)

        assertEquals(TextoExemplo.COM_ARGUMENTOS, texto.chave)
        assertEquals(listOf<Any>("a", 2, 3L), texto.args)
        assertNull(texto.quantidade)
    }

    @Test
    fun `texto sem argumento fica com a lista vazia`() {
        assertEquals(TextoDominio(TextoExemplo.SIMPLES), TextoExemplo.SIMPLES.texto())
    }

    @Test
    fun `plural guarda a quantidade e os argumentos`() {
        val texto = TextoExemplo.CONTAGEM.plural(3, 3, "x")

        assertEquals(3, texto.quantidade)
        assertEquals(listOf<Any>(3, "x"), texto.args)
    }

    @Test
    fun `paraLog devolve enum, chave e argumentos`() {
        assertEquals("TextoExemplo.COM_ARGUMENTOS[5]", TextoExemplo.COM_ARGUMENTOS.texto(5).paraLog())
        assertEquals("TextoExemplo.SIMPLES[]", TextoExemplo.SIMPLES.texto().paraLog())
        assertEquals(
            "TextoExemplo.COM_ARGUMENTOS[a, TextoExemplo.SIMPLES[]]",
            TextoExemplo.COM_ARGUMENTOS.texto("a", TextoExemplo.SIMPLES.texto()).paraLog()
        )
    }

    @Test
    fun `comoFalha devolve falha com FalhaDominio e a causa`() {
        val causa = IllegalStateException("interno")
        val texto = TextoExemplo.SIMPLES.texto()

        val resultado: Result<Unit> = texto.comoFalha(causa)

        assertTrue(resultado.isFailure)
        val falha = resultado.exceptionOrNull() as FalhaDominio
        assertEquals(texto, falha.texto)
        assertSame(causa, falha.cause)
        assertEquals("TextoExemplo.SIMPLES[]", falha.message)
    }

    @Test
    fun `comoFalha sem causa`() {
        val falha = TextoExemplo.SIMPLES.texto().comoFalha<Int>().exceptionOrNull() as FalhaDominio

        assertNull(falha.cause)
    }

    @Test
    fun `comoArgumento devolve o texto de uma FalhaDominio`() {
        val texto = TextoExemplo.COM_ARGUMENTOS.texto(1)

        assertEquals(texto, FalhaDominio(texto).comoArgumento())
    }

    @Test
    fun `comoArgumento devolve a mensagem das demais excecoes`() {
        assertEquals("disco cheio", RuntimeException("disco cheio").comoArgumento())
    }

    @Test
    fun `comoArgumento devolve null por extenso quando a mensagem e nula`() {
        // Igual a hoje: "Erro …: ${e.message}" mostra "null" quando a exceção não tem mensagem.
        assertEquals("null", RuntimeException().comoArgumento())
    }

    @Test
    fun `textoTecnico devolve a entrada`() {
        assertEquals("Lista não pode ser vazia", textoTecnico("Lista não pode ser vazia"))
    }
}
