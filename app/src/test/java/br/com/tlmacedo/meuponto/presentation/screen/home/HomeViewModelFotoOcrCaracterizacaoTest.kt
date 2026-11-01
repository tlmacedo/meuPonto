package br.com.tlmacedo.meuponto.presentation.screen.home

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Caracteriza o fluxo de foto do comprovante: diálogos, OCR no registro/edição e múltiplos comprovantes. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelFotoOcrCaracterizacaoTest {

    private val hoje = LocalDate.now()
    private val oito = LocalDateTime.of(hoje, LocalTime.of(8, 0))
    private val uri = mockk<Uri>()

    private val emprego = Emprego(id = 5, nome = "Empresa", cnpj = "11.111.111/0001-11")
    private var fixture = HomeViewModelFixture(
        empregoAtivo = emprego,
        configuracao = ConfiguracaoEmprego(empregoId = 5, habilitarNsr = true, fotoRegistrarPontoOcr = true)
    )

    private fun comConfig(config: ConfiguracaoEmprego) {
        fixture = HomeViewModelFixture(empregoAtivo = emprego, configuracao = config)
    }

    @After
    fun tearDown() = fixture.encerrar()

    private fun abrirModalComFoto(resultados: List<PontoOcrResult>) {
        coEvery { fixture.fotoComprovanteDao.buscarPorHash(any()) } returns null
        coEvery { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) } returns resultados
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(oito))
        fixture.agir(HomeAction.AtualizarFotoRegistroModal(uri, FotoOrigem.GALERIA))
    }

    @Test
    fun `dialogos de origem da foto e captura da camera alternam suas flags`() {
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirFotoSourceDialog)
        assertTrue(fixture.estado.showFotoSourceDialog)
        fixture.agir(HomeAction.FecharFotoSourceDialog)
        assertFalse(fixture.estado.showFotoSourceDialog)

        fixture.agir(HomeAction.AbrirFotoSourceDialog)
        fixture.agir(HomeAction.AbrirCameraCapture)
        assertTrue(fixture.estado.showCameraCapture)
        assertFalse(fixture.estado.showFotoSourceDialog)
        fixture.agir(HomeAction.FecharCameraCapture)
        assertFalse(fixture.estado.showCameraCapture)
    }

    @Test
    fun `diretorio de comprovantes devolve nulo quando o armazenamento falha`() {
        fixture.iniciar()
        every { fixture.comprovanteImageStorage.getComprovantesDirectory() } throws IllegalStateException("x")
        assertNull(fixture.viewModel.getComprovantesDirectory())
        every { fixture.comprovanteImageStorage.getComprovantesDirectory() } returns File("/c")
        assertEquals(File("/c"), fixture.viewModel.getComprovantesDirectory())
    }

    @Test
    fun `selecionar foto da galeria com o modal de registro aberto aplica a foto e fecha o dialogo`() {
        comConfig(ConfiguracaoEmprego(empregoId = 5))
        coEvery { fixture.fotoComprovanteDao.buscarPorHash(any()) } returns null
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(oito))
        fixture.agir(HomeAction.AbrirFotoSourceDialog)

        fixture.agir(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.GALERIA))

        val modal = fixture.estado.registrarPontoModal!!
        assertEquals(uri, modal.fotoUri)
        assertEquals(FotoOrigem.GALERIA, modal.fotoOrigem)
        assertFalse(fixture.estado.showFotoSourceDialog)
        assertFalse(modal.isProcessingOcr)
    }

    @Test
    fun `OCR sem resultado marca falha e avisa`() {
        abrirModalComFoto(emptyList())

        assertTrue(fixture.estado.registrarPontoModal!!.ocrFalhou)
        assertFalse(fixture.estado.registrarPontoModal!!.isProcessingOcr)
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Não foi possível extrair dados automaticamente.")),
            fixture.eventos
        )
    }

    @Test
    fun `OCR com um comprovante preenche NSR e hora e resume os dados extraidos`() {
        abrirModalComFoto(listOf(PontoOcrResult(nsr = "000123", hora = LocalTime.of(8, 5), confianca = 0.9f)))

        val modal = fixture.estado.registrarPontoModal!!
        assertEquals("123", modal.nsr)
        assertTrue(modal.nsrAutoFilled)
        assertTrue(modal.horaAutoFilled)
        assertFalse(modal.dataAutoFilled)
        assertEquals(LocalDateTime.of(hoje, LocalTime.of(8, 5)), modal.dataHora)
        assertTrue(modal.ocrSucesso)
        assertFalse(modal.isProcessingOcr)
        assertEquals(0.9f, modal.confianca, 0f)
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Hora: 08:05 • NSR: 000123")),
            fixture.eventos
        )
    }

    @Test
    fun `validacao de comprovante rejeita data diferente do dia e descarta a foto`() {
        comConfig(
            ConfiguracaoEmprego(
                empregoId = 5, habilitarNsr = true, fotoRegistrarPontoOcr = true, fotoValidarComprovante = true
            )
        )
        val outraData = hoje.minusDays(3)
        abrirModalComFoto(listOf(PontoOcrResult(data = outraData)))

        assertNull(fixture.estado.registrarPontoModal!!.fotoUri)
        assertEquals(
            listOf<HomeUiEvent>(
                HomeUiEvent.MostrarErro(
                    "COMPROVANTE INVÁLIDO\n\nA data extraída (${outraData.format(
                        br.com.tlmacedo.meuponto.util.DateFormatters.DATA
                    )}) não corresponde ao dia selecionado."
                )
            ),
            fixture.eventos
        )
    }

    @Test
    fun `validacao de comprovante rejeita CNPJ de outra empresa`() {
        comConfig(
            ConfiguracaoEmprego(
                empregoId = 5, habilitarNsr = true, fotoRegistrarPontoOcr = true, fotoValidarComprovante = true
            )
        )
        abrirModalComFoto(listOf(PontoOcrResult(cnpj = "22.222.222/0001-22")))

        assertNull(fixture.estado.registrarPontoModal!!.fotoUri)
        assertEquals(
            listOf<HomeUiEvent>(
                HomeUiEvent.MostrarErro(
                    "COMPROVANTE INVÁLIDO\n\nEste comprovante pertence a outra empresa (CNPJ: 22.222.222/0001-22)."
                )
            ),
            fixture.eventos
        )
    }

    @Test
    fun `varios comprovantes na mesma imagem registram cada ponto e fecham o modal`() {
        coEvery { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) } answers {
            val p = firstArg<RegistrarPontoUseCase.Parametros>()
            RegistrarPontoUseCase.Resultado.Sucesso(
                Ponto(id = 90, empregoId = 5, dataHora = p.dataHora!!, horaConsiderada = p.dataHora!!.toLocalTime()),
                "ok"
            )
        }
        abrirModalComFoto(
            listOf(
                PontoOcrResult(hora = LocalTime.of(8, 0), nsr = "0001"),
                PontoOcrResult(hora = LocalTime.of(12, 0), nsr = "0002")
            )
        )

        assertNull(fixture.estado.registrarPontoModal)
        coVerify(exactly = 2) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
        coVerify {
            fixture.registrarPontoUseCase(match<RegistrarPontoUseCase.Parametros> { it.nsr == "1" })
        }
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Registrados 2 pontos com sucesso.")),
            fixture.eventos
        )
        coVerify {
            fixture.agendarLembretesProximoEventoUseCase(
                empregoId = 5,
                dataHoraRegistrada = LocalDateTime.of(hoje, LocalTime.of(12, 0))
            )
        }
    }

    @Test
    fun `foto na edicao sem resultado de OCR encerra o processamento e avisa`() {
        val ponto = Ponto(id = 7, empregoId = 5, dataHora = oito, horaConsiderada = oito.toLocalTime())
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, hoje) } returns
            flowOf(ResumoDiaCompleto(data = hoje, resumoDia = ResumoDia(data = hoje), pontos = listOf(ponto)))
        coEvery { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) } returns emptyList()
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.AtualizarFotoEdicaoModal(uri, FotoOrigem.CAMERA))

        val modal = fixture.estado.edicaoModal!!
        assertEquals(uri, modal.fotoUri)
        assertEquals(FotoOrigem.CAMERA, modal.fotoOrigem)
        assertFalse(modal.isProcessingOcr)
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Não foi possível extrair dados automaticamente.")),
            fixture.eventos
        )
    }

    @Test
    fun `foto na edicao com OCR preenche o NSR do ponto`() {
        val ponto = Ponto(id = 7, empregoId = 5, dataHora = oito, horaConsiderada = oito.toLocalTime())
        coEvery { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) } returns
            listOf(PontoOcrResult(nsr = "0099", hora = LocalTime.of(8, 7)))
        fixture.iniciar()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.AtualizarFotoEdicaoModal(uri, FotoOrigem.GALERIA))

        val modal = fixture.estado.edicaoModal!!
        assertTrue(modal.ocrSucesso)
        assertEquals("99", modal.ponto.nsr)
        assertTrue(modal.ponto.nsrAutoFilled)
        assertEquals(LocalDateTime.of(hoje, LocalTime.of(8, 7)), modal.ponto.dataHora)
        assertEquals(
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Dados extraídos com sucesso!")),
            fixture.eventos
        )
    }
}
