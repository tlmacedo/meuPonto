package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** O repositório normaliza o motivo (trim) e recusa motivo em branco antes de gravar. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class JustificativaDiaRepositoryImplTest {

    private lateinit var db: MeuPontoDatabase
    private lateinit var repo: JustificativaDiaRepositoryImpl
    private val dia = LocalDate.of(2026, 10, 5)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), MeuPontoDatabase::class.java
        ).allowMainThreadQueries().build()
        repo = JustificativaDiaRepositoryImpl(db.justificativaDiaDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `salvar remove espacos nas pontas do motivo`() = runBlocking<Unit> {
        val emp = db.empregoDao().inserir(EmpregoEntity(nome = "E"))

        repo.salvar(emp, dia, "  Consulta médica \n")

        assertThat(repo.buscar(emp, dia)?.motivo).isEqualTo("Consulta médica")
    }

    @Test
    fun `salvar recusa motivo em branco e nao grava nada`() = runBlocking<Unit> {
        val emp = db.empregoDao().inserir(EmpregoEntity(nome = "E"))

        val erroVazio = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.salvar(emp, dia, "") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.salvar(emp, dia, "   \t\n") }
        }

        assertThat(erroVazio).hasMessageThat().contains("não pode ficar em branco")
        assertThat(repo.listarTodas()).isEmpty()
    }

    @Test
    fun `salvar com motivo em branco nao apaga a justificativa existente`() = runBlocking<Unit> {
        val emp = db.empregoDao().inserir(EmpregoEntity(nome = "E"))
        repo.salvar(emp, dia, "Greve")

        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.salvar(emp, dia, "  ") } }

        assertThat(repo.buscar(emp, dia)?.motivo).isEqualTo("Greve")
    }
}
