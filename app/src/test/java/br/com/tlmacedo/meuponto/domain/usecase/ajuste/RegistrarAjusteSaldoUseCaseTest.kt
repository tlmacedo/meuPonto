package br.com.tlmacedo.meuponto.domain.usecase.ajuste

import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class RegistrarAjusteSaldoUseCaseTest {

    private lateinit var ajusteSaldoRepository: AjusteSaldoRepository
    private lateinit var useCase: RegistrarAjusteSaldoUseCase

    private val hoje = LocalDate.now()
    private val justificativaValida = "Justificativa com pelo menos dez caracteres"

    @Before
    fun setup() {
        ajusteSaldoRepository = mockk(relaxed = true)
        useCase = RegistrarAjusteSaldoUseCase(ajusteSaldoRepository)
        coEvery { ajusteSaldoRepository.inserir(any()) } returns 1L
    }

    private fun parametros(
        minutos: Int = 60,
        justificativa: String = justificativaValida,
        data: LocalDate = hoje
    ) = RegistrarAjusteSaldoUseCase.ParametrosAjuste(
        empregoId = 1L,
        data = data,
        minutos = minutos,
        justificativa = justificativa
    )

    @Test
    fun `deve retornar Sucesso para parametros validos`() = runTest {
        val resultado = useCase(parametros())
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso)
    }

    @Test
    fun `deve retornar Erro quando minutos e zero`() = runTest {
        val resultado = useCase(parametros(minutos = 0))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro)
        assertEquals(TextoAjuste.VALOR_ZERO.texto(), (resultado as RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro).texto)
    }

    @Test
    fun `deve aceitar ajuste negativo valido`() = runTest {
        val resultado = useCase(parametros(minutos = -60))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso)
    }

    @Test
    fun `deve retornar Erro quando justificativa e em branco`() = runTest {
        val resultado = useCase(parametros(justificativa = ""))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro)
        assertEquals(TextoAjuste.JUSTIFICATIVA_OBRIGATORIA.texto(), (resultado as RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro).texto)
    }

    @Test
    fun `deve retornar Erro quando justificativa e muito curta`() = runTest {
        val resultado = useCase(parametros(justificativa = "Curta"))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro)
        assertEquals(TextoAjuste.JUSTIFICATIVA_CURTA.texto(10), (resultado as RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro).texto)
    }

    @Test
    fun `deve retornar Erro quando justificativa excede 500 caracteres`() = runTest {
        val justificativaLonga = "A".repeat(501)
        val resultado = useCase(parametros(justificativa = justificativaLonga))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro)
        assertEquals(TextoAjuste.JUSTIFICATIVA_LONGA.texto(500), (resultado as RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro).texto)
    }

    @Test
    fun `deve aceitar justificativa com exatamente 10 caracteres`() = runTest {
        val resultado = useCase(parametros(justificativa = "1234567890"))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso)
    }

    @Test
    fun `deve retornar Erro para data futura`() = runTest {
        val resultado = useCase(parametros(data = hoje.plusDays(1)))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro)
        assertEquals(TextoAjuste.DATA_FUTURA.texto(), (resultado as RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro).texto)
    }

    @Test
    fun `deve aceitar ajuste para hoje`() = runTest {
        val resultado = useCase(parametros(data = hoje))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso)
    }

    @Test
    fun `deve retornar Erro quando ajuste excede 4 horas`() = runTest {
        val resultado = useCase(parametros(minutos = 241))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro)
        assertEquals(TextoAjuste.VALOR_ACIMA_DO_LIMITE.texto(4), (resultado as RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro).texto)
    }

    @Test
    fun `deve aceitar ajuste de exatamente 240 minutos`() = runTest {
        val resultado = useCase(parametros(minutos = 240))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso)
    }

    @Test
    fun `deve retornar Erro quando ajuste negativo excede 4 horas`() = runTest {
        val resultado = useCase(parametros(minutos = -241))
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro)
    }

    @Test
    fun `deve usar versao simplificada com os mesmos parametros`() = runTest {
        val resultado = useCase(1L, hoje, 60, justificativaValida)
        assertTrue(resultado is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso)
    }
}
