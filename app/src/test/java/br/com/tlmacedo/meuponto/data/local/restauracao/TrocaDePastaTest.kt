package br.com.tlmacedo.meuponto.data.local.restauracao

import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.ItemRestaurado.CHAMADOS
import br.com.tlmacedo.meuponto.data.local.restauracao.ItemRestaurado.COMPROVANTES
import br.com.tlmacedo.meuponto.data.local.restauracao.ItemRestaurado.DATASTORE
import br.com.tlmacedo.meuponto.data.local.restauracao.ItemRestaurado.LOGOS
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** As quatro pastas, inclusive `datastore` recriada (C-122, spec §7.3, plano Tarefa 1.5). */
class TrocaDePastaTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private var contador = 0
    private fun cenario(tipo: TipoPacote = TipoPacote.COMPLETO, comPastasAntigas: Boolean = true) =
        CenarioRestauracao(temporaria.newFolder("c${contador++}"), tipo, comPastasAntigas)

    private val pastasTrocadas = listOf(COMPROVANTES, LOGOS, CHAMADOS, DATASTORE)

    private fun oficial(c: CenarioRestauracao, item: ItemRestaurado) = File(c.pastas.arquivos, item.pasta)
    private fun nova(c: CenarioRestauracao, item: ItemRestaurado) = File(c.pastas.novo(APLICANDO), item.pasta)
    private fun antiga(c: CenarioRestauracao, item: ItemRestaurado) = File(c.pastas.antigo(APLICANDO), item.pasta)
    private fun recriada(c: CenarioRestauracao, n: Any, estado: EstadoRestauracao = APLICANDO) =
        File(c.pastas.antigo(estado), "datastore-recriada-$n")

    /** `aplicando/` com todos os itens antes de [item] trocados e ele no começo. */
    private fun ateAntesDe(item: ItemRestaurado, comPastasAntigas: Boolean = true): CenarioRestauracao {
        val c = cenario(comPastasAntigas = comPastasAntigas).montar(APLICANDO)
        c.partida(c.disco { _, op ->
            Falha.CAIR_ANTES.takeIf { op.tipo == TipoOperacao.MOVER && op.alvo!!.name == item.pasta }
        })
        assertThat(c.estadoNoDisco()).isEqualTo("aplicando")
        return c
    }

    private fun exigirForaDaSequencia(c: CenarioRestauracao, caso: String, item: ItemRestaurado? = null) {
        val antes = c.retrato()
        val resultado = c.partida()
        assertWithMessage(caso).that(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)
        val parada = resultado as ResultadoDaPartida.Parada
        assertWithMessage("$caso: $parada").that(parada.motivo).isEqualTo(MotivoParada.FORA_DA_SEQUENCIA)
        if (item != null) assertWithMessage(caso).that(parada.item).isEqualTo(item)
        assertWithMessage(caso).that(c.retrato()).isEqualTo(antes)
    }

    private fun exigirQueConclui(c: CenarioRestauracao, caso: String) {
        val conteudos = conteudosDe(c.raiz)
        assertWithMessage(caso).that(c.partida()).isEqualTo(ResultadoDaPartida.Aplicada)
        assertWithMessage(caso).that(conteudosDe(c.raiz)).isEqualTo(conteudos)
        assertWithMessage(caso).that(c.energia.violacoes).isEmpty()
    }

    private enum class Oficial { AUSENTE, CONFERE, NAO_CONFERE }

    private fun chave(novo: Boolean, oficial: Oficial, antigo: Boolean) = "${if (novo) "novo" else "-"} $oficial ${if (antigo) "antigo" else "-"}"

    /** A tabela da spec, escrita à mão. O que não está aqui é Parada. */
    private val validas = mapOf(
        "novo NAO_CONFERE -" to EtapaDaPasta.Intacta,
        "novo CONFERE -" to EtapaDaPasta.Intacta,
        "novo AUSENTE -" to EtapaDaPasta.NaoExistia,
        "novo AUSENTE antigo" to EtapaDaPasta.Guardada,
        "- CONFERE antigo" to EtapaDaPasta.Trocada,
        "- CONFERE -" to EtapaDaPasta.Trocada
    )
    private val validasSoNoDatastore = mapOf(
        "novo NAO_CONFERE antigo" to EtapaDaPasta.Recriada("datastore-recriada-1"),
        "novo CONFERE antigo" to EtapaDaPasta.Recriada("datastore-recriada-1")
    )

    @Test
    fun `as 12 combinacoes de cada pasta`() {
        for (item in pastasTrocadas) for (temNovo in listOf(true, false)) for (estado in Oficial.entries) {
            for (temAntigo in listOf(true, false)) for (antigaVazia in listOf(false, true)) {
                if (antigaVazia && !temAntigo) continue
                val caso = "${item.pasta}: ${chave(temNovo, estado, temAntigo)} antigaVazia=$antigaVazia"
                val c = ateAntesDe(item)
                val pacote = File(temporaria.newFolder(), "pacote").also { nova(c, item).copyRecursively(it); it.mkdirs() }
                if (!temNovo) nova(c, item).deleteRecursively()
                oficial(c, item).deleteRecursively()
                when (estado) {
                    Oficial.AUSENTE -> Unit
                    Oficial.CONFERE -> pacote.copyRecursively(oficial(c, item))
                    // Chamados vem vazia no pacote: nela só um arquivo no lugar da pasta não confere. Nas outras, a pasta vazia.
                    Oficial.NAO_CONFERE -> if (item == CHAMADOS) oficial(c, item).writeText("x") else oficial(c, item).mkdirs()
                }
                if (temAntigo) {
                    antiga(c, item).mkdirs()
                    if (!antigaVazia) File(antiga(c, item), "antigo.bin").writeText("antigo")
                }
                val combinacao = chave(temNovo, estado, temAntigo)
                val esperada = validas[combinacao] ?: validasSoNoDatastore[combinacao].takeIf { item == DATASTORE }
                val lida = lerEtapaDaPasta(c.pastas, item) { estado == Oficial.CONFERE }
                if (esperada == null) {
                    assertWithMessage(caso).that(lida).isInstanceOf(EtapaDaPasta.ForaDaSequencia::class.java)
                    exigirForaDaSequencia(c, caso, item)
                } else {
                    assertWithMessage(caso).that(lida).isEqualTo(esperada)
                    exigirQueConclui(c, caso)
                }
            }
        }
    }

    /** F18: nem o item trocado nem o guardado podem estar à frente de um anterior por trocar. */
    @Test
    fun `item fora do comeco com o anterior por trocar e parada`() {
        for (item in pastasTrocadas) {
            val guardado = cenario().montar(APLICANDO)
            oficial(guardado, item).renameTo(antiga(guardado, item))
            exigirForaDaSequencia(guardado, "guardado ${item.pasta}", item)

            val trocado = cenario().montar(APLICANDO)
            oficial(trocado, item).renameTo(antiga(trocado, item))
            nova(trocado, item).renameTo(oficial(trocado, item))
            exigirForaDaSequencia(trocado, "trocado ${item.pasta}", item)

            val semPasta = cenario(comPastasAntigas = false).montar(APLICANDO)
            nova(semPasta, item).renameTo(oficial(semPasta, item))
            exigirForaDaSequencia(semPasta, "posta sem antiga ${item.pasta}", item)
        }
        // O banco no meio, com uma pasta já guardada.
        val meio = cenario().montar(APLICANDO)
        meio.pastas.banco.renameTo(File(meio.pastas.antigo(APLICANDO), "banco/meuponto.db"))
        oficial(meio, LOGOS).renameTo(antiga(meio, LOGOS))
        exigirForaDaSequencia(meio, "banco no meio", LOGOS)
    }

    /** `aplicando/` com [feitas] renomeações da troca já no disco, ou nulo se a troca tem menos que isso. */
    private fun comRenomeacoesFeitas(feitas: Int, tipo: TipoPacote = TipoPacote.COMPLETO): CenarioRestauracao? {
        val c = cenario(tipo).montar(APLICANDO)
        var renomeacoes = 0
        c.partida(c.disco { _, op -> Falha.CAIR_ANTES.takeIf { op.tipo == TipoOperacao.MOVER && renomeacoes++ == feitas } })
        return c.takeIf { it.estadoNoDisco() == "aplicando" }
    }

    /** Em todos os pontos da troca, do primeiro ao último, e a partida repetida para no mesmo lugar. */
    @Test
    fun `nome fora da lista em novo e parada em qualquer ponto da troca`() {
        val sobras = mapOf<String, (File) -> Unit>(
            "pasta vazia" to { File(it, "outra").mkdirs() },
            "pasta com arquivo" to { CenarioRestauracao.gravar(File(it, "outra/x.jpg")) { x -> x.writeText("x") } },
            "arquivo" to { File(it, "outra.txt").writeText("x") }
        )
        // Nome conhecido do app, mas fora da lista deste pacote.
        val soNoBanco = mapOf<String, (File) -> Unit>("pasta que o pacote não tem" to { File(it, "comprovantes").mkdirs() })
        // Contadas à mão: banco e três auxiliares saem, o banco novo entra, e cada pasta tem duas. Mais o ponto do começo.
        for ((tipo, pontos) in listOf(TipoPacote.COMPLETO to 5 + 4 * 2 + 1, TipoPacote.SO_BANCO to 5 + 1)) {
            for ((sobra, por) in if (tipo == TipoPacote.SO_BANCO) sobras + soNoBanco else sobras) {
                var feitas = 0
                while (true) {
                    val c = comRenomeacoesFeitas(feitas, tipo) ?: break
                    por(c.pastas.novo(APLICANDO))
                    repeat(2) { exigirForaDaSequencia(c, "$tipo $sobra com $feitas renomeações, partida $it") }
                    feitas++
                }
                assertWithMessage("$tipo $sobra").that(feitas).isEqualTo(pontos)
            }
        }
    }

    /**
     * Com a antiga guardada, o item já trocado que volta a aparecer em `novo/` existe nos três lugares. Ficam de fora os dois
     * quadros que no disco são iguais a linhas válidas da spec §7.3: `datastore` ("recriada") e a última pasta posta, se não
     * havia antiga ("intacta"). Neles a troca segue, e nada é apagado.
     */
    @Test
    fun `item ja trocado que reaparece em novo e parada em qualquer ponto dali em diante`() {
        val itens = listOf(ItemRestaurado.BANCO, COMPROVANTES, LOGOS, CHAMADOS)
        val formas = mapOf<String, (File, File) -> Unit>(
            "igual ao que foi posto" to { posto, emNovo -> posto.copyRecursively(emNovo) },
            "pasta vazia" to { _, emNovo -> emNovo.mkdirs() },
            "arquivo" to { _, emNovo -> emNovo.writeText("x") }
        )
        for ((i, item) in itens.withIndex()) for ((forma, por) in formas) {
            // As cinco do banco e as duas de cada pasta até este item, inclusive.
            val trocadoEm = 5 + 2 * i
            var feitas = trocadoEm
            while (true) {
                val c = comRenomeacoesFeitas(feitas) ?: break
                val (posto, emNovo) = if (item == ItemRestaurado.BANCO) c.pastas.banco to File(nova(c, item), "meuponto.db")
                else oficial(c, item) to nova(c, item)
                assertWithMessage("$item $feitas").that(emNovo.exists()).isFalse()
                por(posto, emNovo)
                repeat(2) { exigirForaDaSequencia(c, "${item.pasta} $forma com $feitas renomeações, partida $it", item) }
                feitas++
            }
            assertWithMessage("${item.pasta} $forma").that(feitas).isEqualTo(5 + 4 * 2 + 1)
        }
    }

    /** A tabela "Queda depois de" das pastas, para cada uma, com e sem pasta antiga. */
    @Test
    fun `queda antes e depois de guardar e de por a nova`() {
        for (comAntigas in listOf(true, false)) for (item in pastasTrocadas) for (falha in listOf(Falha.CAIR_ANTES, Falha.CAIR_DEPOIS)) {
            for (por in listOf(false, true)) {
                if (!comAntigas && !por) continue
                val c = cenario(comPastasAntigas = comAntigas).montar(APLICANDO)
                val esperado = c.aplicadoAPartirDe(c.retrato(), APLICANDO)
                val alvo = if (por) oficial(c, item) else antiga(c, item)
                c.partida(c.disco { _, op -> falha.takeIf { op.tipo == TipoOperacao.MOVER && op.alvo == alvo } })
                val etapa = when {
                    !por && falha == Falha.CAIR_ANTES -> EtapaDaPasta.Intacta
                    por && falha == Falha.CAIR_DEPOIS -> EtapaDaPasta.Trocada
                    comAntigas -> EtapaDaPasta.Guardada
                    else -> EtapaDaPasta.NaoExistia
                }
                val caso = "$item $falha por=$por antigas=$comAntigas"
                assertWithMessage(caso).that(lerEtapaDaPasta(c.pastas, item) { true }).isEqualTo(etapa)
                exigirQueConclui(c, caso)
                assertWithMessage(caso).that(c.retrato()).isEqualTo(esperado)
            }
        }
    }

    @Test
    fun `arquivo no lugar da pasta vai para antigo, e pacote so com o banco nao toca nas pastas`() {
        val arquivo = cenario().montar(APLICANDO)
        oficial(arquivo, LOGOS).let { it.delete(); it.writeText("sou um arquivo") }
        exigirQueConclui(arquivo, "arquivo")
        assertThat(File(arquivo.pastas.antigo(APLICADO), "logos").readText()).isEqualTo("sou um arquivo")

        val soBanco = cenario(TipoPacote.SO_BANCO).montar(APLICANDO)
        val antes = retratoDe(soBanco.pastas.arquivos)
        exigirQueConclui(soBanco, "só banco")
        assertThat(retratoDe(soBanco.pastas.arquivos)).isEqualTo(antes)
    }

    @Test
    fun `datastore regravada e aceita, e foto cortada ou sumida depois de posta e parada`() {
        fun tudoTrocado(): CenarioRestauracao {
            val c = cenario().montar(APLICANDO)
            c.partida(c.disco { _, op -> Falha.CAIR_ANTES.takeIf { op.alvo?.name == "conferindo" } })
            assertThat(c.estadoNoDisco()).isEqualTo("aplicando")
            return c
        }

        val regravada = tudoTrocado()
        File(oficial(regravada, DATASTORE), "p.preferences_pb").writeText("outro tamanho")
        File(oficial(regravada, DATASTORE), "firebaseSessions").mkdirs()
        File(oficial(regravada, COMPROVANTES), "a mais.jpg").writeText("x")
        exigirQueConclui(regravada, "regravada")

        val cortada = tudoTrocado()
        File(oficial(cortada, COMPROVANTES), "2026/nova foto.jpg").writeText("foto")
        exigirForaDaSequencia(cortada, "cortada", COMPROVANTES)

        val sumida = tudoTrocado()
        File(oficial(sumida, LOGOS), "l.png").delete()
        exigirForaDaSequencia(sumida, "sumida", LOGOS)

        val semPreferencia = tudoTrocado()
        File(oficial(semPreferencia, DATASTORE), "p.preferences_pb").delete()
        exigirForaDaSequencia(semPreferencia, "sem preferência", DATASTORE)
    }

    // ---- datastore recriada ----

    /** Uma biblioteca escreve em `files/datastore` no processo que ficou vivo depois da Parada. */
    private fun bibliotecaEscreve(c: CenarioRestauracao, texto: String) {
        val pasta = File(oficial(c, DATASTORE), "firebaseSessions").apply { mkdirs() }
        File(pasta, "s.data").writeText(texto)
    }

    private fun recusarPorANova(c: CenarioRestauracao) = c.disco { _, op ->
        Falha.RECUSAR.takeIf { op.tipo == TipoOperacao.MOVER && op.alvo == oficial(c, DATASTORE) }
    }

    /** F3: nem Parada para sempre, nem conteúdo apagado. Duas recriações seguidas, pelo caminho real. */
    @Test
    fun `recusa em por a nova e recriacao, duas vezes, conclui com as duas guardadas`() {
        val c = cenario().montar(APLICANDO)
        val esperado = c.aplicadoAPartirDe(c.retrato(), APLICANDO)
        for (n in 1..2) {
            val parada = c.partida(recusarPorANova(c)) as ResultadoDaPartida.Parada
            assertThat(parada.motivo).isEqualTo(MotivoParada.RENOMEACAO_RECUSADA)
            assertThat(parada.item).isEqualTo(DATASTORE)
            bibliotecaEscreve(c, "sessão $n")
        }
        exigirQueConclui(c, "duas recriações")
        assertThat(File(recriada(c, 1, APLICADO), "firebaseSessions/s.data").readText()).isEqualTo("sessão 1")
        assertThat(File(recriada(c, 2, APLICADO), "firebaseSessions/s.data").readText()).isEqualTo("sessão 2")
        assertThat(c.retrato().filterKeys { "datastore-recriada-" !in it }).isEqualTo(esperado)
    }

    @Test
    fun `o mesmo quadro nas outras pastas e parada`() {
        for (item in listOf(COMPROVANTES, LOGOS, CHAMADOS)) {
            val c = ateAntesDe(item)
            oficial(c, item).renameTo(antiga(c, item))
            oficial(c, item).mkdirs()
            exigirForaDaSequencia(c, item.pasta, item)
        }
    }

    /** `datastore` guardada, com [k] recriadas já em `antigo/`; [recriadaAgora] põe mais uma no lugar oficial. */
    private fun comRecriadas(k: Int, recriadaAgora: Boolean): CenarioRestauracao {
        val c = ateAntesDe(DATASTORE)
        oficial(c, DATASTORE).renameTo(antiga(c, DATASTORE))
        for (n in 1..k) recriada(c, n).let { it.mkdirs(); File(it, "s.data").writeText("recriada $n") }
        if (recriadaAgora) bibliotecaEscreve(c, "agora")
        return c
    }

    private fun numeros(c: CenarioRestauracao, estado: EstadoRestauracao) = c.pastas.antigo(estado).list()!!
        .filter { it.startsWith("datastore-recriada-") }.map { it.removePrefix("datastore-recriada-").toInt() }.sorted()

    /** A tabela da spec §7.3 com `k` recriadas, linha a linha. */
    @Test
    fun `zero, uma e varias recriadas`() {
        for (k in listOf(0, 1, 3)) {
            val ate = (1..k).toList()
            fun ler(c: CenarioRestauracao) = lerEtapaDaPasta(c.pastas, DATASTORE) { true }
            val moverRecriada = { c: CenarioRestauracao, falha: Falha, tipo: TipoOperacao ->
                var moveu = false
                c.disco { _, op ->
                    val eh = op.tipo == TipoOperacao.MOVER && op.alvo!!.name.startsWith("datastore-recriada-")
                    when {
                        tipo == TipoOperacao.MOVER -> falha.takeIf { eh }
                        moveu && op.tipo == TipoOperacao.SINCRONIZAR -> falha
                        else -> null.also { if (eh) moveu = true }
                    }
                }
            }

            // Guardar feito, sem biblioteca escrevendo depois.
            comRecriadas(k, recriadaAgora = false).let { c ->
                assertThat(ler(c)).isEqualTo(EtapaDaPasta.Guardada)
                exigirQueConclui(c, "guardada k=$k")
                assertThat(numeros(c, APLICADO)).isEqualTo(ate)
            }
            // O mesmo, e uma biblioteca recria a pasta na Parada.
            comRecriadas(k, recriadaAgora = true).let { c ->
                assertThat(ler(c)).isEqualTo(EtapaDaPasta.Recriada("datastore-recriada-${k + 1}"))
                exigirQueConclui(c, "recriada k=$k")
                assertThat(numeros(c, APLICADO)).isEqualTo(ate + (k + 1))
            }
            // Mover a recriada: recusado, ou queda antes. O nome escolhido depois é o mesmo.
            for (falha in listOf(Falha.RECUSAR, Falha.CAIR_ANTES)) comRecriadas(k, recriadaAgora = true).let { c ->
                c.partida(moverRecriada(c, falha, TipoOperacao.MOVER))
                assertThat(numeros(c, APLICANDO)).isEqualTo(ate)
                assertThat(ler(c)).isEqualTo(EtapaDaPasta.Recriada("datastore-recriada-${k + 1}"))
                exigirQueConclui(c, "mover $falha k=$k")
                assertThat(numeros(c, APLICADO)).isEqualTo(ate + (k + 1))
            }
            // Mover feito, e queda.
            comRecriadas(k, recriadaAgora = true).let { c ->
                c.partida(moverRecriada(c, Falha.CAIR_DEPOIS, TipoOperacao.MOVER))
                assertThat(ler(c)).isEqualTo(EtapaDaPasta.Guardada)
                exigirQueConclui(c, "movida k=$k")
                assertThat(numeros(c, APLICADO)).isEqualTo(ate + (k + 1))
            }
            // Mover feito, sincronização recusada, e uma biblioteca recria a pasta: o nome seguinte.
            comRecriadas(k, recriadaAgora = true).let { c ->
                val parada = c.partida(moverRecriada(c, Falha.RECUSAR, TipoOperacao.SINCRONIZAR)) as ResultadoDaPartida.Parada
                assertThat(parada.motivo).isEqualTo(MotivoParada.SINCRONIZACAO_RECUSADA)
                bibliotecaEscreve(c, "de novo")
                assertThat(ler(c)).isEqualTo(EtapaDaPasta.Recriada("datastore-recriada-${k + 2}"))
                exigirQueConclui(c, "recriada de novo k=$k")
                assertThat(numeros(c, APLICADO)).isEqualTo(ate + listOf(k + 1, k + 2))
            }
            // Pôr a nova, feito.
            comRecriadas(k, recriadaAgora = false).let { c ->
                nova(c, DATASTORE).renameTo(oficial(c, DATASTORE))
                assertThat(ler(c)).isEqualTo(EtapaDaPasta.Trocada)
                exigirQueConclui(c, "posta k=$k")
            }
        }
    }

    /** O mover sem confirmação e a recriação podem sobreviver, ou não, a uma queda de energia: as quatro combinações. */
    @Test
    fun `as quatro combinacoes depois da queda de energia concluem`() {
        for (k in listOf(1, 3)) for (oficialTem in listOf(true, false)) for (ultimaExiste in listOf(true, false)) {
            val c = comRecriadas(if (ultimaExiste) k else k - 1, recriadaAgora = oficialTem)
            exigirQueConclui(c, "k=$k oficial=$oficialTem última=$ultimaExiste")
        }
    }

    @Test
    fun `o proximo nome e o primeiro livre, e nada e substituido`() {
        val c = comRecriadas(3, recriadaAgora = true)
        recriada(c, 2).deleteRecursively()
        assertThat(lerEtapaDaPasta(c.pastas, DATASTORE) { true }).isEqualTo(EtapaDaPasta.Recriada("datastore-recriada-2"))
        exigirQueConclui(c, "buraco")
        assertThat(File(recriada(c, 3, APLICADO), "s.data").readText()).isEqualTo("recriada 3")
        assertThat(File(recriada(c, 2, APLICADO), "firebaseSessions/s.data").readText()).isEqualTo("agora")
    }

    @Test
    fun `recriada sem antigo datastore, em pacote so com o banco ou com nome fora do padrao e parada`() {
        val semAntiga = ateAntesDe(DATASTORE)
        recriada(semAntiga, 1).mkdirs()
        exigirForaDaSequencia(semAntiga, "sem antigo/datastore")

        val soBanco = cenario(TipoPacote.SO_BANCO).montar(APLICANDO)
        recriada(soBanco, 1).mkdirs()
        exigirForaDaSequencia(soBanco, "só banco")

        for (nome in listOf("0", "01", "x", "", "1a", "-1", "1-1", "+1", "1.0")) {
            val c = comRecriadas(0, recriadaAgora = true)
            recriada(c, nome).mkdirs()
            exigirForaDaSequencia(c, "nome '$nome'")
        }
    }
}
