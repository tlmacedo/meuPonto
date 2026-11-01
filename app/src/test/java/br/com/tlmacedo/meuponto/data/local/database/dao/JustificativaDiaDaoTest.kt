package br.com.tlmacedo.meuponto.data.local.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.JustificativaDiaEntity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class JustificativaDiaDaoTest {

    private lateinit var db: MeuPontoDatabase
    private lateinit var dao: JustificativaDiaDao
    private val t0 = LocalDateTime.of(2026, 10, 18, 9, 0, 0)
    private val dia = LocalDate.of(2026, 10, 5)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), MeuPontoDatabase::class.java
        ).allowMainThreadQueries().build()
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=ON")
        dao = db.justificativaDiaDao()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun novoEmprego(): Long = db.empregoDao().inserir(EmpregoEntity(nome = "E"))

    private fun just(empregoId: Long, data: LocalDate, motivo: String = "Consulta") =
        JustificativaDiaEntity(empregoId = empregoId, data = data, motivo = motivo, criadoEm = t0)

    @Test
    fun `salvar no mesmo dia substitui o motivo e mantem uma unica linha`() = runBlocking<Unit> {
        val emp = novoEmprego()
        dao.salvar(just(emp, dia, "Consulta"))
        dao.salvar(just(emp, dia, "Greve do transporte"))

        assertThat(dao.listarTodas()).hasSize(1)
        assertThat(dao.buscar(emp, dia)!!.motivo).isEqualTo("Greve do transporte")
    }

    @Test
    fun `excluir remove so o dia do emprego pedido`() = runBlocking<Unit> {
        val emp = novoEmprego()
        val outro = novoEmprego()
        dao.salvar(just(emp, dia))
        dao.salvar(just(outro, dia))

        dao.excluir(emp, dia)

        assertThat(dao.buscar(emp, dia)).isNull()
        assertThat(dao.buscar(outro, dia)).isNotNull()
    }

    @Test
    fun `listarPorPeriodo respeita limites inclusivos e o emprego`() = runBlocking<Unit> {
        val emp = novoEmprego()
        val outro = novoEmprego()
        listOf(1, 5, 10, 11).forEach { dao.salvar(just(emp, LocalDate.of(2026, 10, it))) }
        dao.salvar(just(outro, LocalDate.of(2026, 10, 5)))

        val lista = dao.listarPorPeriodo(emp, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 10))

        assertThat(lista.map { it.data.dayOfMonth }).containsExactly(5, 10).inOrder()
        assertThat(lista.all { it.empregoId == emp }).isTrue()
    }

    @Test
    fun `apagar o emprego remove as justificativas em cascata`() = runBlocking<Unit> {
        val emp = novoEmprego()
        dao.salvar(just(emp, dia))
        db.openHelper.writableDatabase.execSQL("DELETE FROM empregos WHERE id = $emp")
        assertThat(dao.listarTodas()).isEmpty()
    }
}
