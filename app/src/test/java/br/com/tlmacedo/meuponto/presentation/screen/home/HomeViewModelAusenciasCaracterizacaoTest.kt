package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Caracteriza ausências na Home: anexos de imagem, feriados, navegação e recálculo por observação. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelAusenciasCaracterizacaoTest {

    private val emprego = Emprego(id = 5, nome = "Empresa")
    private val fixture = HomeViewModelFixture(empregoAtivo = emprego)
    private val hoje = LocalDate.now()

    private fun ausencia(id: Long = 1, imagem: String? = null) =
        Ausencia(id = id, empregoId = 5, tipo = TipoAusencia.Folga, dataInicio = hoje, imagemUri = imagem)

    @After
    fun tearDown() = fixture.encerrar()

    @Test
    fun `adicionar imagem pela camera ou galeria guarda a ausencia e abre o fluxo correto`() {
        fixture.iniciar()
        val a = ausencia()

        fixture.agir(HomeAction.AdicionarImagemAusenciaCamera(a))
        assertEquals(a, fixture.estado.ausenciaParaAdicionarImagem)
        assertTrue(fixture.estado.showCameraCapture)

        fixture.agir(HomeAction.FecharCameraCapture)
        assertNull(fixture.estado.ausenciaParaAdicionarImagem)

        fixture.agir(HomeAction.AdicionarImagemAusenciaGaleria(a))
        assertTrue(fixture.estado.showFotoSourceDialog)

        fixture.agir(HomeAction.AdicionarAnexoAusencia(a))
        assertTrue(fixture.estado.showCameraCapture)
    }

    @Test
    fun `ver anexo sem comprovante avisa e com comprovante resolve o caminho`() {
        every { fixture.comprovanteImageStorage.appContext } returns fixture.context
        every { fixture.context.filesDir } returns File("/dados")
        fixture.iniciar()

        fixture.agir(HomeAction.VerAnexoAusencia(ausencia()))
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Esta ausência não possui comprovante.")),
            fixture.eventos
        )

        val comImagem = ausencia(imagem = "a.jpg")
        fixture.agir(HomeAction.VerAnexoAusencia(comImagem))
        assertEquals(comImagem, fixture.estado.ausenciaParaVisualizarAnexo)
        assertEquals(File("/dados", "comprovantes/a.jpg").absolutePath, fixture.estado.ausenciaAnexoPathResolvido)

        val externa = ausencia(imagem = "content://x/1")
        fixture.agir(HomeAction.VerAnexoAusencia(externa))
        assertEquals("content://x/1", fixture.estado.ausenciaAnexoPathResolvido)

        fixture.agir(HomeAction.FecharVisualizacaoAnexoAusencia)
        assertNull(fixture.estado.ausenciaParaVisualizarAnexo)
        assertNull(fixture.estado.ausenciaAnexoPathResolvido)
    }

    @Test
    fun `remover imagem pede confirmacao e confirmar limpa a imagem da ausencia`() {
        fixture.iniciar()
        val a = ausencia(imagem = "a.jpg")

        fixture.agir(HomeAction.RemoverImagemAusencia(a))
        assertEquals(a, fixture.estado.ausenciaParaRemoverImagem)
        fixture.agir(HomeAction.CancelarRemocaoImagemAusencia)
        assertNull(fixture.estado.ausenciaParaRemoverImagem)

        fixture.agir(HomeAction.ConfirmarRemocaoImagemAusencia(a))
        coVerify { fixture.ausenciaRepository.atualizar(a.copy(imagemUri = null)) }
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Comprovante removido com sucesso.")),
            fixture.eventos
        )
    }

    @Test
    fun `falha ao remover imagem avisa`() {
        coEvery { fixture.ausenciaRepository.atualizar(any()) } throws IllegalStateException("x")
        fixture.iniciar()
        fixture.agir(HomeAction.ConfirmarRemocaoImagemAusencia(ausencia(imagem = "a.jpg")))
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Erro ao remover comprovante.")),
            fixture.eventos
        )
    }

    @Test
    fun `foto nova de ausencia e salva, enfileirada para nuvem e avisada`() {
        val uri = mockk<Uri>()
        val a = ausencia(id = 4)
        coEvery { fixture.salvarImagemAusenciaUseCase(uri, a) } returns "rel.jpg"
        fixture.iniciar()
        fixture.agir(HomeAction.AdicionarImagemAusenciaCamera(a))

        fixture.agir(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.CAMERA))

        coVerify { fixture.ausenciaRepository.atualizarImagemUri(4, "rel.jpg", FotoOrigem.CAMERA) }
        coVerify { fixture.cloudSyncQueueDao.inserir(any()) }
        coVerify { fixture.cloudImageSyncScheduler.enqueueIfAutomaticBackupEnabled() }
        assertNull(fixture.estado.ausenciaParaAdicionarImagem)
        assertFalse(fixture.estado.showCameraCapture)
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Comprovante salvo com sucesso.")),
            fixture.eventos
        )
    }

    @Test
    fun `falha ao salvar foto de ausencia avisa`() {
        val uri = mockk<Uri>()
        val a = ausencia(id = 4)
        coEvery { fixture.salvarImagemAusenciaUseCase(uri, a) } returns null
        fixture.iniciar()
        fixture.agir(HomeAction.AdicionarImagemAusenciaCamera(a))
        fixture.agir(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.GALERIA))
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Erro ao salvar comprovante.")),
            fixture.eventos
        )
    }

    @Test
    fun `imagem editada da ausencia usa o nome do arquivo quando esta na pasta de comprovantes`() {
        every { fixture.context.filesDir } returns File("/dados")
        fixture.iniciar()

        fixture.agir(HomeAction.SalvarImagemEditadaAusencia(3, "/dados/comprovantes/e.jpg"))
        coVerify { fixture.ausenciaRepository.atualizarImagemUri(3, "e.jpg", FotoOrigem.EDITADA) }

        fixture.agir(HomeAction.SalvarImagemEditadaAusencia(3, "/outro/x.jpg"))
        coVerify { fixture.ausenciaRepository.atualizarImagemUri(3, File("/outro/x.jpg").absolutePath, FotoOrigem.EDITADA) }

        assertEquals(2, fixture.eventos.count { it == HomeUiEvent.MostrarMensagem("Imagem atualizada") })
    }

    @Test
    fun `navegacoes de ausencia e feriado emitem os eventos`() {
        val feriado = mockk<Feriado>(relaxed = true)
        every { feriado.id } returns 8
        fixture.iniciar()

        fixture.agir(HomeAction.AdicionarAusencia)
        fixture.agir(HomeAction.AdicionarFeriado)
        fixture.agir(HomeAction.EditarFeriado(feriado))
        fixture.agir(HomeAction.EditarAusencia(ausencia(id = 2)))
        fixture.agir(HomeAction.EditarImagemAusencia(ausencia(id = 2)))

        assertEquals(
            listOf(
                HomeUiEvent.NavegarParaNovaAusencia(hoje.toString()),
                HomeUiEvent.NavegarParaNovoFeriado(hoje.toString()),
                HomeUiEvent.NavegarParaEditarFeriado(8),
                HomeUiEvent.NavegarParaEditarAusencia(2),
                HomeUiEvent.NavegarParaEditorImagemAusencia(2)
            ),
            fixture.eventos
        )
    }

    @Test
    fun `excluir feriado remove, recarrega e avisa`() {
        val feriado = mockk<Feriado>(relaxed = true)
        fixture.iniciar()

        fixture.agir(HomeAction.ExcluirFeriado(feriado))

        coVerify { fixture.feriadoRepository.excluir(feriado) }
        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Feriado excluído")), fixture.eventos)
    }

    @Test
    fun `falha ao excluir feriado limpa os indicadores e mostra o erro inline`() {
        val feriado = mockk<Feriado>(relaxed = true)
        coEvery { fixture.feriadoRepository.excluir(any()) } throws IllegalStateException("sem rede")
        fixture.iniciar()

        fixture.agir(HomeAction.ExcluirFeriado(feriado))

        assertEquals("sem rede", fixture.estado.erro)
        assertFalse(fixture.estado.isResumoDiaCalculando)
        assertFalse(fixture.estado.isBancoHorasCalculando)
    }

    @Test
    fun `confirmar exclusao com erro avisa e mantem a confirmacao aberta`() {
        val a = ausencia(id = 6)
        coEvery { fixture.excluirAusenciaUseCase(a) } returns ResultadoExcluirAusencia.Erro(TextoAusencia.ID_INVALIDO.texto())
        fixture.iniciar()
        fixture.agir(HomeAction.SolicitarExcluirAusencia(a))

        fixture.agir(HomeAction.ConfirmarExcluirAusencia(a))
        assertEquals(a, fixture.estado.ausenciaParaExcluir)
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Erro ao excluir ausência.")),
            fixture.eventos
        )

        fixture.agir(HomeAction.CancelarExcluirAusencia)
        assertNull(fixture.estado.ausenciaParaExcluir)
    }

    @Test
    fun `mudanca nas ausencias do emprego dispara novo calculo da Home sem repetir a primeira emissao`() {
        val ausencias = MutableStateFlow(emptyList<Ausencia>())
        fixture.iniciar { every { ausenciaRepository.observarPorEmprego(5) } returns ausencias }
        coVerify(exactly = 1) { fixture.configuracaoEmpregoRepository.buscarPorEmpregoId(5) }

        clearMocks(fixture.obterResumoDiaCompletoUseCase, answers = false)
        ausencias.value = listOf(ausencia(id = 9))
        fixture.rodar()

        coVerify(atLeast = 1) { fixture.obterResumoDiaCompletoUseCase.observar(5, hoje) }
    }

    @Test
    fun `sem ausencias a contagem regressiva de ferias fica vazia`() {
        fixture.iniciar()
        assertNull(fixture.estado.feriasCountdown)
    }
}
