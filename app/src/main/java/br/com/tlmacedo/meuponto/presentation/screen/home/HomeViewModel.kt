// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.preferences.BancoHorasPreferences
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.data.service.OcrService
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
import br.com.tlmacedo.meuponto.domain.texto.PtBrFixo
import br.com.tlmacedo.meuponto.domain.texto.Textos
import br.com.tlmacedo.meuponto.domain.usecase.DeveExibirAvaliacaoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.consulta.BuscarAusenciaPorDataUseCase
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
import br.com.tlmacedo.meuponto.domain.usecase.ponto.GerarTextoCompartilhamentoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterPontosDoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel da tela Home.
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 6.2.0 - Adicionado suporte a ciclos de banco de horas
 * @updated 6.3.0 - Adicionado suporte a reversão de fechamentos incorretos
 * @updated 7.2.0 - Substituída edição inline por modais
 * @updated 9.0.0 - Adicionado suporte a foto de comprovante
 * @updated 10.0.0 - Corrigido fluxo de registro com foto obrigatória
 *
 * Observação: esta tela deve consumir o banco histórico na data, respeitando eventos de
 * zeramento sem apagar o histórico anterior.
 *
 * A lógica foi dividida em colaboradores internos por assunto (mesmo pacote); o ViewModel
 * mantém o estado, os eventos, a injeção e a API pública, e delega cada ação ao colaborador.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    // Ponte temporária: o motivo da edição entra na observação gravada do ponto, que fica em português.
    @PtBrFixo private val textosPtBr: Textos,
    private val registrarPontoUseCase: RegistrarPontoUseCase,
    private val obterPontosDoDiaUseCase: ObterPontosDoDiaUseCase,
    private val calcularResumoDiaUseCase: CalcularResumoDiaUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val calcularPrevisaoPontosUseCase: CalcularPrevisaoPontosUseCase,
    private val determinarProximoTipoPontoUseCase: DeterminarProximoTipoPontoUseCase,
    private val excluirPontoUseCase: ExcluirPontoUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val listarEmpregosUseCase: ListarEmpregosUseCase,
    private val trocarEmpregoAtivoUseCase: TrocarEmpregoAtivoUseCase,
    private val buscarAusenciaPorDataUseCase: BuscarAusenciaPorDataUseCase,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val verificarCicloPendenteUseCase: VerificarCicloPendenteUseCase,
    private val fecharCicloUseCase: FecharCicloUseCase,
    private val gerenciarCicloBancoHorasUseCase: GerenciarCicloBancoHorasUseCase,
    private val comprovanteImageStorage: ComprovanteImageStorage,
    private val inicializarCiclosRetroativosUseCase: InicializarCiclosRetroativosUseCase,
    private val reverterFechamentoIncorretoUseCase: ReverterFechamentoIncorretoUseCase,
    private val recalcularSaldosFechamentosBancoUseCase: RecalcularSaldosFechamentosBancoUseCase,
    private val bancoHorasPreferences: BancoHorasPreferences,
    private val fechamentoPeriodoRepository: FechamentoPeriodoRepository,
    private val pontoRepository: PontoRepository,
    private val authRepository: AuthRepository,
    private val preferenciasRepository: PreferenciasRepository,
    private val locationService: LocationService,
    private val ocrService: OcrService,
    private val fotoComprovanteDao: FotoComprovanteDao,
    private val cloudSyncQueueDao: CloudSyncQueueDao,
    private val imageHashCalculator: ImageHashCalculator,
    private val syncPontoStatusWithWearUseCase: br.com.tlmacedo.meuponto.domain.usecase.wear.SyncPontoStatusWithWearUseCase,
    val verificarDiaEspecialUseCase: VerificarDiaEspecialUseCase,
    val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val registrarAjusteSaldoUseCase: RegistrarAjusteSaldoUseCase,
    private val verificarAjusteEditavelUseCase: br.com.tlmacedo.meuponto.domain.usecase.ajuste.VerificarAjusteEditavelUseCase,
    private val salvarImagemAusenciaUseCase: SalvarImagemAusenciaUseCase,
    private val validarIntegridadeDiaUseCase: ValidarIntegridadeDiaUseCase,
    private val listarPendenciasPontoUseCase: ListarPendenciasPontoUseCase,
    private val resolverFotoPontoUseCase: ResolverFotoPontoUseCase,
    private val deveExibirAvaliacaoUseCase: DeveExibirAvaliacaoUseCase,
    private val cloudImageSyncScheduler: CloudImageSyncScheduler,
    private val agendarLembretesProximoEventoUseCase: AgendarLembretesProximoEventoUseCase,
    private val exifDataWriter: br.com.tlmacedo.meuponto.util.foto.ExifDataWriter,
    private val obterDocumentosFeriasUseCase: br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase,
    private val contarDocumentosFeriasUseCase: br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ContarDocumentosFeriasUseCase,
    private val excluirAusenciaUseCase: br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ExcluirAusenciaUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<HomeUiEvent>()
    val uiEvent: SharedFlow<HomeUiEvent> = _uiEvent.asSharedFlow()

    private val compartilhado: HomeEstadoCompartilhado = HomeEstadoCompartilhado()

    private val saldo: HomeSaldoBancoHoras = HomeSaldoBancoHoras(
        _uiState = _uiState,
        viewModelScope = viewModelScope,
        calcularBancoHorasUseCase = calcularBancoHorasUseCase
    )

    private val ajustes: HomeAjustesSaldo = HomeAjustesSaldo(
        context = context,
        textos = textos,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        uiState = uiState,
        ajusteSaldoRepository = ajusteSaldoRepository,
        registrarAjusteSaldoUseCase = registrarAjusteSaldoUseCase,
        verificarAjusteEditavel = verificarAjusteEditavelUseCase,
        carregarBancoHoras = { saldo.carregarBancoHoras() }
    )

    private val ciclo: HomeCicloBancoHoras = HomeCicloBancoHoras(
        context = context,
        textos = textos,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        uiState = uiState,
        verificarCicloPendenteUseCase = verificarCicloPendenteUseCase,
        fecharCicloUseCase = fecharCicloUseCase,
        gerenciarCicloBancoHorasUseCase = gerenciarCicloBancoHorasUseCase,
        inicializarCiclosRetroativosUseCase = inicializarCiclosRetroativosUseCase,
        recalcularSaldosFechamentosBancoUseCase = recalcularSaldosFechamentosBancoUseCase,
        bancoHorasPreferences = bancoHorasPreferences,
        fechamentoPeriodoRepository = fechamentoPeriodoRepository,
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        recarregarAjustesSaldoDoDiaAtual = { ajustes.recarregarAjustesSaldoDoDiaAtual() }
    )

    private val carga: HomeCargaDoDia = HomeCargaDoDia(
        _uiState = _uiState,
        viewModelScope = viewModelScope,
        calcularPrevisaoPontosUseCase = calcularPrevisaoPontosUseCase,
        determinarProximoTipoPontoUseCase = determinarProximoTipoPontoUseCase,
        obterEmpregoAtivoUseCase = obterEmpregoAtivoUseCase,
        listarEmpregosUseCase = listarEmpregosUseCase,
        configuracaoEmpregoRepository = configuracaoEmpregoRepository,
        obterResumoDiaCompletoUseCase = obterResumoDiaCompletoUseCase,
        comprovanteImageStorage = comprovanteImageStorage,
        pontoRepository = pontoRepository,
        authRepository = authRepository,
        syncPontoStatusWithWearUseCase = syncPontoStatusWithWearUseCase,
        validarIntegridadeDiaUseCase = validarIntegridadeDiaUseCase,
        listarPendenciasPontoUseCase = listarPendenciasPontoUseCase,
        resolverFotoPontoUseCase = resolverFotoPontoUseCase,
        compartilhado = compartilhado,
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarFechamentoCicloAnterior = { ciclo.carregarFechamentoCicloAnterior() },
        verificarCicloBancoHoras = { ciclo.verificarCicloBancoHoras() },
        obterApelidoSalvo = { preferenciasRepository.obterApelidoUsuario() }
    )

    private val observadores: HomeObservadoresDaTela = HomeObservadoresDaTela(
        _uiState = _uiState,
        viewModelScope = viewModelScope,
        uiState = uiState,
        ausenciaRepository = ausenciaRepository,
        obterDocumentosFeriasUseCase = obterDocumentosFeriasUseCase,
        atualizarWidget = { carga.atualizarWidget() },
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarPontosDoDia = { carga.carregarPontosDoDia() },
        recarregarAjustesSaldoDoDiaAtual = { ajustes.recarregarAjustesSaldoDoDiaAtual() }
    )

    private val preferencias: HomePreferenciasESincronizacao = HomePreferenciasESincronizacao(
        _uiState = _uiState,
        viewModelScope = viewModelScope,
        context = context,
        preferenciasRepository = preferenciasRepository,
        cloudSyncQueueDao = cloudSyncQueueDao
    )

    private val navegacaoData: HomeNavegacaoPorData = HomeNavegacaoPorData(
        _uiState = _uiState,
        obterResumoDiaCompletoUseCase = obterResumoDiaCompletoUseCase,
        compartilhado = compartilhado,
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarFechamentoCicloAnterior = { ciclo.carregarFechamentoCicloAnterior() },
        carregarPontosDoDia = { carga.carregarPontosDoDia() }
    )

    private val empregos: HomeEmpregosENavegacao = HomeEmpregosENavegacao(
        context = context,
        textos = textos,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        trocarEmpregoAtivoUseCase = trocarEmpregoAtivoUseCase,
        carregarConfiguracaoEmprego = { a -> carga.carregarConfiguracaoEmprego(a) },
        recarregarDados = { carga.recarregarDados() }
    )

    private val modaisPonto: HomeModaisPonto = HomeModaisPonto(
        context = context,
        textos = textos,
        textosPtBr = textosPtBr,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        excluirPontoUseCase = excluirPontoUseCase,
        comprovanteImageStorage = comprovanteImageStorage,
        pontoRepository = pontoRepository,
        fotoComprovanteDao = fotoComprovanteDao,
        atualizarWidget = { carga.atualizarWidget() },
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarPontosDoDia = { carga.carregarPontosDoDia() },
        registrarSnapshotFotoComprovante = { a, b, c -> fotoComprovante.registrarSnapshotFotoComprovante(a, b, c) }
    )

    private val fotoComprovante: HomeFotoComprovante = HomeFotoComprovante(
        _uiState = _uiState,
        versaoJornadaRepository = versaoJornadaRepository,
        obterResumoDiaCompletoUseCase = obterResumoDiaCompletoUseCase,
        comprovanteImageStorage = comprovanteImageStorage,
        pontoRepository = pontoRepository,
        fotoComprovanteDao = fotoComprovanteDao,
        cloudSyncQueueDao = cloudSyncQueueDao,
        imageHashCalculator = imageHashCalculator,
        cloudImageSyncScheduler = cloudImageSyncScheduler,
        exifDataWriter = exifDataWriter,
        compartilhado = compartilhado,
        atualizarFotoEdicaoModal = { a, b -> fotoOcr.atualizarFotoEdicaoModal(a, b) },
        atualizarFotoRegistroModal = { a, b -> fotoOcr.atualizarFotoRegistroModal(a, b) }
    )

    private val multiplosComprovantes: HomeMultiplosComprovantes = HomeMultiplosComprovantes(
        context = context,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        registrarPontoUseCase = registrarPontoUseCase,
        obterResumoDiaCompletoUseCase = obterResumoDiaCompletoUseCase,
        fotoComprovanteDao = fotoComprovanteDao,
        imageHashCalculator = imageHashCalculator,
        agendarLembretesProximoEventoUseCase = agendarLembretesProximoEventoUseCase,
        compartilhado = compartilhado,
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarPontosDoDia = { carga.carregarPontosDoDia() },
        salvarFotoComprovante = { a, b, c, d, e -> fotoComprovante.salvarFotoComprovante(a, b, c, d, e) }
    )

    private val fotoOcr: HomeFotoOcrModais = HomeFotoOcrModais(
        context = context,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        horarioDiaSemanaRepository = horarioDiaSemanaRepository,
        ocrService = ocrService,
        fotoComprovanteDao = fotoComprovanteDao,
        imageHashCalculator = imageHashCalculator,
        compartilhado = compartilhado,
        multiplosComprovantes = multiplosComprovantes
    )

    private val registroPonto: HomeRegistroPontoModal = HomeRegistroPontoModal(
        context = context,
        textos = textos,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        registrarPontoUseCase = registrarPontoUseCase,
        calcularResumoDiaUseCase = calcularResumoDiaUseCase,
        horarioDiaSemanaRepository = horarioDiaSemanaRepository,
        versaoJornadaRepository = versaoJornadaRepository,
        locationService = locationService,
        fotoComprovanteDao = fotoComprovanteDao,
        imageHashCalculator = imageHashCalculator,
        deveExibirAvaliacaoUseCase = deveExibirAvaliacaoUseCase,
        agendarLembretesProximoEventoUseCase = agendarLembretesProximoEventoUseCase,
        atualizarWidget = { carga.atualizarWidget() },
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarPontosDoDia = { carga.carregarPontosDoDia() },
        salvarFotoComprovante = { a, b, c, d, e -> fotoComprovante.salvarFotoComprovante(a, b, c, d, e) }
    )

    private val avisoRegistro: HomeAvisoRegistro = HomeAvisoRegistro(
        context = context,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        selecionarData = { navegacaoData.selecionarData(it) },
        confirmarRegistro = { registroPonto.confirmarRegistroPontoModal() },
        registrarLote = { multiplosComprovantes.registrar(it) }
    )

    private val ausencias: HomeAusencias = HomeAusencias(
        textos = textos,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        context = context,
        comprovanteImageStorage = comprovanteImageStorage,
        ausenciaRepository = ausenciaRepository,
        feriadoRepository = feriadoRepository,
        salvarImagemAusenciaUseCase = salvarImagemAusenciaUseCase,
        contarDocumentosFeriasUseCase = contarDocumentosFeriasUseCase,
        excluirAusenciaUseCase = excluirAusenciaUseCase,
        atualizarWidget = { carga.atualizarWidget() },
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarPontosDoDia = { carga.carregarPontosDoDia() },
        fotoComprovante = fotoComprovante
    )

    private val compartilharDia: HomeCompartilharDia = HomeCompartilharDia(
        context = context,
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        comprovanteImageStorage = comprovanteImageStorage,
        gerarTexto = GerarTextoCompartilhamentoDiaUseCase(textos)
    )

    private val acoes: HomeDespachanteDeAcoes = HomeDespachanteDeAcoes(
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        ajustes = ajustes,
        ciclo = ciclo,
        carga = carga,
        observadores = observadores,
        preferencias = preferencias,
        navegacaoData = navegacaoData,
        empregos = empregos,
        modaisPonto = modaisPonto,
        fotoComprovante = fotoComprovante,
        fotoOcr = fotoOcr,
        registroPonto = registroPonto,
        avisoRegistro = avisoRegistro,
        ausencias = ausencias,
        compartilharDia = compartilharDia
    )

    init {
        carga.carregarUsuarioLogado()
        carga.carregarEmpregoAtivo()
        carga.carregarEmpregos()
        carga.carregarPontosDoDia()
        saldo.carregarBancoHoras()
        ajustes.observarAjustesSaldoDoDia()
        observadores.observarMudancasAusenciasDoEmprego()
        observadores.observarContadorFerias()
        observadores.observarContagemDocumentosFerias()
        observadores.observarFinalizacaoResumoDiaCalculado()
        ciclo.observarGarantiaZeramentosAutomaticosBancoHoras()
        observadores.iniciarRelogioAtualizado()
        preferencias.observarSyncStatus()
        preferencias.dispararSyncQueueWorkerSeNecessario()
        preferencias.observarEstiloResumoDia()
        preferencias.observarManterResumoBotaoRegistroFixos()
        preferencias.observarEstiloVisualizacaoTurno()
    }

    /**
     * Prévia leve de um dia vizinho para o carrossel de swipe da Home.
     * A lógica fica em [HomeNavegacaoPorData.carregarPreviaDia].
     */
    suspend fun carregarPreviaDia(data: LocalDate): DiaPreviewUiState =
        navegacaoData.carregarPreviaDia(data)

    fun criarCameraUri(): Uri? = fotoComprovante.criarCameraUri()

    fun getComprovantesDirectory(): File? = fotoComprovante.getComprovantesDirectory()

    fun onAction(action: HomeAction) {
        acoes.tratar(action)
    }

    fun dismissarPopupInconsistencia() {
        _uiState.update { it.copy(inconsistenciaPopupDismissed = true) }
    }
}
