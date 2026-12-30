package br.com.tlmacedo.meuponto.data.repository

import android.database.sqlite.SQLiteDatabase
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Caracterização da C-122, hipótese H2 (spec §2.3): um `-wal` que sobrou de OUTRO banco, ao lado
 * do arquivo principal restaurado, é aplicado pelo SQLite na abertura seguinte e encobre o banco
 * restaurado, que continua passando na validação de versão e de integridade (defeito D2).
 *
 * Porta para a JVM (SQLite do Robolectric) o experimento feito com SQLite de mesa. Não usa o
 * arquivo do banco do app: tudo fica em pasta temporária.
 *
 * Cuidado para não passar em falso (foco de revisão F2): o `-wal` é copiado com a conexão do banco
 * vazio AINDA ABERTA e sem `-shm`, como fica o disco quando o processo morre. Fechar a conexão
 * antes incorporaria e apagaria o `-wal`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class WalOrfaoSobreBancoRestauradoTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private val abertas = mutableListOf<SQLiteDatabase>()

    @After
    fun fecharConexoes() {
        abertas.forEach { runCatching { it.close() } }
    }

    /** Banco "restaurado": tabela empregos com [linhas] linhas, user_version 80, checkpoint TRUNCATE, fechado. */
    private fun bancoRestaurado(linhas: Int = LINHAS): File {
        val arquivo = File(pasta.newFolder(), "restaurado.db")
        SQLiteDatabase.openOrCreateDatabase(arquivo, null).use { sqlite ->
            sqlite.enableWriteAheadLogging()
            sqlite.execSQL("CREATE TABLE empregos (id INTEGER PRIMARY KEY, nome TEXT)")
            repeat(linhas) { sqlite.execSQL("INSERT INTO empregos (nome) VALUES ('Emprego $it')") }
            sqlite.version = VERSAO
            sqlite.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
        }
        return arquivo
    }

    /** Banco "vazio" em WAL com a mesma tabela sem linhas e user_version 80; devolve a conexão ABERTA. */
    private fun bancoVazioAberto(arquivo: File, incorporar: Boolean): SQLiteDatabase {
        val sqlite = SQLiteDatabase.openOrCreateDatabase(arquivo, null)
        abertas += sqlite
        // WAL antes de qualquer escrita: assim a criação da tabela e a versão ficam no -wal.
        sqlite.enableWriteAheadLogging()
        sqlite.execSQL("CREATE TABLE empregos (id INTEGER PRIMARY KEY, nome TEXT)")
        sqlite.version = VERSAO
        if (incorporar) {
            // PASSIVE leva as páginas para o arquivo principal, mas não trunca o -wal.
            sqlite.rawQuery("PRAGMA wal_checkpoint(PASSIVE)", null).use { it.moveToFirst() }
        }
        return sqlite
    }

    /** Pasta nova com o restaurado como meuponto.db e o -wal do vazio ao lado, sem -shm. */
    private fun imagemDeProcessoMorto(restaurado: File, walOrfao: File): File {
        val imagem = File(pasta.newFolder(), "meuponto.db")
        restaurado.copyTo(imagem)
        walOrfao.copyTo(File(imagem.path + "-wal"))
        return imagem
    }

    /** Abre em leitura e escrita (como o app abriria), conta as linhas e fecha. */
    private fun linhas(db: File): Int =
        SQLiteDatabase.openDatabase(db.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { contar(it) }

    private fun contar(sqlite: SQLiteDatabase): Int =
        sqlite.rawQuery("SELECT COUNT(*) FROM empregos", null).use { it.moveToFirst(); it.getInt(0) }

    private fun modoDoDiario(sqlite: SQLiteDatabase): String =
        sqlite.rawQuery("PRAGMA journal_mode", null).use { it.moveToFirst(); it.getString(0) }

    private fun wal(db: File) = File(db.path + "-wal")

    /**
     * Monta a imagem e confere as pré-condições que impedem o teste de passar em falso: o banco
     * vazio está mesmo em WAL, o `-wal` dele tem conteúdo e o restaurado tem as linhas.
     */
    private fun imagemComWalOrfao(incorporar: Boolean): File {
        val restaurado = bancoRestaurado()
        val vazio = File(pasta.newFolder(), "vazio.db")
        val conexao = bancoVazioAberto(vazio, incorporar)

        assertThat(modoDoDiario(conexao)).ignoringCase().isEqualTo("wal")
        assertWithMessage("tamanho do -wal do banco vazio, com a conexão aberta")
            .that(wal(vazio).length()).isGreaterThan(0L)
        assertThat(linhas(restaurado)).isEqualTo(LINHAS)

        return imagemDeProcessoMorto(restaurado, wal(vazio))
    }

    /** As três leituras da spec §2.3, na primeira abertura da imagem. */
    private fun afirmarBancoEncoberto(imagem: File) {
        // D2 com o código de produção: a validação da restauração aceita o banco encoberto.
        validarBancoSQLite(imagem)

        SQLiteDatabase.openDatabase(imagem.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { sqlite ->
            assertWithMessage("linhas vistas com o -wal órfão ao lado").that(contar(sqlite)).isEqualTo(0)
            val integridade = sqlite.rawQuery("PRAGMA integrity_check(1)", null)
                .use { it.moveToFirst(); it.getString(0) }
            assertThat(integridade).isEqualTo("ok")
            assertThat(sqlite.version).isEqualTo(VERSAO)
        }
    }

    @Test
    fun `wal orfao sem checkpoint encobre o banco restaurado`() {
        val imagem = imagemComWalOrfao(incorporar = false)

        afirmarBancoEncoberto(imagem)
    }

    @Test
    fun `depois de fechar o wal orfao ja destruiu os dados do arquivo`() {
        val imagem = imagemComWalOrfao(incorporar = false)

        // Primeira abertura e fechamento: o SQLite incorpora o -wal órfão DENTRO do arquivo restaurado.
        assertThat(linhas(imagem)).isEqualTo(0)

        assertWithMessage("o -wal órfão ainda existe depois de fechar").that(wal(imagem).exists()).isFalse()
        assertWithMessage("linhas na segunda abertura, já sem -wal").that(linhas(imagem)).isEqualTo(0)
    }

    @Test
    fun `wal ja incorporado mas nao truncado tambem encobre`() {
        val imagem = imagemComWalOrfao(incorporar = true)

        afirmarBancoEncoberto(imagem)
    }

    @Test
    fun `wal vazio ao lado nao encobre`() {
        val restaurado = bancoRestaurado()
        val walVazio = pasta.newFile("vazio-wal")
        assertThat(walVazio.length()).isEqualTo(0L)

        val imagem = imagemDeProcessoMorto(restaurado, walVazio)

        assertThat(linhas(imagem)).isEqualTo(LINHAS)
    }

    private companion object {
        const val LINHAS = 50
        const val VERSAO = 80
    }
}
