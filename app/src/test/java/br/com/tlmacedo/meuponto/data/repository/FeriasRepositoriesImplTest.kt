package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoFeriasDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PeriodoAquisitivoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoFeriasEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.PeriodoAquisitivoEntity
import br.com.tlmacedo.meuponto.data.mapper.toEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.auditoria.TextoAuditoria
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FeriasRepositoriesImplTest {

    private fun ciclo(id: Long?) = CicloFerias(
        id = id, empregoId = 1, numero = 1,
        inicioAquisitivo = LocalDate.of(2024, 1, 1),
        fimAquisitivo = LocalDate.of(2024, 12, 31),
        fimConcessivo = LocalDate.of(2025, 12, 31)
    )

    @Test
    fun `salvar insere quando id e nulo e devolve com id`() = runTest {
        val dao = mockk<PeriodoAquisitivoDao>()
        val enviada = slot<PeriodoAquisitivoEntity>()
        coEvery { dao.inserir(capture(enviada)) } returns 42L
        val resultado = PeriodoAquisitivoRepositoryImpl(dao).salvar(ciclo(null))

        assertThat(resultado.id).isEqualTo(42L)
        assertThat(enviada.captured.id).isEqualTo(0L)
        assertThat(enviada.captured.empregoId).isEqualTo(1L)
        assertThat(enviada.captured.dataInicio).isEqualTo(LocalDate.of(2024, 1, 1))
        assertThat(enviada.captured.dataFimConcessivo).isEqualTo(LocalDate.of(2025, 12, 31))
        coVerify(exactly = 1) { dao.inserir(any()) }
        coVerify(exactly = 0) { dao.atualizar(any()) }
    }

    @Test
    fun `salvar atualiza quando id existe`() = runTest {
        val dao = mockk<PeriodoAquisitivoDao>()
        coEvery { dao.buscarPorId(7L) } returns ciclo(7).toEntity()
        coEvery { dao.atualizar(any<PeriodoAquisitivoEntity>()) } returns Unit
        val resultado = PeriodoAquisitivoRepositoryImpl(dao).salvar(ciclo(7))

        assertThat(resultado.id).isEqualTo(7L)
        coVerify(exactly = 1) { dao.atualizar(match { it.id == 7L }) }
        coVerify(exactly = 0) { dao.inserir(any()) }
    }

    @Test
    fun `salvar atualizando preserva valores da fase 2, ativo e criadoEm`() = runTest {
        val criadoEm = LocalDateTime.of(2026, 1, 2, 3, 4, 5)
        val atual = ciclo(7).toEntity().copy(
            baseRemuneracao = 5000.0,
            feriasValorBrutoRecebido = 3500.0,
            abonoValorBrutoRecebido = 1200.0,
            ativo = true,
            criadoEm = criadoEm
        )
        val dao = mockk<PeriodoAquisitivoDao>()
        val enviada = slot<PeriodoAquisitivoEntity>()
        coEvery { dao.buscarPorId(7L) } returns atual
        coEvery { dao.atualizar(capture(enviada)) } returns Unit

        PeriodoAquisitivoRepositoryImpl(dao).salvar(ciclo(7).copy(diasVendidos = 10))

        with(enviada.captured) {
            assertThat(diasVendidos).isEqualTo(10)
            assertThat(baseRemuneracao).isEqualTo(5000.0)
            assertThat(feriasValorBrutoRecebido).isEqualTo(3500.0)
            assertThat(abonoValorBrutoRecebido).isEqualTo(1200.0)
            assertThat(ativo).isTrue()
            assertThat(this.criadoEm).isEqualTo(criadoEm)
        }
    }

    @Test
    fun `salvar com id inexistente lanca erro e nao grava`() = runTest {
        val dao = mockk<PeriodoAquisitivoDao>()
        coEvery { dao.buscarPorId(99L) } returns null

        val falha = assertThrows(FalhaDominio::class.java) {
            kotlinx.coroutines.runBlocking { PeriodoAquisitivoRepositoryImpl(dao).salvar(ciclo(99)) }
        }
        // A frase em português é conferida no TextosAuditoriaFidelidadeTest; aqui, a chave e o id.
        assertThat(falha.texto).isEqualTo(TextoAuditoria.CICLO_FERIAS_INEXISTENTE_AO_ATUALIZAR.texto(99L))
        coVerify(exactly = 0) { dao.atualizar(any()) }
        coVerify(exactly = 0) { dao.inserir(any()) }
    }

    @Test
    fun `listar mapeia ativos com numero zero`() = runTest {
        val dao = mockk<PeriodoAquisitivoDao>()
        coEvery { dao.buscarAtivosPorEmprego(1L) } returns listOf(ciclo(3).toEntity(), ciclo(4).toEntity())

        val lista = PeriodoAquisitivoRepositoryImpl(dao).listar(1L)

        assertThat(lista.map { it.id }).containsExactly(3L, 4L).inOrder()
        assertThat(lista.map { it.numero }).containsExactly(0, 0)
        coVerify(exactly = 1) { dao.buscarAtivosPorEmprego(1L) }
    }

    @Test
    fun `observar mapeia o fluxo de ativos`() = runTest {
        val dao = mockk<PeriodoAquisitivoDao>()
        every { dao.observarAtivosPorEmprego(1L) } returns flowOf(listOf(ciclo(3).toEntity()))

        val lista = PeriodoAquisitivoRepositoryImpl(dao).observar(1L).first()

        assertThat(lista.map { it.id }).containsExactly(3L)
        assertThat(lista.single().numero).isEqualTo(0)
    }

    @Test
    fun `obter devolve o padrao quando nao ha linha`() = runTest {
        val dao = mockk<ConfiguracaoFeriasDao>()
        coEvery { dao.buscar(3L) } returns null
        assertThat(ConfiguracaoFeriasRepositoryImpl(dao).obter(3L)).isEqualTo(ConfiguracaoFerias(3L))
    }

    @Test
    fun `configuracao salvar envia ao dao a entidade mapeada`() = runTest {
        val dao = mockk<ConfiguracaoFeriasDao>()
        val enviada = slot<ConfiguracaoFeriasEntity>()
        coEvery { dao.salvar(capture(enviada)) } returns Unit
        val config = ConfiguracaoFerias(2, LocalDate.of(2025, 3, 15), avisoPagamento = true, antecedenciaConcessivoDias = 45)

        ConfiguracaoFeriasRepositoryImpl(dao).salvar(config)

        assertThat(enviada.captured).isEqualTo(config.toEntity())
    }
}
