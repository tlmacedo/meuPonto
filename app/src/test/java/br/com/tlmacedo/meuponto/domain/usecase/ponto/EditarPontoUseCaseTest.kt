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

    /**
     * CHM-20261114-6DC1A4B5: ponto da madrugada (competência 15/10, real 16/10 00:33).
     * Editar o minuto dele deve consultar e recalcular a COMPETÊNCIA (15/10), com o
     * índice contado entre os pontos desse dia, e não o dia 16.
     */
    @Test
    fun `editar ponto apos a meia-noite usa a competencia do turno`() = runTest {
        val competencia = LocalDate.of(2026, 10, 15)
        val real = LocalDate.of(2026, 10, 16)
        val existente = Ponto(
            id = 4L, empregoId = empregoId,
            dataHora = real.atTime(0, 33),
            horaConsiderada = LocalTime.of(0, 33),
            data = competencia
        )
        val persistido = existente.copy(dataHora = real.atTime(0, 40))

        coEvery { pontoRepository.buscarPorId(4L) } returnsMany listOf(existente, persistido)
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, competencia) } returns listOf(
            ponto(1L, competencia.atTime(8, 23)),
            ponto(2L, competencia.atTime(12, 27)),
            ponto(3L, competencia.atTime(13, 38)),
            existente
        )
        coEvery {
            calcularHoraConsideradaUseCase(
                empregoId = empregoId,
                dataHora = real.atTime(0, 40),
                indicePonto = 3,
                dataCompetencia = competencia
            )
        } returns LocalTime.of(0, 40)

        val resultado = useCase(
            EditarPontoUseCase.Parametros(
                pontoId = 4L,
                dataHora = real.atTime(0, 40),
                motivo = "Ajuste da saída após a meia-noite"
            )
        )

        assertTrue(resultado is EditarPontoUseCase.Resultado.Sucesso)
        // A competência do ponto não pode virar o dia 16 ao editar o minuto.
        coVerify { pontoRepository.atualizar(match { it.id == 4L && it.data == competencia }) }
        coVerify(exactly = 1) {
            recalcularPontosDiaUseCase(empregoId = empregoId, data = competencia)
        }
        coVerify(exactly = 0) {
            recalcularPontosDiaUseCase(empregoId = empregoId, data = real)
        }
    }

    private val competenciaNoturna = LocalDate.of(2026, 10, 15)
    private val dataRealNoturna = LocalDate.of(2026, 10, 16)

    private fun pontoDaMadrugada() = Ponto(
        id = 4L, empregoId = empregoId,
        dataHora = dataRealNoturna.atTime(0, 33),
        horaConsiderada = LocalTime.of(0, 33),
        data = competenciaNoturna
    )

    private fun pontosDoTurnoNoturno() = listOf(
        ponto(1L, competenciaNoturna.atTime(8, 23)),
        ponto(2L, competenciaNoturna.atTime(12, 27)),
        ponto(3L, competenciaNoturna.atTime(13, 38))
    )

    /** Ponto da madrugada movido para ANTES da meia-noite: volta a ser da data real 15/10. */
    @Test
    fun `mover ponto da madrugada para antes da meia-noite recalcula so a competencia`() = runTest {
        val existente = pontoDaMadrugada()
        val novo = competenciaNoturna.atTime(23, 50)
        coEvery { pontoRepository.buscarPorId(4L) } returnsMany listOf(existente, existente.copy(dataHora = novo))
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, competenciaNoturna) } returns
            pontosDoTurnoNoturno() + existente
        coEvery {
            calcularHoraConsideradaUseCase(
                empregoId = empregoId, dataHora = novo, indicePonto = 3, dataCompetencia = competenciaNoturna
            )
        } returns LocalTime.of(23, 50)

        val resultado = useCase(EditarPontoUseCase.Parametros(pontoId = 4L, dataHora = novo, motivo = "Ajuste"))

        assertTrue(resultado is EditarPontoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { recalcularPontosDiaUseCase(empregoId = empregoId, data = competenciaNoturna) }
        coVerify(exactly = 0) { recalcularPontosDiaUseCase(empregoId = empregoId, data = dataRealNoturna) }
    }

    /** Ponto da madrugada movido para o dia 17: sai da competência 15 e entra na 17. */
    @Test
    fun `mover ponto da madrugada para outro dia recalcula a competencia antiga e a nova`() = runTest {
        val existente = pontoDaMadrugada()
        val dia17 = LocalDate.of(2026, 10, 17)
        val novo = dia17.atTime(9, 0)
        coEvery { pontoRepository.buscarPorId(4L) } returnsMany listOf(existente, existente.copy(dataHora = novo))
        coEvery { pontoRepository.buscarPorEmpregoEData(empregoId, dia17) } returns emptyList()
        coEvery {
            calcularHoraConsideradaUseCase(
                empregoId = empregoId, dataHora = novo, indicePonto = 0, dataCompetencia = dia17
            )
        } returns LocalTime.of(9, 0)

        val resultado = useCase(EditarPontoUseCase.Parametros(pontoId = 4L, dataHora = novo, motivo = "Mover"))

        assertTrue(resultado is EditarPontoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) { recalcularPontosDiaUseCase(empregoId = empregoId, data = competenciaNoturna) }
        coVerify(exactly = 1) { recalcularPontosDiaUseCase(empregoId = empregoId, data = dia17) }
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
