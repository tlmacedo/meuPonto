// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.preferences.BancoHorasPreferences
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.data.service.OcrService
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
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
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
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
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterPontosDoDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.RegistrarPontoUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler
import br.com.tlmacedo.meuponto.worker.CloudSyncQueueWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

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
 */
@HiltViewModel
/**
 * Observação:
 * esta tela deve consumir o banco histórico na data,
 * respeitando eventos de zeramento sem apagar o histórico anterior.
 */
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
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
    private var pontoIdPendenteDestaque by compartilhado::pontoIdPendenteDestaque
    private var usuarioLogado by compartilhado::usuarioLogado

    private val saldo: HomeSaldoBancoHoras = HomeSaldoBancoHoras(
        _uiState = _uiState,
        viewModelScope = viewModelScope,
        calcularBancoHorasUseCase = calcularBancoHorasUseCase
    )

    private val ajustes: HomeAjustesSaldo = HomeAjustesSaldo(
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        uiState = uiState,
        ajusteSaldoRepository = ajusteSaldoRepository,
        registrarAjusteSaldoUseCase = registrarAjusteSaldoUseCase,
        carregarBancoHoras = { saldo.carregarBancoHoras() }
    )

    private val ciclo: HomeCicloBancoHoras = HomeCicloBancoHoras(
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
        verificarCicloBancoHoras = { ciclo.verificarCicloBancoHoras() }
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
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        trocarEmpregoAtivoUseCase = trocarEmpregoAtivoUseCase,
        carregarConfiguracaoEmprego = { a -> carga.carregarConfiguracaoEmprego(a) },
        recarregarDados = { carga.recarregarDados() }
    )

    private val modaisPonto: HomeModaisPonto = HomeModaisPonto(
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

    private val fotoOcr: HomeFotoOcrModais = HomeFotoOcrModais(
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        registrarPontoUseCase = registrarPontoUseCase,
        horarioDiaSemanaRepository = horarioDiaSemanaRepository,
        ocrService = ocrService,
        fotoComprovanteDao = fotoComprovanteDao,
        imageHashCalculator = imageHashCalculator,
        agendarLembretesProximoEventoUseCase = agendarLembretesProximoEventoUseCase,
        compartilhado = compartilhado,
        carregarBancoHoras = { saldo.carregarBancoHoras() },
        carregarPontosDoDia = { carga.carregarPontosDoDia() },
        salvarFotoComprovante = { a, b, c, d, e -> fotoComprovante.salvarFotoComprovante(a, b, c, d, e) }
    )

    private val registroPonto: HomeRegistroPontoModal = HomeRegistroPontoModal(
        _uiState = _uiState,
        _uiEvent = _uiEvent,
        viewModelScope = viewModelScope,
        registrarPontoUseCase = registrarPontoUseCase,
        calcularResumoDiaUseCase = calcularResumoDiaUseCase,
        horarioDiaSemanaRepository = horarioDiaSemanaRepository,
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
     * Observa alterações de ausência do emprego ativo e força recálculo da Home.
     *
     * Isso cobre criação, edição e exclusão de ausência feitas em tela/modal
     * separado. A primeira emissão é ignorada para evitar recálculo duplicado
     * logo na abertura da Home.
     */
    private fun editarFeriado(feriado: br.com.tlmacedo.meuponto.domain.model.feriado.Feriado) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarFeriado(feriado.id))
        }
    }

    private fun excluirFeriado(feriado: br.com.tlmacedo.meuponto.domain.model.feriado.Feriado) {
        viewModelScope.launch {
            runCatching {
                _uiState.update {
                    it.copy(
                        isResumoDiaCalculando = true,
                        isBancoHorasCalculando = true
                    )
                }

                feriadoRepository.excluir(feriado)

                carga.carregarPontosDoDia()
                saldo.carregarBancoHoras()
                carga.atualizarWidget()

                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Feriado excluído"))
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(
                        isResumoDiaCalculando = false,
                        isBancoHorasCalculando = false,
                        erro = erro.message ?: "Erro ao excluir feriado"
                    )
                }
            }
        }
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
        when (action) {
            is HomeAction.RecarregarConfiguracaoEmprego -> carga.recarregarConfiguracaoEmprego()
            is HomeAction.RegistrarPontoAgora -> registroPonto.abrirRegistrarPontoModal(
                LocalDateTime.of(
                    _uiState.value.dataSelecionada,
                    LocalTime.now()
                )
            )

            is HomeAction.EditarAjusteSaldo -> ajustes.editarAjusteSaldo(
                ajuste = action.ajuste,
                horas = action.horas,
                minutos = action.minutos
            )

            is HomeAction.ExcluirAjusteSaldo -> ajustes.excluirAjusteSaldo(action.ajuste)

            is HomeAction.AbrirNovoAjusteSaldo -> ajustes.abrirNovoAjusteSaldo()
            is HomeAction.FecharNovoAjusteSaldo -> ajustes.fecharNovoAjusteSaldo()
            is HomeAction.AlterarNovoAjusteIsCredito ->
                _uiState.update { it.copy(novoAjusteIsCredito = action.isCredito) }

            is HomeAction.AlterarNovoAjusteHoras ->
                _uiState.update { it.copy(novoAjusteHoras = action.horas) }

            is HomeAction.AlterarNovoAjusteMinutos ->
                _uiState.update { it.copy(novoAjusteMinutos = action.minutos) }

            is HomeAction.AlterarNovoAjusteJustificativa ->
                _uiState.update { it.copy(novoAjusteJustificativa = action.justificativa) }

            is HomeAction.SalvarNovoAjusteSaldo -> ajustes.salvarNovoAjusteSaldo()

            is HomeAction.AbrirTimePickerDialog -> registroPonto.abrirTimePicker()
            is HomeAction.FecharTimePickerDialog -> registroPonto.fecharTimePicker()
            is HomeAction.RegistrarPontoManual -> registroPonto.abrirRegistrarPontoModal(
                LocalDateTime.of(
                    _uiState.value.dataSelecionada,
                    action.hora
                )
            )

            // ══════════════════════════════════════════════════════════════════════
            // MODAIS DE PONTO
            // ══════════════════════════════════════════════════════════════════════
            is HomeAction.AbrirEdicaoModal -> modaisPonto.abrirEdicaoModal(action.ponto)
            is HomeAction.FecharEdicaoModal -> modaisPonto.fecharEdicaoModal()
            is HomeAction.AtualizarFotoEdicaoModal -> fotoOcr.atualizarFotoEdicaoModal(
                action.uri,
                action.origem
            )

            is HomeAction.RemoverFotoEdicaoModal -> fotoOcr.removerFotoEdicaoModal()
            is HomeAction.ReprocessarOcrEdicaoModal -> fotoOcr.reprocessarOcrEdicaoModal()
            is HomeAction.SalvarEdicaoModal -> modaisPonto.salvarEdicaoModal(
                action.pontoId,
                action.hora,
                action.nsr,
                action.motivo,
                action.detalhes,
                action.observacao
            )

            is HomeAction.AbrirExclusaoModal -> modaisPonto.abrirExclusaoModal(action.ponto)
            is HomeAction.FecharExclusaoModal -> modaisPonto.fecharExclusaoModal()
            is HomeAction.ConfirmarExclusaoModal -> modaisPonto.confirmarExclusaoModal(
                action.pontoId,
                action.motivo
            )

            is HomeAction.AbrirLocalizacaoModal -> modaisPonto.abrirLocalizacaoModal(action.ponto)
            is HomeAction.FecharLocalizacaoModal -> modaisPonto.fecharLocalizacaoModal()
            is HomeAction.AbrirFotoModal -> modaisPonto.abrirFotoModal(action.ponto)
            is HomeAction.FecharFotoModal -> modaisPonto.fecharFotoModal()
            is HomeAction.SalvarFotoModal -> modaisPonto.salvarFotoModal(action.pontoId, action.path)
            is HomeAction.SalvarImagemEditadaAusencia -> salvarImagemEditadaAusencia(
                action.ausenciaId,
                action.path
            )

            // Editar ponto (navegação para tela completa)
            is HomeAction.EditarPonto -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.NavegarParaEditarPonto(action.pontoId))
                }
            }

            // Navegação por data
            is HomeAction.DiaAnterior -> navegacaoData.navegarDiaAnterior()
            is HomeAction.ProximoDia -> navegacaoData.navegarProximoDia()
            is HomeAction.IrParaHoje -> navegacaoData.irParaHoje()
            is HomeAction.SelecionarData -> navegacaoData.selecionarData(action.data)
            is HomeAction.SelecionarDataEDestacarItem ->
                navegacaoData.selecionarDataEDestacarItem(action.data, action.itemKey, action.pontoId)

            is HomeAction.LimparItemDestacado ->
                _uiState.update { it.copy(itemKeyParaDestacar = null) }
            is HomeAction.AbrirSeletorEmprego -> empregos.abrirSeletorEmprego()
            is HomeAction.FecharSeletorEmprego -> empregos.fecharSeletorEmprego()
            is HomeAction.SelecionarEmprego -> empregos.selecionarEmprego(action.emprego)
            is HomeAction.NavegarParaHistorico -> empregos.navegarParaHistorico()
            is HomeAction.NavegarParaConfiguracoes -> empregos.navegarParaConfiguracoes()
            is HomeAction.NavegarParaBackup -> empregos.navegarParaBackup()
            is HomeAction.AtualizarHora -> observadores.atualizarHora()
            is HomeAction.LimparErro -> empregos.limparErro()
            is HomeAction.SetErroInline -> _uiState.update { it.copy(erro = action.mensagem) }
            is HomeAction.RecarregarDados -> carga.recarregarDados()
            is HomeAction.MostrarMensagem -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(action.mensagem))
                }
            }
            is HomeAction.DefinirEstiloResumoDia -> preferencias.definirEstiloResumoDia(action.estilo)
            is HomeAction.DefinirResumoBotaoRegistroFixos -> preferencias.definirResumoBotaoRegistroFixos(action.fixo)

            is HomeAction.AbrirDatePicker -> navegacaoData.abrirDatePicker()
            is HomeAction.FecharDatePicker -> navegacaoData.fecharDatePicker()
            is HomeAction.NavegarParaNovoEmprego -> empregos.navegarParaNovoEmprego()
            is HomeAction.NavegarParaEditarEmprego -> empregos.navegarParaEditarEmprego()
            is HomeAction.AbrirMenuEmprego -> empregos.abrirMenuEmprego()
            is HomeAction.FecharMenuEmprego -> empregos.fecharMenuEmprego()
            is HomeAction.AbrirDialogFechamentoCiclo -> ciclo.abrirDialogFechamentoCiclo()
            is HomeAction.FecharDialogFechamentoCiclo -> ciclo.fecharDialogFechamentoCiclo()
            is HomeAction.ConfirmarFechamentoCiclo -> ciclo.confirmarFechamentoCiclo()
            is HomeAction.NavegarParaHistoricoCiclos -> ciclo.navegarParaHistoricoCiclos()
            is HomeAction.NavegarParaGraficosDoCiclo -> ciclo.navegarParaGraficosDoCiclo()
            is HomeAction.NavegarParaEditarJornada -> empregos.navegarParaEditarJornada()

            // NOVO MODAL DE REGISTRO
            is HomeAction.AbrirRegistrarPontoModal -> registroPonto.abrirRegistrarPontoModal(action.dataHora)
            is HomeAction.FecharRegistrarPontoModal -> registroPonto.fecharRegistrarPontoModal()
            is HomeAction.AtualizarNsrRegistroModal -> registroPonto.atualizarNsrRegistroModal(action.nsr)
            is HomeAction.AtualizarFotoRegistroModal -> fotoOcr.atualizarFotoRegistroModal(
                action.uri,
                action.origem
            )

            is HomeAction.AtualizarHoraRegistroModal -> registroPonto.atualizarHoraRegistroModal(action.hora)
            is HomeAction.DefinirDiaSeguinteRegistroModal -> registroPonto.definirDiaSeguinteRegistroModal(action.ativo)
            is HomeAction.AbrirTimePickerRegistroModal -> registroPonto.abrirTimePickerRegistroModal()
            is HomeAction.FecharTimePickerRegistroModal -> registroPonto.fecharTimePickerRegistroModal()
            is HomeAction.CapturarLocalizacaoRegistroModal -> registroPonto.capturarLocalizacaoRegistroModal()
            is HomeAction.ConfirmarRegistroPontoModal -> registroPonto.confirmarRegistroPontoModal()
            is HomeAction.AtualizarObservacaoRegistroModal -> registroPonto.atualizarObservacaoRegistroModal(
                action.observacao
            )

            is HomeAction.ReprocessarOcrRegistroModal -> {
                val uri = _uiState.value.registrarPontoModal?.fotoUri
                val origem = _uiState.value.registrarPontoModal?.fotoOrigem
                    ?: br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
                if (uri != null) {
                    fotoOcr.atualizarFotoRegistroModal(uri, origem)
                }
            }

            // FOTO DE COMPROVANTE
            is HomeAction.AbrirFotoSourceDialog -> fotoComprovante.abrirFotoSourceDialog()
            is HomeAction.FecharFotoSourceDialog -> fotoComprovante.fecharFotoSourceDialog()
            is HomeAction.AbrirCameraCapture -> fotoComprovante.abrirCameraCapture()
            is HomeAction.FecharCameraCapture -> fotoComprovante.fecharCameraCapture()
            is HomeAction.ConfirmarFotoCamera -> {
                if (_uiState.value.registrarPontoModal != null) {
                    fotoOcr.atualizarFotoRegistroModal(
                        _uiState.value.cameraUri,
                        br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                    )
                } else if (_uiState.value.edicaoModal != null) {
                    fotoOcr.atualizarFotoEdicaoModal(
                        _uiState.value.cameraUri,
                        br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                    )
                } else if (_uiState.value.ausenciaParaAdicionarImagem != null) {
                    _uiState.value.cameraUri?.let { salvarImagemDeAusencia(it) }
                } else {
                    fotoComprovante.confirmarFotoCamera()
                }
            }

            is HomeAction.SelecionarFotoComprovante -> {
                if (_uiState.value.registrarPontoModal != null) {
                    fotoOcr.atualizarFotoRegistroModal(action.uri, action.origem)
                } else if (_uiState.value.edicaoModal != null) {
                    fotoOcr.atualizarFotoEdicaoModal(action.uri, action.origem)
                } else if (_uiState.value.ausenciaParaAdicionarImagem != null) {
                    salvarImagemDeAusencia(action.uri)
                } else {
                    fotoComprovante.selecionarFotoComprovante(action.uri)
                }
            }
            // ══════════════════════════════════════════════════════════════════════
            // AÇÕES DE AUSÊNCIA
            // ══════════════════════════════════════════════════════════════════════

            HomeAction.AdicionarAusencia -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.NavegarParaNovaAusencia(_uiState.value.dataSelecionada.toString()))
                }
            }

            HomeAction.AdicionarFeriado -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.NavegarParaNovoFeriado(_uiState.value.dataSelecionada.toString()))
                }
            }

            is HomeAction.EditarFeriado -> editarFeriado(action.feriado)
            is HomeAction.ExcluirFeriado -> excluirFeriado(action.feriado)

            HomeAction.FecharVisualizacaoAnexoAusencia -> fecharVisualizacaoAnexoAusencia()

            is HomeAction.SolicitarRemocaoImagemAusencia -> solicitarRemocaoImagemAusencia(action.ausencia)
            HomeAction.CancelarRemocaoImagemAusencia -> cancelarRemocaoImagemAusencia()
            is HomeAction.ConfirmarRemocaoImagemAusencia -> confirmarRemocaoImagemAusencia(action.ausencia)

            is HomeAction.EditarAusencia -> editarAusencia(action.ausencia)
            is HomeAction.AbrirFerias -> abrirFerias()

            is HomeAction.SolicitarExcluirAusencia -> solicitarExcluirAusencia(action.ausencia)
            HomeAction.CancelarExcluirAusencia -> cancelarExcluirAusencia()
            is HomeAction.ConfirmarExcluirAusencia -> confirmarExcluirAusencia(action.ausencia)

            is HomeAction.AdicionarImagemAusenciaCamera -> adicionarImagemAusenciaCamera(action.ausencia)

            is HomeAction.AdicionarImagemAusenciaGaleria -> adicionarImagemAusenciaGaleria(action.ausencia)

            is HomeAction.RemoverImagemAusencia -> removerImagemAusencia(action.ausencia)

            is HomeAction.VerAnexoAusencia -> verAnexoAusencia(action.ausencia)

            is HomeAction.EditarImagemAusencia -> editarImagemAusencia(action.ausencia)

            is HomeAction.AdicionarAnexoAusencia -> adicionarAnexoAusencia(action.ausencia)

            is HomeAction.ExcluirAusencia -> excluirAusencia(action.ausencia)
            is HomeAction.AbrirDocumentosFerias ->
                _uiState.update { it.copy(ausenciaComDocumentosAbertos = action.ausencia) }
            HomeAction.FecharDocumentosFerias ->
                _uiState.update { it.copy(ausenciaComDocumentosAbertos = null) }
        }
    }

    fun dismissarPopupInconsistencia() {
        _uiState.update { it.copy(inconsistenciaPopupDismissed = true) }
    }

    private fun adicionarImagemAusenciaCamera(ausencia: Ausencia) {
        _uiState.update {
            it.copy(ausenciaParaAdicionarImagem = ausencia, showCameraCapture = true)
        }
    }

    private fun adicionarImagemAusenciaGaleria(ausencia: Ausencia) {
        _uiState.update {
            it.copy(ausenciaParaAdicionarImagem = ausencia, showFotoSourceDialog = true)
        }
    }

    private fun removerImagemAusencia(ausencia: Ausencia) {
        solicitarRemocaoImagemAusencia(ausencia)
    }

    private fun editarImagemAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditorImagemAusencia(ausencia.id))
        }
    }

    private fun salvarImagemEditadaAusencia(ausenciaId: Long, path: String) {
        viewModelScope.launch {
            runCatching {
                val arquivo = File(path)
                val comprovantesDir = File(context.filesDir, "comprovantes")

                val imagemUri = if (
                    arquivo.absolutePath.startsWith(comprovantesDir.absolutePath)
                ) {
                    arquivo.name
                } else {
                    arquivo.absolutePath
                }

                ausenciaRepository.atualizarImagemUri(
                    ausenciaId = ausenciaId,
                    imagemUri = imagemUri,
                    fotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.EDITADA
                )

                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Imagem atualizada"))
            }.onFailure { erro ->
                Timber.e(erro, "Erro ao salvar imagem editada da ausência")
                _uiEvent.emit(
                    HomeUiEvent.MostrarErro(
                        erro.message ?: "Erro ao salvar imagem editada"
                    )
                )
            }
        }
    }

    private fun salvarImagemDeAusencia(uri: Uri) {
        val ausencia = _uiState.value.ausenciaParaAdicionarImagem ?: return
        _uiState.update {
            it.copy(
                ausenciaParaAdicionarImagem = null,
                showCameraCapture = false,
                showFotoSourceDialog = false
            )
        }
        viewModelScope.launch {
            val relativePath = salvarImagemAusenciaUseCase(uri, ausencia)
            if (relativePath != null) {
                ausenciaRepository.atualizarImagemUri(
                    ausenciaId = ausencia.id,
                    imagemUri = relativePath,
                    fotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                )
                fotoComprovante.enfileirarUploadImagem(
                    entityType = CloudSyncQueueWorker.ENTITY_AUSENCIA_IMAGEM,
                    entityId = ausencia.id,
                    relativePath = relativePath
                )
                carga.carregarPontosDoDia()
                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Comprovante salvo com sucesso."))
            } else {
                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Erro ao salvar comprovante."))
            }
        }
    }

    private fun verAnexoAusencia(ausencia: Ausencia) {
        val imagemUri = ausencia.imagemUri
        if (imagemUri.isNullOrBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Esta ausência não possui comprovante."))
            }
            return
        }

        val resolvedPath = resolverPathAusencia(imagemUri)
        _uiState.update {
            it.copy(
                ausenciaParaVisualizarAnexo = ausencia,
                ausenciaAnexoPathResolvido = resolvedPath
            )
        }
    }

    private fun resolverPathAusencia(imagemUri: String): String = when {
        imagemUri.startsWith("content://") || imagemUri.startsWith("file://") -> imagemUri
        imagemUri.startsWith("/") -> imagemUri
        else -> File(
            comprovanteImageStorage.appContext.filesDir,
            "comprovantes/$imagemUri"
        ).absolutePath
    }

    private fun solicitarRemocaoImagemAusencia(ausencia: Ausencia) {
        _uiState.update {
            it.copy(ausenciaParaRemoverImagem = ausencia)
        }
    }

    private fun cancelarRemocaoImagemAusencia() {
        _uiState.update {
            it.copy(ausenciaParaRemoverImagem = null)
        }
    }

    private fun confirmarRemocaoImagemAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            try {
                val ausenciaAtualizada = ausencia.copy(
                    imagemUri = null
                )

                ausenciaRepository.atualizar(ausenciaAtualizada)

                _uiState.update {
                    it.copy(ausenciaParaRemoverImagem = null)
                }

                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Comprovante removido com sucesso."))
                carga.carregarPontosDoDia()
            } catch (e: Exception) {
                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Erro ao remover comprovante."))
            }
        }
    }

    private fun abrirFerias() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaFerias(empregoId))
        }
    }

    private fun editarAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarAusencia(ausencia.id))
        }
    }

    private fun solicitarExcluirAusencia(ausencia: Ausencia) {
        if (ausencia.tipo != TipoAusencia.Ferias) {
            _uiState.update {
                it.copy(ausenciaParaExcluir = ausencia, documentosDaAusenciaParaExcluir = 0)
            }
            return
        }
        // Férias: a confirmação diz quantos documentos vão junto; se a contagem falhar, segue sem ela.
        viewModelScope.launch {
            val quantidade = try {
                contarDocumentosFeriasUseCase(ausencia.id)
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Falha ao contar documentos da férias")
                0
            }
            _uiState.update {
                it.copy(ausenciaParaExcluir = ausencia, documentosDaAusenciaParaExcluir = quantidade)
            }
        }
    }

    private fun cancelarExcluirAusencia() {
        _uiState.update {
            it.copy(ausenciaParaExcluir = null, documentosDaAusenciaParaExcluir = 0)
        }
    }

    private fun confirmarExcluirAusencia(ausencia: Ausencia) {
        viewModelScope.launch {
            // O caso de uso também apaga os arquivos dos documentos das férias (sem órfãos).
            when (excluirAusenciaUseCase(ausencia)) {
                is ResultadoExcluirAusencia.Sucesso -> {
                    _uiState.update {
                        it.copy(ausenciaParaExcluir = null, documentosDaAusenciaParaExcluir = 0)
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem("Ausência excluída com sucesso."))
                    carga.carregarPontosDoDia()
                }

                is ResultadoExcluirAusencia.Erro -> {
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem("Erro ao excluir ausência."))
                }
            }
        }
    }

    private fun fecharVisualizacaoAnexoAusencia() {
        _uiState.update {
            it.copy(ausenciaParaVisualizarAnexo = null, ausenciaAnexoPathResolvido = null)
        }
    }

    private fun adicionarAnexoAusencia(ausencia: Ausencia) {
        adicionarImagemAusenciaCamera(ausencia)
    }

    private fun excluirAusencia(ausencia: Ausencia) {
        solicitarExcluirAusencia(ausencia)
    }

}
