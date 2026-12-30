package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaMotivosEdicao
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosAjuste
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosBancoHoras
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosEmprego
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosPonto
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTiposPonto
import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.work.impl.WorkManagerImpl
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.preferences.BancoHorasPreferences
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.data.service.OcrService
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.DeveExibirAvaliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.BuscarAusenciaPorDataUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.FecharCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.GerenciarCicloBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.InicializarCiclosRetroativosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.RecalcularSaldosFechamentosBancoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.ReverterFechamentoIncorretoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.banco.VerificarCicloPendenteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ListarEmpregosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TrocarEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.feriado.VerificarDiaEspecialUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ContarDocumentosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.SalvarImagemAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesProximoEventoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularPrevisaoPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularResumoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.DeterminarProximoTipoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ExcluirPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterPontosDoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.wear.SyncPontoStatusWithWearUseCase
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import br.com.tlmacedo.meuponto.util.foto.ExifDataWriter
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * Montagem comum dos testes de caracterização do [HomeViewModel].
 *
 * Reúne os mocks (todos relaxed) e cria o ViewModel com as mesmas dependências do Hilt.
 * Os testes de caracterização fixam o comportamento observável (uiState e eventos) antes
 * da divisão do ViewModel em colaboradores; não dependem de nenhum detalhe interno.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelFixture(
    private val empregoAtivo: Emprego? = null,
    private val configuracao: ConfiguracaoEmprego? = null
) {
    val testDispatcher = StandardTestDispatcher()

    val context = mockk<Context>(relaxed = true)

    /** Entrega os textos reais dos recursos ao contexto simulado. */
    private fun usarTextosReais() {
        val recursos = recursosDeArquivo()
        every { context.resources } returns recursos
        every { context.getString(any()) } answers { recursos.getString(firstArg()) }
        every { context.getString(any(), *anyVararg()) } answers {
            @Suppress("UNCHECKED_CAST")
            recursos.getString(firstArg(), *(args[1] as Array<Any?>))
        }
    }

    val registrarPontoUseCase = mockk<RegistrarPontoUseCase>(relaxed = true)
    val obterPontosDoDiaUseCase = mockk<ObterPontosDoDiaUseCase>(relaxed = true)
    val calcularResumoDiaUseCase = mockk<CalcularResumoDiaUseCase>(relaxed = true)
    val calcularBancoHorasUseCase = mockk<CalcularBancoHorasUseCase>(relaxed = true)
    val calcularPrevisaoPontosUseCase = mockk<CalcularPrevisaoPontosUseCase>(relaxed = true)
    val determinarProximoTipoPontoUseCase = mockk<DeterminarProximoTipoPontoUseCase>(relaxed = true)
    val excluirPontoUseCase = mockk<ExcluirPontoUseCase>(relaxed = true)
    val obterEmpregoAtivoUseCase = mockk<ObterEmpregoAtivoUseCase>(relaxed = true)
    val listarEmpregosUseCase = mockk<ListarEmpregosUseCase>(relaxed = true)
    val trocarEmpregoAtivoUseCase = mockk<TrocarEmpregoAtivoUseCase>(relaxed = true)
    val buscarAusenciaPorDataUseCase = mockk<BuscarAusenciaPorDataUseCase>(relaxed = true)
    val horarioDiaSemanaRepository = mockk<HorarioDiaSemanaRepository>(relaxed = true)
    val versaoJornadaRepository = mockk<VersaoJornadaRepository>(relaxed = true)
    val configuracaoEmpregoRepository = mockk<ConfiguracaoEmpregoRepository>(relaxed = true)
    val obterResumoDiaCompletoUseCase = mockk<ObterResumoDiaCompletoUseCase>(relaxed = true)
    val verificarCicloPendenteUseCase = mockk<VerificarCicloPendenteUseCase>(relaxed = true)
    val fecharCicloUseCase = mockk<FecharCicloUseCase>(relaxed = true)
    val gerenciarCicloBancoHorasUseCase = mockk<GerenciarCicloBancoHorasUseCase>(relaxed = true)
    val comprovanteImageStorage = mockk<ComprovanteImageStorage>(relaxed = true)
    val inicializarCiclosRetroativosUseCase = mockk<InicializarCiclosRetroativosUseCase>(relaxed = true)
    val reverterFechamentoIncorretoUseCase = mockk<ReverterFechamentoIncorretoUseCase>(relaxed = true)
    val recalcularSaldosFechamentosBancoUseCase =
        mockk<RecalcularSaldosFechamentosBancoUseCase>(relaxed = true)
    val bancoHorasPreferences = mockk<BancoHorasPreferences>(relaxed = true)
    val fechamentoPeriodoRepository = mockk<FechamentoPeriodoRepository>(relaxed = true)
    val pontoRepository = mockk<PontoRepository>(relaxed = true)
    val authRepository = mockk<AuthRepository>(relaxed = true)
    val preferenciasRepository = mockk<PreferenciasRepository>(relaxed = true)
    val locationService = mockk<LocationService>(relaxed = true)
    val ocrService = mockk<OcrService>(relaxed = true)
    val fotoComprovanteDao = mockk<FotoComprovanteDao>(relaxed = true)
    val cloudSyncQueueDao = mockk<CloudSyncQueueDao>(relaxed = true)
    val imageHashCalculator = mockk<ImageHashCalculator>(relaxed = true)
    val syncPontoStatusWithWearUseCase = mockk<SyncPontoStatusWithWearUseCase>(relaxed = true)
    val verificarDiaEspecialUseCase = mockk<VerificarDiaEspecialUseCase>(relaxed = true)
    val ausenciaRepository = mockk<AusenciaRepository>(relaxed = true)
    val feriadoRepository = mockk<FeriadoRepository>(relaxed = true)
    val ajusteSaldoRepository = mockk<AjusteSaldoRepository>(relaxed = true)
    val registrarAjusteSaldoUseCase = mockk<RegistrarAjusteSaldoUseCase>(relaxed = true)
    val salvarImagemAusenciaUseCase = mockk<SalvarImagemAusenciaUseCase>(relaxed = true)
    val validarIntegridadeDiaUseCase = mockk<ValidarIntegridadeDiaUseCase>(relaxed = true)
    val listarPendenciasPontoUseCase = mockk<ListarPendenciasPontoUseCase>(relaxed = true)
    val resolverFotoPontoUseCase = mockk<ResolverFotoPontoUseCase>(relaxed = true)
    val deveExibirAvaliacaoUseCase = mockk<DeveExibirAvaliacaoUseCase>(relaxed = true)
    val cloudImageSyncScheduler = mockk<CloudImageSyncScheduler>(relaxed = true)
    val agendarLembretesProximoEventoUseCase =
        mockk<AgendarLembretesProximoEventoUseCase>(relaxed = true)
    val exifDataWriter = mockk<ExifDataWriter>(relaxed = true)
    val obterDocumentosFeriasUseCase = mockk<ObterDocumentosFeriasUseCase>(relaxed = true)
    val contarDocumentosFeriasUseCase = mockk<ContarDocumentosFeriasUseCase>(relaxed = true)
    val excluirAusenciaUseCase = mockk<ExcluirAusenciaUseCase>(relaxed = true)

    private val viewModelStore = ViewModelStore()
    private val estiloResumoDiaFlow = MutableStateFlow(EstiloResumoDia.EXPANDIDO.key)
    private val escopoEventos = CoroutineScope(testDispatcher)

    /** Eventos emitidos pelo ViewModel desde a criação, em ordem. */
    val eventos = mutableListOf<HomeUiEvent>()

    lateinit var viewModel: HomeViewModel
        private set

    val estado: HomeUiState get() = viewModel.uiState.value

    /** Cria o ViewModel; [antes] permite ajustar os mocks antes do `init` rodar. */
    fun iniciar(antes: HomeViewModelFixture.() -> Unit = {}) {
        Dispatchers.setMain(testDispatcher)
        usarTextosReais()
        // O WorkManager real não é inicializado na JVM; a atualização do widget usa só o enqueue.
        mockkStatic(WorkManagerImpl::class)
        every { WorkManagerImpl.getInstance(any<Context>()) } returns mockk(relaxed = true)
        every { authRepository.observarUsuarioLogado() } returns flowOf(null)
        every { obterEmpregoAtivoUseCase.observar() } returns flowOf(empregoAtivo)
        every { listarEmpregosUseCase.observarAtivos() } returns flowOf(emptyList())
        every { preferenciasRepository.observarEstiloResumoDia() } returns estiloResumoDiaFlow
        every { ausenciaRepository.observarPorEmprego(any()) } returns flowOf(emptyList())
        if (empregoAtivo != null) {
            coEvery { configuracaoEmpregoRepository.buscarPorEmpregoId(empregoAtivo.id) } returns configuracao
        }
        antes()

        viewModel = HomeViewModel(
            context = context,
            textos = ResolvedorTextos(
                context,
                setOf(TabelaTextosAjuste, TabelaTextosBancoHoras, TabelaTextosEmprego, TabelaTextosPonto, TabelaTiposPonto)
            ),
            textosPtBr = ResolvedorTextos(context, setOf(TabelaMotivosEdicao)),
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
            listarPendenciasPontoUseCase = listarPendenciasPontoUseCase,
            exifDataWriter = exifDataWriter,
            obterDocumentosFeriasUseCase = obterDocumentosFeriasUseCase,
            contarDocumentosFeriasUseCase = contarDocumentosFeriasUseCase,
            excluirAusenciaUseCase = excluirAusenciaUseCase
        )
        viewModelStore.put("home", viewModel)
        escopoEventos.launch { viewModel.uiEvent.collect { eventos += it } }
        rodar()
    }

    /** Executa as tarefas pendentes do dispatcher de teste (sem avançar o relógio virtual). */
    fun rodar() {
        testDispatcher.scheduler.runCurrent()
    }

    /** Envia a ação e executa as tarefas pendentes. */
    fun agir(acao: HomeAction) {
        viewModel.onAction(acao)
        rodar()
    }

    fun encerrar() {
        escopoEventos.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        viewModelStore.clear()
        unmockkStatic(WorkManagerImpl::class)
        // Libera as chamadas gravadas pelos mocks: a suíte JVM roda com o heap padrão da JVM de testes.
        clearAllMocks()
        Dispatchers.resetMain()
    }
}
