package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TextoEmprego
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TrocarEmpregoAtivoUseCase
import io.mockk.coEvery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

/** Caracteriza o seletor/menu de emprego e as navegações simples da Home. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelEmpregosCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val outro = Emprego(id = 6, nome = "Outro")
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego)

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `seletor e menu de emprego alternam suas flags`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirSeletorEmprego)
        fixture.agir(HomeAction.AbrirMenuEmprego)
        assertTrue(fixture.estado.showEmpregoSelector)
        assertTrue(fixture.estado.showEmpregoMenu)
        fixture.agir(HomeAction.FecharSeletorEmprego)
        fixture.agir(HomeAction.FecharMenuEmprego)
        assertFalse(fixture.estado.showEmpregoSelector)
        assertFalse(fixture.estado.showEmpregoMenu)
    }

    @Test
    fun `trocar de emprego com sucesso avisa, fecha o seletor e fecha modais abertos`() {
        coEvery { fixture.trocarEmpregoAtivoUseCase(outro) } returns TrocarEmpregoAtivoUseCase.Resultado.Sucesso(outro)
        fixture.iniciar()
        val ponto = Ponto(id = 1, empregoId = 5, dataHora = LocalDateTime.now(), horaConsiderada = LocalTime.now())
        fixture.agir(HomeAction.AbrirSeletorEmprego)
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.SelecionarEmprego(outro))

        assertFalse(fixture.estado.showEmpregoSelector)
        assertNull(fixture.estado.edicaoModal)
        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.EmpregoTrocado("Outro")), fixture.eventos)
    }

    @Test
    fun `falhas ao trocar de emprego viram eventos de erro`() {
        coEvery { fixture.trocarEmpregoAtivoUseCase(any<Emprego>()) } returnsMany listOf(
            TrocarEmpregoAtivoUseCase.Resultado.NaoEncontrado(6),
            TrocarEmpregoAtivoUseCase.Resultado.EmpregoIndisponivel(outro),
            TrocarEmpregoAtivoUseCase.Resultado.Erro(TextoEmprego.TROCAR_ATIVO_FALHOU.texto("boom"))
        )
        fixture.iniciar()

        repeat(3) { fixture.agir(HomeAction.SelecionarEmprego(outro)) }

        assertEquals(
            listOf<HomeUiEvent>(
                HomeUiEvent.MostrarErro("Emprego não encontrado"),
                HomeUiEvent.MostrarErro("Emprego indisponível"),
                HomeUiEvent.MostrarErro("Erro ao trocar emprego ativo: boom")
            ),
            fixture.eventos
        )
    }

    @Test
    fun `novo emprego e editar emprego fecham o menu e navegam`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirMenuEmprego)
        fixture.agir(HomeAction.NavegarParaNovoEmprego)
        assertFalse(fixture.estado.showEmpregoMenu)

        fixture.agir(HomeAction.AbrirMenuEmprego)
        fixture.agir(HomeAction.NavegarParaEditarEmprego)
        assertFalse(fixture.estado.showEmpregoMenu)

        assertEquals(
            listOf(HomeUiEvent.NavegarParaNovoEmprego, HomeUiEvent.NavegarParaEditarEmprego(5)),
            fixture.eventos
        )
    }

    @Test
    fun `navegacoes simples emitem o evento correspondente`() {
        fixture.iniciar()
        fixture.agir(HomeAction.NavegarParaHistorico)
        fixture.agir(HomeAction.NavegarParaConfiguracoes)
        fixture.agir(HomeAction.NavegarParaBackup)
        fixture.agir(HomeAction.NavegarParaEditarJornada)
        fixture.agir(HomeAction.EditarPonto(33))
        fixture.agir(HomeAction.AbrirFerias)

        assertEquals(
            listOf(
                HomeUiEvent.NavegarParaHistorico,
                HomeUiEvent.NavegarParaConfiguracoes,
                HomeUiEvent.NavegarParaBackup,
                HomeUiEvent.NavegarParaEditarJornada(5),
                HomeUiEvent.NavegarParaEditarPonto(33),
                HomeUiEvent.NavegarParaFerias(5)
            ),
            fixture.eventos
        )
    }

    @Test
    fun `erro inline, limpar erro e mensagem direta`() {
        fixture.iniciar()
        fixture.agir(HomeAction.SetErroInline("ops"))
        assertEquals("ops", fixture.estado.erro)
        fixture.agir(HomeAction.LimparErro)
        assertNull(fixture.estado.erro)
        fixture.agir(HomeAction.MostrarMensagem("oi"))
        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("oi")), fixture.eventos)
    }
}
