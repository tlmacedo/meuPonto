package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.util.foto.DocumentoFeriasStorage
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ExcluirAusenciaUseCaseTest {

    private lateinit var useCase: ExcluirAusenciaUseCase
    private val ausenciaRepository: AusenciaRepository = mockk()
    private val documentoRepository: DocumentoFeriasRepository = mockk()
    private val documentoStorage: DocumentoFeriasStorage = mockk()

    @Before
    fun setup() {
        coEvery { documentoRepository.listarPorAusencia(any()) } returns emptyList()
        useCase = ExcluirAusenciaUseCase(ausenciaRepository, documentoRepository, documentoStorage)
    }

    @Test
    fun `deve retornar Sucesso quando ausencia for excluida com sucesso por id`() = runTest {
        coEvery { ausenciaRepository.excluirPorId(1L) } just runs

        val resultado = useCase(1L)

        assertTrue(resultado is ResultadoExcluirAusencia.Sucesso)
        coVerify(exactly = 1) { ausenciaRepository.excluirPorId(1L) }
    }

    @Test
    fun `deve retornar Erro quando id for invalido (zero)`() = runTest {
        val resultado = useCase(0L)

        assertTrue(resultado is ResultadoExcluirAusencia.Erro)
        coVerify(exactly = 0) { ausenciaRepository.excluirPorId(any()) }
    }

    @Test
    fun `deve retornar Erro quando id for negativo`() = runTest {
        val resultado = useCase(-5L)

        assertTrue(resultado is ResultadoExcluirAusencia.Erro)
        coVerify(exactly = 0) { ausenciaRepository.excluirPorId(any()) }
    }

    @Test
    fun `deve retornar Erro com mensagem quando repositorio lancar excecao`() = runTest {
        coEvery { ausenciaRepository.excluirPorId(1L) } throws RuntimeException("Erro de banco")

        val resultado = useCase(1L)

        assertTrue(resultado is ResultadoExcluirAusencia.Erro)
    }

    @Test
    fun `deve excluir por objeto Ausencia`() = runTest {
        val ausencia = Ausencia(
            id = 42L,
            empregoId = 1L,
            tipo = TipoAusencia.Atestado,
            dataInicio = LocalDate.of(2024, 5, 1),
            dataFim = LocalDate.of(2024, 5, 1)
        )

        coEvery { ausenciaRepository.excluirPorId(42L) } just runs

        val resultado = useCase(ausencia)

        assertTrue(resultado is ResultadoExcluirAusencia.Sucesso)
        coVerify(exactly = 1) { ausenciaRepository.excluirPorId(42L) }
    }

    @Test
    fun `deve retornar Erro ao excluir objeto ausencia com id invalido`() = runTest {
        val ausenciaSemId = Ausencia(
            id = 0L,
            empregoId = 1L,
            tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2024, 7, 1),
            dataFim = LocalDate.of(2024, 7, 30)
        )

        val resultado = useCase(ausenciaSemId)

        assertTrue(resultado is ResultadoExcluirAusencia.Erro)
        coVerify(exactly = 0) { ausenciaRepository.excluirPorId(any()) }
    }
}
