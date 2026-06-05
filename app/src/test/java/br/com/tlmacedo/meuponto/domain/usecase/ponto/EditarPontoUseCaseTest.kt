package br.com.tlmacedo.meuponto.domain.usecase.ponto

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.util.foto.ImageTrashManager
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class EditarPontoUseCaseTest {

    private lateinit var pontoRepository: PontoRepository
    private lateinit var auditLogRepository: AuditLogRepository
    private lateinit var calcularHoraConsideradaUseCase: CalcularHoraConsideradaUseCase
    private lateinit var recalcularPontosDiaUseCase: RecalcularPontosDiaUseCase
    private lateinit var imageTrashManager: ImageTrashManager

    private lateinit var useCase: EditarPontoUseCase

    private val empregoId = 1L
    private val data = LocalDate.of(2026, 5, 5)

    @Before
    fun setup() {
        pontoRepository = mockk(relaxed = true)
        auditLogRepository = mockk(relaxed = true)
        calcularHoraConsideradaUseCase = mockk()
        recalcularPontosDiaUseCase = mockk(relaxed = true)
        imageTrashManager = mockk(relaxed = true)

        useCase = EditarPontoUseCase(
            pontoRepository = pontoRepository,
            auditLogRepository = auditLogRepository,
            calcularHoraConsideradaUseCase = calcularHoraConsideradaUseCase,
            recalcularPontosDiaUseCase = recalcularPontosDiaUseCase,
            imageTrashManager = imageTrashManager,
            gson = Gson()
        )
    }

    @Test
    fun `deve recalcular o dia inteiro e retornar ponto persistido apos editar volta do almoco`() =
        runTest {
            val pontoExistente = ponto(
                id = 3L,
                dataHora = data.atTime(13, 5),
                horaConsiderada = LocalTime.of(13, 5)
            )
            val pontoPersistido = ponto(
                id = 3L,
                dataHora = data.atTime(13, 8),
                horaConsiderada = LocalTime.of(13, 0)
            )

            coEvery { pontoRepository.buscarPorId(3L) } returnsMany listOf(
                pontoExistente,
                pontoPersistido
            )
            coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, data) } returns listOf(
                ponto(1L, data.atTime(8, 0)),
                ponto(2L, data.atTime(12, 0))
            )
            coEvery {
                calcularHoraConsideradaUseCase(
                    empregoId = empregoId,
                    dataHora = data.atTime(13, 8),
                    indicePonto = 2
                )
            } returns LocalTime.of(13, 0)

            val resultado = useCase(
                EditarPontoUseCase.Parametros(
                    pontoId = 3L,
                    dataHora = data.atTime(13, 8),
                    motivo = "Ajuste da volta do almoço"
                )
            )

            assertTrue(resultado is EditarPontoUseCase.Resultado.Sucesso)
            val sucesso = resultado as EditarPontoUseCase.Resultado.Sucesso
            assertEquals(LocalTime.of(13, 0), sucesso.ponto.horaConsiderada)

            coVerify(exactly = 1) {
                recalcularPontosDiaUseCase(empregoId = empregoId, data = data)
            }
        }

    @Test
    fun `deve recalcular data antiga e nova quando ponto muda de dia`() = runTest {
        val dataNova = data.plusDays(1)
        val pontoExistente = ponto(
            id = 3L,
            dataHora = data.atTime(13, 5),
            horaConsiderada = LocalTime.of(13, 5)
        )
        val pontoPersistido = ponto(
            id = 3L,
            dataHora = dataNova.atTime(13, 5),
            horaConsiderada = LocalTime.of(13, 0)
        )

        coEvery { pontoRepository.buscarPorId(3L) } returnsMany listOf(
            pontoExistente,
            pontoPersistido
        )
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, dataNova) } returns listOf(
            ponto(1L, dataNova.atTime(8, 0)),
            ponto(2L, dataNova.atTime(12, 0))
        )
        coEvery {
            calcularHoraConsideradaUseCase(
                empregoId = empregoId,
                dataHora = dataNova.atTime(13, 5),
                indicePonto = 2
            )
        } returns LocalTime.of(13, 0)

        val resultado = useCase(
            EditarPontoUseCase.Parametros(
                pontoId = 3L,
                dataHora = dataNova.atTime(13, 5),
                motivo = "Mover registro para o dia seguinte"
            )
        )

        assertTrue(resultado is EditarPontoUseCase.Resultado.Sucesso)

        coVerify(exactly = 1) {
            recalcularPontosDiaUseCase(empregoId = empregoId, data = data)
        }
        coVerify(exactly = 1) {
            recalcularPontosDiaUseCase(empregoId = empregoId, data = dataNova)
        }
    }

    private fun ponto(
        id: Long,
        dataHora: LocalDateTime,
        horaConsiderada: LocalTime = dataHora.toLocalTime()
    ): Ponto {
        return Ponto(
            id = id,
            empregoId = empregoId,
            dataHora = dataHora,
            horaConsiderada = horaConsiderada
        )
    }
}
