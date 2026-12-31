package br.com.tlmacedo.meuponto.data.repository

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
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

    /** Diário com manifesto de presença; por padrão, só `comprovantes` e `datastore` existiam e nenhuma foi guardada. */
    private fun diario(
        marca: Long = 7L,
        fase: FaseRestauracao = FaseRestauracao.TROCANDO,
        haviaBanco: Boolean = true,
        banco: Map<String, Long> = if (haviaBanco) mapOf("" to 4096L, "-wal" to 0L) else emptyMap(),
        trocaPastas: Boolean = true,
        pastas: Set<String> = setOf("comprovantes", "datastore"),
        guardadas: Set<String> = emptySet()
    ) = DiarioRestauracao(marca, fase, haviaBanco, banco, trocaPastas, pastas, guardadas)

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
        val diario = diario(marca = 1_735_000_000_000L, guardadas = setOf("comprovantes"))

        gravarDiario(locais, diario)

        assertThat(lerDiario(locais)).isEqualTo(diario)
        assertThat(locais.diario.readText()).isEqualTo(
            "marca=1735000000000\nfase=TROCANDO\nhaviaBanco=true\ntrocaPastas=true\n" +
                "banco.principal=4096\nbanco.-wal=0\nbanco.-shm=ausente\nbanco.-journal=ausente\n" +
                "havia.comprovantes=true\nhavia.logos=false\nhavia.chamados=false\nhavia.datastore=true\n" +
                "guardada.comprovantes=true\nguardada.logos=false\nguardada.chamados=false\nguardada.datastore=false\n"
        )
        assertThat(locais.diarioTemporario.exists()).isFalse()
    }

    @Test
    fun `manifesto de presenca vai e volta em cada combinacao`() {
        val combinacoes = listOf(emptySet(), setOf("logos"), setOf("chamados", "datastore"), PASTAS_RESTAURADAS.toSet())

        combinacoes.forEach { pastas ->
            listOf(true, false).forEach { trocaPastas ->
                val diario = diario(trocaPastas = trocaPastas, pastas = pastas)
                gravarDiario(locais, diario)
                assertThat(lerDiario(locais)).isEqualTo(diario)
            }
        }
    }

    @Test
    fun `avanco da guarda vai e volta em cada combinacao`() {
        listOf(emptySet(), setOf("comprovantes"), setOf("datastore"), setOf("comprovantes", "datastore")).forEach { guardadas ->
            listOf(FaseRestauracao.TROCANDO, FaseRestauracao.DESFEITA, FaseRestauracao.CONCLUIDA).forEach { fase ->
                val diario = diario(fase = fase, guardadas = guardadas)
                gravarDiario(locais, diario)
                assertThat(lerDiario(locais)).isEqualTo(diario)
            }
        }
    }

    @Test
    fun `diario nao aceita pasta guardada que contradiz o resto`() {
        val contradicoes = listOf<() -> DiarioRestauracao>(
            { diario(guardadas = setOf("logos")) },
            { diario(trocaPastas = false, guardadas = setOf("comprovantes")) },
            { diario(fase = FaseRestauracao.PREPARANDO, guardadas = setOf("comprovantes")) }
        )

        contradicoes.forEach { montar ->
            assertThat(runCatching(montar).exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
        }
    }

    @Test
    fun `o maior diario possivel cabe no limite de leitura`() {
        val faseMaisLonga = FaseRestauracao.entries.maxBy { it.name.length }
        val diario = diario(
            marca = Long.MIN_VALUE, fase = faseMaisLonga, haviaBanco = true,
            banco = (listOf("") + SUFIXOS_AUXILIARES).associateWith { Long.MAX_VALUE },
            trocaPastas = false, pastas = emptySet()
        )

        gravarDiario(locais, diario)

        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `manifesto do banco vai e volta em cada combinacao`() {
        listOf(
            mapOf("" to 0L), mapOf("" to 4096L, "-wal" to 0L, "-shm" to 32_768L, "-journal" to 512L),
            mapOf("" to 1L, "-journal" to 9L)
        ).forEach { banco ->
            gravarDiario(locais, diario(banco = banco))
            assertThat(lerDiario(locais)).isEqualTo(diario(banco = banco))
        }
        // Sem o arquivo principal, o auxiliar que havia também é registrado.
        val semPrincipal = diario(haviaBanco = false, banco = mapOf("-journal" to 9L))
        gravarDiario(locais, semPrincipal)
        assertThat(lerDiario(locais)).isEqualTo(semPrincipal)
    }

    @Test
    fun `diario nao aceita manifesto do banco que contradiz o resto`() {
        listOf<() -> DiarioRestauracao>(
            { diario(haviaBanco = true, banco = mapOf("-wal" to 0L)) },
            { diario(haviaBanco = false, banco = mapOf("" to 1L)) },
            { diario(banco = mapOf("" to 1L, "-outro" to 1L)) },
            { diario(banco = mapOf("" to -1L)) }
        ).forEach { assertThat(runCatching(it).exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java) }
    }

    @Test
    fun `gravar rele o que ficou em disco e nao aceita outro conteudo`() {
        val ops = OperacoesArquivo(renomear = { origem, destino ->
            origem.renameTo(destino).also { destino.appendText("sobra=1\n") }
        })

        assertThat(runCatching { gravarDiario(locais, diario(), ops) }.exceptionOrNull())
            .isInstanceOf(IllegalStateException::class.java)
    }

    @Test
    fun `apagar so devolve true com prova de que o diario e o temporario sairam`() {
        gravarDiario(locais, diario())
        locais.diarioTemporario.writeText("pela metade")

        assertThat(apagarDiario(locais, OperacoesArquivo(apagar = { true }))).isFalse()
        assertThat(apagarDiario(locais, OperacoesArquivo(apagar = { it != locais.diarioTemporario && it.delete() }))).isFalse()
        // O temporário que não sai segura o diário: é ele que manda a próxima abertura limpar.
        assertThat(lerDiario(locais)).isEqualTo(diario())

        assertThat(apagarDiario(locais)).isTrue()
        assertThat(apagarDiario(locais)).isTrue()
    }

    @Test
    fun `cada fase vai e volta`() {
        assertThat(FaseRestauracao.entries.map { it.name })
            .containsExactly("PREPARANDO", "TROCANDO", "CONCLUIDA", "DESFEITA").inOrder()

        FaseRestauracao.entries.forEach { fase ->
            gravarDiario(locais, diario(fase = fase))
            assertThat(lerDiario(locais)).isEqualTo(diario(fase = fase))
        }
    }

    @Test
    fun `diario nao aceita pasta fora das restauradas`() {
        val erro = runCatching { diario(pastas = setOf("shared_prefs")) }.exceptionOrNull()

        assertThat(erro).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `grava sem banco no destino`() {
        val diario = diario(haviaBanco = false)

        gravarDiario(locais, diario)

        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `regravar troca a fase`() {
        val diario = diario()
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
        val cabeca = "marca=7\nfase=TROCANDO\nhaviaBanco=true\ntrocaPastas=true\n"
        val havia = "havia.comprovantes=true\nhavia.logos=false\nhavia.chamados=false\nhavia.datastore=true\n"
        val guardadas = "guardada.comprovantes=true\nguardada.logos=false\nguardada.chamados=false\nguardada.datastore=false\n"
        val banco = "banco.principal=4096\nbanco.-wal=0\nbanco.-shm=ausente\nbanco.-journal=ausente\n"
        val pastas = banco + havia + guardadas
        // O texto inteiro é legível: garante que cada caso abaixo falha pelo defeito que carrega.
        gravarTexto(cabeca + pastas)
        assertThat(lerDiario(locais)).isEqualTo(diario(guardadas = setOf("comprovantes")))

        val ilegiveis = listOf(
            "",
            "marca=7\n",
            "marca=7\nfase=TROCANDO\n",
            "marca=7\nfase=TROCANDO\nhaviaBanco=",
            "marca=7\nfase=TROCANDO\nhaviaBanco=sim\ntrocaPastas=true\n$pastas",
            "marca=sete\nfase=TROCANDO\nhaviaBanco=true\ntrocaPastas=true\n$pastas",
            "marca=7\nfase=DESCONHECIDA\nhaviaBanco=true\ntrocaPastas=true\n$pastas",
            "marca=7\nfase=trocando\nhaviaBanco=true\ntrocaPastas=true\n$pastas",
            "${cabeca}${pastas}sobra=1\n",
            "marca=7\nmarca=8\nfase=TROCANDO\nhaviaBanco=true\ntrocaPastas=true\n$pastas",
            "marca=7\nfase=TROCANDO\nfase=CONCLUIDA\n",
            // Formato antigo, sem o manifesto de presença: nunca "nenhuma pasta existia".
            "marca=7\nfase=TROCANDO\nhaviaBanco=true\n",
            // Sem dizer se as pastas entram na troca.
            "marca=7\nfase=TROCANDO\nhaviaBanco=true\n$pastas",
            // Sem o avanço da guarda (formato de oito linhas) ou com ele cortado: nunca "nenhuma foi guardada".
            cabeca + banco + havia,
            // Formato de doze linhas, sem o manifesto do banco: nunca "não havia auxiliar".
            cabeca + havia + guardadas,
            (cabeca + pastas).replace("banco.-wal=0\n", ""),
            (cabeca + pastas).replace("banco.-wal=0", "banco.-wal="),
            (cabeca + pastas).replace("banco.-wal=0", "banco.-wal=-1"),
            (cabeca + pastas).replace("banco.-wal=0", "banco.-wal=true"),
            (cabeca + pastas).replace("banco.-shm", "banco.-wal"),
            (cabeca + pastas).replace("banco.principal=4096", "banco.principal=ausente"),
            cabeca + banco + havia + guardadas.substringBeforeLast("guardada.datastore"),
            cabeca + banco + havia + guardadas.replace("guardada.comprovantes=true", "guardada.comprovantes=sim"),
            // Contradição: guardada sem ter existido, sem a troca de pastas ou antes de a troca começar.
            cabeca + banco + havia + guardadas.replace("guardada.logos=false", "guardada.logos=true"),
            (cabeca + pastas).replace("trocaPastas=true", "trocaPastas=false"),
            (cabeca + pastas).replace("fase=TROCANDO", "fase=PREPARANDO"),
            // Manifesto cortado: falta pasta, valor pela metade, última linha sem o fim.
            cabeca,
            "${cabeca}${banco}havia.comprovantes=true\nhavia.logos=false\nhavia.chamados=false\n",
            "${cabeca}${banco}havia.comprovantes=true\nhavia.logos=false\nhavia.chamados=false\nhavia.datastore=tr",
            (cabeca + pastas).dropLast(1),
            // Valor que não é booleano estrito, pasta desconhecida, pasta repetida.
            cabeca + banco + havia.replace("havia.comprovantes=true", "havia.comprovantes=sim") + guardadas,
            cabeca + banco + havia.replace("havia.datastore", "havia.fotos") + guardadas,
            cabeca + banco + havia.replace("havia.logos", "havia.comprovantes") + guardadas,
            "${cabeca}${pastas}guardada.fotos=true\n",
            "\u0000\u0001\u0002lixo binario",
            "x".repeat(10_000)
        )

        ilegiveis.forEach { texto ->
            gravarTexto(texto)
            assertWithMessage("diário: %s", texto.take(120)).that(examinarDiario(locais)).isEqualTo(LeituraDiario.Ilegivel)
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
        val diario = diario(fase = FaseRestauracao.CONCLUIDA, haviaBanco = false)
        gravarDiario(locais, diario)
        assertThat(examinarDiario(locais)).isEqualTo(LeituraDiario.Lido(diario))
    }

    @Test
    fun `gravacao interrompida antes de renomear mantem o diario anterior`() {
        val diario = diario()
        gravarDiario(locais, diario)
        // O app morreu depois de escrever o temporário e antes de renomear.
        locais.diarioTemporario.writeText("marca=7\nfase=CONC")

        assertThat(lerDiario(locais)).isEqualTo(diario)
    }

    @Test
    fun `apagar remove o diario e o temporario`() {
        gravarDiario(locais, diario())
        locais.diarioTemporario.writeText("pela metade")

        apagarDiario(locais)

        assertThat(locais.diario.exists()).isFalse()
        assertThat(locais.diarioTemporario.exists()).isFalse()
        assertThat(lerDiario(locais)).isNull()
    }

    @Test
    fun `apagar sem diario nao falha nem cria a pasta`() {
        val sincronizadas = mutableListOf<File>()

        apagarDiario(locais, OperacoesArquivo(sincronizarPasta = { sincronizadas += it }))

        assertThat(locais.trabalho.exists()).isFalse()
        assertThat(sincronizadas).isEmpty()
    }

    @Test
    fun `gravar e apagar sincronizam o arquivo e a pasta de trabalho`() {
        val sincronizadas = mutableListOf<File>()
        val ops = OperacoesArquivo(sincronizarPasta = { sincronizadas += it })

        gravarDiario(locais, diario(), ops)
        // A renomeação do temporário é dentro da pasta de trabalho: uma sincronização só.
        assertThat(sincronizadas).containsExactly(locais.trabalho)

        apagarDiario(locais, ops)
        assertThat(sincronizadas).containsExactly(locais.trabalho, locais.trabalho).inOrder()
    }

    @Test
    fun `falha ao sincronizar a pasta nao impede gravar nem apagar o diario`() {
        val ops = OperacoesArquivo(sincronizarPasta = { throw java.io.IOException("pasta não abre") })

        gravarDiario(locais, diario(), ops)
        assertThat(lerDiario(locais)).isEqualTo(diario())

        apagarDiario(locais, ops)
        assertThat(locais.diario.exists()).isFalse()
    }

    @Test
    fun `sincronizacao de producao aceita uma pasta e recusa o que nao existe`() {
        locais.trabalho.mkdirs()

        // Nesta plataforma (JVM em macOS ou Linux) abrir a pasta para sincronizar funciona.
        sincronizarPastaNoDisco(locais.trabalho)

        val erro = runCatching { sincronizarPastaNoDisco(File(locais.trabalho, "nao-existe")) }.exceptionOrNull()
        assertThat(erro).isInstanceOf(java.io.IOException::class.java)
        // Pelo caminho de melhor esforço, a mesma falha é só registrada.
        OperacoesArquivo().sincronizar(File(locais.trabalho, "nao-existe"))
    }
}
