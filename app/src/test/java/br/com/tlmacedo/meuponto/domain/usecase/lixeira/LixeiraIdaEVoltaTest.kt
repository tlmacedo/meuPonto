package br.com.tlmacedo.meuponto.domain.usecase.lixeira

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoComprovanteEntity
import br.com.tlmacedo.meuponto.data.repository.PontoRepositoryImpl
import br.com.tlmacedo.meuponto.domain.model.AcaoAuditoria
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoPermanenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RestaurarPontoUseCase
import br.com.tlmacedo.meuponto.util.foto.ImageTrashManager
import com.google.gson.Gson
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** C-68: excluir manda para a Lixeira; banco e arquivos reais, ida e volta. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LixeiraIdaEVoltaTest {

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: MeuPontoDatabase
    private lateinit var repositorio: PontoRepositoryImpl
    private lateinit var excluir: ExcluirPontoUseCase
    private lateinit var restaurar: RestaurarPontoUseCase
    private lateinit var apagarDeVez: ExcluirPontoPermanenteUseCase
    private lateinit var limpar: LimparPontosExpiradosDaLixeiraUseCase
    private val auditoria = mockk<br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository>(relaxed = true)
    private val recalcular = mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.RecalcularPontosDiaUseCase>(relaxed = true)

    private val oito = LocalDateTime.of(2026, 12, 10, 8, 0)
    private var emprego = 0L
    private var vivo = 0L
    private var alvo = 0L
    private val caminho = "emprego_1/2026/12/alvo.jpg"
    private val arquivo get() = File(contexto.filesDir, "comprovantes/$caminho")

    @Before
    fun montar() = runTest {
        db = Room.inMemoryDatabaseBuilder(contexto, MeuPontoDatabase::class.java)
            .allowMainThreadQueries().build()
        repositorio = PontoRepositoryImpl(db.pontoDao(), mockk(relaxed = true))
        val fotos = ImageTrashManager(contexto)
        excluir = ExcluirPontoUseCase(repositorio, auditoria, fotos, Gson(), recalcular)
        restaurar = RestaurarPontoUseCase(repositorio, mockk(relaxed = true), fotos, Gson(), recalcular)
        apagarDeVez = ExcluirPontoPermanenteUseCase(repositorio, mockk(relaxed = true), fotos, Gson())
        limpar = LimparPontosExpiradosDaLixeiraUseCase(repositorio, apagarDeVez)

        emprego = db.empregoDao().inserir(EmpregoEntity(nome = "E"))
        vivo = repositorio.inserir(ponto(oito, "1", null))
        alvo = repositorio.inserir(ponto(oito.plusHours(4), "2", caminho))
        arquivo.parentFile!!.mkdirs()
        arquivo.writeText("comprovante")
        db.fotoComprovanteDao().inserir(foto(alvo))
    }

    @After
    fun fechar() {
        db.close()
        File(contexto.filesDir, "comprovantes").deleteRecursively()
        File(contexto.filesDir, ".trash").deleteRecursively()
    }

    private fun ponto(dataHora: LocalDateTime, nsr: String, foto: String?) = Ponto(
        empregoId = emprego, dataHora = dataHora, horaConsiderada = dataHora.toLocalTime(),
        nsr = nsr, fotoComprovantePath = foto
    )

    private fun foto(pontoId: Long) = FotoComprovanteEntity(
        pontoId = pontoId, empregoId = emprego, data = oito.toLocalDate(),
        diaSemana = oito.dayOfWeek, hora = oito.toLocalTime().plusHours(4), indicePontoDia = 2,
        versaoJornada = 1, tipoJornadaDia = TipoJornadaDia.NORMAL, horasTrabalhadasDiaMinutos = 0,
        saldoDiaMinutos = 0, saldoBancoHorasMinutos = 0, fotoPath = caminho,
        fotoTimestamp = Instant.now(), fotoOrigem = FotoOrigem.GALERIA, fotoTamanhoBytes = 11,
        fotoHashSha256 = "hash"
    )

    private suspend fun mandarParaLixeira() {
        val resultado = excluir(ExcluirPontoUseCase.Parametros(alvo, "engano"))
        assertTrue(resultado.toString(), resultado is ExcluirPontoUseCase.Resultado.Sucesso)
    }

    @Test
    fun `excluir guarda o ponto, move a foto e recalcula o dia`() = runTest {
        mandarParaLixeira()

        assertEquals(listOf(alvo), repositorio.listarDeletados().map { it.id })
        assertFalse(arquivo.exists())
        coVerify { recalcular(empregoId = emprego, data = oito.toLocalDate()) }
    }

    /** C-151: o motivo informado é o que fica no registro de auditoria da exclusão. */
    @Test
    fun `excluir grava o motivo na auditoria`() = runTest {
        mandarParaLixeira()

        coVerify(exactly = 1) {
            auditoria.inserir(match {
                it.entidade == "pontos" && it.entidadeId == alvo && it.acao == AcaoAuditoria.DELETE && it.motivo == "engano"
            })
        }
    }

    @Test
    fun `nenhuma leitura devolve o ponto que esta na lixeira`() = runTest {
        mandarParaLixeira()
        val dao = db.pontoDao()
        val dia = oito.toLocalDate()
        val ids = listOf(
            dao.listarTodos().first(), dao.observarTodos().first(), dao.listarPorEmprego(emprego).first(),
            dao.observarPorEmprego(emprego).first(), dao.listarPorData(dia).first(),
            dao.buscarPorEmpregoEData(emprego, dia), dao.observarPorEmpregoEData(emprego, dia).first(),
            dao.listarPorPeriodo(dia, dia).first(), dao.listarPorEmpregoEPeriodo(emprego, dia, dia).first(),
            dao.buscarPorEmpregoEPeriodo(emprego, dia, dia),
            dao.observarPorEmpregoEPeriodo(emprego, dia, dia).first()
        ).map { lista -> lista.map { it.id } }

        assertEquals(List(ids.size) { listOf(vivo) }, ids)
        assertNull(dao.buscarPorId(alvo))
        assertNull(dao.observarPorId(alvo).first())
        assertEquals(1, dao.contarPorEmprego(emprego))
        assertFalse(dao.existeNsr("2", emprego))
        assertNull(dao.buscarPorNsr("2", emprego))
    }

    @Test
    fun `galeria e comprovante repetido ignoram a foto do ponto excluido`() = runTest {
        mandarParaLixeira()
        val dao = db.fotoComprovanteDao()
        val dia = oito.toLocalDate()

        assertTrue(dao.listarPorEmprego(emprego).first().isEmpty())
        assertTrue(dao.listarPorEmpregoEData(emprego, dia).first().isEmpty())
        assertTrue(dao.listarPorEmpregoEPeriodo(emprego, dia, dia).first().isEmpty())
        assertTrue(dao.buscarPorEmpregoEPeriodo(emprego, dia, dia).isEmpty())
        assertNull(dao.buscarPorHash("hash"))
    }

    @Test
    fun `restaurar devolve o ponto, o arquivo, o caminho e o hash`() = runTest {
        mandarParaLixeira()

        val resultado = restaurar(alvo)

        assertEquals(caminho, resultado.getOrThrow().fotoComprovantePath)
        assertEquals("comprovante", arquivo.readText())
        assertEquals(caminho, repositorio.buscarPorId(alvo)?.fotoComprovantePath)
        assertNotNull(db.fotoComprovanteDao().buscarPorHash("hash"))
    }

    @Test
    fun `limpeza apaga o que passou de 30 dias e mantem o resto`() = runTest {
        mandarParaLixeira()
        val agora = System.currentTimeMillis()

        assertEquals(0, limpar(agora + TimeUnit.DAYS.toMillis(29)))
        assertEquals(1, limpar(agora + TimeUnit.DAYS.toMillis(31)))

        assertTrue(repositorio.listarDeletados().isEmpty())
        assertTrue(File(contexto.filesDir, ".trash").walk().none { it.isFile })
    }

    private val naLixeira get() = File(contexto.filesDir, ".trash").walk().filter { it.isFile }.toList()

    @Test
    fun `a foto vai para a pasta da lixeira`() = runTest {
        mandarParaLixeira()

        assertEquals(1, naLixeira.size)
    }

    @Test
    fun `se a foto nao consegue voltar, o ponto continua na lixeira`() = runTest {
        mandarParaLixeira()
        // Uma pasta não vazia no lugar do arquivo faz a volta falhar.
        File(arquivo, "ocupado").apply { parentFile!!.mkdirs() }.writeText("x")

        assertTrue(restaurar(alvo).isFailure)

        assertEquals(listOf(alvo), repositorio.listarDeletados().map { it.id })
        assertEquals(1, naLixeira.size)
    }

    @Test
    fun `restaurar ignora foto antiga de outro caminho do mesmo ponto`() = runTest {
        mandarParaLixeira()
        val antiga = File(contexto.filesDir, ".trash/comprovantes/9999999999999_##_${alvo}_##_emprego_1__antiga.jpg")
        antiga.writeText("velha")

        restaurar(alvo).getOrThrow()

        assertEquals("comprovante", arquivo.readText())
    }

    @Test
    fun `apagar de vez nao toca em ponto ativo`() = runTest {
        assertTrue(apagarDeVez(alvo).isFailure)

        assertNotNull(repositorio.buscarPorId(alvo))
        assertTrue(arquivo.exists())
    }

    @Test
    fun `a sincronizacao de fotos nao leva as da lixeira`() = runTest {
        mandarParaLixeira()

        assertTrue(db.fotoComprovanteDao().buscarTodasPorEmprego(emprego).isEmpty())
    }

    @Test
    fun `lixeira ilegivel nao restaura o ponto sem a foto`() = runTest {
        mandarParaLixeira()
        // Um arquivo no lugar da pasta faz a listagem falhar.
        val pasta = File(contexto.filesDir, ".trash")
        pasta.deleteRecursively()
        pasta.writeText("x")

        assertTrue(restaurar(alvo).isFailure)

        assertEquals(listOf(alvo), repositorio.listarDeletados().map { it.id })
        pasta.delete()
    }

    @Test
    fun `se o banco falha ao restaurar, a foto volta para a lixeira`() = runTest {
        mandarParaLixeira()
        val comFalha = object : br.com.tlmacedo.meuponto.domain.repository.PontoRepository by repositorio {
            override suspend fun atualizar(ponto: Ponto) = error("banco")
        }
        val useCase = RestaurarPontoUseCase(
            comFalha, mockk(relaxed = true), ImageTrashManager(contexto), Gson(), recalcular
        )

        assertTrue(useCase(alvo).isFailure)

        assertFalse(arquivo.exists())
        assertEquals(1, naLixeira.size)
    }

    @Test
    fun `falha na auditoria nao transforma a restauracao feita em erro`() = runTest {
        mandarParaLixeira()
        val auditoria = mockk<br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository>()
        io.mockk.coEvery { auditoria.inserir(any()) } throws IllegalStateException("auditoria")
        val useCase = RestaurarPontoUseCase(
            repositorio, auditoria, ImageTrashManager(contexto), Gson(), recalcular
        )

        assertTrue(useCase(alvo).isSuccess)
        assertTrue(arquivo.exists())
    }
}
