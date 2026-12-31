package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.util.DatabaseCheckpointManager.CheckpointResult
import br.com.tlmacedo.meuponto.util.RestauracaoNuvemException
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.cancellation.CancellationException

/**
 * Restauração da nuvem: o pacote é extraído e validado ao lado do banco em uso, que só é
 * substituído por rename depois da cópia de segurança. Usa bancos SQLite reais em modo WAL.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SubstituicaoSeguraBancoTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var bancos: File
    private lateinit var db: File
    private lateinit var wal: File
    private lateinit var shm: File
    private var fechou = false

    @Before
    fun setup() {
        bancos = pasta.newFolder("databases")
        db = File(bancos, "meuponto.db").apply { writeText("banco-antigo") }
        // WAL vazio: é o que sobra depois de um checkpoint TRUNCATE.
        wal = File(db.path + "-wal").apply { writeText("") }
        shm = File(db.path + "-shm").apply { writeText("shm-antigo") }
        fechou = false
    }

    /** Banco real gerado como no envio para a nuvem: WAL, checkpoint TRUNCATE e fechado. */
    private fun bancoReal(marca: String, versao: Int = VERSAO_ATUAL): ByteArray {
        val arquivo = File(pasta.newFolder(), "origem.db")
        SQLiteDatabase.openOrCreateDatabase(arquivo, null).use { sqlite ->
            sqlite.enableWriteAheadLogging()
            sqlite.execSQL("CREATE TABLE marca (valor TEXT)")
            sqlite.execSQL("INSERT INTO marca VALUES ('$marca')")
            sqlite.version = versao
            sqlite.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
        }
        return arquivo.readBytes()
    }

    private fun zip(nomeEntrada: String, conteudo: ByteArray): File =
        pasta.newFile().also { arquivo ->
            ZipOutputStream(arquivo.outputStream()).use {
                it.putNextEntry(ZipEntry(nomeEntrada))
                it.write(conteudo)
                it.closeEntry()
            }
        }

    private fun zipValido() = zip("meuponto.db", bancoReal("novo"))

    private fun restaurar(
        pacote: File,
        checkpoint: CheckpointResult = CheckpointResult(success = true),
        fecharBanco: () -> Unit = { fechou = true },
        copiar: (File, File) -> Unit = { origem, destino -> origem.copyTo(destino, overwrite = true) },
        apagar: (File) -> Boolean = File::delete,
        renomear: (File, File) -> Boolean = File::renameTo
    ): Throwable? = runCatching {
        runBlocking {
            restaurarBancoDoZip(
                context = context,
                zip = pacote,
                dbFile = db,
                checkpoint = { checkpoint },
                fecharBanco = fecharBanco,
                copiar = copiar,
                apagar = apagar,
                renomear = renomear
            )
        }
    }.exceptionOrNull()

    private fun arquivos() = bancos.list()!!.toList()

    private fun assertIntacto(erro: Throwable?) {
        assertThat(erro).isInstanceOf(RestauracaoNuvemException::class.java)
        assertThat(erro).hasMessageThat().contains("Nada foi alterado")
        assertThat(erro).hasMessageThat().doesNotContain("null")
        assertThat(db.readText()).isEqualTo("banco-antigo")
        assertThat(wal.readText()).isEmpty()
        assertThat(shm.readText()).isEqualTo("shm-antigo")
        assertThat(arquivos()).containsExactly("meuponto.db", "meuponto.db-wal", "meuponto.db-shm")
    }

    @Test
    fun `sucesso com banco real troca o banco e nao deixa wal shm copia nem temporario`() {
        val erro = restaurar(zipValido())

        assertThat(erro).isNull()
        assertThat(arquivos()).containsExactly("meuponto.db")
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE).use { sqlite ->
            sqlite.rawQuery("SELECT valor FROM marca", null).use {
                assertThat(it.moveToFirst()).isTrue()
                assertThat(it.getString(0)).isEqualTo("novo")
            }
        }
    }

    @Test
    fun `zip sem o banco falha sem fechar nem tocar no banco`() {
        val erro = restaurar(zip("outro.txt", "nada".toByteArray()))

        assertThat(fechou).isFalse()
        assertThat(erro).hasMessageThat().contains("não contém um backup válido")
        assertIntacto(erro)
    }

    @Test
    fun `arquivo que nao e zip falha sem tocar no banco`() {
        val erro = restaurar(pasta.newFile().apply { writeText("<html>erro</html>") })

        assertThat(fechou).isFalse()
        assertIntacto(erro)
        assertThat((erro as RestauracaoNuvemException).bancoFechado).isFalse()
    }

    @Test
    fun `banco vazio ou invalido falha sem tocar no banco`() {
        listOf(ByteArray(0), "isto nao e sqlite".repeat(500).toByteArray()).forEach { conteudo ->
            val erro = restaurar(zip("meuponto.db", conteudo))

            assertThat(fechou).isFalse()
            assertIntacto(erro)
        }
    }

    @Test
    fun `checkpoint bloqueado aborta antes de fechar o banco`() {
        val erro = restaurar(zipValido(), checkpoint = CheckpointResult(success = false))

        assertThat(fechou).isFalse()
        assertIntacto(erro)
    }

    @Test
    fun `wal com dados depois de fechar aborta sem apagar nada`() {
        wal.writeText("gravacoes-nao-incorporadas")

        val erro = restaurar(zipValido(), checkpoint = CheckpointResult(success = false, error = "falhou"))

        assertThat(erro).hasMessageThat().contains("Nada foi alterado")
        // Falhou com o banco já fechado: quem chamou precisa reiniciar o app.
        assertThat((erro as RestauracaoNuvemException).bancoFechado).isTrue()
        assertThat(db.readText()).isEqualTo("banco-antigo")
        assertThat(wal.readText()).isEqualTo("gravacoes-nao-incorporadas")
        assertThat(arquivos()).containsExactly("meuponto.db", "meuponto.db-wal", "meuponto.db-shm")
    }

    @Test
    fun `copia de seguranca que falha aborta sem tocar no banco`() {
        val erro = restaurar(zipValido(), copiar = { origem, destino ->
            if (origem.name.endsWith("-shm")) throw IOException()
            origem.copyTo(destino, overwrite = true)
        })

        assertThat(erro).hasMessageThat().contains("cópia de segurança")
        assertIntacto(erro)
    }

    @Test
    fun `falha ao apagar o wal antigo nao troca o banco`() {
        val erro = restaurar(zipValido(), apagar = { !it.name.endsWith("-wal") && it.delete() })

        assertIntacto(erro)
    }

    @Test
    fun `falha ao apagar o shm devolve o wal ja removido`() {
        val erro = restaurar(zipValido(), apagar = { !it.name.endsWith("-shm") && it.delete() })

        assertIntacto(erro)
    }

    @Test
    fun `falha ao trocar o banco mantem o original e devolve wal e shm`() {
        val erro = restaurar(zipValido(), renomear = { origem, destino ->
            destino != db && origem.renameTo(destino)
        })

        assertIntacto(erro)
    }

    @Test
    fun `falha grave preserva as copias e orienta o usuario sem apagar o banco`() {
        val erro = restaurar(zipValido(), renomear = { _, _ -> false })

        assertThat(erro).isInstanceOf(RestauracaoNuvemException::class.java)
        assertThat(erro).hasMessageThat().contains("Não desinstale")
        assertThat(erro).hasMessageThat().contains("suporte")
        assertThat(erro).hasMessageThat().doesNotContain("null")
        assertThat(db.readText()).isEqualTo("banco-antigo")
        val copia = bancos.listFiles()!!.single {
            it.name.startsWith("meuponto.db.pre_restore") && it.name.last().isDigit()
        }
        assertThat(copia.readText()).isEqualTo("banco-antigo")
        assertThat(arquivos().none { "restore_tmp" in it }).isTrue()
    }

    @Test
    fun `renomeacao que informa sucesso sem trocar nao vira sucesso`() {
        val erro = restaurar(zipValido(), renomear = { origem, destino -> destino == db || origem.renameTo(destino) })

        assertIntacto(erro)
    }

    @Test
    fun `auxiliar que informa ter saido e ficou nao deixa trocar o banco`() {
        listOf("-wal", "-shm").forEach { sufixo ->
            val erro = restaurar(zipValido(), apagar = { it.name.endsWith(sufixo) || it.delete() })

            assertIntacto(erro)
        }
    }

    @Test
    fun `copia de seguranca cortada aborta sem tocar no banco`() {
        val erro = restaurar(zipValido(), copiar = { _, destino -> destino.writeText("ban") })

        assertThat(erro).hasMessageThat().contains("cópia de segurança")
        assertIntacto(erro)
    }

    @Test
    fun `renomeacao que troca e informa falha devolve o banco antigo`() {
        val erro = restaurar(zipValido(), renomear = { origem, destino ->
            origem.renameTo(destino) && "restore_tmp" !in origem.name
        })

        assertIntacto(erro)
    }

    @Test
    fun `devolucao que informa sucesso sem devolver e falha grave`() {
        val erro = restaurar(
            zipValido(),
            apagar = { !it.name.endsWith("-shm") && it.delete() },
            renomear = { _, _ -> true }
        )

        assertThat(erro).hasMessageThat().contains("Não desinstale")
        assertThat(db.readText()).isEqualTo("banco-antigo")
        assertThat(arquivos().any { "pre_restore" in it && it.endsWith("-wal") }).isTrue()
    }

    @Test
    fun `banco de versao mais nova e recusado antes de fechar o banco e pede para atualizar o app`() {
        val erro = restaurar(zip("meuponto.db", bancoReal("novo", versao = VERSAO_ATUAL + 1)))

        assertIntacto(erro)
        assertThat(erro).hasMessageThat().contains("Atualize o app")
        assertThat(fechou).isFalse()
    }

    @Test
    fun `banco sem versao de esquema e recusado como arquivo invalido`() {
        val erro = restaurar(zip("meuponto.db", bancoReal("novo", versao = 0)))

        assertIntacto(erro)
        assertThat(fechou).isFalse()
    }

    @Test
    fun `banco de versao antiga e aceito porque as migracoes o atualizam`() {
        val erro = restaurar(zip("meuponto.db", bancoReal("novo", versao = 1)))

        assertThat(erro).isNull()
    }

    @Test
    fun `cancelamento e relancado e nao vira falha de restauracao`() {
        val cancelamento = CancellationException("cancelado")

        val relancado = runCatching { falhaDeRestauracaoNuvem(context, cancelamento) }.exceptionOrNull()

        assertThat(relancado).isSameInstanceAs(cancelamento)
    }

    @Test
    fun `falha qualquer vira mensagem propria sem null`() {
        val erro = falhaDeRestauracaoNuvem(context, IOException())

        assertThat(erro).hasMessageThat().contains("Nada foi alterado")
        assertThat(erro).hasMessageThat().doesNotContain("null")
        assertThat(falhaDeRestauracaoNuvem(context, erro)).isSameInstanceAs(erro)
    }

    private companion object {
        val VERSAO_ATUAL = MeuPontoDatabase.MIGRATIONS.maxOf { it.endVersion }
    }
}
