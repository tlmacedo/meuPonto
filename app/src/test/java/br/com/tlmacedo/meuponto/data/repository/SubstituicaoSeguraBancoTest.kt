package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.rules.TemporaryFolder
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/**
 * Passo de substituição do banco na restauração da nuvem: cópia de segurança obrigatória de
 * banco, `-wal` e `-shm`, rollback dos três e falha de rollback visível no resultado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SubstituicaoSeguraBancoTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var db: File
    private lateinit var wal: File
    private lateinit var shm: File

    @Before
    fun setup() {
        db = File(pasta.root, "meuponto.db").apply { writeText("banco-antigo") }
        wal = File(db.path + "-wal").apply { writeText("wal-antigo") }
        shm = File(db.path + "-shm").apply { writeText("shm-antigo") }
    }

    private fun gravarPelaMetadeEFalhar() {
        wal.delete()
        shm.delete()
        db.writeText("pela-met")
        throw IOException("disco cheio")
    }

    private fun arquivos() = pasta.root.list()!!.toList()

    @Test
    fun `copia de seguranca que falha aborta sem tocar no banco`() {
        var gravou = false

        val erro = runCatching {
            substituirBancoComSeguranca(
                context = context,
                dbFile = db,
                fecharBanco = {},
                gravarNovoBanco = { gravou = true },
                copiar = { origem, destino ->
                    if (origem.name.endsWith("-wal")) throw IOException("sem espaço")
                    origem.copyTo(destino, overwrite = true)
                }
            )
        }.exceptionOrNull()

        assertThat(gravou).isFalse()
        assertThat(erro).hasMessageThat().contains("cópia de segurança")
        assertThat(erro).hasMessageThat().contains("não foram alterados")
        assertThat(db.readText()).isEqualTo("banco-antigo")
        assertThat(wal.readText()).isEqualTo("wal-antigo")
        assertThat(shm.readText()).isEqualTo("shm-antigo")
        assertThat(arquivos()).containsExactly("meuponto.db", "meuponto.db-wal", "meuponto.db-shm")
    }

    @Test
    fun `copia de seguranca e feita depois de fechar o banco`() {
        val erro = runCatching {
            substituirBancoComSeguranca(
                context = context,
                dbFile = db,
                fecharBanco = { db.writeText("banco-com-ultimas-gravacoes") },
                gravarNovoBanco = ::gravarPelaMetadeEFalhar
            )
        }.exceptionOrNull()

        assertThat(erro).hasMessageThat().isEqualTo("disco cheio")
        assertThat(db.readText()).isEqualTo("banco-com-ultimas-gravacoes")
    }

    @Test
    fun `falha ao gravar o banco restaura os tres arquivos`() {
        val erro = runCatching {
            substituirBancoComSeguranca(context, db, fecharBanco = {}, gravarNovoBanco = ::gravarPelaMetadeEFalhar)
        }.exceptionOrNull()

        assertThat(erro).hasMessageThat().isEqualTo("disco cheio")
        assertThat(db.readText()).isEqualTo("banco-antigo")
        assertThat(wal.readText()).isEqualTo("wal-antigo")
        assertThat(shm.readText()).isEqualTo("shm-antigo")
        assertThat(arquivos()).containsExactly("meuponto.db", "meuponto.db-wal", "meuponto.db-shm")
    }

    @Test
    fun `rollback apaga wal e shm que nao existiam antes`() {
        wal.delete()
        shm.delete()

        runCatching {
            substituirBancoComSeguranca(context, db, fecharBanco = {}, gravarNovoBanco = {
                wal.writeText("wal-novo")
                shm.writeText("shm-novo")
                throw IOException("falha")
            })
        }

        assertThat(arquivos()).containsExactly("meuponto.db")
        assertThat(db.readText()).isEqualTo("banco-antigo")
    }

    @Test
    fun `sucesso mantem o banco novo e remove a copia`() {
        substituirBancoComSeguranca(context, db, fecharBanco = {}, gravarNovoBanco = {
            wal.delete()
            shm.delete()
            db.writeText("banco-novo")
        })

        assertThat(db.readText()).isEqualTo("banco-novo")
        assertThat(arquivos()).containsExactly("meuponto.db")
    }

    @Test
    fun `falha no rollback aparece no erro e preserva a copia`() {
        val falhaOriginal = IOException("disco cheio")

        val erro = runCatching {
            substituirBancoComSeguranca(
                context = context,
                dbFile = db,
                fecharBanco = {},
                gravarNovoBanco = {
                    db.writeText("pela-met")
                    throw falhaOriginal
                },
                copiar = { origem, destino ->
                    // Falha só na volta do banco principal (rollback).
                    if (destino == db) throw IOException("rollback sem espaço")
                    origem.copyTo(destino, overwrite = true)
                }
            )
        }.exceptionOrNull()

        assertThat(erro).hasMessageThat().contains("não foi possível devolver o banco anterior")
        assertThat(erro).hasMessageThat().contains("disco cheio")
        assertThat(erro).hasCauseThat().isSameInstanceAs(falhaOriginal)
        assertThat(erro!!.suppressed.map { it.message }).contains("rollback sem espaço")
        // Os demais arquivos voltam mesmo com a falha no primeiro.
        assertThat(wal.readText()).isEqualTo("wal-antigo")
        assertThat(shm.readText()).isEqualTo("shm-antigo")
        val copiaDoBanco = pasta.root.listFiles()!!.single {
            it.name.startsWith("meuponto.db.pre_restore") &&
                !it.name.endsWith("-wal") && !it.name.endsWith("-shm")
        }
        assertThat(copiaDoBanco.readText()).isEqualTo("banco-antigo")
    }
}
