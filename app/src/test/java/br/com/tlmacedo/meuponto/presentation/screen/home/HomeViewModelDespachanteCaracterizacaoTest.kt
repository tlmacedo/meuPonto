package br.com.tlmacedo.meuponto.presentation.screen.home

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.PontoOcrResult
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.every
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Caracteriza o roteamento do [HomeDespachanteDeAcoes]: ações do `when` sem cobertura nos demais
 * testes, a prioridade de destino das fotos e a construção do [HomeViewModel].
 *
 * Cada teste afirma o efeito concreto (estado, eventos ou chamada no mock) para que uma linha
 * trocada ao mover o `when` (ex.: apontar para outra função) faça o teste falhar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelDespachanteCaracterizacaoTest {

    private val dia = LocalDate.of(2026, 3, 10)
    private val uri = mockk<Uri>()
    private val emprego = Emprego(id = 5, nome = "Empresa", cnpj = "11.111.111/0001-11")
    private val ponto = Ponto(
        id = 7,
        empregoId = 5,
        dataHora = LocalDateTime.of(dia, LocalTime.of(8, 0)),
        horaConsiderada = LocalTime.of(8, 0)
    )

    // OCR desligado por padrão: os testes de roteamento não dependem do processamento da foto.
    private var fixture = HomeViewModelFixture(
        empregoAtivo = emprego,
        configuracao = ConfiguracaoEmprego(empregoId = 5, fotoRegistrarPontoOcr = false)
    )

    private fun comOcr() {
        fixture = HomeViewModelFixture(
            empregoAtivo = emprego,
            configuracao = ConfiguracaoEmprego(empregoId = 5, habilitarNsr = true, fotoRegistrarPontoOcr = true)
        )
    }

    @After
    fun tearDown() = fixture.encerrar()

    private fun ausencia(id: Long = 1, tipo: TipoAusencia = TipoAusencia.Folga) =
        Ausencia(id = id, empregoId = 5, tipo = tipo, dataInicio = dia)

    /** O estado é privado no ViewModel e nenhuma ação preenche `cameraUri`; ajusta por reflexão só no teste. */
    @Suppress("UNCHECKED_CAST")
    private fun alterarEstado(bloco: (HomeUiState) -> HomeUiState) {
        val campo = HomeViewModel::class.java.getDeclaredField("_uiState")
        campo.isAccessible = true
        (campo.get(fixture.viewModel) as MutableStateFlow<HomeUiState>).update(bloco)
    }

    private fun iniciarNoDia(antes: HomeViewModelFixture.() -> Unit = {}) {
        coEvery { fixture.fotoComprovanteDao.buscarPorHash(any()) } returns null
        fixture.iniciar(antes)
        fixture.agir(HomeAction.SelecionarData(dia))
    }

    // ── 1. Ações sem teste direto ─────────────────────────────────────────────

    @Test
    fun `RegistrarPontoAgora abre o modal de registro na data selecionada`() {
        iniciarNoDia()
        fixture.agir(HomeAction.RegistrarPontoAgora)

        val modal = fixture.estado.registrarPontoModal
        assertNotNull(modal)
        assertEquals(dia, modal!!.dataHora.toLocalDate())
        assertEquals(dia, modal.dataCompetencia)
        io.mockk.verify {
            fixture.calcularResumoDiaUseCase(
                pontos = any(),
                data = dia,
                horarioDiaSemana = any(),
                tipoAusencia = any()
            )
        }
        // Não é o ramo manual: o modal não abre com a hora de um time picker já aberto.
        assertFalse(modal.showTimePicker)
    }

    @Test
    fun `FecharExclusaoModal fecha so a exclusao e mantem a edicao aberta`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.AbrirExclusaoModal(ponto))
        assertNotNull(fixture.estado.exclusaoModal)

        fixture.agir(HomeAction.FecharExclusaoModal)

        assertNull(fixture.estado.exclusaoModal)
        assertNotNull(fixture.estado.edicaoModal)
    }

    @Test
    fun `ReprocessarOcrEdicaoModal roda o OCR de novo com a foto da edicao`() {
        comOcr()
        coEvery { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) } returns
            listOf(PontoOcrResult(hora = LocalTime.of(8, 1)))
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.AtualizarFotoEdicaoModal(uri, FotoOrigem.GALERIA))
        coVerify(exactly = 1) { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) }

        fixture.agir(HomeAction.ReprocessarOcrEdicaoModal)

        coVerify(exactly = 2) { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) }
        assertEquals(FotoOrigem.GALERIA, fixture.estado.edicaoModal?.fotoOrigem)
    }

    @Test
    fun `ReprocessarOcrEdicaoModal sem foto nao chama o OCR`() {
        comOcr()
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))

        fixture.agir(HomeAction.ReprocessarOcrEdicaoModal)

        coVerify(exactly = 0) { fixture.ocrService.extrairDadosMultiplosComprovantes(any(), any(), any()) }
    }

    @Test
    fun `ReprocessarOcrRegistroModal reenvia a foto do registro com a mesma origem`() {
        comOcr()
        coEvery { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) } returns emptyList()
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(LocalDateTime.of(dia, LocalTime.of(8, 0))))
        fixture.agir(HomeAction.AtualizarFotoRegistroModal(uri, FotoOrigem.CAMERA))
        coVerify(exactly = 1) { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) }

        fixture.agir(HomeAction.ReprocessarOcrRegistroModal)

        coVerify(exactly = 2) { fixture.ocrService.extrairDadosMultiplosComprovantes(uri, any(), 5L) }
        assertEquals(uri, fixture.estado.registrarPontoModal?.fotoUri)
        assertEquals(FotoOrigem.CAMERA, fixture.estado.registrarPontoModal?.fotoOrigem)
    }

    @Test
    fun `ReprocessarOcrRegistroModal sem foto nao chama o OCR`() {
        comOcr()
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(LocalDateTime.of(dia, LocalTime.of(8, 0))))

        fixture.agir(HomeAction.ReprocessarOcrRegistroModal)

        coVerify(exactly = 0) { fixture.ocrService.extrairDadosMultiplosComprovantes(any(), any(), any()) }
    }

    @Test
    fun `AtualizarHora troca a hora atual do estado pela hora do relogio`() {
        iniciarNoDia()
        val marcador = LocalTime.of(0, 0, 0, 1)
        alterarEstado { it.copy(horaAtual = marcador) }
        assertEquals(marcador, fixture.estado.horaAtual)

        fixture.agir(HomeAction.AtualizarHora)

        assertNotEquals(marcador, fixture.estado.horaAtual)
    }

    @Test
    fun `FecharTimePickerRegistroModal fecha so o seletor de hora do modal de registro`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(LocalDateTime.of(dia, LocalTime.of(8, 0))))
        fixture.agir(HomeAction.AbrirTimePickerRegistroModal)
        fixture.agir(HomeAction.AbrirTimePickerDialog)
        assertTrue(fixture.estado.registrarPontoModal!!.showTimePicker)

        fixture.agir(HomeAction.FecharTimePickerRegistroModal)

        assertFalse(fixture.estado.registrarPontoModal!!.showTimePicker)
        assertTrue(fixture.estado.showTimePickerDialog)
    }

    @Test
    fun `SolicitarRemocaoImagemAusencia guarda a ausencia so para remover a imagem`() {
        iniciarNoDia()
        val a = ausencia(id = 3)

        fixture.agir(HomeAction.SolicitarRemocaoImagemAusencia(a))

        assertEquals(a, fixture.estado.ausenciaParaRemoverImagem)
        assertNull(fixture.estado.ausenciaParaExcluir)
        assertNull(fixture.estado.ausenciaParaAdicionarImagem)
    }

    @Test
    fun `ExcluirAusencia pede confirmacao de exclusao sem apagar nada`() {
        iniciarNoDia()
        val a = ausencia(id = 3)

        fixture.agir(HomeAction.ExcluirAusencia(a))

        assertEquals(a, fixture.estado.ausenciaParaExcluir)
        assertEquals(0, fixture.estado.documentosDaAusenciaParaExcluir)
        assertNull(fixture.estado.ausenciaParaRemoverImagem)
        coVerify(exactly = 0) { fixture.excluirAusenciaUseCase(any<Ausencia>()) }
    }

    @Test
    fun `ExcluirAusencia de ferias traz a contagem de documentos para a confirmacao`() {
        coEvery { fixture.contarDocumentosFeriasUseCase(9) } returns 3
        iniciarNoDia()
        val ferias = ausencia(id = 9, tipo = TipoAusencia.Ferias)

        fixture.agir(HomeAction.ExcluirAusencia(ferias))

        assertEquals(ferias, fixture.estado.ausenciaParaExcluir)
        assertEquals(3, fixture.estado.documentosDaAusenciaParaExcluir)
    }

    // ── 2. Prioridade de roteamento das fotos ─────────────────────────────────
    // Cadeia: modal de registro, depois edição, depois ausência, depois comprovante avulso.

    private fun abrirRegistro() =
        fixture.agir(HomeAction.AbrirRegistrarPontoModal(LocalDateTime.of(dia, LocalTime.of(9, 0))))

    @Test
    fun `SelecionarFotoComprovante com registro aberto manda a foto ao registro mesmo com edicao e ausencia`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.AdicionarImagemAusenciaGaleria(ausencia()))
        abrirRegistro()

        fixture.agir(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.GALERIA))

        assertEquals(uri, fixture.estado.registrarPontoModal?.fotoUri)
        assertNull(fixture.estado.edicaoModal?.fotoUri)
        assertNotNull(fixture.estado.ausenciaParaAdicionarImagem)
        coVerify(exactly = 0) { fixture.salvarImagemAusenciaUseCase(any(), any()) }
    }

    @Test
    fun `SelecionarFotoComprovante sem registro manda a foto a edicao antes da ausencia`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.AdicionarImagemAusenciaGaleria(ausencia()))

        fixture.agir(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.GALERIA))

        assertEquals(uri, fixture.estado.edicaoModal?.fotoUri)
        assertEquals(FotoOrigem.GALERIA, fixture.estado.edicaoModal?.fotoOrigem)
        assertNotNull(fixture.estado.ausenciaParaAdicionarImagem)
        coVerify(exactly = 0) { fixture.salvarImagemAusenciaUseCase(any(), any()) }
    }

    @Test
    fun `SelecionarFotoComprovante sem modais manda a foto a ausencia pendente`() {
        val a = ausencia(id = 4)
        iniciarNoDia()
        fixture.agir(HomeAction.AdicionarImagemAusenciaGaleria(a))

        fixture.agir(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.GALERIA))

        coVerify(exactly = 1) { fixture.salvarImagemAusenciaUseCase(uri, a) }
        assertNull(fixture.estado.ausenciaParaAdicionarImagem)
    }

    @Test
    fun `SelecionarFotoComprovante sem nenhum destino cai no comprovante avulso e so fecha o dialogo`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirFotoSourceDialog)
        assertTrue(fixture.estado.showFotoSourceDialog)

        fixture.agir(HomeAction.SelecionarFotoComprovante(uri, FotoOrigem.GALERIA))

        assertFalse(fixture.estado.showFotoSourceDialog)
        assertNull(fixture.estado.registrarPontoModal)
        assertNull(fixture.estado.edicaoModal)
        coVerify(exactly = 0) { fixture.salvarImagemAusenciaUseCase(any(), any()) }
    }

    @Test
    fun `ConfirmarFotoCamera com registro aberto manda a URI da camera ao registro`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.AdicionarImagemAusenciaCamera(ausencia()))
        abrirRegistro()
        alterarEstado { it.copy(cameraUri = uri) }

        fixture.agir(HomeAction.ConfirmarFotoCamera)

        assertEquals(uri, fixture.estado.registrarPontoModal?.fotoUri)
        assertEquals(FotoOrigem.CAMERA, fixture.estado.registrarPontoModal?.fotoOrigem)
        assertNull(fixture.estado.edicaoModal?.fotoUri)
        coVerify(exactly = 0) { fixture.salvarImagemAusenciaUseCase(any(), any()) }
    }

    @Test
    fun `ConfirmarFotoCamera sem registro manda a URI da camera a edicao antes da ausencia`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirEdicaoModal(ponto))
        fixture.agir(HomeAction.AdicionarImagemAusenciaCamera(ausencia()))
        alterarEstado { it.copy(cameraUri = uri) }

        fixture.agir(HomeAction.ConfirmarFotoCamera)

        assertEquals(uri, fixture.estado.edicaoModal?.fotoUri)
        assertEquals(FotoOrigem.CAMERA, fixture.estado.edicaoModal?.fotoOrigem)
        assertNotNull(fixture.estado.ausenciaParaAdicionarImagem)
        coVerify(exactly = 0) { fixture.salvarImagemAusenciaUseCase(any(), any()) }
    }

    @Test
    fun `ConfirmarFotoCamera sem modais manda a URI da camera a ausencia pendente`() {
        val a = ausencia(id = 4)
        iniciarNoDia()
        fixture.agir(HomeAction.AdicionarImagemAusenciaCamera(a))
        alterarEstado { it.copy(cameraUri = uri) }

        fixture.agir(HomeAction.ConfirmarFotoCamera)

        coVerify(exactly = 1) { fixture.salvarImagemAusenciaUseCase(uri, a) }
        assertNull(fixture.estado.ausenciaParaAdicionarImagem)
    }

    @Test
    fun `ConfirmarFotoCamera sem nenhum destino cai no comprovante avulso e fecha o dialogo`() {
        iniciarNoDia()
        fixture.agir(HomeAction.AbrirFotoSourceDialog)
        alterarEstado { it.copy(cameraUri = uri) }

        fixture.agir(HomeAction.ConfirmarFotoCamera)

        assertFalse(fixture.estado.showFotoSourceDialog)
        assertNull(fixture.estado.registrarPontoModal)
        assertNull(fixture.estado.edicaoModal)
        coVerify(exactly = 0) { fixture.salvarImagemAusenciaUseCase(any(), any()) }
    }

    // ── 3. Fumaça da construção do HomeViewModel ──────────────────────────────

    @Test
    fun `construir o ViewModel entrega o estado inicial e consulta as fontes do init`() {
        every { fixture.listarEmpregosUseCase.observarAtivos() } returns flowOf(emptyList())
        coEvery { fixture.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(5L, any()) } returns 90
        every { fixture.obterResumoDiaCompletoUseCase.observar(5L, any()) } returns flowOf(
            ResumoDiaCompleto(data = dia, resumoDia = ResumoDia(data = dia), pontos = listOf(ponto))
        )

        fixture.iniciar()

        val estado = fixture.estado
        // Estado inicial: sem modais, diálogos, erro nem eventos.
        assertNull(estado.registrarPontoModal)
        assertNull(estado.edicaoModal)
        assertNull(estado.exclusaoModal)
        assertNull(estado.ausenciaParaExcluir)
        assertNull(estado.ausenciaParaAdicionarImagem)
        assertFalse(estado.showFotoSourceDialog)
        assertFalse(estado.showCameraCapture)
        assertNull(estado.erro)
        assertTrue(fixture.eventos.isEmpty())
        // Fontes do init: emprego, lista de empregos, pontos do dia e saldo do banco de horas.
        assertEquals(emprego, estado.empregoAtivo)
        assertTrue(estado.empregosDisponiveis.isEmpty())
        assertFalse(estado.isLoadingEmpregos)
        assertEquals(listOf(ponto), estado.pontosHoje)
        assertEquals(90L, estado.bancoHoras.saldoTotal.toMinutes())
        io.mockk.verify { fixture.authRepository.observarUsuarioLogado() }
        io.mockk.verify { fixture.obterEmpregoAtivoUseCase.observar() }
        io.mockk.verify { fixture.listarEmpregosUseCase.observarAtivos() }
        io.mockk.verify { fixture.obterResumoDiaCompletoUseCase.observar(5L, any()) }
        coVerify { fixture.calcularBancoHorasUseCase.calcularBancoHistoricoAteData(5L, any()) }
    }
}
