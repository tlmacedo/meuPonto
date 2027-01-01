package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.NoSuchFileException

/** Operações de disco da restauração (C-122, spec §7.3, plano Tarefa 1.1), com arquivos reais. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class OperacoesDiscoTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private lateinit var de: File
    private lateinit var para: File
    private val disco = DiscoDoSistema()

    @Before
    fun setup() {
        de = temporaria.newFolder("de")
        para = temporaria.newFolder("para")
    }

    @Test
    fun `renomeia arquivo e pasta e sincroniza destino e depois origem`() {
        val sincronizadas = mutableListOf<File>()
        val observado = object : DiscoDoSistema() {
            override fun sincronizarPasta(pasta: File) {
                super.sincronizarPasta(pasta)
                sincronizadas += pasta
            }
        }
        File(de, "a.txt").writeText("a")
        File(de, "pasta/b.txt").apply { parentFile!!.mkdirs() }.writeText("b")

        observado.renomear(File(de, "a.txt"), File(para, "a.txt"))
        observado.renomear(File(de, "pasta"), File(para, "pasta"))

        assertThat(File(para, "a.txt").readText()).isEqualTo("a")
        assertThat(File(para, "pasta/b.txt").readText()).isEqualTo("b")
        assertThat(de.list()).isEmpty()
        assertThat(sincronizadas).containsExactly(para, de, para, de).inOrder()
    }

    @Test
    fun `renomear na mesma pasta sincroniza uma vez so`() {
        var vezes = 0
        val observado = object : DiscoDoSistema() {
            override fun sincronizarPasta(pasta: File) {
                vezes++
            }
        }
        File(de, "pronto").mkdirs()
        observado.renomear(File(de, "pronto"), File(de, "aplicando"))
        assertThat(vezes).isEqualTo(1)
    }

    /** F21: arquivo sobre arquivo e pasta sobre pasta vazia seriam substituídos sem erro pelo sistema (M3). */
    @Test
    fun `recusa qualquer destino existente e nada muda`() {
        val arquivo = File(de, "a").apply { writeText("origem") }
        val pasta = File(de, "p").apply { mkdirs() }.also { File(it, "x").writeText("x") }
        val destinos = listOf(
            File(para, "arquivo").apply { writeText("destino") },
            File(para, "vazio").apply { createNewFile() },
            File(para, "pastaVazia").apply { mkdirs() },
            File(para, "pastaCheia").apply { mkdirs() }.also { File(it, "y").writeText("y") }
        )
        val linkQuebrado = File(para, "link")
        Files.createSymbolicLink(linkQuebrado.toPath(), File(para, "nao-existe").toPath())
        val antes = retratoDe(temporaria.root)

        for (origem in listOf(arquivo, pasta)) for (destino in destinos + linkQuebrado) {
            assertThrows(FileAlreadyExistsException::class.java) { disco.renomear(origem, destino) }
        }
        assertThat(retratoDe(temporaria.root)).isEqualTo(antes)
    }

    @Test
    fun `origem ausente e pasta de destino ausente lancam o motivo`() {
        assertThrows(NoSuchFileException::class.java) { disco.renomear(File(de, "nada"), File(para, "nada")) }
        val origem = File(de, "a").apply { writeText("a") }
        assertThrows(NoSuchFileException::class.java) { disco.renomear(origem, File(para, "sem/pasta")) }
        assertThat(origem.readText()).isEqualTo("a")
        assertThat(para.list()).isEmpty()
    }

    @Test
    fun `sincronizacao recusada lanca com a renomeacao ja visivel no disco`() {
        for (recusada in listOf(para, de)) {
            val origem = File(de, "a").apply { writeText("a") }
            val destino = File(para, "a")
            val recusa = object : DiscoDoSistema() {
                override fun sincronizarPasta(pasta: File) {
                    if (pasta == recusada) throw IOException("recusa de teste")
                }
            }
            val erro = assertThrows(SincronizacaoRecusadaException::class.java) { recusa.renomear(origem, destino) }
            assertThat(erro).hasCauseThat().isInstanceOf(IOException::class.java)
            assertThat(origem.exists()).isFalse()
            assertThat(destino.readText()).isEqualTo("a")
            destino.delete()
        }
    }

    @Test
    fun `nao dar para ver nao e o mesmo que nao existir`() {
        assertThat(existe(File(de, "nada"))).isFalse()
        assertThat(existe(de)).isTrue()
        assertThat(existe(File(para, "link").also { Files.createSymbolicLink(it.toPath(), File("nada").toPath()) })).isTrue()

        val escondida = File(de, "escondida").apply { mkdirs() }
        File(escondida, "x").writeText("x")
        assertThat(escondida.setExecutable(false) && escondida.setReadable(false)).isTrue()
        try {
            assertThrows(IOException::class.java) { existe(File(escondida, "x")) }
            assertThrows(IOException::class.java) { listar(escondida) }
            // Destino que não pode ser visto também não serve para receber nada.
            val origem = File(de, "a").apply { writeText("a") }
            assertThrows(IOException::class.java) { disco.renomear(origem, File(escondida, "a")) }
            assertThat(origem.exists()).isTrue()
        } finally {
            escondida.setExecutable(true)
            escondida.setReadable(true)
        }
        assertThrows(IOException::class.java) { listar(File(de, "a")) }
    }

    @Test
    fun `cria e apaga pasta e sincroniza arquivo e pasta reais`() {
        val pasta = File(de, "x/y")
        disco.criarPasta(pasta)
        assertThat(pasta.isDirectory).isTrue()
        disco.criarPasta(pasta)
        val arquivo = File(pasta, "a").apply { writeText("a") }
        disco.sincronizarArquivo(arquivo)
        disco.sincronizarPasta(pasta)
        assertThat(arquivo.readText()).isEqualTo("a")
        assertThrows(IOException::class.java) { disco.criarPasta(arquivo) }
        assertThrows(IOException::class.java) { disco.sincronizarArquivo(File(de, "nada")) }
        assertThrows(IOException::class.java) { disco.sincronizarPasta(File(de, "nada")) }

        assertThat(disco.apagarTudo(File(de, "x"))).isTrue()
        assertThat(de.list()).isEmpty()
        assertThat(disco.apagarTudo(File(de, "x"))).isTrue()
    }

    @Test
    fun `apagar nao segue link para fora da pasta`() {
        val fora = File(para, "foto").apply { writeText("foto") }
        val alvo = File(de, "alvo").apply { mkdirs() }
        Files.createSymbolicLink(File(alvo, "link").toPath(), para.toPath())
        assertThat(disco.apagarTudo(alvo)).isTrue()
        assertThat(fora.readText()).isEqualTo("foto")
    }

    @Test
    fun `os cinco estados e quais fecham o portao`() {
        assertThat(EstadoRestauracao.entries.map { it.pasta to it.ativo }).containsExactly(
            "preparando" to false, "pronto" to true, "aplicando" to true, "conferindo" to true, "aplicado" to false
        ).inOrder()
    }

    @Test
    fun `pastas saem do contexto sem pedir o applicationContext`() {
        val real = ApplicationProvider.getApplicationContext<Context>()
        val semAplicacao = object : ContextWrapper(real) {
            override fun getApplicationContext(): Context? = null
        }
        val pastas = PastasRestauracao.de(semAplicacao)
        assertThat(pastas.banco).isEqualTo(real.getDatabasePath("meuponto.db"))
        assertThat(pastas.arquivos).isEqualTo(real.filesDir)
        assertThat(pastas.trabalho).isEqualTo(File(real.noBackupFilesDir, "restauracao_local"))
        assertThat(pastas.de(EstadoRestauracao.PRONTO)).isEqualTo(File(pastas.trabalho, "pronto"))
        assertThat(pastas.trabalho.exists()).isFalse()
    }
}
