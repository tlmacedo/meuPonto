package br.com.tlmacedo.meuponto.presentation.screen.home

import org.junit.Before
import io.mockk.unmockkObject
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.just
import br.com.tlmacedo.meuponto.data.analytics.AnalyticsHelper
import br.com.tlmacedo.meuponto.presentation.components.diaMes
import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.TextoPonto
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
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

    @Before
    fun setUp() {
        // Registrar ponto loga no Analytics; sem o mock a exceção vaza para o teste seguinte.
        mockkObject(AnalyticsHelper)
        every { AnalyticsHelper.logPontoRegistrado(any()) } just runs
    }

    @After
    fun tearDown() {
        fixture.encerrar()
        unmockkObject(AnalyticsHelper)
    }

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

    private fun diaDisponivel(tipoAusencia: TipoAusencia? = null) {
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, any()) } answers {
            val dia = secondArg<LocalDate>()
            flowOf(ResumoDiaCompleto(data = dia, resumoDia = ResumoDia(data = dia, tipoAusencia = tipoAusencia)))
        }
    }

    private fun registroAceito() {
        coEvery { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) } answers {
            val p = firstArg<RegistrarPontoUseCase.Parametros>()
            RegistrarPontoUseCase.Resultado.Sucesso(
                Ponto(id = 90, empregoId = 5, dataHora = p.dataHora!!, horaConsiderada = p.dataHora!!.toLocalTime()),
                TextoPonto.REGISTRADA_AS.texto(TipoPonto.ENTRADA.texto(), "08:00"),
                TipoPonto.ENTRADA
            )
        }
    }

    private fun conferirAvisoDeDataDiferente(validar: Boolean) {
        comConfig(
            ConfiguracaoEmprego(
                empregoId = 5, habilitarNsr = true, fotoRegistrarPontoOcr = true, fotoValidarComprovante = validar
            )
        )
        val outraData = hoje.minusDays(3)
        abrirModalComFoto(listOf(PontoOcrResult(data = outraData, hora = LocalTime.of(17, 31))))

        val modal = fixture.estado.registrarPontoModal!!
        assertEquals(AvisoRegistro.DataDivergente(outraData, hoje, LocalTime.of(17, 31)), modal.aviso)
        assertEquals(hoje, modal.dataCompetencia)
        assertEquals(oito, modal.dataHora)
        assertFalse(modal.horaAutoFilled)
        assertEquals(uri, modal.fotoUri)
    }

    @Test
    fun `data diferente no comprovante abre o aviso com validacao ligada`() = conferirAvisoDeDataDiferente(true)

    @Test
    fun `data diferente no comprovante abre o aviso com validacao desligada`() = conferirAvisoDeDataDiferente(false)

    @Test
    fun `confirmar a data do comprovante vai para o dia e registra nele`() {
        val outraData = hoje.minusDays(3)
        diaDisponivel()
        registroAceito()
        abrirModalComFoto(listOf(PontoOcrResult(data = outraData, hora = LocalTime.of(17, 31))))

        fixture.agir(HomeAction.ConfirmarDataComprovante)

        assertEquals(outraData, fixture.estado.dataSelecionada)
        assertNull(fixture.estado.registrarPontoModal)
        coVerify(exactly = 1) {
            fixture.registrarPontoUseCase(match<RegistrarPontoUseCase.Parametros> {
                it.dataCompetencia == outraData && it.dataHora == outraData.atTime(17, 31)
            })
        }
    }

    @Test
    fun `confirmar a data em dia de ferias nao registra`() {
        val outraData = hoje.minusDays(3)
        diaDisponivel(TipoAusencia.Ferias)
        abrirModalComFoto(listOf(PontoOcrResult(data = outraData, hora = LocalTime.of(17, 31))))

        fixture.agir(HomeAction.ConfirmarDataComprovante)

        assertNull(fixture.estado.registrarPontoModal)
        coVerify(exactly = 0) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
        assertTrue(fixture.eventos.last() is HomeUiEvent.MostrarErro)
    }

    @Test
    fun `saida da jornada anterior registra como dia seguinte`() {
        val ontem = hoje.minusDays(1)
        diaDisponivel()
        registroAceito()
        coEvery { fixture.fotoComprovanteDao.buscarPorHash(any()) } returns null
        coEvery { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) } returns
                listOf(PontoOcrResult(data = hoje, hora = LocalTime.of(0, 40)))
        fixture.iniciar()
        fixture.agir(HomeAction.SelecionarData(ontem))
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(ontem.atTime(23, 0)))
        fixture.agir(HomeAction.AtualizarFotoRegistroModal(uri, FotoOrigem.GALERIA))
        assertTrue(fixture.estado.registrarPontoModal!!.aviso is AvisoRegistro.DiaSeguinte)

        fixture.agir(HomeAction.ConfirmarSaidaDiaSeguinte)

        coVerify(exactly = 1) {
            fixture.registrarPontoUseCase(match<RegistrarPontoUseCase.Parametros> {
                it.dataCompetencia == ontem && it.dataHora == hoje.atTime(0, 40)
            })
        }
    }

    @Test
    fun `cancelar a data do comprovante descarta a foto e mantem o modal`() {
        abrirModalComFoto(listOf(PontoOcrResult(data = hoje.minusDays(3), hora = LocalTime.of(17, 31))))

        fixture.agir(HomeAction.CancelarDataComprovante)

        val modal = fixture.estado.registrarPontoModal!!
        assertNull(modal.aviso)
        assertNull(modal.fotoUri)
        assertEquals(hoje, modal.dataCompetencia)
        assertEquals(oito, modal.dataHora)
    }

    @Test
    fun `data no futuro descarta a foto e avisa`() {
        abrirModalComFoto(listOf(PontoOcrResult(data = hoje.plusDays(1), hora = LocalTime.of(8, 5))))

        val modal = fixture.estado.registrarPontoModal!!
        assertEquals(AvisoRegistro.DataFutura(hoje.plusDays(1)), modal.aviso)
        assertNull(modal.fotoUri)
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
                TextoPonto.REGISTRADA_AS.texto(TipoPonto.ENTRADA.texto(), "08:00"),
                TipoPonto.ENTRADA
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
            listOf<HomeUiEvent>(HomeUiEvent.MostrarMensagem("Registrados 2 pontos.")),
            fixture.eventos
        )
        coVerify {
            fixture.agendarLembretesProximoEventoUseCase(
                empregoId = 5,
                dataHoraRegistrada = LocalDateTime.of(hoje, LocalTime.of(12, 0))
            )
        }
    }

    private val anteontem = hoje.minusDays(2)

    private fun loteDeDuasDatas() = listOf(
        PontoOcrResult(data = anteontem, hora = LocalTime.of(8, 0), nsr = "0001"),
        PontoOcrResult(data = hoje, hora = LocalTime.of(12, 0), nsr = "0002")
    )

    private fun ultimaMensagem() = (fixture.eventos.last() as HomeUiEvent.MostrarMensagem).mensagem

    @Test
    fun loteComDataDiferente_pedeUmaConfirmacao_eRegistraCadaUmNaSuaData() {
        diaDisponivel()
        registroAceito()
        abrirModalComFoto(loteDeDuasDatas())

        val aviso = fixture.estado.registrarPontoModal!!.aviso as AvisoRegistro.DatasNoLote
        assertEquals(listOf(anteontem), aviso.datas)
        coVerify(exactly = 0) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }

        fixture.agir(HomeAction.ConfirmarDataComprovante)

        assertNull(fixture.estado.registrarPontoModal)
        coVerify(exactly = 1) {
            fixture.registrarPontoUseCase(match<RegistrarPontoUseCase.Parametros> { it.dataHora == anteontem.atTime(8, 0) })
        }
        coVerify(exactly = 1) {
            fixture.registrarPontoUseCase(match<RegistrarPontoUseCase.Parametros> { it.dataHora == hoje.atTime(12, 0) })
        }
        // Mesmo formato do app: na virada do ano a data de anteontem ganha o ano.
        assertEquals("Registrados 2 pontos em ${diaMes(anteontem, hoje)}, ${diaMes(hoje, hoje)}.", ultimaMensagem())
    }

    @Test
    fun loteCancelado_naoRegistra() {
        abrirModalComFoto(loteDeDuasDatas())

        fixture.agir(HomeAction.CancelarDataComprovante)

        assertNull(fixture.estado.registrarPontoModal!!.aviso)
        assertNull(fixture.estado.registrarPontoModal!!.fotoUri)
        coVerify(exactly = 0) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
    }

    @Test
    fun loteComDoisProximos_resumoContaORecusado() {
        registroAceito()
        coEvery {
            fixture.registrarPontoUseCase(match<RegistrarPontoUseCase.Parametros> { it.nsr == "2" })
        } returns RegistrarPontoUseCase.Resultado.IntervaloMinimo(mockk())

        abrirModalComFoto(
            listOf(
                PontoOcrResult(hora = LocalTime.of(8, 0), nsr = "0001"),
                PontoOcrResult(hora = LocalTime.of(8, 2), nsr = "0002")
            )
        )

        assertEquals("Registrado 1 ponto. 1 a menos de 5 min de outro.", ultimaMensagem())
    }

    @Test
    fun loteComDataFutura_ignoraEConta() {
        registroAceito()
        abrirModalComFoto(
            listOf(
                PontoOcrResult(data = hoje, hora = LocalTime.of(8, 0)),
                PontoOcrResult(data = hoje.plusDays(1), hora = LocalTime.of(12, 0))
            )
        )

        assertNull(fixture.estado.registrarPontoModal)
        coVerify(exactly = 1) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
        assertEquals("Registrado 1 ponto. 1 com data no futuro.", ultimaMensagem())
    }

    @Test
    fun loteComFalhaDeLeitura_naoDerrubaEConta() {
        diaDisponivel()
        registroAceito()
        every { fixture.obterResumoDiaCompletoUseCase.observar(5, anteontem) } throws IllegalStateException("falha")
        abrirModalComFoto(loteDeDuasDatas())

        fixture.agir(HomeAction.ConfirmarDataComprovante)

        assertTrue(ultimaMensagem().endsWith(" 1 com erro ao registrar."))
    }

    @Test
    fun loteSemHoraLegivel_naoInventaHorario() {
        registroAceito()
        abrirModalComFoto(listOf(PontoOcrResult(hora = LocalTime.of(8, 0)), PontoOcrResult(nsr = "0002")))

        coVerify(exactly = 1) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
        assertEquals("Registrado 1 ponto. 1 sem hora legível.", ultimaMensagem())
    }

    @Test
    fun loteDeOutraEmpresa_eRecusadoSoComValidacaoLigada() {
        comConfig(
            ConfiguracaoEmprego(empregoId = 5, fotoRegistrarPontoOcr = true, fotoValidarComprovante = true)
        )
        registroAceito()
        val outro = "22.222.222/0001-22"
        abrirModalComFoto(
            listOf(
                PontoOcrResult(hora = LocalTime.of(8, 0), cnpj = outro),
                PontoOcrResult(hora = LocalTime.of(12, 0), cnpj = outro)
            )
        )

        coVerify(exactly = 0) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
        assertEquals(
            HomeUiEvent.MostrarErro("Nenhum comprovante válido encontrado na imagem."),
            fixture.eventos.last()
        )
    }

    @Test
    fun loteEmDiaDeFerias_naoRegistraEConta() {
        diaDisponivel(TipoAusencia.Ferias)
        registroAceito()
        abrirModalComFoto(loteDeDuasDatas())

        fixture.agir(HomeAction.ConfirmarDataComprovante)

        coVerify(exactly = 1) { fixture.registrarPontoUseCase(any<RegistrarPontoUseCase.Parametros>()) }
        assertTrue(ultimaMensagem().endsWith(" 1 em dia sem registro (férias ou falta)."))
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
