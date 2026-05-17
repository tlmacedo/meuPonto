package br.com.tlmacedo.meuponto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EmpregoTest {

    @Test
    fun `isVisivel deve ser true quando ativo e nao arquivado`() {
        val emprego = criarEmprego(ativo = true, arquivado = false)
        assertTrue(emprego.isVisivel)
    }

    @Test
    fun `isVisivel deve ser false quando inativo`() {
        val emprego = criarEmprego(ativo = false, arquivado = false)
        assertFalse(emprego.isVisivel)
    }

    @Test
    fun `isVisivel deve ser false quando arquivado`() {
        val emprego = criarEmprego(ativo = true, arquivado = true)
        assertFalse(emprego.isVisivel)
    }

    @Test
    fun `podeRegistrarPonto deve ser true apenas quando ativo e nao arquivado`() {
        assertTrue(criarEmprego(ativo = true, arquivado = false).podeRegistrarPonto)
        assertFalse(criarEmprego(ativo = false, arquivado = false).podeRegistrarPonto)
        assertFalse(criarEmprego(ativo = true, arquivado = true).podeRegistrarPonto)
        assertFalse(criarEmprego(ativo = false, arquivado = true).podeRegistrarPonto)
    }

    @Test
    fun `encerrado deve ser true quando dataTerminoTrabalho estiver preenchida`() {
        val emprego = criarEmprego().copy(dataTerminoTrabalho = LocalDate.of(2024, 12, 31))
        assertTrue(emprego.encerrado)
    }

    @Test
    fun `encerrado deve ser false quando dataTerminoTrabalho for nula`() {
        val emprego = criarEmprego().copy(dataTerminoTrabalho = null)
        assertFalse(emprego.encerrado)
    }

    @Test
    fun `nomeExibicao deve retornar apelido quando disponivel`() {
        val emprego = criarEmprego(nome = "Empresa S.A.").copy(apelido = "Empresa")
        assertEquals("Empresa", emprego.nomeExibicao)
    }

    @Test
    fun `nomeExibicao deve retornar nome quando apelido for nulo`() {
        val emprego = criarEmprego(nome = "Empresa S.A.").copy(apelido = null)
        assertEquals("Empresa S.A.", emprego.nomeExibicao)
    }

    @Test
    fun `nomeExibicao deve retornar nome quando apelido for vazio`() {
        val emprego = criarEmprego(nome = "Empresa S.A.").copy(apelido = "")
        assertEquals("Empresa S.A.", emprego.nomeExibicao)
    }

    @Test
    fun `nomeExibicao deve retornar nome quando apelido for apenas espacos`() {
        val emprego = criarEmprego(nome = "Empresa S.A.").copy(apelido = "   ")
        assertEquals("Empresa S.A.", emprego.nomeExibicao)
    }

    private fun criarEmprego(
        id: Long = 1L,
        nome: String = "Empresa Teste",
        ativo: Boolean = true,
        arquivado: Boolean = false
    ): Emprego = Emprego(
        id = id,
        nome = nome,
        ativo = ativo,
        arquivado = arquivado
    )
}
