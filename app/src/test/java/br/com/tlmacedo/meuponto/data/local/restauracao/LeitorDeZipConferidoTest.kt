package br.com.tlmacedo.meuponto.data.local.restauracao

import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Pacote cortado (C-122, spec §6.1, plano Tarefa 2.1). */
class LeitorDeZipConferidoTest {

    private val conteudos = linkedMapOf("a.txt" to "primeira", "pasta/b.txt" to "segunda".repeat(50), "c.txt" to "terceira")

    private fun zip(comentario: String? = null, nomes: Map<String, String> = conteudos): ByteArray =
        ByteArrayOutputStream().also { saida ->
            ZipOutputStream(saida).use { zip ->
                comentario?.let(zip::setComment)
                nomes.forEach { (nome, texto) ->
                    zip.putNextEntry(ZipEntry(nome))
                    zip.write(texto.toByteArray())
                    zip.closeEntry()
                }
            }
        }.toByteArray()

    /** Onde começa cada registro com a assinatura `PK` + [tipo]. */
    private fun posicoes(bytes: ByteArray, tipo: Int): List<Int> = (0..bytes.size - 4).filter {
        bytes[it] == 'P'.code.toByte() && bytes[it + 1] == 'K'.code.toByte() &&
            bytes[it + 2].toInt() == tipo && bytes[it + 3].toInt() == tipo + 1
    }

    /** As entradas locais depois da primeira e o começo do índice: cortar ali não deixa nenhuma entrada pela metade. */
    private fun fronteiras(bytes: ByteArray) = posicoes(bytes, 3).drop(1) + posicoes(bytes, 1).first()

    /** S10, o motivo do leitor. Se um dia este teste falhar, o `ZipInputStream` passou a perceber o corte. */
    @Test
    fun `o ZipInputStream nao percebe o corte entre duas entradas`() {
        val inteiro = zip()
        val lidas = fronteiras(inteiro).map { corte ->
            var quantas = 0
            ZipInputStream(ByteArrayInputStream(inteiro.copyOf(corte))).use { while (it.nextEntry != null) quantas++ }
            quantas
        }
        // Terminou sem erro nas três: as entradas que faltam somem em silêncio.
        assertThat(lidas).containsExactly(1, 2, 3).inOrder()
    }

    /** Nome → conteúdo de tudo o que o leitor entregou antes de terminar ou falhar. */
    private fun ler(bytes: ByteArray, origem: InputStream = ByteArrayInputStream(bytes)): Map<String, String> {
        val leitor = LeitorDeZipConferido(origem)
        val lidos = linkedMapOf<String, String>()
        while (true) {
            val entrada = leitor.proxima() ?: return lidos
            val saida = ByteArrayOutputStream()
            val bloco = ByteArray(7)
            while (true) {
                val n = leitor.ler(bloco)
                if (n < 0) break
                saida.write(bloco, 0, n)
            }
            lidos[entrada.name] = saida.toString()
        }
    }

    private fun exigirCortado(bytes: ByteArray, caso: String) {
        val falha = runCatching { ler(bytes) }.exceptionOrNull()
        assertWithMessage(caso).that((falha as? FalhaDominio)?.texto?.chave).isEqualTo(TextoBackupLocal.PACOTE_CORTADO)
    }

    @Test
    fun `zip inteiro e lido por completo, com e sem comentario`() {
        assertThat(ler(zip())).isEqualTo(conteudos)
        assertThat(ler(zip("comentário"))).isEqualTo(conteudos)
        assertThat(ler(zip("x".repeat(0xFFFF)))).isEqualTo(conteudos)
        // Assinatura do registro final dentro do comentário não engana a busca.
        assertThat(ler(zip("PK\u0005\u0006" + "x".repeat(40)))).isEqualTo(conteudos)
    }

    @Test
    fun `origem que entrega um byte por vez e lida igual`() {
        val bytes = zip("comentário")
        val lenta = object : FilterInputStream(ByteArrayInputStream(bytes)) {
            override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, minOf(len, 1))
        }
        assertThat(ler(bytes, lenta)).isEqualTo(conteudos)
    }

    @Test
    fun `cortado entre duas entradas falha`() {
        val inteiro = zip()
        for (corte in fronteiras(inteiro)) exigirCortado(inteiro.copyOf(corte), "corte em $corte")
    }

    @Test
    fun `cortado em cada byte do indice, do registro final e do comentario falha`() {
        val inteiro = zip("fim")
        for (corte in posicoes(inteiro, 1).first() until inteiro.size) exigirCortado(inteiro.copyOf(corte), "corte em $corte")
    }

    @Test
    fun `cortado em qualquer outro byte tambem falha`() {
        val inteiro = zip()
        for (corte in 0 until inteiro.size) {
            assertWithMessage("corte em $corte").that(runCatching { ler(inteiro.copyOf(corte)) }.isFailure).isTrue()
        }
    }

    @Test
    fun `quantidade divergente falha`() {
        for (diferenca in listOf(-1, 1)) {
            val bytes = zip()
            val campo = posicoes(bytes, 5).last() + 10
            bytes[campo] = (bytes[campo] + diferenca).toByte()
            exigirCortado(bytes, "quantidade $diferenca")
        }
    }

    @Test
    fun `bytes depois do registro final falham`() = exigirCortado(zip() + ByteArray(3), "sobra")

    /** No ZIP64 a quantidade vem como 0xFFFF, e a presença do registro basta (spec §6.1). */
    @Test
    fun `zip64 de verdade e lido, e cortado antes do registro final falha`() {
        val muitas = (1..0xFFFF + 5).associate { "$it" to "" }
        val bytes = zip(nomes = muitas)
        assertThat(ler(bytes)).hasSize(muitas.size)
        exigirCortado(bytes.copyOf(posicoes(bytes, 5).last()), "sem o registro final")
        exigirCortado(bytes.copyOf(posicoes(bytes, 1).first()), "sem o índice")
    }

    @Test
    fun `byte trocado dentro de uma entrada falha`() {
        val bytes = zip()
        bytes[30 + "a.txt".length + 3] = (bytes[30 + "a.txt".length + 3] + 1).toByte()
        assertThat(runCatching { ler(bytes) }.isFailure).isTrue()
    }
}
