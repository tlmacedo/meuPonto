package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.TextoAjuste
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Caracteriza o fluxo de ajustes de saldo da Home (formulário, salvar, editar e excluir). */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelAjustesSaldoCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego)

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `abrir novo ajuste reinicia o formulario`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AlterarNovoAjusteHoras(3))
        fixture.agir(HomeAction.AlterarNovoAjusteIsCredito(false))
        fixture.agir(HomeAction.AbrirNovoAjusteSaldo)

        val estado = fixture.estado
        assertTrue(estado.mostrarDialogNovoAjusteSaldo)
        assertTrue(estado.novoAjusteIsCredito)
        assertEquals(0, estado.novoAjusteHoras)
        assertEquals(0, estado.novoAjusteMinutos)
        assertEquals("", estado.novoAjusteJustificativa)
        assertNull(estado.novoAjusteErro)
    }

    @Test
    fun `campos do formulario refletem as alteracoes e fechar esconde o dialogo`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirNovoAjusteSaldo)
        fixture.agir(HomeAction.AlterarNovoAjusteHoras(2))
        fixture.agir(HomeAction.AlterarNovoAjusteMinutos(15))
        fixture.agir(HomeAction.AlterarNovoAjusteJustificativa("Compensacao de reuniao"))

        assertEquals(2, fixture.estado.novoAjusteHoras)
        assertEquals(15, fixture.estado.novoAjusteMinutos)
        assertEquals("Compensacao de reuniao", fixture.estado.novoAjusteJustificativa)

        fixture.agir(HomeAction.FecharNovoAjusteSaldo)
        assertFalse(fixture.estado.mostrarDialogNovoAjusteSaldo)
        assertNull(fixture.estado.novoAjusteErro)
    }

    @Test
    fun `salvar com debito envia minutos negativos e fecha o dialogo no sucesso`() {
        val ajuste = AjusteSaldo(id = 9, empregoId = 5, data = LocalDate.now(), minutos = -75, justificativa = "x")
        coEvery {
            fixture.registrarAjusteSaldoUseCase(any(), any(), any(), any())
        } returns RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso(ajuste)
        fixture.iniciar()

        fixture.agir(HomeAction.AbrirNovoAjusteSaldo)
        fixture.agir(HomeAction.AlterarNovoAjusteIsCredito(false))
        fixture.agir(HomeAction.AlterarNovoAjusteHoras(1))
        fixture.agir(HomeAction.AlterarNovoAjusteMinutos(15))
        fixture.agir(HomeAction.AlterarNovoAjusteJustificativa("  Saida antecipada autorizada  "))
        fixture.agir(HomeAction.SalvarNovoAjusteSaldo)

        coVerify {
            fixture.registrarAjusteSaldoUseCase(
                empregoId = 5,
                data = LocalDate.now(),
                minutos = -75,
                justificativa = "Saida antecipada autorizada"
            )
        }
        assertFalse(fixture.estado.mostrarDialogNovoAjusteSaldo)
        assertFalse(fixture.estado.novoAjusteSalvando)
        assertTrue(fixture.eventos.contains(HomeUiEvent.MostrarMensagem("Ajuste de saldo registrado")))
    }

    @Test
    fun `salvar com erro mantem o dialogo aberto e mostra a mensagem`() {
        coEvery {
            fixture.registrarAjusteSaldoUseCase(any(), any(), any(), any())
        } returns RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro(TextoAjuste.JUSTIFICATIVA_CURTA.texto(10))
        fixture.iniciar()

        fixture.agir(HomeAction.AbrirNovoAjusteSaldo)
        fixture.agir(HomeAction.SalvarNovoAjusteSaldo)

        assertTrue(fixture.estado.mostrarDialogNovoAjusteSaldo)
        assertFalse(fixture.estado.novoAjusteSalvando)
        assertEquals("A justificativa deve ter pelo menos 10 caracteres", fixture.estado.novoAjusteErro)
        assertTrue(fixture.eventos.isEmpty())
    }

    @Test
    fun `editar preserva o sinal do ajuste e excluir remove pelo id`() {
        val debito = AjusteSaldo(id = 3, empregoId = 5, data = LocalDate.now(), minutos = -30, justificativa = "j")
        fixture.iniciar()

        fixture.agir(HomeAction.EditarAjusteSaldo(debito, horas = 1, minutos = 10))
        coVerify { fixture.ajusteSaldoRepository.atualizar(match { it.id == 3L && it.minutos == -70 }) }

        fixture.agir(HomeAction.ExcluirAjusteSaldo(debito))
        coVerify { fixture.ajusteSaldoRepository.excluirPorId(3) }
    }

    @Test
    fun `ajustes do dia selecionado sao filtrados e ordenados`() {
        val hoje = LocalDate.now()
        val deHoje = AjusteSaldo(id = 1, empregoId = 5, data = hoje, minutos = 10, justificativa = "a")
        val deOntem = AjusteSaldo(id = 2, empregoId = 5, data = hoje.minusDays(1), minutos = 20, justificativa = "b")
        coEvery { fixture.ajusteSaldoRepository.buscarPorEmprego(5) } returns listOf(deOntem, deHoje)

        fixture.iniciar()

        assertEquals(listOf(deHoje), fixture.estado.ajustesSaldoDoDia)
    }
}
