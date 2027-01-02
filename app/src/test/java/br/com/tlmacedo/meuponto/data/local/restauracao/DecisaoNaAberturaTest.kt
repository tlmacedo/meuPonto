package br.com.tlmacedo.meuponto.data.local.restauracao

import android.util.Log
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.CONFERINDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PREPARANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path

/** Decisão pelo nome da pasta (C-122, spec §7.2, plano Tarefa 1.3). */
class DecisaoNaAberturaTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private var contador = 0
    private fun cenario(tipo: TipoPacote = TipoPacote.COMPLETO) = CenarioRestauracao(temporaria.newFolder("c${contador++}"), tipo)

    private val naoConfere = { ResultadoDaConferencia.NaoPassou("de teste") }

    private fun exigirParada(resultado: ResultadoDaPartida, motivo: MotivoParada, caso: String = "") {
        assertWithMessage(caso).that(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)
        assertWithMessage("$caso: $resultado").that((resultado as ResultadoDaPartida.Parada).motivo).isEqualTo(motivo)
    }

    @Test
    fun `sem pasta de trabalho ou com ela vazia nao ha nada a fazer, e nada e criado`() {
        val c = cenario()
        val antes = c.retrato()
        val disco = c.disco()
        assertThat(c.partida(disco)).isEqualTo(ResultadoDaPartida.NadaAFazer)
        assertThat(c.retrato()).isEqualTo(antes)

        c.pastas.trabalho.mkdirs()
        val comVazia = c.retrato()
        assertThat(c.partida(disco)).isEqualTo(ResultadoDaPartida.NadaAFazer)
        assertThat(c.retrato()).isEqualTo(comVazia)
        assertThat(disco.operacoes).isEmpty()
    }

    /** As 32 combinações: nenhum nome, os cinco sozinhos (escritos à mão) e as 26 com dois ou mais, todas Parada. */
    @Test
    fun `as 32 combinacoes dos cinco nomes`() {
        val sozinhos = mapOf(
            emptySet<EstadoRestauracao>() to ResultadoDaPartida.NadaAFazer,
            setOf(PREPARANDO) to ResultadoDaPartida.NaoConcluida,
            setOf(PRONTO) to ResultadoDaPartida.Aplicada,
            setOf(APLICANDO) to ResultadoDaPartida.Aplicada,
            setOf(CONFERINDO) to ResultadoDaPartida.Aplicada,
            setOf(APLICADO) to ResultadoDaPartida.Aplicada
        )
        var paradas = 0
        for (mascara in 0 until 32) {
            val nomes = EstadoRestauracao.entries.filterIndexed { i, _ -> mascara and (1 shl i) != 0 }.toSet()
            val c = cenario()
            c.pastas.trabalho.mkdirs()
            nomes.forEach { c.montar(it) }
            val antes = c.retrato()
            val disco = c.disco()
            val resultado = c.partida(disco)
            val esperado = sozinhos[nomes]
            if (esperado != null) {
                assertWithMessage("$nomes").that(resultado).isEqualTo(esperado)
            } else {
                paradas++
                exigirParada(resultado, MotivoParada.ESTADO_DESCONHECIDO, "$nomes")
                assertWithMessage("$nomes").that(c.retrato()).isEqualTo(antes)
                assertWithMessage("$nomes").that(disco.operacoes).isEmpty()
            }
        }
        assertThat(paradas).isEqualTo(26)
    }

    @Test
    fun `nome desconhecido, arquivo no lugar da pasta e pasta que nao pode ser listada sao parada`() {
        val casos = mapOf<String, (CenarioRestauracao) -> Unit>(
            "nome desconhecido sozinho" to { File(it.pastas.trabalho, "voltando").mkdirs() },
            "nome desconhecido junto de pronto" to { it.montar(PRONTO); File(it.pastas.trabalho, "x").writeText("x") },
            "maiúscula" to { File(it.pastas.trabalho, "Pronto ").mkdirs() },
            "arquivo chamado pronto" to { it.pastas.trabalho.mkdirs(); File(it.pastas.trabalho, "pronto").writeText("x") },
            "arquivo chamado aplicado" to { it.pastas.trabalho.mkdirs(); File(it.pastas.trabalho, "aplicado").writeText("x") }
        )
        for ((caso, montar) in casos) {
            val c = cenario().also(montar)
            val antes = c.retrato()
            exigirParada(c.partida(), MotivoParada.ESTADO_DESCONHECIDO, caso)
            assertWithMessage(caso).that(c.retrato()).isEqualTo(antes)
        }

        val arquivo = cenario().also { it.pastas.trabalho.writeText("x") }
        exigirParada(arquivo.partida(), MotivoParada.PASTA_ILEGIVEL, "arquivo no lugar da pasta de trabalho")

        val fechada = cenario().montar(PREPARANDO)
        assertThat(fechada.pastas.trabalho.setReadable(false)).isTrue()
        try {
            exigirParada(fechada.partida(), MotivoParada.PASTA_ILEGIVEL, "sem permissão")
        } finally {
            fechada.pastas.trabalho.setReadable(true)
        }
    }

    @Test
    fun `conteudo em antigo com preparando ou pronto e parada, e antigo vazia nao e`() {
        val sujeiras = mapOf<String, (File) -> Unit>(
            "banco antigo" to { File(it, "banco/meuponto.db").writeText("x") },
            "auxiliar" to { File(it, "banco/meuponto.db-wal").writeText("") },
            "pasta guardada" to { File(it, "comprovantes").mkdirs() },
            "recriada" to { File(it, "datastore-recriada-1").mkdirs() },
            "arquivo no lugar de antigo/banco" to { File(it, "banco").delete(); File(it, "banco").writeText("") }
        )
        for (estado in listOf(PREPARANDO, PRONTO)) for ((caso, sujar) in sujeiras) {
            val c = cenario().montar(estado)
            sujar(c.pastas.antigo(estado))
            val antes = c.retrato()
            exigirParada(c.partida(), MotivoParada.FORA_DA_SEQUENCIA, "$estado $caso")
            assertWithMessage("$estado $caso").that(c.retrato()).isEqualTo(antes)
        }
        // Preparo interrompido antes de criar qualquer pasta, ou com antigo/ ainda sem antigo/banco/.
        val cedo = cenario().also { it.pastas.de(PREPARANDO).mkdirs() }
        assertThat(cedo.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
        cedo.pastas.antigo(PREPARANDO).mkdirs()
        assertThat(cedo.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
    }

    /** F25: a lista pode estar completa em `preparando/`; ela não autoriza nada. */
    @Test
    fun `preparando com pacote completo so sincroniza o nome e nada muda`() {
        val c = cenario().montar(PREPARANDO)
        val antes = c.retrato()
        val disco = c.disco()
        assertThat(c.partida(disco)).isEqualTo(ResultadoDaPartida.NaoConcluida)
        assertThat(disco.operacoes).containsExactly(Operacao(TipoOperacao.SINCRONIZAR, null, c.pastas.trabalho))
        assertThat(c.retrato()).isEqualTo(antes)
    }

    @Test
    fun `aplicado abre sem mexer em nada, mesmo com o disco recusando tudo`() {
        val c = cenario().montar(APLICADO)
        File(c.pastas.antigo(APLICADO), "qualquer/coisa").mkdirs()
        val antes = c.retrato()
        val disco = c.disco { _, _ -> Falha.RECUSAR }
        assertThat(c.partida(disco)).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(c.retrato()).isEqualTo(antes)
    }

    /** F2: se o pacote recusado ficasse em `pronto/`, seria aceito amanhã, por cima dos pontos novos. */
    @Test
    fun `pacote que nao confere vira preparando, com o estado antigo identico`() {
        val novo: (CenarioRestauracao) -> File = { it.pastas.novo(PRONTO) }
        val defeitos = mapOf<String, (CenarioRestauracao) -> Unit>(
            "lista ausente" to { it.pastas.lista(PRONTO).delete() },
            "lista cortada" to { c -> c.pastas.lista(PRONTO).let { it.writeText(it.readText().dropLast(1)) } },
            "pasta no lugar da lista" to { c -> c.pastas.lista(PRONTO).let { it.delete(); it.mkdirs() } },
            "foto a menos" to { File(novo(it), "comprovantes/2026/nova foto.jpg").delete() },
            "foto a mais" to { File(novo(it), "comprovantes/2026/outra.jpg").writeText("x") },
            "foto cortada" to { File(novo(it), "comprovantes/2026/nova foto.jpg").writeText("foto") },
            "foto no lugar errado" to {
                File(novo(it), "comprovantes/2026/nova foto.jpg").renameTo(File(novo(it), "logos/nova foto.jpg"))
            },
            "link no lugar da foto" to {
                val foto = File(novo(it), "comprovantes/2026/nova foto.jpg")
                foto.delete()
                Files.createSymbolicLink(foto.toPath(), it.pastas.banco.toPath())
            },
            "pasta a menos" to { File(novo(it), "chamados").delete() },
            "arquivo no lugar da pasta" to { c -> File(novo(c), "chamados").let { it.delete(); it.writeText("") } },
            "pasta desconhecida" to { File(novo(it), "outra").mkdirs() },
            "hash do banco" to { File(novo(it), "banco/meuponto.db").writeText("banco-nov0") },
            "tamanho do banco" to { File(novo(it), "banco/meuponto.db").appendText("x") },
            "banco ausente" to { File(novo(it), "banco/meuponto.db").delete() },
            "-wal vazio ao lado" to { File(novo(it), "banco/meuponto.db-wal").writeText("") },
            "-journal ao lado" to { File(novo(it), "banco/meuponto.db-journal").writeText("x") },
            "-shm ao lado" to { File(novo(it), "banco/meuponto.db-shm").writeText("x") },
            "sem antigo/banco" to { File(it.pastas.antigo(PRONTO), "banco").delete() },
            "sem antigo" to { it.pastas.antigo(PRONTO).deleteRecursively() },
            "sobra na pasta do estado" to { File(it.pastas.de(PRONTO), "marcador").writeText("") }
        )
        for ((caso, estragar) in defeitos) {
            val c = cenario().montar(PRONTO).also(estragar)
            val esperado = c.retrato().mapKeys { (k, _) -> k.replace("restauracao_local/pronto", "restauracao_local/preparando") }
            assertWithMessage(caso).that(c.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
            assertWithMessage(caso).that(c.retrato()).isEqualTo(esperado.toSortedMap())
            // Continua recusado na partida seguinte, sem nova tentativa.
            assertWithMessage(caso).that(c.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
        }
    }

    /** P11: o `app` é comparado mesmo com a mesma versão do banco. */
    @Test
    fun `pacote de outra versao do app ou do banco e recusado`() {
        val casos = mapOf(
            "banco maior" to (CenarioRestauracao.APP to CenarioRestauracao.VERSAO + 1),
            "banco menor" to (CenarioRestauracao.APP to CenarioRestauracao.VERSAO - 1),
            "app mais novo" to (CenarioRestauracao.APP - 1 to CenarioRestauracao.VERSAO),
            "app mais velho" to (CenarioRestauracao.APP + 1 to CenarioRestauracao.VERSAO)
        )
        for (tipo in TipoPacote.entries) for ((caso, versoes) in casos) {
            val c = cenario(tipo).montar(PRONTO, app = versoes.first, userVersion = versoes.second)
            val oficial = retratoDe(c.pastas.arquivos) + retratoDe(c.pastas.banco.parentFile!!)
            assertWithMessage(caso).that(c.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
            assertWithMessage(caso).that(c.estadoNoDisco()).isEqualTo("preparando")
            assertWithMessage(caso).that(retratoDe(c.pastas.arquivos) + retratoDe(c.pastas.banco.parentFile!!)).isEqualTo(oficial)
        }
    }

    @Test
    fun `recusa ao tirar o pacote ruim de pronto e parada, e nao abertura`() {
        for (tipo in listOf(TipoOperacao.MOVER, TipoOperacao.SINCRONIZAR)) {
            val c = cenario().montar(PRONTO, app = CenarioRestauracao.APP + 1)
            val conteudos = conteudosDe(c.raiz)
            // A primeira sincronização é a do nome encontrado; a recusada é a de depois da renomeação.
            val disco = c.disco { i, op -> if (i > 0 && op.tipo == tipo) Falha.RECUSAR else null }
            val motivo = if (tipo == TipoOperacao.MOVER) MotivoParada.RENOMEACAO_RECUSADA else MotivoParada.SINCRONIZACAO_RECUSADA
            exigirParada(c.partida(disco), motivo, "$tipo")
            assertThat(conteudosDe(c.raiz)).isEqualTo(conteudos)
            assertThat(c.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
            assertThat(c.estadoNoDisco()).isEqualTo("preparando")
        }
    }

    /** F20 e P13. A lista do que é sincronizado antes de agir é a da spec §7.3, escrita à mão. */
    @Test
    fun `a partida sincroniza antes de agir, e a recusa e parada com o disco identico`() {
        fun esperadas(c: CenarioRestauracao, estado: EstadoRestauracao): List<File> = when (estado) {
            APLICANDO -> listOf(
                c.pastas.trabalho, File(c.raiz, "databases"), File(c.raiz, "files"), c.pastas.novo(estado),
                File(c.pastas.novo(estado), "banco"), c.pastas.antigo(estado), File(c.pastas.antigo(estado), "banco")
            )
            else -> listOf(c.pastas.trabalho)
        }
        for (estado in listOf(PREPARANDO, PRONTO, APLICANDO, CONFERINDO)) {
            val inteiro = cenario().montar(estado)
            val disco = inteiro.disco()
            inteiro.partida(disco)
            val antesDeAgir = disco.operacoes.takeWhile { it.tipo == TipoOperacao.SINCRONIZAR }.map { it.alvo }
            assertWithMessage("$estado").that(antesDeAgir).containsExactlyElementsIn(esperadas(inteiro, estado))

            for (i in antesDeAgir.indices) {
                val c = cenario().montar(estado)
                val antes = c.retrato()
                exigirParada(c.partida(c.disco { n, _ -> Falha.RECUSAR.takeIf { n == i } }), MotivoParada.SINCRONIZACAO_RECUSADA, "$estado $i")
                assertWithMessage("$estado $i").that(c.retrato()).isEqualTo(antes)
            }
        }
    }

    @Test
    fun `falta de memoria em qualquer operacao e parada na mesma chamada`() {
        for (estado in listOf(PREPARANDO, PRONTO, APLICANDO, CONFERINDO)) {
            var i = 0
            while (true) {
                val c = cenario().montar(estado)
                val conteudos = conteudosDe(c.raiz)
                val disco = c.disco { n, _ -> Falha.FALTAR_MEMORIA.takeIf { n == i } }
                val resultado = c.partida(disco)
                if (!disco.falhou) break
                assertWithMessage("$estado $i").that(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)
                assertWithMessage("$estado $i").that(conteudosDe(c.raiz)).isEqualTo(conteudos)
                i++
            }
            assertThat(i).isGreaterThan(0)
        }
    }

    @Test
    fun `em aplicando a lista ilegivel e parada, e a versao do app ja nao conta`() {
        val ilegivel = cenario().montar(APLICANDO).also { it.pastas.lista(APLICANDO).appendText("x") }
        val antes = ilegivel.retrato()
        exigirParada(ilegivel.partida(), MotivoParada.LISTA_ILEGIVEL)
        assertThat(ilegivel.retrato()).isEqualTo(antes)

        // App atualizado durante uma Parada (spec §12): a troca termina, e quem migra é a conferência.
        val atualizado = cenario().montar(APLICANDO, app = CenarioRestauracao.APP - 1, userVersion = CenarioRestauracao.VERSAO - 1)
        assertThat(atualizado.partida()).isEqualTo(ResultadoDaPartida.Aplicada)
    }

    @Test
    fun `em conferindo a lista nao e lida e so a conferencia decide`() {
        val c = cenario().montar(CONFERINDO)
        c.pastas.lista(CONFERINDO).delete()
        val antes = c.retrato()
        exigirParada(c.partida(conferir = naoConfere), MotivoParada.BANCO_NAO_PASSOU)
        exigirParada(c.partida(conferir = { throw OutOfMemoryError("de teste") }), MotivoParada.ERRO_INESPERADO)
        exigirParada(c.partida(conferir = { throw IllegalStateException("de teste") }), MotivoParada.BANCO_NAO_PASSOU)
        assertThat(c.retrato()).isEqualTo(antes)
        assertThat(c.partida()).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(c.estadoNoDisco()).isEqualTo("aplicado")
    }

    /** Um caminho cuja consulta falha nas primeiras [vezes]. */
    private fun falhando(pasta: File, erro: Throwable, vezes: Int = Int.MAX_VALUE) = object : File(pasta.path) {
        private var consultas = 0
        override fun toPath(): Path = if (consultas++ < vezes) throw erro else super.toPath()
    }

    private val inesperados = listOf(IllegalStateException("de teste"), SecurityException("de teste"), OutOfMemoryError("de teste"))

    @Test
    fun `erro inesperado so libera o app com a pasta comprovadamente ausente`() {
        val erro = IllegalStateException("de teste")
        val c = cenario()
        assertThat(decidirErroInesperado(erro) { c.pastas.trabalho }).isEqualTo(ResultadoDaPartida.NadaAFazer)
        assertThat(c.pastas.trabalho.exists()).isFalse()

        c.pastas.trabalho.mkdirs()
        exigirParada(decidirErroInesperado(erro) { c.pastas.trabalho }, MotivoParada.ERRO_INESPERADO, "vazia")
        c.montar(PRONTO)
        exigirParada(decidirErroInesperado(erro) { c.pastas.trabalho }, MotivoParada.ERRO_INESPERADO, "pronto")
    }

    /** Em teste JVM puro o `Log` do Android lança, e é essa a falha ao registrar. */
    @Test
    fun `falha ao registrar o erro nao muda a decisao de abrir`() {
        assertThat(runCatching { Log.w("teste", "teste") }.isFailure).isTrue()
        val ausente = cenario().pastas.trabalho
        for (erro in inesperados) {
            assertWithMessage("$erro").that(decidirErroInesperado(erro) { ausente }).isEqualTo(ResultadoDaPartida.NadaAFazer)
        }
    }

    /** Com um arquivo comum no lugar do pai, o sistema não confirma nem que a pasta existe nem que não existe. */
    @Test
    fun `erro inesperado e parada quando nao ha prova de que a pasta nao existe`() {
        val trabalho = File(temporaria.newFile(), "restauracao_local")
        assertThat(Files.exists(trabalho.toPath(), LinkOption.NOFOLLOW_LINKS)).isFalse()
        assertThat(Files.notExists(trabalho.toPath(), LinkOption.NOFOLLOW_LINKS)).isFalse()
        exigirParada(decidirErroInesperado(IllegalStateException("de teste")) { trabalho }, MotivoParada.ERRO_INESPERADO)
    }

    @Test
    fun `erro inesperado e parada quando a consulta da pasta ou a montagem do caminho falha`() {
        val ausente = cenario().pastas.trabalho
        for (falha in inesperados) {
            val casos = mapOf<String, () -> File>(
                "consulta" to { falhando(ausente, falha) },
                "caminho" to { throw falha }
            )
            for ((caso, trabalho) in casos) {
                val resultado = decidirErroInesperado(Error("x"), trabalho)
                exigirParada(resultado, MotivoParada.ERRO_INESPERADO, "$caso: $falha")
                // As duas causas, só pelo tipo: a mensagem pode trazer caminho de arquivo.
                val detalhe = (resultado as ResultadoDaPartida.Parada).detalhe
                assertWithMessage("$caso: $falha").that(detalhe).startsWith("Error; ")
                assertWithMessage("$caso: $falha").that(detalhe).endsWith(falha.javaClass.simpleName)
                assertWithMessage("$caso: $falha").that(detalhe).doesNotContain("de teste")
            }
        }
    }

    @Test
    fun `na aplicacao, erro inesperado antes de identificar o estado depende de a pasta existir`() {
        for (falha in inesperados) {
            val c = cenario()
            fun partida() = aplicarRestauracaoPendente(
                PastasRestauracao(c.pastas.banco, c.pastas.arquivos, falhando(c.pastas.trabalho, falha, vezes = 1)),
                CenarioRestauracao.APP, CenarioRestauracao.VERSAO, c.disco()
            ) { throw AssertionError("não há banco para conferir") }

            assertWithMessage("$falha").that(partida()).isEqualTo(ResultadoDaPartida.NadaAFazer)
            c.pastas.trabalho.mkdirs()
            exigirParada(partida(), MotivoParada.ERRO_INESPERADO, "vazia, $falha")
            c.montar(PRONTO)
            val antes = c.retrato()
            exigirParada(partida(), MotivoParada.ERRO_INESPERADO, "pronto, $falha")
            assertWithMessage("$falha").that(c.retrato()).isEqualTo(antes)
        }
    }

    /** A pasta some durante a falha: se ela fosse consultada de novo, o resultado seria abrir. */
    @Test
    fun `com o estado ja identificado, erro inesperado e parada sem consultar a pasta`() {
        val c = cenario().montar(CONFERINDO)
        val resultado = c.partida(conferir = {
            check(c.pastas.trabalho.deleteRecursively())
            throw OutOfMemoryError("de teste")
        })
        exigirParada(resultado, MotivoParada.ERRO_INESPERADO)
        assertThat((resultado as ResultadoDaPartida.Parada).estado).isEqualTo(CONFERINDO)
    }
}
