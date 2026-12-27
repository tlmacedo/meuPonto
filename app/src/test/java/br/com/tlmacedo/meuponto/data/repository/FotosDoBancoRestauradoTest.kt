package br.com.tlmacedo.meuponto.data.repository

import android.database.sqlite.SQLiteDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * A restauração da nuvem lê as fotos direto do arquivo restaurado: o Room está fechado nesse
 * momento, e uma consulta a ele nunca retorna (a restauração travava depois de trocar o banco).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FotosDoBancoRestauradoTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private fun banco(preparar: SQLiteDatabase.() -> Unit): File {
        val arquivo = File(pasta.newFolder(), "meuponto.db")
        SQLiteDatabase.openOrCreateDatabase(arquivo, null).use { it.preparar() }
        return arquivo
    }

    private fun SQLiteDatabase.esquema() {
        execSQL("CREATE TABLE empregos (id INTEGER PRIMARY KEY, nome TEXT NOT NULL, apelido TEXT)")
        execSQL("CREATE TABLE pontos (id INTEGER PRIMARY KEY, is_deleted INTEGER NOT NULL)")
        execSQL(
            "CREATE TABLE fotos_comprovante (id INTEGER PRIMARY KEY, pontoId INTEGER, " +
                "empregoId INTEGER, data TEXT, hora TEXT, fotoPath TEXT)"
        )
    }

    @Test
    fun `le o apelido e as fotos de pontos nao excluidos em ordem de data`() {
        val arquivo = banco {
            esquema()
            execSQL("INSERT INTO empregos VALUES (1, 'Empresa', 'Apelido')")
            execSQL("INSERT INTO empregos VALUES (2, 'Outra', NULL)")
            execSQL("INSERT INTO pontos VALUES (10, 0), (11, 1), (12, 0), (13, 0)")
            execSQL("INSERT INTO fotos_comprovante VALUES (1, 12, 1, '2026-12-02', '08:00', 'b.jpg')")
            execSQL("INSERT INTO fotos_comprovante VALUES (2, 10, 1, '2026-12-01', '08:00', 'a.jpg')")
            execSQL("INSERT INTO fotos_comprovante VALUES (3, 11, 1, '2026-12-03', '08:00', 'excluido.jpg')")
            execSQL("INSERT INTO fotos_comprovante VALUES (4, 13, 2, '2026-12-04', '08:00', 'outro.jpg')")
        }

        val resultado = lerFotosDoBancoRestaurado(arquivo, empregoId = 1)

        assertThat(resultado).isEqualTo(
            FotosDoBancoRestaurado(
                nomeEmprego = "Apelido",
                fotos = listOf(
                    FotoRestauravel("a.jpg", LocalDate.of(2026, 12, 1)),
                    FotoRestauravel("b.jpg", LocalDate.of(2026, 12, 2))
                )
            )
        )
        assertThat(lerFotosDoBancoRestaurado(arquivo, empregoId = 2)?.nomeEmprego).isEqualTo("Outra")
    }

    @Test
    fun `emprego ausente no banco restaurado devolve nulo`() {
        val arquivo = banco { esquema() }

        assertThat(lerFotosDoBancoRestaurado(arquivo, empregoId = 1)).isNull()
    }

    @Test
    fun `banco de esquema antigo sem a tabela de fotos devolve nulo sem lancar`() {
        val arquivo = banco {
            execSQL("CREATE TABLE empregos (id INTEGER PRIMARY KEY, nome TEXT NOT NULL, apelido TEXT)")
            execSQL("INSERT INTO empregos VALUES (1, 'Empresa', NULL)")
        }

        assertThat(lerFotosDoBancoRestaurado(arquivo, empregoId = 1)).isNull()
    }

    @Test
    fun `caminho de foto que sairia da pasta de comprovantes e recusado`() {
        val raiz = File(pasta.newFolder(), "comprovantes")

        assertThat(destinoSeguroDaFoto(raiz, "2026/12/a.jpg"))
            .isEqualTo(File(raiz.canonicalFile, "2026/12/a.jpg"))
        assertThat(destinoSeguroDaFoto(raiz, "../fora.jpg")).isNull()
        assertThat(destinoSeguroDaFoto(raiz, "2026/../../fora.jpg")).isNull()
        assertThat(destinoSeguroDaFoto(raiz, "../comprovantes_x/a.jpg")).isNull()
        assertThat(destinoSeguroDaFoto(raiz, "")).isNull()
    }
}
