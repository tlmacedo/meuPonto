package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICADO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.CONFERINDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.PRONTO
import br.com.tlmacedo.meuponto.di.DatabaseModule
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Conferência do banco novo, com o Room de verdade e na thread principal, como em `attachBaseContext` (C-122, spec §7.4,
 * plano Tarefa 1.6).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ConferenciaDoBancoTest {

    @get:Rule
    val portao = PortaoAbertoRule()

    @get:Rule
    val temporaria = TemporaryFolder()

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), MeuPontoDatabase::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory()
    )

    private lateinit var context: Context
    private lateinit var molde: File
    private lateinit var banco: File

    private val versao = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }
    private val linhas = 2_000

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        molde = BancosReais.criar(context, File(temporaria.newFolder("molde"), "meuponto.db"), "Do backup", linhas)
        banco = File(temporaria.newFolder("databases"), "meuponto.db")
    }

    private fun conferir(
        alvo: File = banco, migracoes: Array<Migration> = MeuPontoDatabase.MIGRATIONS, contexto: Context = context
    ) = conferirBancoNovo(contexto, versao, alvo.absolutePath, migracoes)

    private fun porBanco(estragar: (File) -> Unit = {}): File {
        banco.parentFile!!.listFiles()!!.forEach { it.delete() }
        molde.copyTo(banco)
        estragar(banco)
        return banco
    }

    private fun exigirRecusa(resultado: ResultadoDaConferencia, caso: String) =
        assertWithMessage(caso).that(resultado).isInstanceOf(ResultadoDaConferencia.NaoPassou::class.java)

    /** F13, o motivo do embrulho. Se um dia este teste falhar, o Room deixou de apagar e a spec §7.4 precisa ser relida. */
    @Test
    fun `a abertura comum esvazia o banco danificado na mesma abertura e ainda responde ok`() {
        // O banco do app, pelo caminho de hoje: `DatabaseModule`.
        val oficial = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).apply { parentFile!!.mkdirs() }
        molde.copyTo(oficial)
        BancosReais.esquemaComLixo(oficial)
        val comum = DatabaseModule.provideDatabase(context)
        try {
            val db = comum.openHelper.writableDatabase
            fun texto(sql: String) = db.query(sql).use { it.moveToFirst(); it.getString(0) }
            assertThat(texto("PRAGMA quick_check(1)")).isEqualTo("ok")
            assertThat(db.version).isEqualTo(versao)
            assertThat(texto("SELECT COUNT(*) FROM audit_logs")).isEqualTo("0")
            assertThat(texto("SELECT COUNT(*) FROM empregos")).isEqualTo("0")
        } finally {
            comum.close()
        }
    }

    @Test
    fun `banco bom passa, com o conteudo intacto`() {
        porBanco()
        assertThat(conferir()).isEqualTo(ResultadoDaConferencia.Passou)
        assertThat(BancosReais.empregos(banco)).containsExactly("Do backup")
        assertThat(BancosReais.auditorias(banco)).isEqualTo(linhas)
    }

    /** O nome padrão é o caminho oficial, que o app abre depois pelo caminho de sempre. */
    @Test
    fun `no caminho oficial, o app abre depois o mesmo banco`() {
        val oficial = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME).apply { parentFile!!.mkdirs() }
        molde.copyTo(oficial)
        assertThat(conferirBancoNovo(context, versao)).isEqualTo(ResultadoDaConferencia.Passou)
        val doApp = DatabaseModule.provideDatabase(context)
        try {
            val quantos = doApp.openHelper.writableDatabase.query("SELECT COUNT(*) FROM audit_logs").use { it.moveToFirst(); it.getInt(0) }
            assertThat(quantos).isEqualTo(linhas)
        } finally {
            doApp.close()
        }
    }

    /** S15: nenhum dano faz o arquivo ser apagado, esvaziado ou alterado, e nenhum passa. Repetir dá o mesmo. */
    @Test
    fun `banco danificado, sem versao ou de versao maior nao passa, e o arquivo fica byte a byte igual`() {
        val danos = mapOf<String, (File) -> Unit>(
            "tudo lixo" to BancosReais::tudoLixo,
            "esquema com lixo" to BancosReais::esquemaComLixo,
            "cortado ao meio" to BancosReais::cortadoAoMeio,
            "folha da tabela" to BancosReais::folhaDaTabela,
            "folha do índice" to BancosReais::folhaDoIndice,
            "sem versão, com dados" to BancosReais::semVersao,
            "versão maior" to BancosReais::versaoMaior
        )
        for ((caso, dano) in danos) {
            porBanco(dano)
            val antes = sha256De(banco)
            repeat(2) { vez ->
                exigirRecusa(conferir(), "$caso, vez $vez")
                assertWithMessage("$caso, vez $vez").that(sha256De(banco)).isEqualTo(antes)
                assertWithMessage("$caso, vez $vez").that(auxiliaresComDados()).isEmpty()
            }
        }
    }

    private fun auxiliaresComDados() = banco.parentFile!!.listFiles()!!.filter {
        it != banco && it.length() > 0 && !it.name.endsWith("-shm")
    }.map { it.name }

    /** Só o `quick_check` vê este dano: a abertura passa. */
    @Test
    fun `folha danificada abre, e quem acusa e o quick_check`() {
        for (dano in listOf(BancosReais::folhaDaTabela, BancosReais::folhaDoIndice)) {
            porBanco(dano)
            val aberto = abrirBancoConservador(context, banco.absolutePath)
            try {
                assertThat(aberto.openHelper.writableDatabase.version).isEqualTo(versao)
            } finally {
                aberto.close()
            }
            assertThat((conferir() as ResultadoDaConferencia.NaoPassou).detalhe).startsWith("quick_check")
        }
    }

    @Test
    fun `banco ausente ou de 0 byte e recusado antes de abrir, e nenhum arquivo nasce`() {
        exigirRecusa(conferir(), "ausente")
        assertThat(banco.parentFile!!.list()).isEmpty()

        banco.writeBytes(ByteArray(0))
        exigirRecusa(conferir(), "0 byte")
        assertThat(banco.parentFile!!.list()).asList().containsExactly("meuponto.db")
        assertThat(banco.length()).isEqualTo(0L)

        banco.delete()
        banco.mkdirs()
        exigirRecusa(conferir(), "pasta")
    }

    /** O arquivo que sobraria de uma abertura que falhou (S15): tem cabeçalho, mas não tem versão. */
    @Test
    fun `arquivo de 12288 bytes sem versao e parada em duas partidas seguidas e nao muda`() {
        val c = cenarioReal().montar(CONFERINDO)
        c.pastas.banco.delete()
        // Nasce como na medição: abrindo, com o embrulho, um banco que não existe.
        abrirBancoConservador(context, c.pastas.banco.absolutePath).let { aberto ->
            assertThrows(IllegalStateException::class.java) { aberto.openHelper.writableDatabase }
            aberto.close()
        }
        assertThat(c.pastas.banco.length()).isEqualTo(12_288L)
        val antes = sha256De(c.pastas.banco)
        repeat(2) {
            exigirParada(c.partida(conferir = { conferir(c.pastas.banco) }), MotivoParada.BANCO_NAO_PASSOU)
            assertThat(sha256De(c.pastas.banco)).isEqualTo(antes)
            assertThat(c.estadoNoDisco()).isEqualTo("conferindo")
        }
    }

    @Test
    fun `allowDataLossOnRecovery e sempre falso, mesmo pedido verdadeiro`() {
        // O dano e o callback que lança são os dois casos em que a biblioteca apagaria o arquivo.
        val lanca = object : SupportSQLiteOpenHelper.Callback(versao) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            override fun onOpen(db: SupportSQLiteDatabase) = throw SQLiteException("de teste")
        }
        fun configuracao() = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(banco.absolutePath).callback(lanca).allowDataLossOnRecovery(true).build()

        // Sem o embrulho o arquivo se perde: é o que dá sentido à segunda parte.
        porBanco()
        FrameworkSQLiteOpenHelperFactory().create(configuracao()).use { h -> runCatching { h.writableDatabase } }
        assertThat(banco.exists() && runCatching { BancosReais.auditorias(banco) }.getOrNull() == linhas).isFalse()

        porBanco()
        FabricaConservadora.create(configuracao()).use { h -> assertThrows(SQLiteException::class.java) { h.writableDatabase } }
        // Os bytes mudam, porque esta abertura sem o Room tira o modo WAL do cabeçalho; os dados, não.
        assertThat(BancosReais.auditorias(banco)).isEqualTo(linhas)
        assertThat(BancosReais.empregos(banco)).containsExactly("Do backup")
    }

    // ---- migração ----

    /** Banco real da versão anterior, criado do esquema versionado. */
    private fun bancoAnterior(destino: File): File {
        val nome = "anterior-${System.nanoTime()}"
        helper.createDatabase(nome, versao - 1).use { BancosReais.preencher(it, "Do backup", linhas) }
        val criado = context.getDatabasePath(nome)
        // O fechamento do helper deixa tudo no arquivo principal; se não deixasse, a contagem abaixo acusaria.
        criado.copyTo(destino, overwrite = true)
        assertThat(BancosReais.versao(destino)).isEqualTo(versao - 1)
        assertThat(BancosReais.auditorias(destino)).isEqualTo(linhas)
        return destino
    }

    /** As migrações do app, com [acao] no lugar da última. */
    private fun comUltimaMigracao(acao: (Migration, SupportSQLiteDatabase) -> Unit): Array<Migration> =
        MeuPontoDatabase.MIGRATIONS.map { real ->
            if (real.endVersion != versao) real
            else object : Migration(real.startVersion, real.endVersion) {
                override fun migrate(db: SupportSQLiteDatabase) = acao(real, db)
            }
        }.toTypedArray()

    @Test
    fun `banco de versao anterior migra e passa`() {
        bancoAnterior(banco)
        assertThat(conferir()).isEqualTo(ResultadoDaConferencia.Passou)
        assertThat(BancosReais.versao(banco)).isEqualTo(versao)
        assertThat(BancosReais.auditorias(banco)).isEqualTo(linhas)
    }

    @Test
    fun `migracao que lanca roda duas vezes e o banco continua na versao anterior`() {
        for (erro in listOf(IllegalStateException("de teste"), SQLiteException("de teste"), SQLiteFullException("disco cheio"))) {
            bancoAnterior(banco)
            var vezes = 0
            val resultado = conferir(migracoes = comUltimaMigracao { _, db ->
                vezes++
                db.execSQL("DELETE FROM audit_logs")
                throw erro
            })
            val caso = erro.javaClass.simpleName
            exigirRecusa(resultado, caso)
            assertWithMessage(caso).that(vezes).isEqualTo(2)
            assertWithMessage(caso).that(BancosReais.versao(banco)).isEqualTo(versao - 1)
            assertWithMessage(caso).that(BancosReais.auditorias(banco)).isEqualTo(linhas)
            // Falha passageira: a partida seguinte conclui.
            assertWithMessage(caso).that(conferir()).isEqualTo(ResultadoDaConferencia.Passou)
        }
    }

    @Test
    fun `falta de memoria na migracao e parada na mesma partida, com tudo guardado`() {
        val c = cenarioReal().montar(CONFERINDO)
        bancoAnterior(c.pastas.banco)
        val resultado = c.partida(conferir = {
            conferir(c.pastas.banco, comUltimaMigracao { _, _ -> throw OutOfMemoryError("de teste") })
        })
        exigirParada(resultado, MotivoParada.ERRO_INESPERADO)
        assertThat(BancosReais.versao(c.pastas.banco)).isEqualTo(versao - 1)
        assertThat(c.partida(conferir = { conferir(c.pastas.banco) })).isEqualTo(ResultadoDaPartida.Aplicada)
    }

    @Test
    fun `funciona com getApplicationContext nulo, inclusive migrando`() {
        val semAplicacao = object : ContextWrapper(context) {
            override fun getApplicationContext(): Context? = null
        }
        porBanco()
        assertThat(conferir(contexto = semAplicacao)).isEqualTo(ResultadoDaConferencia.Passou)
        bancoAnterior(banco)
        assertThat(conferir(contexto = semAplicacao)).isEqualTo(ResultadoDaConferencia.Passou)
    }

    // ---- queda durante a conferência ----

    /** Copia o banco e os auxiliares com a conexão aberta: é o que uma queda deixaria. */
    private fun fotografar(de: File, para: File) {
        para.listFiles()!!.forEach { it.delete() }
        de.parentFile!!.listFiles()!!.filter { it.name.startsWith(de.name) }.forEach { it.copyTo(File(para, it.name)) }
    }

    /** A tabela "Queda durante a conferência" da spec §7.4. */
    @Test
    fun `queda em cada ponto da conferencia conclui na abertura seguinte`() {
        val imagem = temporaria.newFolder("imagem")
        val casos = mapOf<String, () -> Int>(
            "antes de abrir" to { bancoAnterior(banco); fotografar(banco, imagem); versao - 1 },
            "no meio da migração" to {
                bancoAnterior(banco)
                conferir(migracoes = comUltimaMigracao { real, db ->
                    // Cache pequeno: as páginas da transação aberta vazam para o -wal, como num banco grande.
                    db.query("PRAGMA cache_size=5").use { it.moveToFirst() }
                    real.migrate(db)
                    db.execSQL("UPDATE audit_logs SET motivo = 'no meio'")
                    fotografar(banco, imagem)
                    assertThat(File(imagem, "meuponto.db-wal").length()).isGreaterThan(0L)
                })
                versao - 1
            },
            "depois de migrar, antes de fechar" to {
                bancoAnterior(banco)
                val aberto = abrirBancoConservador(context, banco.absolutePath)
                aberto.openHelper.writableDatabase
                fotografar(banco, imagem)
                aberto.close()
                versao
            },
            "depois de fechar" to { bancoAnterior(banco); conferir(); fotografar(banco, imagem); versao }
        )
        for ((caso, cair) in casos) {
            banco.parentFile!!.listFiles()!!.forEach { it.delete() }
            val versaoNaQueda = cair()
            assertWithMessage(caso).that(BancosReais.versao(File(imagem, "meuponto.db"))).isEqualTo(versaoNaQueda)

            val c = cenarioReal().montar(CONFERINDO)
            c.pastas.banco.parentFile!!.listFiles()!!.filter { it.name.startsWith("meuponto.db") }.forEach { it.delete() }
            imagem.listFiles()!!.forEach { it.copyTo(File(c.pastas.banco.parentFile, it.name)) }

            val resultado = c.partida(conferir = { conferir(c.pastas.banco) })
            assertWithMessage(caso).that(resultado).isEqualTo(ResultadoDaPartida.Aplicada)
            assertWithMessage(caso).that(BancosReais.versao(c.pastas.banco)).isEqualTo(versao)
            assertWithMessage(caso).that(BancosReais.auditorias(c.pastas.banco)).isEqualTo(linhas)
            assertWithMessage(caso).that(textosNoMeio(c.pastas.banco)).isEqualTo(0)
        }
    }

    private fun textosNoMeio(arquivo: File) = BancosReais.ler(arquivo) { db ->
        db.rawQuery("SELECT COUNT(*) FROM audit_logs WHERE motivo = 'no meio'", null).use { it.moveToFirst(); it.getInt(0) }
    }

    // ---- o que barra os bancos errados que a conferência não vê ----

    private fun cenarioReal() = CenarioRestauracao(
        temporaria.newFolder(), TipoPacote.SO_BANCO, gravarBancoNovo = { molde.copyTo(it, overwrite = true) }
    )

    private fun exigirParada(resultado: ResultadoDaPartida, motivo: MotivoParada) {
        assertThat(resultado).isInstanceOf(ResultadoDaPartida.Parada::class.java)
        assertThat((resultado as ResultadoDaPartida.Parada).motivo).isEqualTo(motivo)
    }

    /** `aplicando/` com o banco já trocado (B3), antes de alguém o abrir. */
    private fun trocadoSemAbrir(): CenarioRestauracao {
        val c = cenarioReal().montar(APLICANDO)
        c.partida(c.disco { _, op -> Falha.CAIR_ANTES.takeIf { op.alvo?.name == "conferindo" } })
        assertThat(c.estadoNoDisco()).isEqualTo("aplicando")
        return c
    }

    private fun walDeOutroBanco(): ByteArray {
        val outro = File(temporaria.newFolder(), "outro.db")
        molde.copyTo(outro)
        return SQLiteDatabase.openDatabase(outro.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.enableWriteAheadLogging()
            db.execSQL("UPDATE audit_logs SET motivo = 'de outro banco'")
            File(outro.path + "-wal").readBytes()
        }.also { assertThat(it.size).isGreaterThan(0) }
    }

    /**
     * Os quatro bancos errados da spec §7.4. A primeira asserção de cada um mostra o limite: a conferência sozinha os
     * aceita. Quem barra é o hash da lista e a exigência de lugar limpo.
     */
    @Test
    fun `texto trocado, indice incoerente e wal ao lado passam na conferencia e sao barrados antes`() {
        val wal = walDeOutroBanco()
        val errados = mapOf<String, (File) -> Unit>(
            "texto trocado" to BancosReais::textoTrocado,
            "índice incoerente" to BancosReais::indiceIncoerente,
            "-wal de outro banco" to { File(it.path + "-wal").writeBytes(wal) }
        )
        for ((caso, errar) in errados) {
            porBanco(errar)
            assertWithMessage(caso).that(conferir()).isEqualTo(ResultadoDaConferencia.Passou)

            val pronto = cenarioReal().montar(PRONTO)
            errar(File(pronto.pastas.novo(PRONTO), "banco/meuponto.db"))
            assertWithMessage(caso).that(pronto.partida()).isEqualTo(ResultadoDaPartida.NaoConcluida)
            assertWithMessage(caso).that(pronto.pastas.banco.readText()).isEqualTo("banco-antigo")

            val trocado = trocadoSemAbrir()
            errar(trocado.pastas.banco)
            val antes = trocado.retrato()
            exigirParada(trocado.partida(), MotivoParada.FORA_DA_SEQUENCIA)
            assertWithMessage(caso).that(trocado.retrato()).isEqualTo(antes)
        }
        // O índice incoerente o preparo barra antes, com o `integrity_check`.
        porBanco(BancosReais::indiceIncoerente)
        assertThat(BancosReais.integridade(banco)).isNotEqualTo("ok")
    }

    /** F14: depois de aberto, os bytes mudam e o `-wal` ao lado é do próprio banco. */
    @Test
    fun `em conferindo hash diferente e wal ao lado nao sao falha, e wal estragado so perde o que a conferencia gravou`() {
        for (estragado in listOf(false, true)) {
            val c = trocadoSemAbrir()
            assertThat(c.pastas.de(APLICANDO).renameTo(c.pastas.de(CONFERINDO))).isTrue()
            val aberto = abrirBancoConservador(context, c.pastas.banco.absolutePath)
            aberto.openHelper.writableDatabase.execSQL("UPDATE empregos SET apelido = 'x'")
            val imagem = temporaria.newFolder()
            fotografar(c.pastas.banco, imagem)
            aberto.close()
            c.pastas.banco.parentFile!!.listFiles()!!.filter { it.name.startsWith("meuponto.db") }.forEach { it.delete() }
            imagem.listFiles()!!.forEach { it.copyTo(File(c.pastas.banco.parentFile, it.name)) }
            val wal = File(c.pastas.banco.path + "-wal")
            assertThat(wal.length()).isGreaterThan(0L)
            if (estragado) BancosReais.gravarEm(wal, 32 + 16, ByteArray(8) { 0x5A })

            assertThat(c.partida(conferir = { conferir(c.pastas.banco) })).isEqualTo(ResultadoDaPartida.Aplicada)
            assertThat(BancosReais.auditorias(c.pastas.banco)).isEqualTo(linhas)
            assertThat(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
        }
    }

    /** O caminho inteiro com bancos do Room, de `pronto/` a `aplicado/`. */
    @Test
    fun `de pronto a aplicado com o banco real, e banco ruim para com antigo inteira`() {
        val antigo = BancosReais.criar(context, File(temporaria.newFolder(), "meuponto.db"), "Atual", 5)
        fun cenario() = CenarioRestauracao(
            temporaria.newFolder(), auxiliaresAntigos = mapOf("-wal" to "", "-shm" to ""),
            gravarBancoAntigo = { antigo.copyTo(it) }, gravarBancoNovo = { molde.copyTo(it) }
        ).montar(PRONTO)

        val c = cenario()
        assertThat(c.partida(conferir = { conferir(c.pastas.banco) })).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")
        assertThat(BancosReais.empregos(File(c.pastas.antigo(APLICADO), "banco/meuponto.db"))).containsExactly("Atual")

        // Dano depois da troca: Parada na mesma partida, duas vezes, com o antigo inteiro e nada apagado.
        val ruim = cenario()
        repeat(2) { vez ->
            val resultado = ruim.partida(conferir = {
                if (vez == 0) BancosReais.esquemaComLixo(ruim.pastas.banco)
                conferir(ruim.pastas.banco)
            })
            exigirParada(resultado, MotivoParada.BANCO_NAO_PASSOU)
            assertThat(ruim.pastas.banco.length()).isEqualTo(molde.length())
            assertThat(BancosReais.empregos(File(ruim.pastas.antigo(CONFERINDO), "banco/meuponto.db"))).containsExactly("Atual")
        }
    }
}
