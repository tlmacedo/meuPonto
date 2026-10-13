package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoFeriasDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PeriodoAquisitivoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.PeriodoAquisitivoEntity
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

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
        coEvery { dao.inserir(any()) } returns 42L
        val resultado = PeriodoAquisitivoRepositoryImpl(dao).salvar(ciclo(null))

        assertThat(resultado.id).isEqualTo(42L)
        coVerify(exactly = 1) { dao.inserir(any()) }
        coVerify(exactly = 0) { dao.atualizar(any()) }
    }

    @Test
    fun `salvar atualiza quando id existe`() = runTest {
        val dao = mockk<PeriodoAquisitivoDao>()
        coEvery { dao.atualizar(any<PeriodoAquisitivoEntity>()) } returns Unit
        val resultado = PeriodoAquisitivoRepositoryImpl(dao).salvar(ciclo(7))

        assertThat(resultado.id).isEqualTo(7L)
        coVerify(exactly = 1) { dao.atualizar(match { it.id == 7L }) }
        coVerify(exactly = 0) { dao.inserir(any()) }
    }

    @Test
    fun `obter devolve o padrao quando nao ha linha`() = runTest {
        val dao = mockk<ConfiguracaoFeriasDao>()
        coEvery { dao.buscar(3L) } returns null
        assertThat(ConfiguracaoFeriasRepositoryImpl(dao).obter(3L)).isEqualTo(ConfiguracaoFerias(3L))
    }
}
