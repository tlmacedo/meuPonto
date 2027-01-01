package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.VERSAO
import br.com.tlmacedo.meuponto.data.local.restauracao.CenarioPreparo.Companion.chaveDa
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.APLICANDO
import br.com.tlmacedo.meuponto.data.local.restauracao.EstadoRestauracao.CONFERINDO
import br.com.tlmacedo.meuponto.di.DatabaseModule
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Migração do banco do pacote na cópia, com o banco do app aberto ao mesmo tempo (C-122, spec §6 passos 6 e 7 e §12, plano
 * Tarefa 2.3).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class MigracaoDoPacoteTest {

    @get:Rule
    val temporaria = TemporaryFolder()

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), MeuPontoDatabase::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory()
    )

    private lateinit var context: Context
    private lateinit var doApp: MeuPontoDatabase
    private lateinit var banco: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        doApp = DatabaseModule.provideDatabase(context)
        BancosReais.preencher(doApp.openHelper.writableDatabase, "Atual", linhas = 0)
        banco = File(temporaria.newFolder("banco"), "meuponto.db")
    }

    @After
    fun fechar() = doApp.close()

    private fun conferir(alvo: File, migracoes: Array<Migration> = MeuPontoDatabase.MIGRATIONS) =
        conferirBancoNovo(context, VERSAO, alvo.absolutePath, migracoes)

    private fun migrar(abrir: (File) -> ResultadoDaConferencia = { conferir(it) }) =
        runCatching { migrarBancoDoPacote(banco, context.cacheDir, DiscoDoSistema(), abrir) }

    private fun bancoDaVersao(versao: Int, destino: File = banco, comEmprego: Boolean = versao == VERSAO - 1): File {
        val nome = "versao-$versao-${System.nanoTime()}"
        helper.createDatabase(nome, versao).use { if (comEmprego) BancosReais.preencher(it, "Do backup", linhas = 20) }
        context.getDatabasePath(nome).copyTo(destino, overwrite = true)
        context.deleteDatabase(nome)
        assertThat(BancosReais.versao(destino)).isEqualTo(versao)
        return destino
    }

    private fun empregosDoApp(): List<String> =
        doApp.openHelper.writableDatabase.query("SELECT nome FROM empregos").use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

    /** O que há em `cache/`, sem os `.lck` dos bancos abertos pelo nome, que não são do preparo. */
    private fun emCache(): List<String> = context.cacheDir.list()!!.filterNot { it.endsWith(".lck") }

    private fun comUltimaMigracao(acao: (Migration, SupportSQLiteDatabase) -> Unit): Array<Migration> =
        MeuPontoDatabase.MIGRATIONS.map { real ->
            if (real.endVersion != VERSAO) real
            else object : Migration(real.startVersion, real.endVersion) {
                override fun migrate(db: SupportSQLiteDatabase) = acao(real, db)
            }
        }.toTypedArray()

    /** S6: por caminho absoluto, com o banco oficial aberto, e cada instância no arquivo dela. */
    @Test
    fun `abre e migra a copia sem tocar no banco do app, que esta aberto`() {
        bancoDaVersao(VERSAO - 1)
        val resultado = migrar { alvo ->
            conferir(alvo, comUltimaMigracao { real, db ->
                // O app grava no dele no meio da migração do pacote.
                doApp.openHelper.writableDatabase.execSQL("UPDATE empregos SET apelido = 'em uso'")
                real.migrate(db)
            })
        }
        assertThat(resultado.exceptionOrNull()).isNull()
        assertThat(BancosReais.versao(banco)).isEqualTo(VERSAO)
        assertThat(BancosReais.empregos(banco)).containsExactly("Do backup")
        assertThat(BancosReais.auditorias(banco)).isEqualTo(20)
        assertThat(empregosDoApp()).containsExactly("Atual")
        assertThat(BancosReais.empregos(context.getDatabasePath("meuponto.db"))).containsExactly("Atual")
        assertThat(banco.parentFile!!.list()).asList().containsExactly("meuponto.db")
    }

    /**
     * Da 22 em diante. Os schemas 2 a 21 versionados no projeto não servem de ponto de partida: as migrações seguintes
     * falham neles, na maioria porque a coluna que elas criam já está lá. Num backup real assim, o preparo recusa o pacote.
     */
    @Test
    fun `cada versao com schema versionado chega a atual`() {
        val versoes = InstrumentationRegistry.getInstrumentation().context.assets
            .list(MeuPontoDatabase::class.java.name)!!.map { it.removeSuffix(".json").toInt() }.filter { it in 22 until VERSAO }.sorted()
        assertThat(versoes).hasSize(VERSAO - 22)
        for (versao in versoes) {
            bancoDaVersao(versao)
            assertWithMessage("da versão $versao").that(migrar().exceptionOrNull()?.cause).isNull()
            assertWithMessage("da versão $versao").that(BancosReais.versao(banco)).isEqualTo(VERSAO)
        }
    }

    @Test
    fun `o arquivo de trava da biblioteca sai de cache, e o resto de cache fica`() {
        File(context.cacheDir, "outro.txt").writeText("fica")
        bancoDaVersao(VERSAO - 1)
        val trava = File(context.cacheDir, "${banco.absolutePath}.lck")
        var existia = false
        migrar { conferir(it, comUltimaMigracao { real, db -> existia = trava.exists(); real.migrate(db) }) }
        assertThat(existia).isTrue()
        assertThat(emCache()).containsExactly("outro.txt")
    }

    @Test
    fun `migracao que falha e falha do preparo, com mensagem propria`() {
        bancoDaVersao(VERSAO - 1)
        val resultado = migrar { conferir(it, comUltimaMigracao { _, _ -> error("de teste") }) }
        assertThat(chaveDa(resultado)).isEqualTo(TextoBackupLocal.BANCO_NAO_MIGROU)
        assertThat(emCache()).isEmpty()
        assertThat(empregosDoApp()).containsExactly("Atual")
    }

    /** O que ficou no aparelho do dono (API 37) depois de fechar: a JVM não deixa, e por isso os arquivos são postos ali. */
    @Test
    fun `auxiliares vazios que sobram do fechamento sao removidos, e com dados sao falha`() {
        fun sobrando(sufixo: String, bytes: ByteArray): Result<Unit> {
            banco.parentFile!!.listFiles()!!.forEach { it.delete() }
            bancoDaVersao(VERSAO - 1)
            return migrar { alvo -> conferir(alvo).also { File(alvo.path + sufixo).writeBytes(bytes) } }
        }
        for ((sufixo, bytes) in listOf("-wal" to ByteArray(0), "-journal" to ByteArray(0), "-shm" to ByteArray(32_768))) {
            assertWithMessage(sufixo).that(sobrando(sufixo, bytes).exceptionOrNull()).isNull()
            assertWithMessage(sufixo).that(banco.parentFile!!.list()).asList().containsExactly("meuponto.db")
        }
        for (sufixo in listOf("-wal", "-journal")) assertWithMessage(sufixo).that(sobrando(sufixo, ByteArray(1)).isFailure).isTrue()
        assertThat(sobrando(".desconhecido", ByteArray(0)).isFailure).isTrue()
    }

    /** Spec §12: a troca já começou com o app anterior e só há caminho para a frente. */
    @Test
    fun `app atualizado com aplicando no disco migra em conferindo, e se falhar para com antigo inteira`() {
        fun cenario() = CenarioRestauracao(
            temporaria.newFolder(), TipoPacote.SO_BANCO, gravarBancoNovo = { bancoDaVersao(VERSAO - 1, it) }
        ).montar(APLICANDO, app = CenarioRestauracao.APP - 1, userVersion = VERSAO - 1)

        val c = cenario()
        assertThat(c.partida(conferir = { conferir(c.pastas.banco) })).isEqualTo(ResultadoDaPartida.Aplicada)
        assertThat(BancosReais.versao(c.pastas.banco)).isEqualTo(VERSAO)
        assertThat(BancosReais.empregos(c.pastas.banco)).containsExactly("Do backup")

        val ruim = cenario()
        val parada = ruim.partida(conferir = { conferir(ruim.pastas.banco, comUltimaMigracao { _, _ -> error("de teste") }) })
        assertThat((parada as ResultadoDaPartida.Parada).motivo).isEqualTo(MotivoParada.BANCO_NAO_PASSOU)
        assertThat(ruim.estadoNoDisco()).isEqualTo("conferindo")
        val guardado = File(ruim.pastas.antigo(CONFERINDO), "banco")
        assertThat(File(guardado, "meuponto.db").readText()).isEqualTo("banco-antigo")
        assertThat(guardado.list()).asList().containsExactly("meuponto.db", "meuponto.db-wal", "meuponto.db-journal", "meuponto.db-shm")
    }
}
