package br.com.tlmacedo.meuponto.domain.usecase.banco

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoFechamento
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ReverterFechamentoIncorretoUseCaseTest {

    private lateinit var useCase: ReverterFechamentoIncorretoUseCase
    private val fechamentoRepository: FechamentoPeriodoRepository = mockk()
    private val ajusteSaldoRepository: AjusteSaldoRepository = mockk()
    private val versaoJornadaRepository: VersaoJornadaRepository = mockk()

    private val empregoId = 1L
    private val dataInicioCicloCorreta = LocalDate.of(2024, 1, 1)

    @Before
    fun setup() {
        useCase = ReverterFechamentoIncorretoUseCase(
            fechamentoRepository = fechamentoRepository,
            ajusteSaldoRepository = ajusteSaldoRepository,
            versaoJornadaRepository = versaoJornadaRepository
        )
    }

    @Test
    fun `deve remover fechamentos e ajustes de zeramento com sucesso`() = runTest {
        val fechamento = criarFechamento()
        val ajusteZeramento = criarAjuste(justificativa = "Zeramento de ciclo 01/01/2024")

        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } returns listOf(fechamento)
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns listOf(ajusteZeramento)
        coEvery { ajusteSaldoRepository.excluir(ajusteZeramento) } just runs
        coEvery { fechamentoRepository.excluir(fechamento) } just runs
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns null

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertTrue(resultado is ReverterFechamentoIncorretoUseCase.Resultado.Sucesso)
        val sucesso = resultado as ReverterFechamentoIncorretoUseCase.Resultado.Sucesso
        assertEquals(1, sucesso.fechamentosRemovidos)
        assertEquals(1, sucesso.ajustesRemovidos)
    }

    @Test
    fun `deve manter ajustes que nao sao de zeramento`() = runTest {
        val ajusteManual = criarAjuste(justificativa = "Ajuste manual do usuário")

        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns listOf(ajusteManual)
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns null

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertTrue(resultado is ReverterFechamentoIncorretoUseCase.Resultado.Sucesso)
        val sucesso = resultado as ReverterFechamentoIncorretoUseCase.Resultado.Sucesso
        assertEquals(0, sucesso.ajustesRemovidos)

        coVerify(exactly = 0) { ajusteSaldoRepository.excluir(any()) }
    }

    @Test
    fun `deve atualizar versao jornada com data correta do ciclo`() = runTest {
        val versao = VersaoJornada(
            id = 1L,
            empregoId = empregoId,
            dataInicio = LocalDate.of(2023, 1, 1),
            dataInicioCicloBancoAtual = LocalDate.of(2023, 7, 1)
        )

        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns emptyList()
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns versao
        coEvery { versaoJornadaRepository.atualizar(any()) } just runs

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertTrue(resultado is ReverterFechamentoIncorretoUseCase.Resultado.Sucesso)
        coVerify(exactly = 1) {
            versaoJornadaRepository.atualizar(match { it.dataInicioCicloBancoAtual == dataInicioCicloCorreta })
        }
    }

    @Test
    fun `deve retornar Sucesso com zeros quando nao houver fechamentos ou ajustes`() = runTest {
        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns emptyList()
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns null

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertTrue(resultado is ReverterFechamentoIncorretoUseCase.Resultado.Sucesso)
        val sucesso = resultado as ReverterFechamentoIncorretoUseCase.Resultado.Sucesso
        assertEquals(0, sucesso.fechamentosRemovidos)
        assertEquals(0, sucesso.ajustesRemovidos)
    }

    @Test
    fun `deve retornar Erro quando repositorio lancar excecao`() = runTest {
        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } throws RuntimeException("Erro de banco")

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertTrue(resultado is ReverterFechamentoIncorretoUseCase.Resultado.Erro)
        // A mensagem crua da exceção segue como argumento; a frase é conferida no teste de fidelidade.
        assertEquals(
            TextoBancoHoras.ERRO_COM_MENSAGEM.texto("Erro de banco"),
            (resultado as ReverterFechamentoIncorretoUseCase.Resultado.Erro).texto
        )
    }

    @Test
    fun `excecao sem mensagem vira erro desconhecido`() = runTest {
        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } throws RuntimeException()

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertEquals(
            ReverterFechamentoIncorretoUseCase.Resultado.Erro(TextoBancoHoras.ERRO_DESCONHECIDO.texto()),
            resultado
        )
    }

    @Test
    fun `falha de dominio leva a propria frase, nao a chave tecnica`() = runTest {
        val falha = FalhaDominio(TextoBancoHoras.CICLO_NAO_CONFIGURADO.texto())
        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } throws falha

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertEquals(
            ReverterFechamentoIncorretoUseCase.Resultado.Erro(TextoBancoHoras.CICLO_NAO_CONFIGURADO.texto()),
            resultado
        )
    }

    @Test
    fun `deve identificar ajuste de Saldo transferido como zeramento`() = runTest {
        val ajusteTransferido = criarAjuste(justificativa = "Saldo transferido do ciclo anterior")

        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns listOf(ajusteTransferido)
        coEvery { ajusteSaldoRepository.excluir(ajusteTransferido) } just runs
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns null

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertTrue(resultado is ReverterFechamentoIncorretoUseCase.Resultado.Sucesso)
        val sucesso = resultado as ReverterFechamentoIncorretoUseCase.Resultado.Sucesso
        assertEquals(1, sucesso.ajustesRemovidos)
    }

    private fun criarFechamento(): FechamentoPeriodo = FechamentoPeriodo(
        id = 1L,
        empregoId = empregoId,
        dataFechamento = LocalDate.of(2024, 6, 30),
        dataInicioPeriodo = LocalDate.of(2024, 1, 1),
        dataFimPeriodo = LocalDate.of(2024, 6, 30),
        saldoAnteriorMinutos = 120,
        tipo = TipoFechamento.BANCO_HORAS
    )

    @Test
    fun `nunca exclui ajuste de conciliacao mesmo que a justificativa pareca zeramento`() = runTest {
        val conciliacao = criarAjuste(justificativa = "Zeramento de ciclo digitado pelo usuario")
            .copy(id = 5L, tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE)
        coEvery { fechamentoRepository.buscarFechamentosBancoHoras(empregoId) } returns emptyList()
        coEvery { ajusteSaldoRepository.buscarPorEmprego(empregoId) } returns listOf(conciliacao)
        coEvery { versaoJornadaRepository.buscarVigente(empregoId) } returns null

        val resultado = useCase(empregoId, dataInicioCicloCorreta)

        assertEquals(ReverterFechamentoIncorretoUseCase.Resultado.Sucesso(0, 0), resultado)
        coVerify(exactly = 0) { ajusteSaldoRepository.excluir(any()) }
    }

    private fun criarAjuste(justificativa: String): AjusteSaldo = AjusteSaldo(
        id = 1L,
        empregoId = empregoId,
        data = LocalDate.of(2024, 7, 1),
        minutos = -120,
        justificativa = justificativa
    )
}
