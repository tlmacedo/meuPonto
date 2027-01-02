package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.TextoPonto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Caracteriza os modais de ponto da Home: edição, exclusão, localização e foto. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelModaisPontoCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego)
    private val hoje = LocalDate.now()
    private val ponto = Ponto(
        id = 7,
        empregoId = 5,
        dataHora = LocalDateTime.of(hoje, LocalTime.of(8, 0)),
        horaConsiderada = LocalTime.of(8, 0),
        fotoComprovantePath = "rel/foto.jpg"
    )

    @After
    fun tearDown() = fixture.encerrar()

    private fun iniciarComPontoDoDia() {
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, hoje) } returns
            flowOf(ResumoDiaCompleto(data = hoje, resumoDia = ResumoDia(data = hoje), pontos = listOf(ponto)))
        every { fixture.comprovanteImageStorage.getComprovantesDirectory() } returns File("/dados/comprovantes")
        fixture.iniciar()
    }

    private fun vizinhoAs(hora: LocalTime) {
        val vizinho = ponto.copy(id = 8, dataHora = LocalDateTime.of(hoje, hora), horaConsiderada = hora)
        coEvery { fixture.pontoRepository.buscarPorEmpregoEPeriodo(5, any(), any()) } returns listOf(ponto, vizinho)
    }

    @Test
    fun `mudar a hora para perto de outro ponto nao salva e mostra o aviso`() {
        iniciarComPontoDoDia()
        vizinhoAs(LocalTime.of(12, 0))
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.SalvarEdicaoModal(7, LocalTime.of(11, 57), null, MotivoEdicao.ERRO_HORARIO, null))

        coVerify(exactly = 0) { fixture.pontoRepository.atualizar(any()) }
        val modal = fixture.estado.edicaoModal!!
        assertTrue(modal.aviso is AvisoRegistro.IntervaloMinimo)
        assertFalse(modal.isSaving)
    }

    @Test
    fun `ajustar poucos minutos o proprio ponto salva`() {
        iniciarComPontoDoDia()
        coEvery { fixture.pontoRepository.buscarPorEmpregoEPeriodo(any(), any(), any()) } returns listOf(ponto)
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.SalvarEdicaoModal(7, LocalTime.of(8, 2), null, MotivoEdicao.ERRO_HORARIO, null))

        coVerify(exactly = 1) { fixture.pontoRepository.atualizar(any()) }
    }

    @Test
    fun `editar so o NSR de um par antigo proximo salva`() {
        iniciarComPontoDoDia()
        vizinhoAs(LocalTime.of(8, 2))
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.SalvarEdicaoModal(7, LocalTime.of(8, 0), "55", MotivoEdicao.ERRO_HORARIO, null))

        coVerify(exactly = 1) { fixture.pontoRepository.atualizar(any()) }
    }

    @Test
    fun `abrir edicao resolve o caminho absoluto da foto a partir do diretorio de comprovantes`() {
        iniciarComPontoDoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        val modal = fixture.estado.edicaoModal
        assertNotNull(modal)
        assertEquals(File("/dados/comprovantes").resolve("rel/foto.jpg").absolutePath, modal!!.fotoPathAbsoluto)
        assertEquals(0, modal.indicePonto)

        fixture.agir(HomeAction.FecharEdicaoModal)
        assertNull(fixture.estado.edicaoModal)
    }

    @Test
    fun `remover foto na edicao marca fotoRemovida`() {
        iniciarComPontoDoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.RemoverFotoEdicaoModal)
        assertTrue(fixture.estado.edicaoModal!!.fotoRemovida)
        assertNull(fixture.estado.edicaoModal!!.fotoPathAbsoluto)
    }

    @Test
    fun `salvar edicao grava ponto editado com motivo na observacao e fecha o modal`() {
        iniciarComPontoDoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(
            HomeAction.SalvarEdicaoModal(
                pontoId = 7,
                hora = LocalTime.of(8, 30),
                nsr = "123",
                motivo = MotivoEdicao.ESQUECI_REGISTRAR,
                detalhes = null,
                observacao = "obs"
            )
        )

        coVerify {
            fixture.pontoRepository.atualizar(
                match {
                    it.id == 7L && it.horaConsiderada == LocalTime.of(8, 30) && it.nsr == "123" &&
                        it.isEditadoManualmente &&
                        it.observacao == "obs | [Editado: Esqueci de registrar o ponto]"
                }
            )
        }
        assertNull(fixture.estado.edicaoModal)
        assertTrue(fixture.eventos.contains(HomeUiEvent.MostrarMensagem("Ponto atualizado com sucesso")))
    }

    // C-88: a observação gravada continua em português, com o rótulo do motivo vindo do recurso.
    @Test
    fun `salvar edicao com motivo que pede detalhes grava o rotulo e os detalhes na observacao`() {
        iniciarComPontoDoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(
            HomeAction.SalvarEdicaoModal(7, LocalTime.of(8, 30), null, MotivoEdicao.NENHUM, "ajuste pedido")
        )

        coVerify {
            fixture.pontoRepository.atualizar(
                match { it.observacao == "[Editado: Selecione um motivo...: ajuste pedido]" }
            )
        }
    }

    @Test
    fun `salvar edicao com outro motivo grava so os detalhes na observacao`() {
        iniciarComPontoDoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(
            HomeAction.SalvarEdicaoModal(7, LocalTime.of(8, 30), null, MotivoEdicao.OUTRO, "troca de turno")
        )

        coVerify {
            fixture.pontoRepository.atualizar(match { it.observacao == "[Editado: troca de turno]" })
        }
    }

    @Test
    fun `editar ponto batido apos a meia-noite mantem o dia seguinte`() {
        iniciarComPontoDoDia()
        val virada = ponto.copy(
            dataHora = LocalDateTime.of(hoje.plusDays(1), LocalTime.of(0, 33)),
            horaConsiderada = LocalTime.of(0, 33),
            data = hoje
        )
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, hoje) } returns
            flowOf(ResumoDiaCompleto(data = hoje, resumoDia = ResumoDia(data = hoje), pontos = listOf(virada)))
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirEdicaoModal(virada))

        fixture.agir(HomeAction.SalvarEdicaoModal(7, LocalTime.of(0, 40), null, MotivoEdicao.ERRO_HORARIO, null))

        coVerify {
            fixture.pontoRepository.atualizar(
                match { it.dataHora == LocalDateTime.of(hoje.plusDays(1), LocalTime.of(0, 40)) && it.data == hoje }
            )
        }
    }

    @Test
    fun `salvar edicao com falha reabilita o modal e emite erro`() {
        iniciarComPontoDoDia()
        coEvery { fixture.pontoRepository.atualizar(any()) } throws IllegalStateException("db")
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.SalvarEdicaoModal(7, LocalTime.of(9, 0), null, MotivoEdicao.ERRO_HORARIO, null))

        assertFalse(fixture.estado.edicaoModal!!.isSaving)
        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.MostrarErro("Erro ao atualizar: db")), fixture.eventos)
    }

    @Test
    fun `exclusao com sucesso fecha o modal e recarrega`() {
        iniciarComPontoDoDia()
        coEvery { fixture.excluirPontoUseCase(any<ExcluirPontoUseCase.Parametros>()) } returns ExcluirPontoUseCase.Resultado.Sucesso(7)
        fixture.agir(HomeAction.AbrirExclusaoModal(ponto))
        assertNotNull(fixture.estado.exclusaoModal)

        fixture.agir(HomeAction.ConfirmarExclusaoModal(7, "duplicado"))

        // C-138: o caso de uso grava este motivo na auditoria; tem de ser o que veio da janela.
        coVerify(exactly = 1) {
            fixture.excluirPontoUseCase(ExcluirPontoUseCase.Parametros(pontoId = 7, motivo = "duplicado"))
        }
        assertNull(fixture.estado.exclusaoModal)
        assertTrue(fixture.eventos.contains(HomeUiEvent.MostrarMensagem("Ponto movido para a Lixeira")))
    }

    @Test
    fun `exclusao com erro, validacao e inexistente tratam o modal conforme o resultado`() {
        iniciarComPontoDoDia()
        coEvery { fixture.excluirPontoUseCase(any<ExcluirPontoUseCase.Parametros>()) } returnsMany listOf(
            ExcluirPontoUseCase.Resultado.Erro(TextoPonto.EXCLUIR_FALHOU.texto("falha")),
            ExcluirPontoUseCase.Resultado.Validacao(
                listOf(TextoPonto.MOTIVO_EXCLUSAO_OBRIGATORIO.texto(), TextoPonto.MOTIVO_EXCLUSAO_CURTO.texto())
            ),
            ExcluirPontoUseCase.Resultado.NaoEncontrado(7)
        )
        fixture.agir(HomeAction.AbrirExclusaoModal(ponto))

        fixture.agir(HomeAction.ConfirmarExclusaoModal(7, "m"))
        assertFalse(fixture.estado.exclusaoModal!!.isDeleting)
        fixture.agir(HomeAction.ConfirmarExclusaoModal(7, "m"))
        assertFalse(fixture.estado.exclusaoModal!!.isDeleting)
        fixture.agir(HomeAction.ConfirmarExclusaoModal(7, "m"))
        assertNull(fixture.estado.exclusaoModal)

        assertEquals(
            listOf<HomeUiEvent>(
                HomeUiEvent.MostrarErro("Erro ao excluir ponto: falha"),
                HomeUiEvent.MostrarErro("O motivo da exclusão é obrigatório\nO motivo deve ter pelo menos 5 caracteres"),
                HomeUiEvent.MostrarErro("Ponto não encontrado")
            ),
            fixture.eventos
        )
    }

    @Test
    fun `excecao ao excluir emite erro com a mensagem`() {
        iniciarComPontoDoDia()
        coEvery { fixture.excluirPontoUseCase(any<ExcluirPontoUseCase.Parametros>()) } throws IllegalStateException("x")
        fixture.agir(HomeAction.AbrirExclusaoModal(ponto))
        fixture.agir(HomeAction.ConfirmarExclusaoModal(7, "m"))
        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.MostrarErro("Erro ao excluir: x")), fixture.eventos)
    }

    @Test
    fun `modais de localizacao e foto abrem e fecham`() {
        iniciarComPontoDoDia()
        fixture.agir(HomeAction.AbrirLocalizacaoModal(ponto))
        assertNotNull(fixture.estado.localizacaoModal)
        fixture.agir(HomeAction.FecharLocalizacaoModal)
        assertNull(fixture.estado.localizacaoModal)

        fixture.agir(HomeAction.AbrirFotoModal(ponto))
        assertEquals(File("/dados/comprovantes").resolve("rel/foto.jpg").absolutePath, fixture.estado.fotoModal!!.fotoPath)
        fixture.agir(HomeAction.FecharFotoModal)
        assertNull(fixture.estado.fotoModal)
    }

    @Test
    fun `salvar foto editada converte para caminho relativo e marca a origem editada`() {
        iniciarComPontoDoDia()
        val base = File("/dados/comprovantes").absolutePath

        fixture.agir(HomeAction.SalvarFotoModal(7, "$base/novo/f.jpg"))

        coVerify { fixture.pontoRepository.atualizarFotoComprovante(7, "novo/f.jpg", FotoOrigem.EDITADA) }
        assertTrue(fixture.eventos.contains(HomeUiEvent.MostrarMensagem("Foto editada e salva com sucesso")))
    }

    @Test
    fun `salvar foto editada com falha emite erro`() {
        iniciarComPontoDoDia()
        coEvery { fixture.pontoRepository.atualizarFotoComprovante(any<Long>(), any<String>(), any<FotoOrigem>()) } throws IllegalStateException("x")
        fixture.agir(HomeAction.SalvarFotoModal(7, "rel/a.jpg"))
        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.MostrarErro("Erro ao salvar edição da foto")), fixture.eventos)
    }
}
