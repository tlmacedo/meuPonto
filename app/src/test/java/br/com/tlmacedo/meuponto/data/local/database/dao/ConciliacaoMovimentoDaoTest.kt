package br.com.tlmacedo.meuponto.data.local.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ExtratoOficialEventoEntity
import br.com.tlmacedo.meuponto.domain.model.ChaveConciliacao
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
class ConciliacaoMovimentoDaoTest {

    private lateinit var db: MeuPontoDatabase
    private lateinit var dao: ConciliacaoMovimentoDao
    private lateinit var extrato: ExtratoOficialEventoDao
    private val t0 = LocalDateTime.of(2026, 10, 18, 9, 0, 0)
    private val dia = LocalDate.of(2026, 10, 5)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), MeuPontoDatabase::class.java
        ).allowMainThreadQueries().build()
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=ON")
        dao = db.conciliacaoMovimentoDao()
        extrato = db.extratoOficialEventoDao()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun novoEmprego(): Long = db.empregoDao().inserir(EmpregoEntity(nome = "E"))

    private fun mov(
        emp: Long, chave: String, data: LocalDate = dia, categoria: String = "DIURNA", minutos: Int = 30
    ) = ConciliacaoMovimentoEntity(
        empregoId = emp, dataReferencia = data, categoria = categoria, tipo = "PAGO", minutos = minutos,
        chaveIdempotencia = chave, extratoEventoId = null, competencia = null, justificativa = "x",
        ajusteSaldoId = null, criadoEm = t0, revertidoEm = null
    )

    private fun evento(emp: Long, data: LocalDate = dia) = ExtratoOficialEventoEntity(
        empregoId = emp, data = data, codigoEvento = "001", descricao = "HE", minutosCredito = 30,
        minutosDebito = 0, saldoOficialMin = null, statusOficial = "OK", criadoEm = t0
    )

    @Test
    fun `mesma chave de idempotencia e ignorada e devolve -1`() = runBlocking<Unit> {
        val emp = novoEmprego()
        val primeiro = dao.inserir(mov(emp, "k1"))
        val segundo = dao.inserir(mov(emp, "k1", minutos = 99))

        assertThat(primeiro).isGreaterThan(0L)
        assertThat(segundo).isEqualTo(-1L)
        assertThat(dao.listarPorData(emp, dia)).hasSize(1)
        assertThat(dao.listarPorData(emp, dia).single().minutos).isEqualTo(30)
    }

    @Test
    fun `listarPorPeriodo respeita limites inclusivos e o emprego`() = runBlocking<Unit> {
        val emp = novoEmprego()
        val outro = novoEmprego()
        listOf(1, 5, 10, 11).forEach { dao.inserir(mov(emp, "a$it", LocalDate.of(2026, 10, it))) }
        dao.inserir(mov(outro, "b", LocalDate.of(2026, 10, 5)))

        val lista = dao.listarPorPeriodo(emp, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 10))

        assertThat(lista.map { it.dataReferencia.dayOfMonth }).containsExactly(5, 10).inOrder()
    }

    @Test
    fun `carimbar liberando a chave renomeia com o sufixo e mantem a linha`() = runBlocking<Unit> {
        val emp = novoEmprego()
        val id = dao.inserir(mov(emp, "k"))

        dao.carimbarRevertidoLiberandoChave(id, t0.plusHours(1))

        val linha = dao.buscarPorId(id)!!
        assertThat(linha.revertidoEm).isEqualTo(t0.plusHours(1))
        assertThat(linha.chaveIdempotencia).isEqualTo(ChaveConciliacao.revertida("k", id))
        // A chave original ficou livre para uma nova aplicação.
        assertThat(dao.inserir(mov(emp, "k"))).isGreaterThan(0L)
    }

    @Test
    fun `extrato insere em lote e lista por dia e periodo`() = runBlocking<Unit> {
        val emp = novoEmprego()
        val ids = extrato.inserirTodos(listOf(evento(emp), evento(emp), evento(emp, dia.plusDays(3))))

        assertThat(ids).hasSize(3)
        assertThat(extrato.listarPorData(emp, dia)).hasSize(2)
        assertThat(extrato.listarPorPeriodo(emp, dia, dia.plusDays(3))).hasSize(3)
    }

    @Test
    fun `apagar o emprego remove movimentos e extrato em cascata`() = runBlocking<Unit> {
        val emp = novoEmprego()
        dao.inserir(mov(emp, "a"))
        extrato.inserirTodos(listOf(evento(emp)))
        db.openHelper.writableDatabase.execSQL("DELETE FROM empregos WHERE id = $emp")
        assertThat(dao.listarPorData(emp, dia)).isEmpty()
        assertThat(extrato.listarPorData(emp, dia)).isEmpty()
    }
}
