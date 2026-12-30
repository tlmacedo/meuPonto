package br.com.tlmacedo.meuponto.data.repository

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Diário da restauração local (C-122, spec §6, etapa 4): é ele que diz, na próxima abertura do app,
 * se uma troca ficou pela metade. Por isso nunca pode ser lido pela metade nem com lixo.
 */
class DiarioRestauracaoTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var locais: LocaisRestauracao

    @Before
    fun setup() {
        val raiz = pasta.newFolder()
        locais = LocaisRestauracao(
            banco = File(raiz, "databases/meuponto.db"),
            arquivos = File(raiz, "files"),
            trabalho = File(raiz, "no_backup/restauracao_local")
        )
    }

    private fun gravarTexto(texto: String) {
        locais.trabalho.mkdirs()
        locais.diario.writeText(texto)
    }

    @Test
    fun `locais ficam dentro da pasta de trabalho`() {
        assertThat(locais.pastaDaMarca(42L)).isEqualTo(File(locais.trabalho, "42"))
        assertThat(locais.guarda(42L)).isEqualTo(File(locais.trabalho, "42/guarda"))
        assertThat(locais.diario).isEqualTo(File(locais.trabalho, "diario"))
    }

    @Test
    fun `grava e le de volta`() {
        val diario = DiarioRestauracao(marca = 1_735_000_000_000L, fase = FaseRestauracao.TROCANDO, haviaBanco = true)

        gravarDiario(locais, diario)

        assertThat(lerDiario(locais)).isEqualTo(diario)
        assertThat(locais.diario.readText())
            .isEqualTo("marca=1735000000000\nfase=TROCANDO\nhaviaBanco=true\n")
        assertThat(locais.diarioTemporario.exists()).isFalse()
    }

    @Test
    fun `grava sem banco no destino`() {
        val diario = DiarioRestauracao(marca = 7L, fase = FaseRestauracao.TROCANDO, haviaBanco = false)

        gravarDiario(locais, diario)

        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `regravar troca a fase`() {
        val diario = DiarioRestauracao(marca = 7L, fase = FaseRestauracao.TROCANDO, haviaBanco = true)
        gravarDiario(locais, diario)

        gravarDiario(locais, diario.copy(fase = FaseRestauracao.CONCLUIDA))

        assertThat(lerDiario(locais)).isEqualTo(diario.copy(fase = FaseRestauracao.CONCLUIDA))
        assertThat(locais.diarioTemporario.exists()).isFalse()
    }

    @Test
    fun `arquivo ausente devolve null`() {
        assertThat(lerDiario(locais)).isNull()
        // Ler não cria a pasta de trabalho.
        assertThat(locais.trabalho.exists()).isFalse()
    }

    @Test
    fun `arquivo truncado ou com lixo devolve null`() {
        val ilegiveis = listOf(
            "",
            "marca=7\n",
            "marca=7\nfase=TROCANDO\n",
            "marca=7\nfase=TROCANDO\nhaviaBanco=",
            "marca=7\nfase=TROCANDO\nhaviaBanco=sim\n",
            "marca=sete\nfase=TROCANDO\nhaviaBanco=true\n",
            "marca=7\nfase=DESCONHECIDA\nhaviaBanco=true\n",
            "marca=7\nfase=trocando\nhaviaBanco=true\n",
            "marca=7\nfase=TROCANDO\nhaviaBanco=true\nsobra=1\n",
            "marca=7\nmarca=8\nfase=TROCANDO\nhaviaBanco=true\n",
            "marca=7\nfase=TROCANDO\nfase=CONCLUIDA\n",
            "\u0000\u0001\u0002lixo binario",
            "x".repeat(10_000)
        )

        ilegiveis.forEach { texto ->
            gravarTexto(texto)
            assertThat(lerDiario(locais)).isNull()
        }
    }

    @Test
    fun `pasta no lugar do diario devolve null`() {
        File(locais.diario, "filho").apply { parentFile!!.mkdirs() }.writeText("x")

        assertThat(lerDiario(locais)).isNull()
    }

    @Test
    fun `examinar distingue ausente, ilegivel e lido`() {
        assertThat(examinarDiario(locais)).isEqualTo(LeituraDiario.Ausente)

        gravarTexto("marca=7\nfase=TROC")
        assertThat(examinarDiario(locais)).isEqualTo(LeituraDiario.Ilegivel)

        locais.diario.delete()
        File(locais.diario, "filho").apply { parentFile!!.mkdirs() }.writeText("x")
        assertThat(examinarDiario(locais)).isEqualTo(LeituraDiario.Ilegivel)

        locais.diario.deleteRecursively()
        val diario = DiarioRestauracao(marca = 7L, fase = FaseRestauracao.CONCLUIDA, haviaBanco = false)
        gravarDiario(locais, diario)
        assertThat(examinarDiario(locais)).isEqualTo(LeituraDiario.Lido(diario))
    }

    @Test
    fun `gravacao interrompida antes de renomear mantem o diario anterior`() {
        val diario = DiarioRestauracao(marca = 7L, fase = FaseRestauracao.TROCANDO, haviaBanco = true)
        gravarDiario(locais, diario)
        // O app morreu depois de escrever o temporário e antes de renomear.
        locais.diarioTemporario.writeText("marca=7\nfase=CONC")

        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `apagar remove o diario e o temporario`() {
        gravarDiario(locais, DiarioRestauracao(marca = 7L, fase = FaseRestauracao.TROCANDO, haviaBanco = true))
        locais.diarioTemporario.writeText("pela metade")

        apagarDiario(locais)

        assertThat(locais.diario.exists()).isFalse()
        assertThat(locais.diarioTemporario.exists()).isFalse()
        assertThat(lerDiario(locais)).isNull()
    }

    @Test
    fun `apagar sem diario nao falha nem cria a pasta`() {
        apagarDiario(locais)

        assertThat(locais.trabalho.exists()).isFalse()
    }
}
