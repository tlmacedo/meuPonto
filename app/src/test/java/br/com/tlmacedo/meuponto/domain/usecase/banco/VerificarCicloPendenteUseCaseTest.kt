package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class VerificarCicloPendenteUseCaseTest {

    private lateinit var versaoJornadaRepository: VersaoJornadaRepository
    private lateinit var fechamentoPeriodoRepository: FechamentoPeriodoRepository
    private lateinit var calcularBancoHorasUseCase: CalcularBancoHorasUseCase
    private lateinit var useCase: VerificarCicloPendenteUseCase

    private val hoje = LocalDate.of(2026, 5, 15)
    private val empregoId = 1L

    @Before
    fun setup() {
        versaoJornadaRepository = mockk(relaxed = true)
        fechamentoPeriodoRepository = mockk(relaxed = true)
        calcularBancoHorasUseCase = mockk(relaxed = true)
        useCase = VerificarCicloPendenteUseCase(
            versaoJornadaRepository,
            fechamentoPeriodoRepository,
            calcularBancoHorasUseCase
        )
        coEvery { versaoJornadaRepository.buscarVigente(any()) } returns null
        // Mock relaxado retorna instância não-nula por padrão para tipos de referência;
        // sem este stub, o useCase sempre entraria no ramo "não reconhecido".
        coEvery { fechamentoPeriodoRepository.buscarUltimoFechamentoNaoReconhecido(any()) } returns null
    }

    private fun versaoComBanco(
        inicioCiclo: LocalDate,
        meses: Int = 1,
        diasLembrete: Int = 3
    ) = VersaoJornada(
        empregoId = empregoId,
        dataInicio = LocalDate.of(2026, 1, 1),
        bancoHorasHabilitado = true,
        periodoBancoMeses = meses,
        dataInicioCicloBancoAtual = inicioCiclo,
        diasUteisLembreteFechamento = diasLembrete
    )

    @Test
    fun `deve retornar SemVersaoJornada quando nao ha versao vigente`() = runTest {
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns null
        val resultado = useCase(empregoId, hoje)
        assertTrue(resultado is VerificarCicloPendenteUseCase.Resultado.SemVersaoJornada)
    }

    @Test
    fun `deve retornar BancoNaoHabilitado quando banco nao esta ativo`() = runTest {
        val versao = VersaoJornada(
            empregoId = empregoId,
            dataInicio = LocalDate.of(2026, 1, 1),
            bancoHorasHabilitado = false
        )
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao
        val resultado = useCase(empregoId, hoje)
        assertTrue(resultado is VerificarCicloPendenteUseCase.Resultado.BancoNaoHabilitado)
    }

    @Test
    fun `deve retornar CicloNaoConfigurado quando dataInicioCiclo e null`() = runTest {
        val versao = VersaoJornada(
            empregoId = empregoId,
            dataInicio = LocalDate.of(2026, 1, 1),
            bancoHorasHabilitado = true,
            periodoBancoMeses = 1,
            dataInicioCicloBancoAtual = null
        )
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao
        val resultado = useCase(empregoId, hoje)
        assertTrue(resultado is VerificarCicloPendenteUseCase.Resultado.CicloNaoConfigurado)
    }

    @Test
    fun `deve retornar CicloPendente quando ciclo ja expirou`() = runTest {
        val inicioCiclo = LocalDate.of(2026, 3, 1) // Ciclo de 1 mês: termina em 31/03
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versaoComBanco(inicioCiclo)
        coEvery { calcularBancoHorasUseCase.calcularParaPeriodo(any(), any(), any()) } returns mockk(relaxed = true)

        val dataDepoisDoFim = LocalDate.of(2026, 5, 1) // 1 mês depois
        val resultado = useCase(empregoId, dataDepoisDoFim)
        assertTrue(resultado is VerificarCicloPendenteUseCase.Resultado.CicloPendente)
    }

    @Test
    fun `CicloPendente deve ter mensagem para 1 dia apos vencimento`() = runTest {
        val inicioCiclo = LocalDate.of(2026, 4, 1) // Fim em 30/04
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versaoComBanco(inicioCiclo)
        coEvery { calcularBancoHorasUseCase.calcularParaPeriodo(any(), any(), any()) } returns mockk(relaxed = true)

        val dataUmDiaDepois = LocalDate.of(2026, 5, 1)
        val resultado = useCase(empregoId, dataUmDiaDepois) as VerificarCicloPendenteUseCase.Resultado.CicloPendente
        assertEquals(TextoBancoHoras.CICLO_ENCERROU_ONTEM.texto(), resultado.texto)
    }

    @Test
    fun `deve retornar CicloProximoDoFim quando dentro do lembrete`() = runTest {
        val inicioCiclo = LocalDate.of(2026, 4, 15) // Fim em 14/05
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versaoComBanco(inicioCiclo, diasLembrete = 5)
        coEvery { calcularBancoHorasUseCase.calcularParaPeriodo(any(), any(), any()) } returns mockk(relaxed = true)

        val dataProximaDoFim = LocalDate.of(2026, 5, 12) // 2 dias antes do fim
        val resultado = useCase(empregoId, dataProximaDoFim)
        assertTrue(resultado is VerificarCicloPendenteUseCase.Resultado.CicloProximoDoFim)
    }

    @Test
    fun `deve retornar CicloEmAndamento quando ciclo esta normal`() = runTest {
        val inicioCiclo = LocalDate.of(2026, 5, 1) // Fim em 31/05
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versaoComBanco(inicioCiclo)
        coEvery { calcularBancoHorasUseCase.calcularParaPeriodo(any(), any(), any()) } returns mockk(relaxed = true)

        val dataNoMeio = LocalDate.of(2026, 5, 10)
        val resultado = useCase(empregoId, dataNoMeio)
        assertTrue(resultado is VerificarCicloPendenteUseCase.Resultado.CicloEmAndamento)
    }

    @Test
    fun `CicloProximoDoFim deve ter mensagem adequada para cada caso`() = runTest {
        val inicioCiclo = LocalDate.of(2026, 4, 15) // Fim em 14/05
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versaoComBanco(inicioCiclo, diasLembrete = 10)
        coEvery { calcularBancoHorasUseCase.calcularParaPeriodo(any(), any(), any()) } returns mockk(relaxed = true)

        // Ciclo encerra amanhã
        val dataAntesFim = LocalDate.of(2026, 5, 13)
        val resultado = useCase(empregoId, dataAntesFim) as VerificarCicloPendenteUseCase.Resultado.CicloProximoDoFim
        assertEquals(TextoBancoHoras.CICLO_ENCERRA_AMANHA.texto(), resultado.texto)
    }
}
