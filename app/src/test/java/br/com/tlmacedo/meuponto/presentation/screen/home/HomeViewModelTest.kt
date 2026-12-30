package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosAjuste
import android.content.Context
import androidx.lifecycle.ViewModelStore
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.DeveExibirAvaliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesProximoEventoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val registrarPontoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase>(relaxed = true)
    private val obterPontosDoDiaUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterPontosDoDiaUseCase>(relaxed = true)
    private val calcularResumoDiaUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularResumoDiaUseCase>(relaxed = true)
    private val calcularBancoHorasUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase>(relaxed = true)
    private val calcularPrevisaoPontosUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularPrevisaoPontosUseCase>(relaxed = true)
    private val determinarProximoTipoPontoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.DeterminarProximoTipoPontoUseCase>(
            relaxed = true
        )
    private val excluirPontoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase>(relaxed = true)
    private val obterEmpregoAtivoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase>(relaxed = true)
    private val listarEmpregosUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.emprego.ListarEmpregosUseCase>(relaxed = true)
    private val trocarEmpregoAtivoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.emprego.TrocarEmpregoAtivoUseCase>(relaxed = true)
    private val buscarAusenciaPorDataUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.BuscarAusenciaPorDataUseCase>(
            relaxed = true
        )
    private val horarioDiaSemanaRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository>(relaxed = true)
    private val versaoJornadaRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository>(relaxed = true)
    private val configuracaoEmpregoRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository>(relaxed = true)
    private val obterResumoDiaCompletoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase>(relaxed = true)
    private val verificarCicloPendenteUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.banco.VerificarCicloPendenteUseCase>(relaxed = true)
    private val fecharCicloUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.banco.FecharCicloUseCase>(relaxed = true)
    private val gerenciarCicloBancoHorasUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.banco.GerenciarCicloBancoHorasUseCase>(relaxed = true)
    private val comprovanteImageStorage =
        mockk<br.com.tlmacedo.meuponto.util.ComprovanteImageStorage>(relaxed = true)
    private val inicializarCiclosRetroativosUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.banco.InicializarCiclosRetroativosUseCase>(
            relaxed = true
        )
    private val reverterFechamentoIncorretoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.banco.ReverterFechamentoIncorretoUseCase>(
            relaxed = true
        )
    private val fechamentoPeriodoRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository>(relaxed = true)
    private val pontoRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.PontoRepository>(relaxed = true)
    private val authRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.AuthRepository>(relaxed = true)
    private val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    private val locationService =
        mockk<br.com.tlmacedo.meuponto.data.service.LocationService>(relaxed = true)
    private val ocrService = mockk<br.com.tlmacedo.meuponto.data.service.OcrService>(relaxed = true)
    private val fotoComprovanteDao =
        mockk<br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao>(relaxed = true)
    private val imageHashCalculator =
        mockk<br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator>(relaxed = true)
    private val syncPontoStatusWithWearUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.wear.SyncPontoStatusWithWearUseCase>(relaxed = true)
    private val verificarDiaEspecialUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase>(relaxed = true)
    private val ausenciaRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository>(relaxed = true)
    private val feriadoRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository>(relaxed = true)
    private val ajusteSaldoRepository =
        mockk<br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository>(relaxed = true)
    private val salvarImagemAusenciaUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.foto.SalvarImagemAusenciaUseCase>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)
    private val cloudSyncQueueDao = mockk<CloudSyncQueueDao>(relaxed = true)
    private val validarIntegridadeDiaUseCase = mockk<ValidarIntegridadeDiaUseCase>(relaxed = true)
    private val resolverFotoPontoUseCase = mockk<ResolverFotoPontoUseCase>(relaxed = true)
    private val deveExibirAvaliacaoUseCase = mockk<DeveExibirAvaliacaoUseCase>(relaxed = true)
    private val cloudImageSyncScheduler =
        mockk<br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler>(relaxed = true)
    private val agendarLembretesProximoEventoUseCase =
        mockk<AgendarLembretesProximoEventoUseCase>(relaxed = true)
    private val recalcularSaldosFechamentosBancoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.banco.RecalcularSaldosFechamentosBancoUseCase>(
            relaxed = true
        )
    private val bancoHorasPreferences =
        mockk<br.com.tlmacedo.meuponto.data.local.preferences.BancoHorasPreferences>(relaxed = true)
    private val registrarAjusteSaldoUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase>(relaxed = true)
    private val exifDataWriter =
        mockk<br.com.tlmacedo.meuponto.util.foto.ExifDataWriter>(relaxed = true)

    private val obterDocumentosFeriasUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase>(relaxed = true)
    private val contarDocumentosFeriasUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ContarDocumentosFeriasUseCase>(relaxed = true)
    private val excluirAusenciaUseCase =
        mockk<br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase>(relaxed = true)

    private lateinit var viewModel: HomeViewModel
    private lateinit var viewModelStore: ViewModelStore
    private val estiloResumoDiaFlow = MutableStateFlow(EstiloResumoDia.EXPANDIDO.key)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()

        // Flows coletados no init precisam retornar valores válidos para não travar
        every { authRepository.observarUsuarioLogado() } returns flowOf(null)
        every { obterEmpregoAtivoUseCase.observar() } returns flowOf(null)
        every { listarEmpregosUseCase.observarAtivos() } returns flowOf(emptyList())
        estiloResumoDiaFlow.value = EstiloResumoDia.EXPANDIDO.key
        every { preferenciasRepository.observarEstiloResumoDia() } returns estiloResumoDiaFlow
        coEvery { preferenciasRepository.definirEstiloResumoDia(any()) } answers {
            estiloResumoDiaFlow.value = firstArg()
        }

        viewModel = HomeViewModel(
            context = context,
            textos = ResolvedorTextos(context, setOf(TabelaTextosAjuste)),
            textosPtBr = ResolvedorTextos(context, emptySet()),
            registrarPontoUseCase = registrarPontoUseCase,
            obterPontosDoDiaUseCase = obterPontosDoDiaUseCase,
            calcularResumoDiaUseCase = calcularResumoDiaUseCase,
            calcularBancoHorasUseCase = calcularBancoHorasUseCase,
            calcularPrevisaoPontosUseCase = calcularPrevisaoPontosUseCase,
            determinarProximoTipoPontoUseCase = determinarProximoTipoPontoUseCase,
            excluirPontoUseCase = excluirPontoUseCase,
            obterEmpregoAtivoUseCase = obterEmpregoAtivoUseCase,
            listarEmpregosUseCase = listarEmpregosUseCase,
            trocarEmpregoAtivoUseCase = trocarEmpregoAtivoUseCase,
            buscarAusenciaPorDataUseCase = buscarAusenciaPorDataUseCase,
            horarioDiaSemanaRepository = horarioDiaSemanaRepository,
            versaoJornadaRepository = versaoJornadaRepository,
            configuracaoEmpregoRepository = configuracaoEmpregoRepository,
            obterResumoDiaCompletoUseCase = obterResumoDiaCompletoUseCase,
            verificarCicloPendenteUseCase = verificarCicloPendenteUseCase,
            fecharCicloUseCase = fecharCicloUseCase,
            gerenciarCicloBancoHorasUseCase = gerenciarCicloBancoHorasUseCase,
            comprovanteImageStorage = comprovanteImageStorage,
            inicializarCiclosRetroativosUseCase = inicializarCiclosRetroativosUseCase,
            reverterFechamentoIncorretoUseCase = reverterFechamentoIncorretoUseCase,
            recalcularSaldosFechamentosBancoUseCase = recalcularSaldosFechamentosBancoUseCase,
            bancoHorasPreferences = bancoHorasPreferences,
            fechamentoPeriodoRepository = fechamentoPeriodoRepository,
            pontoRepository = pontoRepository,
            authRepository = authRepository,
            preferenciasRepository = preferenciasRepository,
            locationService = locationService,
            ocrService = ocrService,
            fotoComprovanteDao = fotoComprovanteDao,
            imageHashCalculator = imageHashCalculator,
            syncPontoStatusWithWearUseCase = syncPontoStatusWithWearUseCase,
            verificarDiaEspecialUseCase = verificarDiaEspecialUseCase,
            ausenciaRepository = ausenciaRepository,
            feriadoRepository = feriadoRepository,
            ajusteSaldoRepository = ajusteSaldoRepository,
            registrarAjusteSaldoUseCase = registrarAjusteSaldoUseCase,
            verificarAjusteEditavelUseCase = br.com.tlmacedo.meuponto.domain.usecase.ajuste.VerificarAjusteEditavelUseCase(
                io.mockk.mockk(relaxed = true)
            ),
            salvarImagemAusenciaUseCase = salvarImagemAusenciaUseCase,
            cloudSyncQueueDao = cloudSyncQueueDao,
            validarIntegridadeDiaUseCase = validarIntegridadeDiaUseCase,
            resolverFotoPontoUseCase = resolverFotoPontoUseCase,
            deveExibirAvaliacaoUseCase = deveExibirAvaliacaoUseCase,
            cloudImageSyncScheduler = cloudImageSyncScheduler,
            agendarLembretesProximoEventoUseCase = agendarLembretesProximoEventoUseCase,
            listarPendenciasPontoUseCase = mockk(relaxed = true),
            exifDataWriter = exifDataWriter,
            obterDocumentosFeriasUseCase = obterDocumentosFeriasUseCase,
            contarDocumentosFeriasUseCase = contarDocumentosFeriasUseCase,
            excluirAusenciaUseCase = excluirAusenciaUseCase
        )
        viewModelStore.put("home", viewModel)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun `estado inicial deve ter data de hoje selecionada`() {
        testDispatcher.scheduler.runCurrent()
        assertEquals(LocalDate.now(), viewModel.uiState.value.dataSelecionada)
    }

    @Test
    fun `SelecionarData deve atualizar dataSelecionada no estado`() {
        val novaData = LocalDate.of(2026, 3, 15)
        viewModel.onAction(HomeAction.SelecionarData(novaData))
        testDispatcher.scheduler.runCurrent()
        assertEquals(novaData, viewModel.uiState.value.dataSelecionada)
    }

    @Test
    fun `DiaAnterior deve recuar um dia na data selecionada`() {
        val dataInicial = LocalDate.of(2026, 5, 10)
        viewModel.onAction(HomeAction.SelecionarData(dataInicial))
        testDispatcher.scheduler.runCurrent()
        viewModel.onAction(HomeAction.DiaAnterior)
        testDispatcher.scheduler.runCurrent()
        assertEquals(LocalDate.of(2026, 5, 9), viewModel.uiState.value.dataSelecionada)
    }

    @Test
    fun `ProximoDia deve avancar um dia na data selecionada`() {
        val dataInicial = LocalDate.of(2026, 5, 10)
        viewModel.onAction(HomeAction.SelecionarData(dataInicial))
        testDispatcher.scheduler.runCurrent()
        viewModel.onAction(HomeAction.ProximoDia)
        testDispatcher.scheduler.runCurrent()
        assertEquals(LocalDate.of(2026, 5, 11), viewModel.uiState.value.dataSelecionada)
    }

    @Test
    fun `IrParaHoje deve resetar dataSelecionada para hoje`() {
        viewModel.onAction(HomeAction.SelecionarData(LocalDate.of(2026, 1, 1)))
        testDispatcher.scheduler.runCurrent()
        viewModel.onAction(HomeAction.IrParaHoje)
        testDispatcher.scheduler.runCurrent()
        assertEquals(LocalDate.now(), viewModel.uiState.value.dataSelecionada)
    }

    @Test
    fun `DefinirEstiloResumoDia deve atualizar estado e persistir preferencia`() {
        viewModel.onAction(HomeAction.DefinirEstiloResumoDia(EstiloResumoDia.COMPACTO))
        testDispatcher.scheduler.runCurrent()

        assertEquals(EstiloResumoDia.COMPACTO, viewModel.uiState.value.estiloResumoDia)
        coVerify { preferenciasRepository.definirEstiloResumoDia(EstiloResumoDia.COMPACTO.key) }
    }

    private fun ausencia(id: Long, tipo: br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia) =
        br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia(
            id = id,
            empregoId = 1,
            tipo = tipo,
            dataInicio = LocalDate.of(2026, 10, 19)
        )

    @Test
    fun `AbrirDocumentosFerias guarda a ausencia e FecharDocumentosFerias limpa`() {
        val ferias = ausencia(7, br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Ferias)

        viewModel.onAction(HomeAction.AbrirDocumentosFerias(ferias))
        testDispatcher.scheduler.runCurrent()
        assertEquals(ferias, viewModel.uiState.value.ausenciaComDocumentosAbertos)

        viewModel.onAction(HomeAction.FecharDocumentosFerias)
        testDispatcher.scheduler.runCurrent()
        assertEquals(null, viewModel.uiState.value.ausenciaComDocumentosAbertos)
    }

    @Test
    fun `excluir ferias pede a contagem de documentos para a confirmacao`() {
        val ferias = ausencia(7, br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Ferias)
        coEvery { contarDocumentosFeriasUseCase(7) } returns 3

        viewModel.onAction(HomeAction.SolicitarExcluirAusencia(ferias))
        testDispatcher.scheduler.runCurrent()

        assertEquals(ferias, viewModel.uiState.value.ausenciaParaExcluir)
        assertEquals(3, viewModel.uiState.value.documentosDaAusenciaParaExcluir)
    }

    @Test
    fun `excluir outro tipo de ausencia nao consulta documentos`() {
        val folga = ausencia(8, br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Folga)

        viewModel.onAction(HomeAction.SolicitarExcluirAusencia(folga))
        testDispatcher.scheduler.runCurrent()

        assertEquals(folga, viewModel.uiState.value.ausenciaParaExcluir)
        assertEquals(0, viewModel.uiState.value.documentosDaAusenciaParaExcluir)
        coVerify(exactly = 0) { contarDocumentosFeriasUseCase(any()) }
    }

    @Test
    fun `confirmar exclusao usa o caso de uso que tambem apaga os arquivos`() {
        val ferias = ausencia(7, br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia.Ferias)
        coEvery { excluirAusenciaUseCase(ferias) } returns
            br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia.Sucesso

        viewModel.onAction(HomeAction.ConfirmarExcluirAusencia(ferias))
        testDispatcher.scheduler.runCurrent()

        coVerify(exactly = 1) { excluirAusenciaUseCase(ferias) }
        coVerify(exactly = 0) { ausenciaRepository.excluir(any()) }
        assertEquals(null, viewModel.uiState.value.ausenciaParaExcluir)
        assertEquals(0, viewModel.uiState.value.documentosDaAusenciaParaExcluir)
    }
}
