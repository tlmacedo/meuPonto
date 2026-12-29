package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.banco.FecharCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.TextoBancoHoras
import br.com.tlmacedo.meuponto.domain.usecase.banco.VerificarCicloPendenteUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Caracteriza o ciclo do banco de horas na Home (verificação, fechamento e atalhos). */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelCicloCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego)
    private val hoje = LocalDate.now()
    private fun ciclo(saldo: Int = 0) =
        CicloBancoHoras(dataInicio = hoje.minusDays(30), dataFim = hoje.plusDays(3), saldoAtualMinutos = saldo)

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `abrir e fechar o dialogo de fechamento alternam a flag`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirDialogFechamentoCiclo)
        assertTrue(fixture.estado.showFechamentoCicloDialog)
        fixture.agir(HomeAction.FecharDialogFechamentoCiclo)
        assertFalse(fixture.estado.showFechamentoCicloDialog)
    }

    @Test
    fun `ao carregar o emprego ativo inicializa ciclos e traduz cada resultado em estadoCiclo`() {
        val c = ciclo()
        coEvery { fixture.verificarCicloPendenteUseCase(5) } returns
            VerificarCicloPendenteUseCase.Resultado.CicloPendente(c, 2)
        fixture.iniciar()

        coVerify { fixture.inicializarCiclosRetroativosUseCase(5) }
        assertEquals(EstadoCiclo.Pendente(c, 2), fixture.estado.estadoCiclo)
    }

    @Test
    fun `ciclo proximo do fim e em andamento viram os estados correspondentes`() {
        val c = ciclo()
        coEvery { fixture.verificarCicloPendenteUseCase(5) } returns
            VerificarCicloPendenteUseCase.Resultado.CicloProximoDoFim(c, 3)
        fixture.iniciar()
        assertEquals(EstadoCiclo.ProximoDoFim(c, 3), fixture.estado.estadoCiclo)
    }

    @Test
    fun `banco desabilitado resulta em estadoCiclo Nenhum`() {
        coEvery { fixture.verificarCicloPendenteUseCase(5) } returns
            VerificarCicloPendenteUseCase.Resultado.BancoNaoHabilitado
        fixture.iniciar()
        assertEquals(EstadoCiclo.Nenhum, fixture.estado.estadoCiclo)
    }

    @Test
    fun `garantia de zeramento roda o recalculo retroativo uma unica vez`() {
        fixture.iniciar()
        coVerify { fixture.gerenciarCicloBancoHorasUseCase(5) }
        coVerify(exactly = 1) { fixture.recalcularSaldosFechamentosBancoUseCase(5) }
    }

    @Test
    fun `fechar um ciclo informa o saldo zerado e abre o novo ciclo em andamento`() {
        val fechado = ciclo(saldo = 90)
        val novo = ciclo()
        coEvery { fixture.fecharCicloUseCase.fecharCiclosPendentes(5) } returns
            FecharCicloUseCase.ResultadoMultiplo.Sucesso(listOf(fechado), novo)
        fixture.iniciar()

        fixture.agir(HomeAction.ConfirmarFechamentoCiclo(0L, ""))

        assertTrue(fixture.eventos.contains(HomeUiEvent.MostrarMensagem("Ciclo fechado. Saldo zerado: +01:30")))
        assertEquals(EstadoCiclo.EmAndamento(novo, 3), fixture.estado.estadoCiclo)
        assertFalse(fixture.estado.isLoading)
        assertFalse(fixture.estado.showFechamentoCicloDialog)
    }

    @Test
    fun `fechar varios ciclos soma o saldo zerado`() {
        coEvery { fixture.fecharCicloUseCase.fecharCiclosPendentes(5) } returns
            FecharCicloUseCase.ResultadoMultiplo.Sucesso(listOf(ciclo(30), ciclo(-90)), null)
        fixture.iniciar()

        fixture.agir(HomeAction.ConfirmarFechamentoCiclo(0L, ""))

        assertTrue(
            fixture.eventos.contains(HomeUiEvent.MostrarMensagem("2 ciclos fechados. Saldo total zerado: -01:00"))
        )
    }

    @Test
    fun `reconhecimento manual reverifica o ciclo e avisa o saldo`() {
        coEvery { fixture.fecharCicloUseCase.fecharCiclosPendentes(5) } returns
            FecharCicloUseCase.ResultadoMultiplo.Reconhecido(ciclo(saldo = -15))
        fixture.iniciar()

        fixture.agir(HomeAction.ConfirmarFechamentoCiclo(0L, ""))

        assertTrue(fixture.eventos.contains(HomeUiEvent.MostrarMensagem("Ciclo fechado. Saldo zerado: -00:15")))
        coVerify(atLeast = 2) { fixture.verificarCicloPendenteUseCase(5) }
    }

    @Test
    fun `nenhum pendente e erro geram os eventos esperados`() {
        coEvery { fixture.fecharCicloUseCase.fecharCiclosPendentes(5) } returnsMany listOf(
            FecharCicloUseCase.ResultadoMultiplo.NenhumPendente,
            FecharCicloUseCase.ResultadoMultiplo.Erro(TextoBancoHoras.CICLO_NAO_CONFIGURADO.texto())
        )
        fixture.iniciar()

        fixture.agir(HomeAction.ConfirmarFechamentoCiclo(0L, ""))
        fixture.agir(HomeAction.ConfirmarFechamentoCiclo(0L, ""))

        assertEquals(
            listOf(HomeUiEvent.MostrarMensagem("Nenhum ciclo pendente"), HomeUiEvent.MostrarErro("Ciclo não configurado")),
            fixture.eventos
        )
    }

    @Test
    fun `atalhos de navegacao do ciclo usam a data fim do ciclo pendente ou hoje`() {
        fixture.iniciar()
        fixture.agir(HomeAction.NavegarParaHistoricoCiclos)
        fixture.agir(HomeAction.NavegarParaGraficosDoCiclo)
        assertEquals(
            listOf(HomeUiEvent.NavegarParaHistoricoCiclos, HomeUiEvent.NavegarParaGraficos(hoje.toString())),
            fixture.eventos
        )
    }

    @Test
    fun `fechamento do ciclo anterior so aparece no dia seguinte ao fim do periodo`() {
        val relevante = mockk<FechamentoPeriodo>(relaxed = true)
        every { relevante.dataFimPeriodo } returns hoje.minusDays(1)
        coEvery { fixture.fechamentoPeriodoRepository.buscarUltimoFechamentoBancoAteData(5, any()) } returns relevante
        fixture.iniciar()
        assertSame(relevante, fixture.estado.fechamentoCicloAnterior)
    }
}
