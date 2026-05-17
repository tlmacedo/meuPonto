package br.com.tlmacedo.meuponto.domain.usecase.ausencia

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoDayOff
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarDayOffUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ValidarDayOffUseCaseTest {

    private lateinit var useCase: ValidarDayOffUseCase
    private val ausenciaRepository: AusenciaRepository = mockk()

    @Before
    fun setup() {
        useCase = ValidarDayOffUseCase(ausenciaRepository)
    }

    @Test
    fun `deve retornar valido quando data estiver dentro da janela de 90 dias`() = runTest {
        val dataNascimento = LocalDate.of(1990, 3, 15)
        val dataDayOff = LocalDate.of(2024, 3, 20) // 5 dias após aniversário

        coEvery {
            ausenciaRepository.buscarPorPeriodo(
                empregoId = 1L,
                dataInicio = LocalDate.of(2024, 1, 1),
                dataFim = LocalDate.of(2024, 12, 31)
            )
        } returns emptyList()

        val resultado = useCase(
            empregoId = 1L,
            dataNascimento = dataNascimento,
            dataDayOff = dataDayOff
        )

        assertTrue(resultado is ResultadoValidacaoDayOff.Valido)
    }

    @Test
    fun `deve retornar invalido quando data for antes do aniversario`() = runTest {
        val dataNascimento = LocalDate.of(1990, 6, 10)
        val dataDayOff = LocalDate.of(2024, 5, 1) // antes do aniversário

        val resultado = useCase(
            empregoId = 1L,
            dataNascimento = dataNascimento,
            dataDayOff = dataDayOff
        )

        assertTrue(resultado is ResultadoValidacaoDayOff.Invalido)
        assertEquals(
            "O day off deve ser usado entre o aniversário e até 90 dias depois.",
            (resultado as ResultadoValidacaoDayOff.Invalido).mensagem
        )
    }

    @Test
    fun `deve retornar invalido quando data for apos 90 dias do aniversario`() = runTest {
        val dataNascimento = LocalDate.of(1990, 1, 1)
        val dataDayOff = LocalDate.of(2024, 5, 1) // muito depois de 90 dias após 01/01

        val resultado = useCase(
            empregoId = 1L,
            dataNascimento = dataNascimento,
            dataDayOff = dataDayOff
        )

        assertTrue(resultado is ResultadoValidacaoDayOff.Invalido)
    }

    @Test
    fun `deve retornar invalido quando ja houver day off no mesmo ano`() = runTest {
        val dataNascimento = LocalDate.of(1990, 3, 15)
        val dataDayOff = LocalDate.of(2024, 3, 20)

        val dayOffExistente = Ausencia(
            id = 1,
            empregoId = 1L,
            tipo = TipoAusencia.DayOff,
            dataInicio = LocalDate.of(2024, 3, 16),
            dataFim = LocalDate.of(2024, 3, 16),
            ativo = true
        )

        coEvery {
            ausenciaRepository.buscarPorPeriodo(
                empregoId = 1L,
                dataInicio = LocalDate.of(2024, 1, 1),
                dataFim = LocalDate.of(2024, 12, 31)
            )
        } returns listOf(dayOffExistente)

        val resultado = useCase(
            empregoId = 1L,
            dataNascimento = dataNascimento,
            dataDayOff = dataDayOff
        )

        assertTrue(resultado is ResultadoValidacaoDayOff.Invalido)
        assertEquals(
            "Já existe um day off registrado neste ano.",
            (resultado as ResultadoValidacaoDayOff.Invalido).mensagem
        )
    }

    @Test
    fun `deve retornar valido quando day off existente no ano estiver inativo`() = runTest {
        val dataNascimento = LocalDate.of(1990, 3, 15)
        val dataDayOff = LocalDate.of(2024, 3, 20)

        val dayOffInativo = Ausencia(
            id = 1,
            empregoId = 1L,
            tipo = TipoAusencia.DayOff,
            dataInicio = LocalDate.of(2024, 3, 16),
            dataFim = LocalDate.of(2024, 3, 16),
            ativo = false // inativo
        )

        coEvery {
            ausenciaRepository.buscarPorPeriodo(
                empregoId = 1L,
                dataInicio = LocalDate.of(2024, 1, 1),
                dataFim = LocalDate.of(2024, 12, 31)
            )
        } returns listOf(dayOffInativo)

        val resultado = useCase(
            empregoId = 1L,
            dataNascimento = dataNascimento,
            dataDayOff = dataDayOff
        )

        assertTrue(resultado is ResultadoValidacaoDayOff.Valido)
    }

    @Test
    fun `deve aceitar day off exatamente no dia do aniversario`() = runTest {
        val dataNascimento = LocalDate.of(1990, 7, 20)
        val dataDayOff = LocalDate.of(2024, 7, 20) // exatamente no aniversário

        coEvery {
            ausenciaRepository.buscarPorPeriodo(
                empregoId = 1L,
                dataInicio = LocalDate.of(2024, 1, 1),
                dataFim = LocalDate.of(2024, 12, 31)
            )
        } returns emptyList()

        val resultado = useCase(
            empregoId = 1L,
            dataNascimento = dataNascimento,
            dataDayOff = dataDayOff
        )

        assertTrue(resultado is ResultadoValidacaoDayOff.Valido)
    }

    @Test
    fun `deve aceitar day off exatamente no 90o dia apos o aniversario`() = runTest {
        val dataNascimento = LocalDate.of(1990, 1, 1)
        val dataDayOff = LocalDate.of(2024, 1, 1).plusDays(90) // dia 91 seria inválido

        coEvery {
            ausenciaRepository.buscarPorPeriodo(
                empregoId = 1L,
                dataInicio = LocalDate.of(2024, 1, 1),
                dataFim = LocalDate.of(2024, 12, 31)
            )
        } returns emptyList()

        val resultado = useCase(
            empregoId = 1L,
            dataNascimento = dataNascimento,
            dataDayOff = dataDayOff
        )

        assertTrue(resultado is ResultadoValidacaoDayOff.Valido)
    }
}
