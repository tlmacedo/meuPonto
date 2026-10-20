package br.com.tlmacedo.meuponto.data.local.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.AusenciaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.mapper.toDomain
import br.com.tlmacedo.meuponto.data.repository.AusenciaRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.DocumentoFeriasRepositoryImpl
import br.com.tlmacedo.meuponto.domain.model.ferias.DocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDocumentoFerias
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.flow.first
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
class DocumentoFeriasDaoTest {

    private lateinit var db: MeuPontoDatabase
    private lateinit var repo: DocumentoFeriasRepositoryImpl
    private val t0 = LocalDateTime.of(2026, 10, 18, 9, 0, 0)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), MeuPontoDatabase::class.java
        ).allowMainThreadQueries().build()
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=ON")
        repo = DocumentoFeriasRepositoryImpl(db.documentoFeriasDao())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun novaFerias(): Long {
        val empregoId = db.empregoDao().inserir(EmpregoEntity(nome = "E"))
        return novaAusencia(empregoId, 1)
    }

    private suspend fun novaAusencia(empregoId: Long, dia: Int, tipo: TipoAusencia = TipoAusencia.Ferias): Long =
        db.ausenciaDao().inserir(
            AusenciaEntity(
                empregoId = empregoId, tipo = tipo,
                dataInicio = LocalDate.of(2026, 7, dia), dataFim = LocalDate.of(2026, 7, dia + 1)
            )
        )

    private fun doc(ausenciaId: Long, arquivo: String, criadoEm: LocalDateTime = t0, tipo: TipoDocumentoFerias = TipoDocumentoFerias.OUTRO) =
        DocumentoFerias(
            ausenciaId = ausenciaId, tipo = tipo, nome = null, arquivoPath = arquivo,
            mimeType = "application/pdf", tamanhoBytes = 10, hash = null, criadoEm = criadoEm
        )

    @Test
    fun `ordena por criadoEm e id decrescentes`() = runBlocking<Unit> {
        val a = novaFerias()
        val i1 = repo.inserir(doc(a, "antigo.pdf", t0))
        val i2 = repo.inserir(doc(a, "empate1.pdf", t0.plusDays(1)))
        val i3 = repo.inserir(doc(a, "empate2.pdf", t0.plusDays(1)))
        // Maior id, porém o criadoEm mais antigo: prova que a ordem é por criadoEm e não só por id.
        val i4 = repo.inserir(doc(a, "velho.pdf", t0.minusDays(1)))

        val esperado = listOf(i3, i2, i1, i4)
        assertThat(repo.observarPorAusencia(a).first().map { it.id }).containsExactlyElementsIn(esperado).inOrder()
        assertThat(repo.listarPorAusencia(a).map { it.id }).containsExactlyElementsIn(esperado).inOrder()
    }

    @Test
    fun `contagem por ausencia traz zero e aceita lista vazia`() = runBlocking<Unit> {
        val emp = db.empregoDao().inserir(EmpregoEntity(nome = "E"))
        val a = novaAusencia(emp, 1)
        val b = novaAusencia(emp, 5)
        val c = novaAusencia(emp, 9)
        repo.inserir(doc(a, "1.pdf")); repo.inserir(doc(a, "2.pdf")); repo.inserir(doc(b, "3.pdf"))

        assertThat(repo.observarContagemPorAusencia(listOf(a, b, c)).first())
            .containsExactly(a, 2, b, 1, c, 0)
        assertThat(repo.observarContagemPorAusencia(emptyList()).first()).isEmpty()
    }

    @Test
    fun `excluir remove e buscarPorId devolve nulo`() = runBlocking<Unit> {
        val a = novaFerias()
        val id = repo.inserir(doc(a, "x.pdf"))
        repo.excluir(id)
        assertThat(repo.buscarPorId(id)).isNull()
    }

    @Test
    fun `inserir e buscarPorId fazem ida e volta com tipo como string`() = runBlocking<Unit> {
        val a = novaFerias()
        val id = repo.inserir(doc(a, "x.pdf", tipo = TipoDocumentoFerias.RECIBO_FERIAS).copy(nome = "Recibo", hash = "h"))
        val lido = repo.buscarPorId(id)!!
        assertThat(lido.tipo).isEqualTo(TipoDocumentoFerias.RECIBO_FERIAS)
        assertThat(lido.nome).isEqualTo("Recibo")
        assertThat(lido.hash).isEqualTo("h")
        assertThat(lido.criadoEm).isEqualTo(t0)
        assertThat(db.documentoFeriasDao().listarTodos().single().tipo).isEqualTo("RECIBO_FERIAS")
    }

    @Test
    fun `listarTodos traz documentos de todas as ausencias`() = runBlocking<Unit> {
        val emp = db.empregoDao().inserir(EmpregoEntity(nome = "E"))
        val a = novaAusencia(emp, 1)
        val b = novaAusencia(emp, 5)
        repo.inserir(doc(a, "1.pdf")); repo.inserir(doc(b, "2.pdf"))
        assertThat(repo.listarTodos().map { it.arquivoPath }).containsExactly("1.pdf", "2.pdf")
    }

    // ---- Regressão: editar uma ausência existente não pode apagar os documentos (REPLACE + CASCADE) ----

    private suspend fun feriasComDoisDocumentos(): Pair<Long, AusenciaEntity> {
        val a = novaFerias()
        repo.inserir(doc(a, "1.pdf")); repo.inserir(doc(a, "2.pdf"))
        return a to db.ausenciaDao().buscarPorId(a)!!
    }

    @Test
    fun `editar pelo repositorio (Update) mantem os documentos`() = runBlocking<Unit> {
        val (a, entidade) = feriasComDoisDocumentos()
        val ausenciaRepo = AusenciaRepositoryImpl(db.ausenciaDao(), mockk(relaxed = true))
        val domain = entidade.toDomain().copy(observacao = "editada")
        ausenciaRepo.atualizar(domain)
        assertThat(db.ausenciaDao().buscarPorId(a)!!.observacao).isEqualTo("editada")
        assertThat(repo.listarPorAusencia(a)).hasSize(2)
    }

    @Test
    fun `inserir com id existente no DAO mantem os documentos`() = runBlocking<Unit> {
        val (a, entidade) = feriasComDoisDocumentos()
        db.ausenciaDao().inserir(entidade.copy(observacao = "regravada"))
        assertThat(db.ausenciaDao().buscarPorId(a)!!.observacao).isEqualTo("regravada")
        assertThat(repo.listarPorAusencia(a)).hasSize(2)
    }

    @Test
    fun `inserirTodas com id existente mantem os documentos`() = runBlocking<Unit> {
        val (a, entidade) = feriasComDoisDocumentos()
        db.ausenciaDao().inserirTodas(listOf(entidade.copy(observacao = "regravada")))
        assertThat(repo.listarPorAusencia(a)).hasSize(2)
    }

    @Test
    fun `excluir a ausencia remove os documentos em cascata`() = runBlocking<Unit> {
        val (a, entidade) = feriasComDoisDocumentos()
        db.ausenciaDao().excluir(entidade)
        assertThat(repo.listarPorAusencia(a)).isEmpty()
    }
}
