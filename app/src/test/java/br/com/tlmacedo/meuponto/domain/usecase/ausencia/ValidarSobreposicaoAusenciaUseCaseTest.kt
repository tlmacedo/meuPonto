package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.core.texto.resolvedorDeTeste
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoSobreposicao
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarSobreposicaoAusenciaUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ValidarSobreposicaoAusenciaUseCaseTest {

    private lateinit var useCase: ValidarSobreposicaoAusenciaUseCase
    private val ausenciaRepository: AusenciaRepository = mockk()

    private val empregoId = 1L
    private val dataInicio = LocalDate.of(2024, 6, 10)
    private val dataFim = LocalDate.of(2024, 6, 14)

    @Before
    fun setup() {
        useCase = ValidarSobreposicaoAusenciaUseCase(ausenciaRepository)
    }

    @Test
    fun `deve retornar SemSobreposicao quando nao houver ausencias no periodo`() = runTest {
        coEvery {
            ausenciaRepository.existeSobreposicao(empregoId, dataInicio, dataFim, 0)
        } returns false

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertTrue(resultado is ResultadoValidacaoSobreposicao.SemSobreposicao)
    }

    @Test
    fun `deve retornar Sobreposicao com mensagem quando existir ausencia no periodo`() = runTest {
        val ausenciaExistente = Ausencia(
            id = 5L,
            empregoId = empregoId,
            tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 6, 12),
            dataFim = LocalDate.of(2024, 6, 20)
        )

        coEvery {
            ausenciaRepository.existeSobreposicao(empregoId, dataInicio, dataFim, 0)
        } returns true

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim)
        } returns listOf(ausenciaExistente)

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertTrue(resultado is ResultadoValidacaoSobreposicao.Sobreposicao)
        val texto = (resultado as ResultadoValidacaoSobreposicao.Sobreposicao).texto
        // O tipo vai como texto aninhado (rótulo no idioma do app), nunca como a descrição gravada.
        assertEquals(TextoAusencia.SOBREPOSICAO_COM_DETALHE.texto(TipoAusencia.Ferias.texto(), "12/06 - 20/06/2024"), texto)
        assertEquals("Já existe uma ausência (Férias) no período de 12/06 - 20/06/2024", resolvedorDeTeste().de(texto))
    }

    @Test
    fun `deve retornar Sobreposicao com mensagem generica quando nao houver detalhes`() = runTest {
        coEvery {
            ausenciaRepository.existeSobreposicao(empregoId, dataInicio, dataFim, 0)
        } returns true

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim)
        } returns emptyList()

        val resultado = useCase(empregoId, dataInicio, dataFim)

        assertTrue(resultado is ResultadoValidacaoSobreposicao.Sobreposicao)
        val texto = (resultado as ResultadoValidacaoSobreposicao.Sobreposicao).texto
        assertEquals(TextoAusencia.SOBREPOSICAO.texto(), texto)
        assertEquals("Já existe uma ausência registrada neste período", resolvedorDeTeste().de(texto))
    }

    @Test
    fun `deve excluir id da verificacao ao editar ausencia existente`() = runTest {
        val idEditar = 10L

        coEvery {
            ausenciaRepository.existeSobreposicao(empregoId, dataInicio, dataFim, idEditar)
        } returns false

        val resultado = useCase(empregoId, dataInicio, dataFim, excluirId = idEditar)

        assertTrue(resultado is ResultadoValidacaoSobreposicao.SemSobreposicao)
    }

    @Test
    fun `deve retornar Sobreposicao quando ausencia sobreposta nao for a que esta sendo editada`() = runTest {
        val idEditar = 10L
        val ausenciaOutra = Ausencia(
            id = 7L, // id diferente do que está sendo editado
            empregoId = empregoId,
            tipo = TipoAusencia.Atestado,
            dataInicio = LocalDate.of(2024, 6, 11),
            dataFim = LocalDate.of(2024, 6, 11)
        )

        coEvery {
            ausenciaRepository.existeSobreposicao(empregoId, dataInicio, dataFim, idEditar)
        } returns true

        coEvery {
            ausenciaRepository.buscarPorPeriodo(empregoId, dataInicio, dataFim)
        } returns listOf(ausenciaOutra)

        val resultado = useCase(empregoId, dataInicio, dataFim, excluirId = idEditar)

        assertTrue(resultado is ResultadoValidacaoSobreposicao.Sobreposicao)
    }
}
