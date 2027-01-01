package br.com.tlmacedo.meuponto.data.local.restauracao

import android.database.sqlite.SQLiteDatabase
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** O banco em etapas (C-122, spec §7.3, plano Tarefa 1.4). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class TrocaDoBancoTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    private var contador = 0
    private fun raiz() = temporaria.newFolder("c${contador++}")

    /** Letras dos auxiliares nas tabelas abaixo: w = -wal, j = -journal, s = -shm. */
    private val sufixos = mapOf('w' to "-wal", 'j' to "-journal", 's' to "-shm")
    private val subconjuntos = listOf("", "w", "j", "s", "wj", "ws", "js", "wjs")

    private fun antigoBanco(c: CenarioRestauracao) = File(c.pastas.antigo(APLICANDO), "banco")
    private fun novoBanco(c: CenarioRestauracao) = File(c.pastas.novo(APLICANDO), "banco")

    private fun quadro(n: Boolean, l: Boolean, a: Boolean, auxL: String, auxA: String, textoL: String): CenarioRestauracao {
        val c = CenarioRestauracao(raiz(), TipoPacote.SO_BANCO, auxiliaresAntigos = emptyMap()).montar(APLICANDO)
        if (!n) File(novoBanco(c), "meuponto.db").delete()
        if (l) c.pastas.banco.writeText(textoL) else c.pastas.banco.delete()
        if (a) File(antigoBanco(c), "meuponto.db").writeText("banco-antigo")
        auxL.forEach { File(c.pastas.banco.path + sufixos[it]).writeText("$it-oficial") }
        auxA.forEach { File(antigoBanco(c), "meuponto.db" + sufixos[it]).writeText("$it-antigo") }
        return c
    }

    /** B1 escrita à mão: "auxiliares no lugar oficial|auxiliares em antigo" → o próximo a sair. */
    private val saindo = mapOf(
        "w|" to "-wal", "wj|" to "-wal", "ws|" to "-wal", "wjs|" to "-wal",
        "j|" to "-journal", "js|" to "-journal", "j|w" to "-journal", "js|w" to "-journal",
        "s|" to "-shm", "s|w" to "-shm", "s|j" to "-shm", "s|wj" to "-shm"
    )

    /** As 8 posições de `meuponto.db` × 8 × 8 subconjuntos de auxiliares: 512 quadros, 36 válidos. */
    @Test
    fun `so as combinacoes da tabela movem algo, e todo o resto e parada com o disco identico`() {
        var validas = 0
        for (n in listOf(true, false)) for (l in listOf(true, false)) for (a in listOf(true, false)) {
            for (auxL in subconjuntos) for (auxA in subconjuntos) {
                val esperada: EtapaDoBanco? = when {
                    n && l && !a && auxA == "" -> EtapaDoBanco.Intacto
                    n && !l && a && auxL != "" -> saindo["$auxL|$auxA"]?.let { EtapaDoBanco.Saindo(it) }
                    n && !l && a && auxL == "" -> EtapaDoBanco.Vazio
                    !n && l && a && auxL == "" -> EtapaDoBanco.Trocado
                    else -> null
                }
                val caso = "N=$n L=$l A=$a oficiais=$auxL antigos=$auxA"
                val c = quadro(n, l, a, auxL, auxA, textoL = if (n) "banco-antigo" else "banco-novo")
                val antes = c.retrato()
                val conteudos = conteudosDe(c.raiz)
                val lida = lerEtapaDoBanco(c.pastas) { true }
                val resultado = c.partida()
                if (esperada == null) {
                    assertWithMessage(caso).that(lida).isInstanceOf(EtapaDoBanco.ForaDaSequencia::class.java)
                    exigirForaDaSequencia(resultado, caso)
                    assertWithMessage(caso).that(c.retrato()).isEqualTo(antes)
                } else {
                    validas++
                    assertWithMessage(caso).that(lida).isEqualTo(esperada)
                    assertWithMessage(caso).that(resultado).isEqualTo(ResultadoDaPartida.Aplicada)
                    assertWithMessage(caso).that(c.pastas.banco.readText()).isEqualTo("banco-novo")
                    assertWithMessage(caso).that(conteudosDe(c.raiz)).isEqualTo(conteudos)
                }
            }
        }
        assertThat(validas).isEqualTo(36)
    }

    private fun exigirForaDaSequencia(resultado: ResultadoDaPartida, caso: String) {
        assertWithMessage(caso).that(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)
        val parada = resultado as ResultadoDaPartida.Parada
        assertWithMessage(caso).that(parada.motivo).isEqualTo(MotivoParada.FORA_DA_SEQUENCIA)
        assertWithMessage(caso).that(parada.item).isEqualTo(ItemRestaurado.BANCO)
        assertWithMessage(caso).that(parada.estado).isEqualTo(APLICANDO)
    }

    @Test
    fun `banco trocado que nao confere com a lista e parada`() {
        // Mesmo tamanho com outro conteúdo; tamanho diferente; 0 byte.
        for (texto in listOf("banco-nov0", "banco-novo-maior", "")) {
            val c = quadro(n = false, l = true, a = true, auxL = "", auxA = "w", textoL = texto)
            val antes = c.retrato()
            exigirForaDaSequencia(c.partida(), texto)
            assertThat(c.retrato()).isEqualTo(antes)
        }
    }

    @Test
    fun `arquivo estranho em novo banco ou em antigo banco e parada`() {
        val estranhos = listOf<(CenarioRestauracao) -> File>(
            { File(novoBanco(it), "meuponto.db-wal") }, { File(antigoBanco(it), "outro.db") },
            { File(it.pastas.antigo(APLICANDO), "comprovantes") }, { File(it.pastas.novo(APLICANDO), "comprovantes") },
            { File(it.pastas.de(APLICANDO), "marcador") }
        )
        for ((i, estranho) in estranhos.withIndex()) {
            val c = CenarioRestauracao(raiz(), TipoPacote.SO_BANCO).montar(APLICANDO)
            estranho(c).writeText("")
            val antes = c.retrato()
            val resultado = c.partida()
            assertWithMessage("$i").that((resultado as ResultadoDaPartida.Parada).motivo).isEqualTo(MotivoParada.FORA_DA_SEQUENCIA)
            assertWithMessage("$i").that(c.retrato()).isEqualTo(antes)
        }
    }

    /** A ordem é a da spec; o banco antigo nunca aparece no lugar oficial sem um auxiliar que já saiu. */
    @Test
    fun `o principal sai primeiro, depois wal, journal e shm, e o novo entra por ultimo`() {
        val c = CenarioRestauracao(raiz(), TipoPacote.SO_BANCO).montar(APLICANDO)
        val auxiliares = sufixos.values.toList()
        val movidos = mutableListOf<String>()
        val disco = c.disco(aoOperar = { op ->
            if (c.pastas.banco.exists() && c.pastas.banco.readText() == "banco-antigo") {
                assertThat(auxiliares.filterNot { File(c.pastas.banco.path + it).exists() }).isEmpty()
            }
            if (c.pastas.banco.exists() && c.pastas.banco.readText() == "banco-novo") {
                assertThat(auxiliares.filter { File(c.pastas.banco.path + it).exists() }).isEmpty()
            }
            if (op.tipo == TipoOperacao.MOVER) movidos += "${op.origem!!.parentFile!!.name}/${op.origem.name}"
        })
        assertThat(c.partida(disco)).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(movidos).containsExactly(
            "databases/meuponto.db", "databases/meuponto.db-wal", "databases/meuponto.db-journal", "databases/meuponto.db-shm",
            "banco/meuponto.db", "restauracao_local/aplicando", "restauracao_local/conferindo"
        ).inOrder()
        assertThat(c.energia.violacoes).isEmpty()
    }

    private class Linha(val oficial: String, val antigo: String, val novo: String, val etapa: EtapaDoBanco)

    /** F12: a tabela "Queda depois de cada renomeação do banco" da spec §7.3, linha a linha. */
    @Test
    fun `queda depois de cada renomeacao cai na etapa prevista, e a partida seguinte conclui`() {
        val tabela = listOf(
            Linha("db wal journal shm", "", "db", EtapaDoBanco.Intacto),
            Linha("wal journal shm", "db", "db", EtapaDoBanco.Saindo("-wal")),
            Linha("journal shm", "db wal", "db", EtapaDoBanco.Saindo("-journal")),
            Linha("shm", "db wal journal", "db", EtapaDoBanco.Saindo("-shm")),
            Linha("", "db wal journal shm", "db", EtapaDoBanco.Vazio),
            Linha("db", "db wal journal shm", "", EtapaDoBanco.Trocado)
        )
        fun nomes(pasta: File) = pasta.list()!!.filter { it.startsWith("meuponto.db") }
            .map { it.removePrefix("meuponto.db").removePrefix("-").ifEmpty { "db" } }.toSet()
        fun conjunto(texto: String) = texto.split(" ").filter { it.isNotEmpty() }.toSet()

        for ((renomeacoes, linha) in tabela.withIndex()) {
            val c = CenarioRestauracao(raiz(), TipoPacote.SO_BANCO).montar(APLICANDO)
            val esperado = c.aplicadoAPartirDe(c.retrato(), APLICANDO)
            c.partida(c.disco(falha = cairNaRenomeacao(renomeacoes)))

            assertWithMessage("oficial $renomeacoes").that(nomes(c.pastas.banco.parentFile!!)).isEqualTo(conjunto(linha.oficial))
            assertWithMessage("antigo $renomeacoes").that(nomes(antigoBanco(c))).isEqualTo(conjunto(linha.antigo))
            assertWithMessage("novo $renomeacoes").that(nomes(novoBanco(c))).isEqualTo(conjunto(linha.novo))
            assertWithMessage("etapa $renomeacoes").that(lerEtapaDoBanco(c.pastas) { true }).isEqualTo(linha.etapa)

            assertThat(c.partida()).isEqualTo(ResultadoDaPartida.Aplicada)
            assertThat(c.retrato()).isEqualTo(esperado)
        }
    }

    /** Cai logo depois de [quantas] renomeações (0: antes da primeira). */
    private fun cairNaRenomeacao(quantas: Int): (Int, Operacao) -> Falha? {
        var feitas = 0
        return { _, op ->
            when {
                op.tipo != TipoOperacao.MOVER -> null
                quantas == 0 -> Falha.CAIR_ANTES
                ++feitas == quantas -> Falha.CAIR_DEPOIS
                else -> null
            }
        }
    }

    /**
     * F9: o `-wal` e o `-journal` são reais, copiados com a conexão aberta; fechar com educação os incorporaria. Em cada
     * ponto de queda, o banco antigo abre de `antigo/banco/` com os dados que só estavam no auxiliar.
     */
    @Test
    fun `o banco antigo abre de antigo com os dados do wal ou do journal`() {
        val imagens = mapOf(
            "wal" to imagemComWal(File(temporaria.newFolder("wal"), "meuponto.db")),
            "journal" to imagemComJournalQuente(File(temporaria.newFolder("journal"), "meuponto.db"))
        )
        for ((caso, imagem) in imagens) {
            val arquivos = imagem.parentFile!!.listFiles()!!.size
            assertWithMessage(caso).that(arquivos).isGreaterThan(1)
            // Sem o auxiliar os dados são outros: é o que dá sentido ao teste.
            assertWithMessage("$caso sem auxiliar").that(linhasDoSozinho(imagem)).isEqualTo(if (caso == "wal") 500 to 500 else 1_000 to 7_000)

            for (renomeacoes in 0..arquivos + 1) {
                val c = CenarioRestauracao(raiz(), TipoPacote.SO_BANCO, auxiliaresAntigos = emptyMap(), gravarBancoAntigo = { destino ->
                    imagem.parentFile!!.listFiles()!!.forEach { it.copyTo(File(destino.parentFile, it.name)) }
                }).montar(APLICANDO)
                c.partida(c.disco(falha = cairNaRenomeacao(renomeacoes)))
                assertThat(c.partida()).isEqualTo(ResultadoDaPartida.Aplicada)

                val guardado = File(c.pastas.antigo(EstadoRestauracao.APLICADO), "banco/meuponto.db")
                assertWithMessage("$caso $renomeacoes").that(linhas(guardado)).isEqualTo(ESPERADAS)
            }
        }
    }

    @Test
    fun `banco criado com o portao fechado e banco antigo ausente dos dois lados sao parada`() {
        val recriado = quadro(n = true, l = true, a = true, auxL = "", auxA = "wjs", textoL = "recriado")
        val ausente = quadro(n = true, l = false, a = false, auxL = "", auxA = "", textoL = "")
        for (c in listOf(recriado, ausente)) {
            val antes = c.retrato()
            exigirForaDaSequencia(c.partida(), "")
            exigirForaDaSequencia(c.partida(), "de novo")
            assertThat(c.retrato()).isEqualTo(antes)
        }
    }

    /** O que o aparelho do dono deixa depois de `wal_checkpoint(TRUNCATE)` e `close()`: auxiliar de 0 byte existe e sai também. */
    @Test
    fun `wal de 0 byte e shm ao lado do banco antigo saem com ele`() {
        val c = CenarioRestauracao(raiz(), TipoPacote.SO_BANCO, auxiliaresAntigos = mapOf("-wal" to "", "-shm" to "")).montar(APLICANDO)
        assertThat(c.partida()).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(c.pastas.banco.parentFile!!.list()!!.toList()).containsExactly("meuponto.db", "biblioteca.db")
        assertThat(File(c.pastas.antigo(EstadoRestauracao.APLICADO), "banco").list()!!.toList())
            .containsExactly("meuponto.db", "meuponto.db-wal", "meuponto.db-shm")
    }

    // ---- bancos reais ----

    private fun linhas(banco: File): Pair<Int, Int> = SQLiteDatabase.openDatabase(banco.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
        db.rawQuery("SELECT COUNT(*), SUM(valor) FROM t", null).use { it.moveToFirst(); it.getInt(0) to it.getInt(1) }
    }

    private fun linhasDoSozinho(banco: File): Pair<Int, Int>? {
        val copia = File(temporaria.newFolder(), "meuponto.db")
        banco.copyTo(copia)
        return runCatching { linhas(copia) }.getOrNull()
    }

    private fun copiarAberto(original: File, destino: File): File {
        original.parentFile!!.listFiles()!!.forEach { it.copyTo(File(destino.parentFile, it.name)) }
        return destino
    }

    /** 500 linhas de valor 1 no arquivo principal e mais 500 que só existem no `-wal`. */
    private fun imagemComWal(destino: File): File {
        val original = File(temporaria.newFolder(), "meuponto.db")
        val db = SQLiteDatabase.openOrCreateDatabase(original, null)
        try {
            db.enableWriteAheadLogging()
            db.execSQL("CREATE TABLE t (valor INTEGER, texto TEXT)")
            inserir(db)
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            inserir(db)
            assertThat(File(original.path + "-wal").length()).isGreaterThan(0L)
            return copiarAberto(original, destino)
        } finally {
            db.close()
        }
    }

    /**
     * 1.000 linhas de valor 1 confirmadas, e a queda no fim de uma transação que trocou tudo por 7: o arquivo principal já
     * foi regravado e o `-journal`, com as páginas antigas, ainda não foi apagado. O `-journal` é copiado antes do fim da
     * transação e o principal depois, para o teste não depender de quando o cache do SQLite transborda.
     */
    private fun imagemComJournalQuente(destino: File): File {
        val original = File(temporaria.newFolder(), "meuponto.db")
        SQLiteDatabase.openOrCreateDatabase(original, null).use { db ->
            db.rawQuery("PRAGMA journal_mode=DELETE", null).use { it.moveToFirst() }
            // Sem sincronizar, o cabeçalho do journal já nasce válido, e não só na hora de gravar o principal.
            db.execSQL("PRAGMA synchronous=OFF")
            db.execSQL("CREATE TABLE t (valor INTEGER, texto TEXT)")
            inserir(db)
            inserir(db)
            db.beginTransaction()
            db.execSQL("UPDATE t SET valor = 7")
            File(original.path + "-journal").copyTo(File(destino.path + "-journal"))
            db.setTransactionSuccessful()
            db.endTransaction()
        }
        assertThat(File(destino.path + "-journal").length()).isGreaterThan(original.length() / 2)
        return original.copyTo(destino)
    }

    private fun inserir(db: SQLiteDatabase) {
        db.beginTransaction()
        repeat(500) { db.execSQL("INSERT INTO t VALUES (1, '${"x".repeat(200)}')") }
        db.setTransactionSuccessful()
        db.endTransaction()
    }

    private companion object {
        val ESPERADAS = 1_000 to 1_000
    }
}
