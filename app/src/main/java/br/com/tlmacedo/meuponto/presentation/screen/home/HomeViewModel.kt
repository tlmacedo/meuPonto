// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.analytics.AnalyticsHelper
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoComprovanteEntity
import br.com.tlmacedo.meuponto.data.local.preferences.BancoHorasPreferences
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.data.service.OcrService
import br.com.tlmacedo.meuponto.domain.extensions.toTipoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.SincronizacaoStatus
import br.com.tlmacedo.meuponto.domain.model.Usuario
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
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
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.selecionarProximaFeriasCountdown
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
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import br.com.tlmacedo.meuponto.util.DateFormatters
import br.com.tlmacedo.meuponto.util.foto.ImageHashCalculator
import br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler
import br.com.tlmacedo.meuponto.worker.CloudSyncQueueWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.exclusao.ResultadoExcluirAusencia
import timber.log.Timber
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.abs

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

    private var pontosCollectionJob: Job? = null
    private var bancoHorasCollectionJob: Job? = null
    private var versaoJornadaCollectionJob: Job? = null

    /** Ponto cujo turno (intervalo) precisa ser resolvido após carregar uiState.intervalos, para destacar sem abrir modal (busca da Home). */
    private var pontoIdPendenteDestaque: Long? = null

    private var usuarioLogado: Usuario? = null

    init {
        carregarUsuarioLogado()
        carregarEmpregoAtivo()
        carregarEmpregos()
        carregarPontosDoDia()
        carregarBancoHoras()
        observarAjustesSaldoDoDia()
        observarMudancasAusenciasDoEmprego()
        observarContadorFerias()
        observarContagemDocumentosFerias()
        observarFinalizacaoResumoDiaCalculado()
        observarGarantiaZeramentosAutomaticosBancoHoras()
        iniciarRelogioAtualizado()
        observarSyncStatus()
        dispararSyncQueueWorkerSeNecessario()
        observarEstiloResumoDia()
        observarManterResumoBotaoRegistroFixos()
        observarEstiloVisualizacaoTurno()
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

                carregarPontosDoDia()
                carregarBancoHoras()
                atualizarWidget()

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

    private fun observarMudancasAusenciasDoEmprego() {
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id }
                .distinctUntilChanged()
                .collectLatest { empregoId ->
                    if (empregoId == null || empregoId <= 0L) {
                        return@collectLatest
                    }

                    var primeiraEmissao = true

                    ausenciaRepository.observarPorEmprego(empregoId)
                        .map { ausencias ->
                            ausencias
                                .map { ausencia ->
                                    listOf(
                                        ausencia.id,
                                        ausencia.dataInicio,
                                        ausencia.dataFim,
                                        ausencia.tipo.descricao,
                                        ausencia.ativo,
                                        ausencia.exibirContadorFerias,
                                        ausencia.atualizadoEm
                                    ).joinToString("|")
                                }
                                .sorted()
                        }
                        .distinctUntilChanged()
                        .collectLatest {
                            if (primeiraEmissao) {
                                primeiraEmissao = false
                                return@collectLatest
                            }

                            Timber.i(
                                "Ausências alteradas. Recalculando Home: empregoId=%d, dataSelecionada=%s",
                                empregoId,
                                _uiState.value.dataSelecionada
                            )

                            _uiState.update { state ->
                                state.copy(
                                    resumoDiaCompleto = null,
                                    bancoHorasDiaAnteriorMinutos = null,
                                    isResumoDiaCalculando = true,
                                    isBancoHorasCalculando = true
                                )
                            }

                            carregarPontosDoDia()
                            carregarBancoHoras()
                            recarregarAjustesSaldoDoDiaAtual()
                            atualizarWidget()
                        }
                }
        }
    }

    private fun observarContadorFerias() {
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id to state.dataSelecionada }
                .distinctUntilChanged()
                .collectLatest { (empregoId, dataAtiva) ->
                    if (empregoId == null || empregoId <= 0L) {
                        _uiState.update { it.copy(feriasCountdown = null) }
                        return@collectLatest
                    }

                    ausenciaRepository.observarPorEmprego(empregoId)
                        .collectLatest { ausencias ->
                            _uiState.update { state ->
                                /*
                                 * O contador da Home deve ser calculado a partir do
                                 * dia ativo na tela, não do relógio do dispositivo.
                                 *
                                 * Assim, ao navegar entre os dias, o card acompanha
                                 * a data que o usuário está consultando.
                                 */
                                state.copy(
                                    feriasCountdown = selecionarProximaFeriasCountdown(
                                        ausencias = ausencias,
                                        empregoId = empregoId,
                                        hoje = dataAtiva
                                    )
                                )
                            }
                        }
                }
        }
    }


    /**
     * Garante que o placeholder "--h --min" saia da tela assim que o resumo
     * calculado chegar no UiState.
     *
     * Esse observador é defensivo para fluxos externos, como criação/edição/
     * exclusão de ausência, onde o dado muda fora da Home e o recálculo vem
     * por observer.
     */
    private fun observarFinalizacaoResumoDiaCalculado() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarFinalizacaoResumoDiaCalculado")
        viewModelScope.launch {
            uiState
                .map { state ->
                    Triple(
                        state.dataSelecionada,
                        state.resumoDiaCompleto,
                        state.isResumoDiaCalculando
                    )
                }
                .distinctUntilChanged()
                .collectLatest { (_, resumoCompleto, calculando) ->
                    if (calculando && resumoCompleto != null) {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                isResumoDiaCalculando = false
                            )
                        }
                    }
                }
        }
    }

    private fun observarGarantiaZeramentosAutomaticosBancoHoras() {
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id }
                .distinctUntilChanged()
                .collectLatest { empregoId ->
                    if (empregoId == null || empregoId <= 0L) {
                        return@collectLatest
                    }

                    runCatching {
                        gerenciarCicloBancoHorasUseCase(empregoId)
                    }

                    // Correção retroativa única (CHM-20260811-FC61133A): unifica o motor de
                    // cálculo dos saldos já salvos em fechamentos antigos, que podiam divergir
                    // do valor exibido no card por terem sido gravados com um motor mais simples.
                    if (!bancoHorasPreferences.recalculoSaldosFechamentoV1Executado) {
                        runCatching {
                            recalcularSaldosFechamentosBancoUseCase(empregoId)
                        }
                        bancoHorasPreferences.recalculoSaldosFechamentoV1Executado = true
                    }

                    recarregarAjustesSaldoDoDiaAtual()
                    carregarBancoHoras()
                    // Recalcula estadoCiclo após o fechamento automático rodar em background.
                    // Isso NÃO esconde o card sozinho: VerificarCicloPendenteUseCase agora reporta
                    // "Pendente" enquanto houver um FechamentoPeriodo não reconhecido pelo usuário,
                    // então o banner some apenas quando o usuário clicar em "Fechar Ciclo".
                    Timber.d("evento=home_ciclo_estado_recalculo_apos_fechamento_automatico empregoId=$empregoId")
                    verificarCicloBancoHoras()
                }
        }
    }

    private fun observarAjustesSaldoDoDia() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarAjustesSaldoDoDia")
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id to state.dataSelecionada }
                .distinctUntilChanged()
                .collectLatest { (empregoId, dataSelecionada) ->
                    if (empregoId == null || empregoId <= 0L) {
                        _uiState.update { it.copy(ajustesSaldoDoDia = emptyList()) }
                        return@collectLatest
                    }

                    val ajustesDoDia = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                        .filter { ajuste -> ajuste.data == dataSelecionada }
                        .sortedWith(compareBy({ it.data }, { it.criadoEm }))

                    _uiState.update { it.copy(ajustesSaldoDoDia = ajustesDoDia) }
                }
        }
    }

    private fun editarAjusteSaldo(
        ajuste: br.com.tlmacedo.meuponto.domain.model.AjusteSaldo,
        horas: Int,
        minutos: Int
    ) {
        viewModelScope.launch {
            val sinal = if (ajuste.minutos < 0) -1 else 1
            val totalMinutos = (horas * 60 + minutos) * sinal

            ajusteSaldoRepository.atualizar(
                ajuste.copy(
                    minutos = totalMinutos,
                    atualizadoEm = LocalDateTime.now()
                )
            )

            recarregarAjustesSaldoDoDiaAtual()
            carregarBancoHoras()
        }
    }

    private fun excluirAjusteSaldo(
        ajuste: br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
    ) {
        viewModelScope.launch {
            ajusteSaldoRepository.excluirPorId(ajuste.id)

            recarregarAjustesSaldoDoDiaAtual()
            carregarBancoHoras()
        }
    }

    private suspend fun recarregarAjustesSaldoDoDiaAtual() {
        val state = _uiState.value
        val empregoId = state.empregoAtivo?.id

        if (empregoId == null || empregoId <= 0L) {
            _uiState.update { it.copy(ajustesSaldoDoDia = emptyList()) }
            return
        }

        val ajustesDoDia = ajusteSaldoRepository.buscarPorEmprego(empregoId)
            .filter { ajuste -> ajuste.data == state.dataSelecionada }
            .sortedWith(compareBy({ it.data }, { it.criadoEm }))

        _uiState.update { it.copy(ajustesSaldoDoDia = ajustesDoDia) }
    }

    /** Abre o dialog de criação de ajuste de saldo, resetando o formulário. */
    private fun abrirNovoAjusteSaldo() {
        _uiState.update {
            it.copy(
                mostrarDialogNovoAjusteSaldo = true,
                novoAjusteIsCredito = true,
                novoAjusteHoras = 0,
                novoAjusteMinutos = 0,
                novoAjusteJustificativa = "",
                novoAjusteErro = null
            )
        }
    }

    private fun fecharNovoAjusteSaldo() {
        _uiState.update { it.copy(mostrarDialogNovoAjusteSaldo = false, novoAjusteErro = null) }
    }

    /**
     * Registra um novo ajuste de saldo para a data selecionada via [RegistrarAjusteSaldoUseCase],
     * reutilizando as mesmas validações de negócio (minutos != 0, justificativa 10-500 chars,
     * sem data futura, limite de 4h por ajuste) já aplicadas na tela de gestão de ajustes.
     */
    private fun salvarNovoAjusteSaldo() {
        val state = _uiState.value
        val empregoId = state.empregoAtivo?.id
        if (empregoId == null || empregoId <= 0L) return

        val sinal = if (state.novoAjusteIsCredito) 1 else -1
        val minutos = (state.novoAjusteHoras * 60 + state.novoAjusteMinutos) * sinal

        viewModelScope.launch {
            Timber.i(
                "evento=home_ajuste_saldo_fluxo_inicio func=salvarNovoAjusteSaldo empregoId=%d data=%s minutos=%d",
                empregoId,
                state.dataSelecionada,
                minutos
            )
            _uiState.update { it.copy(novoAjusteSalvando = true, novoAjusteErro = null) }

            when (
                val resultado = registrarAjusteSaldoUseCase(
                    empregoId = empregoId,
                    data = state.dataSelecionada,
                    minutos = minutos,
                    justificativa = state.novoAjusteJustificativa.trim()
                )
            ) {
                is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso -> {
                    Timber.i(
                        "evento=home_ajuste_saldo_sucesso func=salvarNovoAjusteSaldo ajusteId=%d",
                        resultado.ajuste.id
                    )
                    _uiState.update {
                        it.copy(mostrarDialogNovoAjusteSaldo = false, novoAjusteSalvando = false)
                    }
                    recarregarAjustesSaldoDoDiaAtual()
                    carregarBancoHoras()
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem("Ajuste de saldo registrado"))
                }

                is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro -> {
                    Timber.w(
                        "evento=home_ajuste_saldo_erro func=salvarNovoAjusteSaldo mensagem=%s",
                        resultado.mensagem
                    )
                    _uiState.update {
                        it.copy(novoAjusteSalvando = false, novoAjusteErro = resultado.mensagem)
                    }
                }
            }
        }
    }

    private fun dispararSyncQueueWorkerSeNecessario() {
        viewModelScope.launch {
            cloudSyncQueueDao.contarPendentes().collectLatest { count ->
                if (count > 0) CloudSyncQueueWorker.enqueue(context)
            }
        }
    }

    private fun observarSyncStatus() {
        viewModelScope.launch {
            cloudSyncQueueDao.observarTodos().collectLatest { fila ->
                val status = when {
                    fila.isEmpty() -> SincronizacaoStatus.Sincronizado
                    fila.any { it.ultimoErro != null } -> SincronizacaoStatus.Erro
                    else -> SincronizacaoStatus.Pendente(fila.size)
                }
                _uiState.update { it.copy(sincronizacaoStatus = status) }
            }
        }
    }

    private fun observarEstiloResumoDia() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarEstiloResumoDia")
        viewModelScope.launch {
            preferenciasRepository.observarEstiloResumoDia().collectLatest { estiloKey ->
                _uiState.update { it.copy(estiloResumoDia = EstiloResumoDia.fromKey(estiloKey)) }
            }
        }
    }

    private fun definirEstiloResumoDia(estilo: EstiloResumoDia) {
        Timber.i("evento=home_resumo_dia_estilo_alterado estiloAnterior=${_uiState.value.estiloResumoDia.key} estiloNovo=${estilo.key}")
        _uiState.update { it.copy(estiloResumoDia = estilo) }
        viewModelScope.launch {
            preferenciasRepository.definirEstiloResumoDia(estilo.key)
        }
    }

    private fun observarManterResumoBotaoRegistroFixos() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarManterResumoBotaoRegistroFixos")
        viewModelScope.launch {
            preferenciasRepository.observarManterResumoBotaoRegistroFixos().collectLatest { fixo ->
                _uiState.update { it.copy(manterResumoBotaoRegistroFixos = fixo) }
            }
        }
    }

    private fun definirResumoBotaoRegistroFixos(fixo: Boolean) {
        _uiState.update { it.copy(manterResumoBotaoRegistroFixos = fixo) }
        viewModelScope.launch {
            preferenciasRepository.definirManterResumoBotaoRegistroFixos(fixo)
        }
    }

    private fun observarEstiloVisualizacaoTurno() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarEstiloVisualizacaoTurno")
        viewModelScope.launch {
            preferenciasRepository.observarEstiloVisualizacaoTurno().collectLatest { estilo ->
                _uiState.update { it.copy(estiloVisualizacaoTurno = estilo) }
            }
        }
    }

    fun onAction(action: HomeAction) {
        when (action) {
            is HomeAction.RecarregarConfiguracaoEmprego -> recarregarConfiguracaoEmprego()
            is HomeAction.RegistrarPontoAgora -> abrirRegistrarPontoModal(
                LocalDateTime.of(
                    _uiState.value.dataSelecionada,
                    LocalTime.now()
                )
            )

            is HomeAction.EditarAjusteSaldo -> editarAjusteSaldo(
                ajuste = action.ajuste,
                horas = action.horas,
                minutos = action.minutos
            )

            is HomeAction.ExcluirAjusteSaldo -> excluirAjusteSaldo(action.ajuste)

            is HomeAction.AbrirNovoAjusteSaldo -> abrirNovoAjusteSaldo()
            is HomeAction.FecharNovoAjusteSaldo -> fecharNovoAjusteSaldo()
            is HomeAction.AlterarNovoAjusteIsCredito ->
                _uiState.update { it.copy(novoAjusteIsCredito = action.isCredito) }

            is HomeAction.AlterarNovoAjusteHoras ->
                _uiState.update { it.copy(novoAjusteHoras = action.horas) }

            is HomeAction.AlterarNovoAjusteMinutos ->
                _uiState.update { it.copy(novoAjusteMinutos = action.minutos) }

            is HomeAction.AlterarNovoAjusteJustificativa ->
                _uiState.update { it.copy(novoAjusteJustificativa = action.justificativa) }

            is HomeAction.SalvarNovoAjusteSaldo -> salvarNovoAjusteSaldo()

            is HomeAction.AbrirTimePickerDialog -> abrirTimePicker()
            is HomeAction.FecharTimePickerDialog -> fecharTimePicker()
            is HomeAction.RegistrarPontoManual -> abrirRegistrarPontoModal(
                LocalDateTime.of(
                    _uiState.value.dataSelecionada,
                    action.hora
                )
            )

            // ══════════════════════════════════════════════════════════════════════
            // MODAIS DE PONTO
            // ══════════════════════════════════════════════════════════════════════
            is HomeAction.AbrirEdicaoModal -> abrirEdicaoModal(action.ponto)
            is HomeAction.FecharEdicaoModal -> fecharEdicaoModal()
            is HomeAction.AtualizarFotoEdicaoModal -> atualizarFotoEdicaoModal(
                action.uri,
                action.origem
            )

            is HomeAction.RemoverFotoEdicaoModal -> removerFotoEdicaoModal()
            is HomeAction.ReprocessarOcrEdicaoModal -> reprocessarOcrEdicaoModal()
            is HomeAction.SalvarEdicaoModal -> salvarEdicaoModal(
                action.pontoId,
                action.hora,
                action.nsr,
                action.motivo,
                action.detalhes,
                action.observacao
            )

            is HomeAction.AbrirExclusaoModal -> abrirExclusaoModal(action.ponto)
            is HomeAction.FecharExclusaoModal -> fecharExclusaoModal()
            is HomeAction.ConfirmarExclusaoModal -> confirmarExclusaoModal(
                action.pontoId,
                action.motivo
            )

            is HomeAction.AbrirLocalizacaoModal -> abrirLocalizacaoModal(action.ponto)
            is HomeAction.FecharLocalizacaoModal -> fecharLocalizacaoModal()
            is HomeAction.AbrirFotoModal -> abrirFotoModal(action.ponto)
            is HomeAction.FecharFotoModal -> fecharFotoModal()
            is HomeAction.SalvarFotoModal -> salvarFotoModal(action.pontoId, action.path)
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
            is HomeAction.DiaAnterior -> navegarDiaAnterior()
            is HomeAction.ProximoDia -> navegarProximoDia()
            is HomeAction.IrParaHoje -> irParaHoje()
            is HomeAction.SelecionarData -> selecionarData(action.data)
            is HomeAction.SelecionarDataEDestacarItem ->
                selecionarDataEDestacarItem(action.data, action.itemKey, action.pontoId)

            is HomeAction.LimparItemDestacado ->
                _uiState.update { it.copy(itemKeyParaDestacar = null) }
            is HomeAction.AbrirSeletorEmprego -> abrirSeletorEmprego()
            is HomeAction.FecharSeletorEmprego -> fecharSeletorEmprego()
            is HomeAction.SelecionarEmprego -> selecionarEmprego(action.emprego)
            is HomeAction.NavegarParaHistorico -> navegarParaHistorico()
            is HomeAction.NavegarParaConfiguracoes -> navegarParaConfiguracoes()
            is HomeAction.NavegarParaBackup -> navegarParaBackup()
            is HomeAction.AtualizarHora -> atualizarHora()
            is HomeAction.LimparErro -> limparErro()
            is HomeAction.SetErroInline -> _uiState.update { it.copy(erro = action.mensagem) }
            is HomeAction.RecarregarDados -> recarregarDados()
            is HomeAction.MostrarMensagem -> {
                viewModelScope.launch {
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem(action.mensagem))
                }
            }
            is HomeAction.DefinirEstiloResumoDia -> definirEstiloResumoDia(action.estilo)
            is HomeAction.DefinirResumoBotaoRegistroFixos -> definirResumoBotaoRegistroFixos(action.fixo)

            is HomeAction.AbrirDatePicker -> abrirDatePicker()
            is HomeAction.FecharDatePicker -> fecharDatePicker()
            is HomeAction.NavegarParaNovoEmprego -> navegarParaNovoEmprego()
            is HomeAction.NavegarParaEditarEmprego -> navegarParaEditarEmprego()
            is HomeAction.AbrirMenuEmprego -> abrirMenuEmprego()
            is HomeAction.FecharMenuEmprego -> fecharMenuEmprego()
            is HomeAction.AbrirDialogFechamentoCiclo -> abrirDialogFechamentoCiclo()
            is HomeAction.FecharDialogFechamentoCiclo -> fecharDialogFechamentoCiclo()
            is HomeAction.ConfirmarFechamentoCiclo -> confirmarFechamentoCiclo()
            is HomeAction.NavegarParaHistoricoCiclos -> navegarParaHistoricoCiclos()
            is HomeAction.NavegarParaGraficosDoCiclo -> navegarParaGraficosDoCiclo()
            is HomeAction.NavegarParaEditarJornada -> navegarParaEditarJornada()

            // NOVO MODAL DE REGISTRO
            is HomeAction.AbrirRegistrarPontoModal -> abrirRegistrarPontoModal(action.dataHora)
            is HomeAction.FecharRegistrarPontoModal -> fecharRegistrarPontoModal()
            is HomeAction.AtualizarNsrRegistroModal -> atualizarNsrRegistroModal(action.nsr)
            is HomeAction.AtualizarFotoRegistroModal -> atualizarFotoRegistroModal(
                action.uri,
                action.origem
            )

            is HomeAction.AtualizarHoraRegistroModal -> atualizarHoraRegistroModal(action.hora)
            is HomeAction.DefinirDiaSeguinteRegistroModal -> definirDiaSeguinteRegistroModal(action.ativo)
            is HomeAction.AbrirTimePickerRegistroModal -> abrirTimePickerRegistroModal()
            is HomeAction.FecharTimePickerRegistroModal -> fecharTimePickerRegistroModal()
            is HomeAction.CapturarLocalizacaoRegistroModal -> capturarLocalizacaoRegistroModal()
            is HomeAction.ConfirmarRegistroPontoModal -> confirmarRegistroPontoModal()
            is HomeAction.AtualizarObservacaoRegistroModal -> atualizarObservacaoRegistroModal(
                action.observacao
            )

            is HomeAction.ReprocessarOcrRegistroModal -> {
                val uri = _uiState.value.registrarPontoModal?.fotoUri
                val origem = _uiState.value.registrarPontoModal?.fotoOrigem
                    ?: br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
                if (uri != null) {
                    atualizarFotoRegistroModal(uri, origem)
                }
            }

            // FOTO DE COMPROVANTE
            is HomeAction.AbrirFotoSourceDialog -> abrirFotoSourceDialog()
            is HomeAction.FecharFotoSourceDialog -> fecharFotoSourceDialog()
            is HomeAction.AbrirCameraCapture -> abrirCameraCapture()
            is HomeAction.FecharCameraCapture -> fecharCameraCapture()
            is HomeAction.ConfirmarFotoCamera -> {
                if (_uiState.value.registrarPontoModal != null) {
                    atualizarFotoRegistroModal(
                        _uiState.value.cameraUri,
                        br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                    )
                } else if (_uiState.value.edicaoModal != null) {
                    atualizarFotoEdicaoModal(
                        _uiState.value.cameraUri,
                        br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA
                    )
                } else if (_uiState.value.ausenciaParaAdicionarImagem != null) {
                    _uiState.value.cameraUri?.let { salvarImagemDeAusencia(it) }
                } else {
                    confirmarFotoCamera()
                }
            }

            is HomeAction.SelecionarFotoComprovante -> {
                if (_uiState.value.registrarPontoModal != null) {
                    atualizarFotoRegistroModal(action.uri, action.origem)
                } else if (_uiState.value.edicaoModal != null) {
                    atualizarFotoEdicaoModal(action.uri, action.origem)
                } else if (_uiState.value.ausenciaParaAdicionarImagem != null) {
                    salvarImagemDeAusencia(action.uri)
                } else {
                    selecionarFotoComprovante(action.uri)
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

    // ══════════════════════════════════════════════════════════════════════
    // MODAIS DE PONTO
    // ══════════════════════════════════════════════════════════════════════

    // ══════════════════════════════════════════════════════════════════════
    // RECARREGAR CONFIGURAÇÃO (quando volta de outras telas)
    // ══════════════════════════════════════════════════════════════════════
    private fun recarregarConfiguracaoEmprego() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        viewModelScope.launch {
            val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            _uiState.update { it.copy(configuracaoEmprego = configuracao) }
            Timber.d("Configuração recarregada: fotoObrigatoria=${configuracao?.fotoObrigatoria}")
        }
    }

    // ── EDIÇÃO ──────────────────────────────────────────────────────────────

    private fun abrirEdicaoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)

        val fotoPathAbsoluto = ponto.fotoComprovantePath?.let { relativePath ->
            if (relativePath.startsWith("/")) relativePath
            else comprovanteImageStorage.getComprovantesDirectory()
                ?.resolve(relativePath)?.absolutePath
        }

        _uiState.update {
            it.copy(
                edicaoModal = EdicaoModalState(
                    ponto = ponto,
                    indicePonto = indice,
                    fotoPathAbsoluto = fotoPathAbsoluto
                )
            )
        }
    }

    private fun fecharEdicaoModal() {
        _uiState.update { it.copy(edicaoModal = null) }
    }

    private fun atualizarFotoEdicaoModal(
        uri: Uri?,
        origem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
    ) {
        _uiState.update { state ->
            state.copy(
                edicaoModal = state.edicaoModal?.copy(
                    fotoUri = uri,
                    fotoOrigem = origem,
                    fotoRemovida = uri == null,
                    isProcessingOcr = uri != null && state.configuracaoEmprego?.fotoRegistrarPontoOcr == true
                ),
                showFotoSourceDialog = false
            )
        }

        if (uri != null && _uiState.value.configuracaoEmprego?.fotoRegistrarPontoOcr == true) {
            viewModelScope.launch {
                val configuracao = _uiState.value.configuracaoEmprego ?: return@launch
                val dataSelecionada = _uiState.value.dataSelecionada
                val dataEsperadaComprovante =
                    _uiState.value.registrarPontoModal?.dataHora?.toLocalDate()
                        ?: dataSelecionada
                val empregoAtivo = _uiState.value.empregoAtivo ?: return@launch
                val empregoId = empregoAtivo.id

                // Busca horários habituais
                val diaSemana = DiaSemana.fromJavaDayOfWeek(dataSelecionada.dayOfWeek)
                val horarioDia =
                    horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)
                val habituais = listOfNotNull(
                    horarioDia?.entradaIdeal,
                    horarioDia?.saidaIntervaloIdeal,
                    horarioDia?.voltaIntervaloIdeal,
                    horarioDia?.saidaIdeal
                )

                val resultadosOcr = ocrService.extrairDadosMultiplosComprovantes(
                    uri = uri,
                    horariosHabituais = habituais,
                    empregoId = empregoId
                )

                if (resultadosOcr.isNotEmpty()) {
                    val resultado = resultadosOcr.first()
                    val nsrLimpissimo = resultado.nsr?.replace(Regex("[^0-9]"), "")
                        ?.replaceFirst("^0+".toRegex(), "")
                    val finalUri =
                        resultado.imagemRecortadaPath?.let { Uri.fromFile(File(it)) } ?: uri

                    _uiState.update { state ->
                        state.copy(
                            edicaoModal = state.edicaoModal?.copy(
                                ocrSucesso = true,
                                isProcessingOcr = false,
                                fotoUri = finalUri,
                                ponto = state.edicaoModal.ponto.copy(
                                    nsr = if (configuracao.habilitarNsr) (nsrLimpissimo
                                        ?: state.edicaoModal.ponto.nsr) else state.edicaoModal.ponto.nsr,
                                    nsrAutoFilled = configuracao.habilitarNsr && nsrLimpissimo != null,
                                    dataHora = resultado.hora?.let {
                                        LocalDateTime.of(state.edicaoModal.ponto.data, it)
                                    } ?: state.edicaoModal.ponto.dataHora,
                                    horaAutoFilled = resultado.hora != null,
                                    dataAutoFilled = resultado.data != null
                                )
                            )
                        )
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem("Dados extraídos com sucesso!"))
                } else {
                    _uiState.update { state ->
                        state.copy(edicaoModal = state.edicaoModal?.copy(isProcessingOcr = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem("Não foi possível extrair dados automaticamente."))
                }
            }
        }
    }

    private fun removerFotoEdicaoModal() {
        _uiState.update { state ->
            state.copy(
                edicaoModal = state.edicaoModal?.copy(
                    fotoUri = null,
                    fotoPathAbsoluto = null,
                    fotoRemovida = true
                )
            )
        }
    }

    private fun reprocessarOcrEdicaoModal() {
        val modal = _uiState.value.edicaoModal ?: return
        val uri = modal.fotoUri ?: modal.fotoPathAbsoluto?.let { Uri.fromFile(File(it)) }
        ?: return

        atualizarFotoEdicaoModal(uri, modal.fotoOrigem)
    }

    private fun salvarEdicaoModal(
        pontoId: Long,
        hora: LocalTime,
        nsr: String?,
        motivo: MotivoEdicao,
        detalhes: String?,
        observacao: String? = null
    ) {
        viewModelScope.launch {
            val modalState = _uiState.value.edicaoModal ?: return@launch

            _uiState.update { state ->
                state.copy(
                    edicaoModal = state.edicaoModal?.copy(isSaving = true)
                )
            }

            try {
                val motivoCompleto = when {
                    motivo == MotivoEdicao.OUTRO -> detalhes ?: ""
                    motivo.requerDetalhes && !detalhes.isNullOrBlank() ->
                        "${motivo.descricao}: $detalhes"

                    else -> motivo.descricao
                }

                // Buscar o ponto atual
                val pontoAtual = _uiState.value.pontosHoje.find { it.id == pontoId }

                if (pontoAtual != null) {
                    var novoPath = pontoAtual.fotoComprovantePath

                    // Lógica de foto
                    if (modalState.fotoRemovida) {
                        novoPath = null
                        fotoComprovanteDao.excluirPorPontoId(pontoId)
                    }

                    modalState.fotoUri?.let { uri ->
                        val dataHoraPonto = LocalDateTime.of(pontoAtual.data, hora)
                        val relativePath = comprovanteImageStorage.saveFromUri(
                            uri = uri,
                            empregoId = _uiState.value.empregoAtivo?.id ?: 0L,
                            pontoId = pontoId,
                            dataHora = dataHoraPonto
                        )
                        if (relativePath != null) {
                            novoPath = relativePath
                        }
                    }

                    val pontoAtualizado = pontoAtual.copy(
                        dataHora = LocalDateTime.of(pontoAtual.data, hora),
                        horaConsiderada = hora,
                        nsr = nsr,
                        fotoComprovantePath = novoPath,
                        fotoOrigem = modalState.fotoOrigem,
                        isEditadoManualmente = true,
                        nsrAutoFilled = if (nsr != pontoAtual.nsr) false else pontoAtual.nsrAutoFilled,
                        horaAutoFilled = if (hora != pontoAtual.hora) false else pontoAtual.horaAutoFilled,
                        dataAutoFilled = pontoAtual.dataAutoFilled,
                        observacao = buildString {
                            observacao?.let { append(it).append(" | ") }
                            append("[Editado: $motivoCompleto]")
                        }.take(500),
                        atualizadoEm = LocalDateTime.now()
                    )

                    pontoRepository.atualizar(pontoAtualizado)

                    // Atualizar snapshot se houver foto
                    novoPath?.let { path ->
                        registrarSnapshotFotoComprovante(pontoId, path, modalState.fotoOrigem)
                    }
                }

                _uiState.update { it.copy(edicaoModal = null) }
                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Ponto atualizado com sucesso"))
                carregarPontosDoDia()
                carregarBancoHoras()
                atualizarWidget()

            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar edição")
                _uiState.update { state ->
                    state.copy(
                        edicaoModal = state.edicaoModal?.copy(isSaving = false)
                    )
                }
                _uiEvent.emit(HomeUiEvent.MostrarErro("Erro ao atualizar: ${e.message}"))
            }
        }
    }

    // ── EXCLUSÃO ────────────────────────────────────────────────────────────

    private fun abrirExclusaoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)
        _uiState.update {
            it.copy(
                exclusaoModal = ExclusaoModalState(
                    ponto = ponto,
                    indicePonto = indice
                )
            )
        }
    }

    private fun fecharExclusaoModal() {
        _uiState.update { it.copy(exclusaoModal = null) }
    }

    private fun confirmarExclusaoModal(pontoId: Long, motivo: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    exclusaoModal = state.exclusaoModal?.copy(isDeleting = true)
                )
            }

            try {
                val parametros = ExcluirPontoUseCase.Parametros(
                    pontoId = pontoId,
                    motivo = motivo
                )

                when (val resultado = excluirPontoUseCase(parametros)) {
                    is ExcluirPontoUseCase.Resultado.Sucesso -> {
                        _uiState.update { it.copy(exclusaoModal = null) }
                        _uiEvent.emit(HomeUiEvent.MostrarMensagem("Ponto excluído com sucesso"))
                        carregarPontosDoDia()
                        carregarBancoHoras()
                        atualizarWidget()
                    }

                    is ExcluirPontoUseCase.Resultado.Erro -> {
                        _uiState.update { state ->
                            state.copy(
                                exclusaoModal = state.exclusaoModal?.copy(isDeleting = false)
                            )
                        }
                        _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.mensagem))
                    }

                    is ExcluirPontoUseCase.Resultado.NaoEncontrado -> {
                        _uiState.update { it.copy(exclusaoModal = null) }
                        _uiEvent.emit(HomeUiEvent.MostrarErro("Ponto não encontrado"))
                    }

                    is ExcluirPontoUseCase.Resultado.Validacao -> {
                        _uiState.update { state ->
                            state.copy(
                                exclusaoModal = state.exclusaoModal?.copy(isDeleting = false)
                            )
                        }
                        _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.erros.joinToString("\n")))
                    }
                }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        exclusaoModal = state.exclusaoModal?.copy(isDeleting = false)
                    )
                }
                _uiEvent.emit(HomeUiEvent.MostrarErro("Erro ao excluir: ${e.message}"))
            }
        }
    }

    // ── LOCALIZAÇÃO ─────────────────────────────────────────────────────────

    private fun abrirLocalizacaoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)
        _uiState.update {
            it.copy(
                localizacaoModal = LocalizacaoModalState(
                    ponto = ponto,
                    indicePonto = indice
                )
            )
        }
    }

    private fun fecharLocalizacaoModal() {
        _uiState.update { it.copy(localizacaoModal = null) }
    }

    // ── FOTO ────────────────────────────────────────────────────────────────

    private fun abrirFotoModal(ponto: Ponto) {
        val indice = _uiState.value.getIndicePonto(ponto.id)

        // Usar o caminho da foto armazenado no próprio ponto
        val fotoPath = ponto.fotoComprovantePath?.let { relativePath ->
            // Se for caminho absoluto, usar diretamente
            if (relativePath.startsWith("/")) {
                relativePath
            } else {
                // Construir caminho completo a partir do diretório base
                comprovanteImageStorage.getComprovantesDirectory()
                    ?.resolve(relativePath)
                    ?.absolutePath
            }
        }

        _uiState.update {
            it.copy(
                fotoModal = FotoModalState(
                    ponto = ponto,
                    indicePonto = indice,
                    fotoPath = fotoPath
                )
            )
        }
    }

    private fun fecharFotoModal() {
        _uiState.update { it.copy(fotoModal = null) }
    }

    private fun salvarFotoModal(pontoId: Long, path: String) {
        viewModelScope.launch {
            // Ao salvar no modal, o arquivo já é sobrescrito no disco.
            // Precisamos atualizar a origem da foto para "EDITADA" no banco de dados.
            try {
                // Se o path for absoluto, converter para relativo se estiver dentro do dir de comprovantes
                val relativePath = if (path.startsWith("/")) {
                    val baseDir = comprovanteImageStorage.getComprovantesDirectory()?.absolutePath
                    if (baseDir != null && path.startsWith(baseDir)) {
                        path.substring(baseDir.length).removePrefix("/")
                    } else {
                        path
                    }
                } else {
                    path
                }

                pontoRepository.atualizarFotoComprovante(
                    pontoId = pontoId,
                    fotoPath = relativePath,
                    fotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.EDITADA
                )

                // Registrar Snapshot atualizado
                registrarSnapshotFotoComprovante(
                    pontoId,
                    relativePath,
                    br.com.tlmacedo.meuponto.domain.model.FotoOrigem.EDITADA
                )

                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Foto editada e salva com sucesso"))
                carregarPontosDoDia()
            } catch (e: Exception) {
                Timber.e(e, "Erro ao atualizar foto editada")
                _uiEvent.emit(HomeUiEvent.MostrarErro("Erro ao salvar edição da foto"))
            }
        }
    }

    // ── NOVO MODAL DE REGISTRO (UNIFICADO) ──────────────────────────────────

    private fun abrirRegistrarPontoModal(dataHora: LocalDateTime) {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id ?: 0L
            val dataCompetencia = _uiState.value.dataSelecionada
            val diaSemana = DiaSemana.fromJavaDayOfWeek(dataCompetencia.dayOfWeek)
            val horarioDiaSemana =
                horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)

            val resumoComNovoPonto = calcularResumoDiaUseCase(
                pontos = _uiState.value.pontosHoje + Ponto(
                    id = 0,
                    empregoId = empregoId,
                    dataHora = dataHora,
                    horaConsiderada = dataHora.toLocalTime()
                ),
                data = dataHora.toLocalDate(),
                horarioDiaSemana = horarioDiaSemana,
                tipoAusencia = _uiState.value.resumoDia.tipoAusencia
            )

            val config = _uiState.value.configuracaoEmprego
            val observacaoObrigatoria = config?.comentarioObrigatorioHoraExtra == true &&
                    (resumoComNovoPonto.saldoDiaMinutos > config.limiteHoraExtraSemComentario)

            _uiState.update {
                it.copy(
                    registrarPontoModal = RegistrarPontoModalState(
                        dataHora = dataHora,
                        dataCompetencia = dataCompetencia,
                        isObservacaoObrigatoria = observacaoObrigatoria
                    )
                )
            }

            // Iniciar captura de localização se habilitado e for automática
            if (_uiState.value.localizacaoHabilitada && _uiState.value.configuracaoEmprego?.localizacaoAutomatica == true) {
                capturarLocalizacaoRegistroModal()
            }
        }
    }

    private fun fecharRegistrarPontoModal() {
        _uiState.update { it.copy(registrarPontoModal = null) }
    }

    private fun atualizarNsrRegistroModal(nsr: String) {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(
                    nsr = nsr,
                    nsrAutoFilled = false
                )
            )
        }
    }

    private fun atualizarObservacaoRegistroModal(observacao: String) {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(observacao = observacao)
            )
        }
    }

    private fun atualizarFotoRegistroModal(
        uri: Uri?,
        origem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
    ) {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(
                    fotoUri = uri,
                    fotoOrigem = origem,
                    ocrFalhou = false,
                    isProcessingOcr = uri != null && state.configuracaoEmprego?.fotoRegistrarPontoOcr == true
                ),
                showFotoSourceDialog = false
            )
        }

        // Bloqueio de duplicidade e OCR Real com Validações
        if (uri != null) {
            viewModelScope.launch {
                val configuracao = _uiState.value.configuracaoEmprego ?: return@launch
                val dataSelecionada = _uiState.value.dataSelecionada
                val empregoAtivo = _uiState.value.empregoAtivo ?: return@launch
                val empregoId = empregoAtivo.id

                // 1. SEMPRE verificar duplicidade pelo Hash MD5 (Independente da flag de validação)
                val hash = imageHashCalculator.calculateSha256(uri)
                if (hash != null) {
                    val fotoExistente = fotoComprovanteDao.buscarPorHash(hash)
                    if (fotoExistente != null) {
                        limparFotoOcrInvalida()
                        val dataFormatada =
                            fotoExistente.data.format(DateFormatters.DATA)
                        _uiEvent.emit(HomeUiEvent.MostrarErro("COMPROVANTE DUPLICADO\n\nEste comprovante já foi registrado no dia $dataFormatada e não pode ser reutilizado."))
                        return@launch
                    }
                }

                // Só prossegue se o OCR estiver habilitado
                if (configuracao.fotoRegistrarPontoOcr != true) return@launch

                // Busca horários habituais para o triplo-check de hora
                val diaSemana = DiaSemana.fromJavaDayOfWeek(dataSelecionada.dayOfWeek)
                val horarioDia =
                    horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)
                val habituais = listOfNotNull(
                    horarioDia?.entradaIdeal,
                    horarioDia?.saidaIntervaloIdeal,
                    horarioDia?.voltaIntervaloIdeal,
                    horarioDia?.saidaIdeal
                )

                // OCR Real (Suporte a múltiplos comprovantes)
                val resultadosOcr = ocrService.extrairDadosMultiplosComprovantes(
                    uri = uri,
                    horariosHabituais = habituais,
                    empregoId = empregoId
                )

                if (resultadosOcr.isNotEmpty()) {
                    val nomeUsuario = usuarioLogado?.nome ?: ""
                    val validarComprovante = configuracao.fotoValidarComprovante

                    // Se houver apenas um comprovante
                    if (resultadosOcr.size == 1) {
                        val resultado = resultadosOcr.first()

                        // Validações Condicionais (Somente se fotoValidarComprovante estiver ativa)
                        if (validarComprovante) {
                            // 1. Validação de Data
                            if (resultado.data != null && resultado.data != (_uiState.value.registrarPontoModal?.dataHora?.toLocalDate()
                                    ?: dataSelecionada)
                            ) {
                                limparFotoOcrInvalida()
                                val dataFormatada =
                                    resultado.data.format(DateFormatters.DATA)
                                _uiEvent.emit(HomeUiEvent.MostrarErro("COMPROVANTE INVÁLIDO\n\nA data extraída ($dataFormatada) não corresponde ao dia selecionado."))
                                return@launch
                            }

                            // 2. Validação de Usuário
                            val nomeValido = resultado.nomeTrabalhador?.let { nomeExtraido ->
                                nomeExtraido.contains(nomeUsuario, ignoreCase = true) ||
                                        nomeUsuario.contains(nomeExtraido, ignoreCase = true)
                            } ?: true

                            if (!nomeValido) {
                                limparFotoOcrInvalida()
                                _uiEvent.emit(HomeUiEvent.MostrarErro("COMPROVANTE INVÁLIDO\n\nEste comprovante pertence a outro trabalhador (${resultado.nomeTrabalhador})."))
                                return@launch
                            }

                            // 3. Validação de Empregador (CNPJ)
                            if (resultado.cnpj != null && !empregoAtivo.cnpj.isNullOrBlank()) {
                                val cnpjComprovante = resultado.cnpj.replace(Regex("[^0-9]"), "")
                                val cnpjEmprego = empregoAtivo.cnpj.replace(Regex("[^0-9]"), "")

                                if (cnpjComprovante != cnpjEmprego) {
                                    limparFotoOcrInvalida()
                                    val empresaNome = resultado.razaoSocial
                                        ?: resultado.nomeEmpresaOcr
                                        ?: "outra empresa"
                                    _uiEvent.emit(HomeUiEvent.MostrarErro("COMPROVANTE INVÁLIDO\n\nEste comprovante pertence a $empresaNome (CNPJ: ${resultado.cnpj})."))
                                    return@launch
                                }
                            }

                            // 4. Validação por nome da empresa (quando CNPJ não disponível)
                            if (resultado.cnpj.isNullOrBlank() && !resultado.nomeEmpresaOcr.isNullOrBlank()) {
                                val nomeEmpresaAtual = (empregoAtivo.razaoSocial
                                    ?: empregoAtivo.nome).uppercase()
                                val nomeEmpresaOcr = resultado.nomeEmpresaOcr.uppercase()
                                val empresaValida = nomeEmpresaOcr.contains(
                                    nomeEmpresaAtual.take(8),
                                    ignoreCase = true
                                ) ||
                                        nomeEmpresaAtual.contains(
                                            nomeEmpresaOcr.take(8),
                                            ignoreCase = true
                                        )

                                if (!empresaValida) {
                                    limparFotoOcrInvalida()
                                    _uiEvent.emit(HomeUiEvent.MostrarErro("COMPROVANTE INVÁLIDO\n\nEste comprovante é da empresa \"${resultado.nomeEmpresaOcr}\", mas o emprego atual é \"${empregoAtivo.nomeExibicao}\"."))
                                    return@launch
                                }
                            }
                        }

                        // Sucesso (ou validações ignoradas) -> Preencher campos
                        val nsrLimpissimo = resultado.nsr?.replace(Regex("[^0-9]"), "")
                            ?.replaceFirst("^0+".toRegex(), "")

                        // Substituir imagem pela imagem recortada se disponível
                        val finalUri =
                            resultado.imagemRecortadaPath?.let { Uri.fromFile(File(it)) }
                                ?: uri

                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    nsr = if (configuracao.habilitarNsr) (nsrLimpissimo
                                        ?: state.registrarPontoModal.nsr) else state.registrarPontoModal.nsr,
                                    nsrAutoFilled = configuracao.habilitarNsr && nsrLimpissimo != null,
                                    dataHora = resultado.hora?.let {
                                        LocalDateTime.of(
                                            state.registrarPontoModal.dataHora.toLocalDate(),
                                            it
                                        )
                                    } ?: state.registrarPontoModal.dataHora,
                                    horaAutoFilled = resultado.hora != null,
                                    dataAutoFilled = resultado.data != null,
                                    fotoUri = finalUri,
                                    isProcessingOcr = false,
                                    ocrSucesso = true,
                                    confianca = resultado.confianca
                                )
                            )
                        }
                        val resumo = construirResumoOcr(resultado)
                        _uiEvent.emit(HomeUiEvent.MostrarMensagem(resumo))
                    } else {
                        // Múltiplos comprovantes (o processarMultiplosComprovantes também deve respeitar a flag)
                        _uiState.update { it.copy(registrarPontoModal = null) }
                        processarMultiplosComprovantes(
                            resultadosOcr,
                            dataSelecionada,
                            nomeUsuario,
                            empregoAtivo,
                            configuracao
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            registrarPontoModal = state.registrarPontoModal?.copy(
                                isProcessingOcr = false,
                                ocrFalhou = true
                            )
                        )
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem("Não foi possível extrair dados automaticamente."))
                }
            }
        }
    }

    private suspend fun processarMultiplosComprovantes(
        resultados: List<br.com.tlmacedo.meuponto.domain.model.PontoOcrResult>,
        dataSelecionada: LocalDate,
        nomeUsuario: String,
        empregoAtivo: Emprego?,
        configuracao: ConfiguracaoEmprego
    ) {
        val pontosParaRegistrar = mutableListOf<RegistrarPontoUseCase.Parametros>()
        val imagensParaSalvar = mutableListOf<Pair<Int, Uri>>()
        var erros = 0
        val validarComprovante = configuracao.fotoValidarComprovante

        for (resultado in resultados) {
            // 1. Verificação de Duplicidade por Hash (Sempre obrigatória)
            var isDuplicado = false
            resultado.imagemRecortadaPath?.let { path ->
                val hash = imageHashCalculator.calculateSha256(File(path))
                if (hash != null && fotoComprovanteDao.buscarPorHash(hash) != null) {
                    isDuplicado = true
                }
            }
            if (isDuplicado) {
                erros++
                continue
            }

            // 2. Validações Condicionais
            val dataValida =
                !validarComprovante || resultado.data == null || resultado.data == dataSelecionada
            val nomeValido = !validarComprovante || resultado.nomeTrabalhador?.let {
                it.contains(nomeUsuario, ignoreCase = true) ||
                        nomeUsuario.contains(it, ignoreCase = true)
            } ?: true
            val cnpjValido =
                if (validarComprovante && resultado.cnpj != null && !empregoAtivo?.cnpj.isNullOrBlank()) {
                    resultado.cnpj.replace(Regex("[^0-9]"), "") ==
                            empregoAtivo?.cnpj?.replace(Regex("[^0-9]"), "")
                } else true
            val empresaValida =
                if (validarComprovante && resultado.cnpj.isNullOrBlank() && !resultado.nomeEmpresaOcr.isNullOrBlank()) {
                    val nomeAtual =
                        (empregoAtivo?.razaoSocial ?: empregoAtivo?.nome ?: "").uppercase()
                    val nomeOcr = resultado.nomeEmpresaOcr.uppercase()
                    nomeOcr.contains(nomeAtual.take(8), ignoreCase = true) ||
                            nomeAtual.contains(nomeOcr.take(8), ignoreCase = true)
                } else true

            if (dataValida && nomeValido && cnpjValido && empresaValida) {
                val dataHora = LocalDateTime.of(dataSelecionada, resultado.hora ?: LocalTime.now())
                val nsr =
                    resultado.nsr?.replace(Regex("[^0-9]"), "")?.replaceFirst("^0+".toRegex(), "")

                pontosParaRegistrar.add(
                    RegistrarPontoUseCase.Parametros(
                        empregoId = empregoAtivo?.id ?: 0L,
                        dataHora = dataHora,
                        nsr = if (configuracao.habilitarNsr) nsr else null
                    )
                )

                resultado.imagemRecortadaPath?.let {
                    imagensParaSalvar.add(
                        pontosParaRegistrar.size - 1 to Uri.fromFile(
                            File(
                                it
                            )
                        )
                    )
                }
            } else {
                erros++
            }
        }

        if (pontosParaRegistrar.isNotEmpty()) {
            var registrados = 0
            for (i in pontosParaRegistrar.indices) {
                val result = registrarPontoUseCase(pontosParaRegistrar[i])
                if (result is RegistrarPontoUseCase.Resultado.Sucesso) {
                    registrados++
                    // Salvar imagem se houver
                    val imgUri = imagensParaSalvar.find { it.first == i }?.second
                    val dataHora = pontosParaRegistrar[i].dataHora ?: LocalDateTime.now()
                    if (imgUri != null) {
                        salvarFotoComprovante(
                            imgUri,
                            result.pontoId,
                            empregoAtivo?.id ?: 0L,
                            dataHora,
                            br.com.tlmacedo.meuponto.domain.model.FotoOrigem.GALERIA
                        )
                    }
                }
            }
            _uiEvent.emit(HomeUiEvent.MostrarMensagem("Registrados $registrados pontos com sucesso.${if (erros > 0) " $erros ignorados por divergência de dados." else ""}"))
            carregarPontosDoDia()
            carregarBancoHoras()

            // Reagenda notificações com base no horário real do último ponto registrado
            if (registrados > 0 && dataSelecionada == LocalDate.now()) {
                val ultimoDataHora = pontosParaRegistrar.last().dataHora ?: LocalDateTime.now()
                agendarLembretesProximoEventoUseCase(
                    empregoId = empregoAtivo?.id,
                    dataHoraRegistrada = ultimoDataHora
                )
            }
        } else if (erros > 0) {
            _uiEvent.emit(HomeUiEvent.MostrarErro("Nenhum comprovante válido encontrado na imagem."))
        }
    }

    private fun limparFotoOcrInvalida() {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(
                    fotoUri = null,
                    isProcessingOcr = false
                )
            )
        }
    }

    private fun atualizarHoraRegistroModal(hora: LocalTime) {
        viewModelScope.launch {
            val modal = _uiState.value.registrarPontoModal ?: return@launch
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch
            val novaDataHora = montarDataHoraRegistro(
                dataCompetencia = modal.dataCompetencia,
                hora = hora,
                isDiaSeguinte = modal.isDiaSeguinte
            )

            val diaSemana = DiaSemana.fromJavaDayOfWeek(modal.dataCompetencia.dayOfWeek)
            val horarioDiaSemana =
                horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)

            val resumoComNovoPonto = calcularResumoDiaUseCase(
                pontos = _uiState.value.pontosHoje + Ponto(
                    id = 0,
                    empregoId = empregoId,
                    dataHora = novaDataHora,
                    horaConsiderada = novaDataHora.toLocalTime()
                ),
                data = modal.dataCompetencia,
                horarioDiaSemana = horarioDiaSemana,
                tipoAusencia = _uiState.value.resumoDia.tipoAusencia
            )

            val config = _uiState.value.configuracaoEmprego
            val observacaoObrigatoria = config?.comentarioObrigatorioHoraExtra == true &&
                    (resumoComNovoPonto.saldoDiaMinutos > config.limiteHoraExtraSemComentario)

            _uiState.update { state ->
                state.copy(
                    registrarPontoModal = modal.copy(
                        dataHora = novaDataHora,
                        showTimePicker = false,
                        horaAutoFilled = false,
                        isObservacaoObrigatoria = observacaoObrigatoria
                    )
                )
            }
        }
    }

    private fun definirDiaSeguinteRegistroModal(ativo: Boolean) {
        _uiState.update { state ->
            val modal = state.registrarPontoModal ?: return@update state
            val novaDataHora = montarDataHoraRegistro(
                dataCompetencia = modal.dataCompetencia,
                hora = modal.dataHora.toLocalTime(),
                isDiaSeguinte = ativo
            )

            state.copy(
                registrarPontoModal = modal.copy(
                    dataHora = novaDataHora,
                    dataAutoFilled = false
                )
            )
        }
    }

    private fun montarDataHoraRegistro(
        dataCompetencia: LocalDate,
        hora: LocalTime,
        isDiaSeguinte: Boolean
    ): LocalDateTime {
        val dataReal = if (isDiaSeguinte) {
            dataCompetencia.plusDays(1)
        } else {
            dataCompetencia
        }

        return LocalDateTime.of(dataReal, hora)
    }

    private fun abrirTimePickerRegistroModal() {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(showTimePicker = true)
            )
        }
    }

    private fun fecharTimePickerRegistroModal() {
        _uiState.update { state ->
            state.copy(
                registrarPontoModal = state.registrarPontoModal?.copy(showTimePicker = false)
            )
        }
    }

    private fun capturarLocalizacaoRegistroModal() {
        if (!_uiState.value.localizacaoHabilitada) return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    registrarPontoModal = state.registrarPontoModal?.copy(
                        isCapturingLocation = true,
                        erroLocalizacao = null
                    )
                )
            }

            if (locationService.hasLocationPermission()) {
                try {
                    val localizacao = locationService.getCurrentLocation()
                    if (localizacao != null) {
                        val endereco = locationService.getAddressFromLocation(
                            localizacao.latitude,
                            localizacao.longitude
                        )
                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    latitude = localizacao.latitude,
                                    longitude = localizacao.longitude,
                                    endereco = endereco,
                                    isCapturingLocation = false
                                )
                            )
                        }
                    } else {
                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    isCapturingLocation = false,
                                    erroLocalizacao = "Não foi possível obter a localização. Verifique se o GPS está ligado."
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    _uiState.update { state ->
                        state.copy(
                            registrarPontoModal = state.registrarPontoModal?.copy(
                                isCapturingLocation = false,
                                erroLocalizacao = "Erro ao capturar localização: ${e.message}"
                            )
                        )
                    }
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        registrarPontoModal = state.registrarPontoModal?.copy(
                            isCapturingLocation = false,
                            erroLocalizacao = "Permissão de localização negada"
                        )
                    )
                }
                _uiEvent.emit(HomeUiEvent.SolicitarPermissaoLocalizacao)
            }
        }
    }

    private fun confirmarRegistroPontoModal() {
        Timber.i("evento=home_registro_ponto_fluxo_inicio func=confirmarRegistroPontoModal")
        viewModelScope.launch {
            val modalState = _uiState.value.registrarPontoModal ?: return@launch
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch

            // Validar foto obrigatória
            if (_uiState.value.fotoObrigatoria && modalState.fotoUri == null) {
                _uiEvent.emit(HomeUiEvent.MostrarErro("A foto do comprovante é obrigatória."))
                return@launch
            }

            // Validar NSR obrigatório.
            // NSR habilitado apenas exibe o campo; a obrigatoriedade é uma regra separada.
            if (_uiState.value.nsrObrigatorio && modalState.nsr.isBlank()) {
                _uiEvent.emit(HomeUiEvent.MostrarErro("O NSR é obrigatório."))
                return@launch
            }

            // Validar comentário obrigatório
            val config = _uiState.value.configuracaoEmprego
            val diaSemana = DiaSemana.fromJavaDayOfWeek(modalState.dataCompetencia.dayOfWeek)
            val horarioDiaSemana =
                horarioDiaSemanaRepository.buscarPorEmpregoEDia(empregoId, diaSemana)

            val resumoComNovoPonto = calcularResumoDiaUseCase(
                pontos = _uiState.value.pontosHoje + Ponto(
                    id = 0,
                    empregoId = empregoId,
                    dataHora = modalState.dataHora,
                    horaConsiderada = modalState.dataHora.toLocalTime()
                ),
                data = modalState.dataCompetencia,
                horarioDiaSemana = horarioDiaSemana,
                tipoAusencia = _uiState.value.resumoDia.tipoAusencia
            )

            val comentarioObrigatorio = config?.comentarioObrigatorioHoraExtra == true &&
                    (resumoComNovoPonto.saldoDiaMinutos > config.limiteHoraExtraSemComentario)
            if (comentarioObrigatorio && modalState.observacao.isBlank()) {
                _uiEvent.emit(HomeUiEvent.MostrarErro("A observação é obrigatória quando há horas extras acima de ${config.limiteHoraExtraSemComentario} min."))
                return@launch
            }

            // Validar justificativa para inconsistência
            val versao = _uiState.value.versaoJornadaAtual
            if (versao?.exigeJustificativaInconsistencia == true &&
                resumoComNovoPonto.temProblemas &&
                modalState.observacao.isBlank()
            ) {
                val problemas =
                    resumoComNovoPonto.listaInconsistencias.joinToString("\n• ", prefix = "• ")
                _uiEvent.emit(HomeUiEvent.MostrarErro("JUSTIFICATIVA OBRIGATÓRIA\n\nEste dia apresenta as seguintes inconsistências:\n\n$problemas\n\nPor favor, preencha a observação com o motivo."))
                return@launch
            }

            _uiState.update { state ->
                state.copy(
                    registrarPontoModal = state.registrarPontoModal?.copy(isSaving = true)
                )
            }

            val parametros = RegistrarPontoUseCase.Parametros(
                empregoId = empregoId,
                dataHora = modalState.dataHora,
                dataCompetencia = modalState.dataCompetencia,
                observacao = modalState.observacao.takeIf { it.isNotBlank() },
                nsr = if (_uiState.value.nsrHabilitado) modalState.nsr else null,
                latitude = modalState.latitude,
                longitude = modalState.longitude,
                endereco = modalState.endereco,
                nsrAutoFilled = modalState.nsrAutoFilled,
                horaAutoFilled = modalState.horaAutoFilled,
                dataAutoFilled = modalState.dataAutoFilled
            )

            // 1. Verificação de Duplicidade por Hash (Última trava antes de salvar)
            modalState.fotoUri?.let { uri ->
                val hash = imageHashCalculator.calculateSha256(uri)
                if (hash != null) {
                    val fotoExistente = fotoComprovanteDao.buscarPorHash(hash)
                    if (fotoExistente != null) {
                        _uiState.update { state ->
                            state.copy(
                                registrarPontoModal = state.registrarPontoModal?.copy(
                                    isSaving = false
                                )
                            )
                        }
                        val dataFormatada =
                            fotoExistente.data.format(DateFormatters.DATA)
                        _uiEvent.emit(HomeUiEvent.MostrarErro("COMPROVANTE DUPLICADO\n\nEste comprovante já foi registrado no dia $dataFormatada e não pode ser reutilizado."))
                        return@launch
                    }
                }
            }

            when (val resultado = registrarPontoUseCase(parametros)) {
                is RegistrarPontoUseCase.Resultado.Sucesso -> {
                    // Salvar foto se houver
                    modalState.fotoUri?.let { uri ->
                        salvarFotoComprovante(
                            uri,
                            resultado.pontoId,
                            empregoId,
                            modalState.dataHora,
                            modalState.fotoOrigem
                        )
                    }

                    _uiState.update { it.copy(registrarPontoModal = null) }

                    val horaFormatada =
                        modalState.dataHora.format(DateFormatters.HORA)
                    val sufixoDia = if (modalState.isDiaSeguinte) {
                        " do dia seguinte"
                    } else {
                        ""
                    }
                    val tipoDescricao = _uiState.value.proximoTipo.descricao
                    _uiEvent.emit(
                        HomeUiEvent.MostrarMensagem("$tipoDescricao registrada às $horaFormatada$sufixoDia")
                    )

                    AnalyticsHelper.logPontoRegistrado(_uiState.value.pontosHoje.size + 1)

                    if (deveExibirAvaliacaoUseCase()) {
                        _uiEvent.emit(HomeUiEvent.SolicitarReview)
                    }

                    carregarPontosDoDia()
                    carregarBancoHoras()
                    atualizarWidget()

                    // Reagenda notificações com base no horário real registrado
                    if (modalState.dataHora.toLocalDate() == LocalDate.now()) {
                        agendarLembretesProximoEventoUseCase(
                            empregoId = empregoId,
                            dataHoraRegistrada = modalState.dataHora
                        )
                    }
                }

                is RegistrarPontoUseCase.Resultado.LocalizacaoObrigatoria -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro("A localização é obrigatória para este registro. Verifique as permissões de GPS."))
                }

                is RegistrarPontoUseCase.Resultado.NsrObrigatorio -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro("O NSR é obrigatório para este registro."))
                }

                is RegistrarPontoUseCase.Resultado.HorarioInvalido -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.motivo))
                }

                is RegistrarPontoUseCase.Resultado.LimiteAtingido -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro("Limite de registros diários atingido."))
                }

                is RegistrarPontoUseCase.Resultado.VersaoNaoEncontrada -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro("Configuração de jornada não encontrada."))
                }

                is RegistrarPontoUseCase.Resultado.Validacao -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.erros.joinToString("\n")))
                }

                is RegistrarPontoUseCase.Resultado.Erro -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.mensagem))
                }

                else -> {
                    _uiState.update { state ->
                        state.copy(registrarPontoModal = state.registrarPontoModal?.copy(isSaving = false))
                    }
                    _uiEvent.emit(HomeUiEvent.MostrarErro("Erro ao registrar ponto."))
                }
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // CICLO DE BANCO DE HORAS
    // ══════════════════════════════════════════════════════════════════════

    private fun verificarCicloBancoHoras() {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id
            Timber.d("verificarCicloBancoHoras - empregoId: $empregoId")

            if (empregoId == null) {
                Timber.d("empregoId é null, retornando")
                return@launch
            }

            // Inicializar ciclos retroativos
            val resultadoInit = inicializarCiclosRetroativosUseCase(empregoId)
            Timber.d("inicializarCiclos resultado: $resultadoInit")

            // Verificar estado do ciclo atual
            val resultado = verificarCicloPendenteUseCase(empregoId)
            Timber.d("verificarCicloPendente resultado: $resultado")

            when (resultado) {
                is VerificarCicloPendenteUseCase.Resultado.CicloPendente -> {
                    Timber.d("CICLO PENDENTE detectado!")
                    _uiState.update {
                        it.copy(
                            estadoCiclo = EstadoCiclo.Pendente(
                                ciclo = resultado.ciclo,
                                diasAposVencimento = resultado.diasAposVencimento
                            )
                        )
                    }
                }

                is VerificarCicloPendenteUseCase.Resultado.CicloProximoDoFim -> {
                    _uiState.update {
                        it.copy(
                            estadoCiclo = EstadoCiclo.ProximoDoFim(
                                ciclo = resultado.ciclo,
                                diasRestantes = resultado.diasRestantes
                            )
                        )
                    }
                }

                is VerificarCicloPendenteUseCase.Resultado.CicloEmAndamento -> {
                    _uiState.update {
                        it.copy(
                            estadoCiclo = EstadoCiclo.EmAndamento(
                                ciclo = resultado.ciclo,
                                diasRestantes = resultado.diasRestantes
                            )
                        )
                    }
                }

                is VerificarCicloPendenteUseCase.Resultado.SemVersaoJornada,
                is VerificarCicloPendenteUseCase.Resultado.BancoNaoHabilitado,
                is VerificarCicloPendenteUseCase.Resultado.CicloNaoConfigurado -> {
                    _uiState.update { it.copy(estadoCiclo = EstadoCiclo.Nenhum) }
                }
            }
        }
    }

    private fun abrirDialogFechamentoCiclo() {
        _uiState.update { it.copy(showFechamentoCicloDialog = true) }
    }

    private fun fecharDialogFechamentoCiclo() {
        _uiState.update { it.copy(showFechamentoCicloDialog = false) }
    }

    private fun confirmarFechamentoCiclo() {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch

            _uiState.update { it.copy(isLoading = true, showFechamentoCicloDialog = false) }

            when (val resultado = fecharCicloUseCase.fecharCiclosPendentes(empregoId)) {
                is FecharCicloUseCase.ResultadoMultiplo.Sucesso -> {
                    val qtd = resultado.ciclosFechados.size
                    val saldoTotal = resultado.ciclosFechados.sumOf { it.saldoAtualMinutos }

                    _uiEvent.emit(
                        HomeUiEvent.MostrarMensagem(
                            if (qtd == 1) {
                                "Ciclo fechado. Saldo zerado: ${formatarMinutos(saldoTotal)}"
                            } else {
                                "$qtd ciclos fechados. Saldo total zerado: ${
                                    formatarMinutos(
                                        saldoTotal
                                    )
                                }"
                            }
                        )
                    )

                    resultado.novoCiclo?.let { novoCiclo ->
                        _uiState.update {
                            it.copy(
                                estadoCiclo = EstadoCiclo.EmAndamento(
                                    ciclo = novoCiclo,
                                    diasRestantes = ChronoUnit.DAYS
                                        .between(LocalDate.now(), novoCiclo.dataFim).toInt()
                                )
                            )
                        }
                    }

                    carregarBancoHoras()
                }

                is FecharCicloUseCase.ResultadoMultiplo.Reconhecido -> {
                    // O fechamento automático já tinha fechado este ciclo em segundo plano;
                    // este clique só reconhece/confirma, fazendo o banner sumir da Home.
                    _uiEvent.emit(
                        HomeUiEvent.MostrarMensagem(
                            "Ciclo fechado. Saldo zerado: " +
                                    formatarMinutos(resultado.cicloReconhecido.saldoAtualMinutos)
                        )
                    )
                    Timber.d("evento=home_ciclo_reconhecido_manualmente empregoId=$empregoId")
                    verificarCicloBancoHoras()
                    carregarBancoHoras()
                }

                is FecharCicloUseCase.ResultadoMultiplo.NenhumPendente -> {
                    _uiEvent.emit(HomeUiEvent.MostrarMensagem("Nenhum ciclo pendente"))
                }

                is FecharCicloUseCase.ResultadoMultiplo.Erro -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.mensagem))
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun navegarParaHistoricoCiclos() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaHistoricoCiclos)
        }
    }

    private fun navegarParaGraficosDoCiclo() {
        viewModelScope.launch {
            val dataReferencia = (_uiState.value.estadoCiclo as? EstadoCiclo.Pendente)
                ?.ciclo?.dataFim
                ?: LocalDate.now()
            _uiEvent.emit(HomeUiEvent.NavegarParaGraficos(dataReferencia.toString()))
        }
    }

    private fun formatarMinutos(minutos: Int): String {
        val sinal = if (minutos >= 0) "+" else "-"
        val total = abs(minutos)
        val horas = total / 60
        val mins = total % 60
        return "$sinal${String.format("%02d:%02d", horas, mins)}"
    }

    // ══════════════════════════════════════════════════════════════════════
    // MENU DE EMPREGO
    // ══════════════════════════════════════════════════════════════════════

    private fun abrirMenuEmprego() {
        _uiState.update { it.copy(showEmpregoMenu = true) }
    }

    private fun fecharMenuEmprego() {
        _uiState.update { it.copy(showEmpregoMenu = false) }
    }

    private fun navegarParaNovoEmprego() {
        viewModelScope.launch {
            fecharMenuEmprego()
            _uiEvent.emit(HomeUiEvent.NavegarParaNovoEmprego)
        }
    }

    private fun navegarParaEditarEmprego() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        viewModelScope.launch {
            fecharMenuEmprego()
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarEmprego(empregoId))
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // CARREGAMENTO DE DADOS
    // ══════════════════════════════════════════════════════════════════════

    private fun carregarUsuarioLogado() {
        viewModelScope.launch {
            authRepository.observarUsuarioLogado().collect { usuario ->
                usuarioLogado = usuario
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collect { emprego ->
                val empregoAnterior = _uiState.value.empregoAtivo
                _uiState.update { it.copy(empregoAtivo = emprego) }

                if (emprego != null) {
                    if (empregoAnterior?.id != emprego.id) {
                        carregarConfiguracaoEmprego(emprego.id)
                        carregarPontosDoDia()
                        carregarBancoHoras()
                        carregarFechamentoCicloAnterior()
                        verificarCicloBancoHoras()
                    }
                    // Carrega pendências sempre que o emprego ativo mudar (ou periodicamente)
                    carregarPendenciasGerais(emprego.id)
                }
            }
        }
    }

    private fun carregarConfiguracaoEmprego(empregoId: Long) {
        viewModelScope.launch {
            val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            _uiState.update { it.copy(configuracaoEmprego = configuracao) }
        }
    }

    private fun carregarEmpregos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEmpregos = true) }
            listarEmpregosUseCase.observarAtivos().collect { empregosComResumo ->
                _uiState.update {
                    it.copy(
                        empregosDisponiveis = empregosComResumo.map { er -> er.emprego },
                        isLoadingEmpregos = false
                    )
                }
            }
        }
    }

    private fun carregarPontosDoDia() {
        Timber.i("evento=home_estado_fluxo_inicio func=carregarPontosDoDia")
        pontosCollectionJob?.cancel()

        val data = _uiState.value.dataSelecionada
        val empregoId = _uiState.value.empregoAtivo?.id ?: return

        pontosCollectionJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            obterResumoDiaCompletoUseCase.observar(empregoId, data).collect { resumoCompleto ->
                val proximoTipo = determinarProximoTipoPontoUseCase(resumoCompleto.pontos)

                val previsao = if (data == LocalDate.now()) {
                    resumoCompleto.contextoJornadaDia?.let { contexto ->
                        calcularPrevisaoPontosUseCase(
                            pontosRegistrados = resumoCompleto.pontos,
                            contextoJornadaDia = contexto
                        )
                    }
                } else null

                _uiState.update {
                    it.copy(
                        pontosHoje = resumoCompleto.pontos,
                        resumoDia = resumoCompleto.resumoDia,
                        resumoDiaCompleto = resumoCompleto,
                        feriadosDoDia = resumoCompleto.feriadosDoDia,
                        ausenciasDoDia = resumoCompleto.ausencias,
                        ausenciaDoDia = resumoCompleto.ausenciaPrincipal,
                        metadataFerias = resumoCompleto.metadataFerias,
                        versaoJornadaAtual = null,
                        proximoTipo = proximoTipo,
                        previsaoPontos = previsao,
                        isLoading = false
                    )
                }

                pontoIdPendenteDestaque?.let { pendenteId ->
                    pontoIdPendenteDestaque = null
                    val intervalo = resumoCompleto.intervalos.firstOrNull {
                        it.entrada.id == pendenteId || it.saida?.id == pendenteId
                    }
                    if (intervalo != null) {
                        Timber.i(
                            "evento=home_busca_destacar_item_resolvido func=carregarPontosDoDia pontoId=%d itemKey=intervalo-%d",
                            pendenteId,
                            intervalo.entrada.id
                        )
                        _uiState.update {
                            it.copy(itemKeyParaDestacar = "intervalo-${intervalo.entrada.id}")
                        }
                    } else {
                        Timber.w(
                            "evento=home_busca_destacar_item_nao_encontrado func=carregarPontosDoDia pontoId=%d data=%s",
                            pendenteId,
                            resumoCompleto.data
                        )
                    }
                }

                // Reconciliar fotos: detecta arquivos novos no disco E limpa paths obsoletos
                viewModelScope.launch {
                    resumoCompleto.pontos.forEach { ponto ->
                        resolverFotoPontoUseCase(ponto)
                    }
                }

                // Sincronizar com Wear OS sempre que os pontos do dia mudarem
                if (data == LocalDate.now()) {
                    syncPontoStatusWithWearUseCase()
                }
                verificarInconsistencias(empregoId, resumoCompleto)
            }
        }
    }

    private suspend fun verificarInconsistencias(
        empregoId: Long,
        resumoCompleto: br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
    ) {
        val configuracao = _uiState.value.configuracaoEmprego
        val pontosAnteriores = if (resumoCompleto.pontos.isNotEmpty()) {
            pontoRepository.buscarPorEmpregoEData(empregoId, resumoCompleto.data.minusDays(1))
        } else emptyList()

        val pendencia = validarIntegridadeDiaUseCase(
            resumo = resumoCompleto,
            configuracaoEmprego = configuracao,
            pontosAnteriores = pontosAnteriores
        )

        _uiState.update {
            it.copy(
                pendenciaDiaSelecionado = pendencia,
                pendenciasGerais = reconciliarPendenciasGeraisHome(
                    atuais = it.pendenciasGerais,
                    pendenciaAtualizada = pendencia,
                    dataAtualizada = resumoCompleto.data
                ),
                // InconsistênciaHoje continua apenas para o popup de 'Hoje'
                inconsistenciaHoje = if (resumoCompleto.isHoje) pendencia else it.inconsistenciaHoje
            )
        }
    }

    private fun carregarPendenciasGerais(empregoId: Long) {
        viewModelScope.launch {
            try {
                // Carrega pendências dos últimos 30 dias até hoje
                val dataFim = LocalDate.now()
                val dataInicio = dataFim.minusDays(30)

                val resultado = listarPendenciasPontoUseCase(empregoId, dataInicio, dataFim)

                // Consolida todas as pendências (BLOQUEADOS, PENDENTES e INFORMATIVOS)
                val todas = (resultado.bloqueados + resultado.pendentes + resultado.informativos)
                    .distinctBy { it.data }
                    .sortedByDescending { it.data }

                _uiState.update { it.copy(pendenciasGerais = todas) }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar pendências gerais")
            }
        }
    }

    fun dismissarPopupInconsistencia() {
        _uiState.update { it.copy(inconsistenciaPopupDismissed = true) }
    }


    private fun Throwable.isCancelamentoCoroutine(): Boolean {
        if (this is CancellationException) return true
        return generateSequence(this) { it.cause }
            .any { throwable ->
                throwable is CancellationException ||
                        throwable::class.qualifiedName?.contains("JobCancellationException") == true ||
                        throwable.message?.contains(
                            "StandaloneCoroutine was cancelled",
                            ignoreCase = true
                        ) == true ||
                        throwable.message?.contains(
                            "Job was cancelled",
                            ignoreCase = true
                        ) == true ||
                        throwable.message?.contains("was cancelled", ignoreCase = true) == true
            }
    }

    private fun carregarBancoHoras() {
        _uiState.update { it.copy(isBancoHorasCalculando = true) }

        bancoHorasCollectionJob?.cancel()

        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        val dataSelecionada = _uiState.value.dataSelecionada

        bancoHorasCollectionJob = viewModelScope.launch {
            try {
                val saldoBancoCicloAteData = calcularBancoHorasDoCicloAteData(
                    empregoId = empregoId,
                    dataReferencia = dataSelecionada
                )

                val saldoBancoCicloAteOntem = calcularBancoHorasDoCicloAteData(
                    empregoId = empregoId,
                    dataReferencia = dataSelecionada.minusDays(1)
                )

                _uiState.update {
                    it.copy(
                        bancoHoras = BancoHoras(
                            saldoTotal = Duration.ofMinutes(saldoBancoCicloAteData.toLong())
                        ),
                        // Regra da Home:
                        // banco visual com turno aberto = soma do ciclo até ontem + saldo visual de hoje.
                        bancoHorasDiaAnteriorMinutos = saldoBancoCicloAteOntem,
                        isBancoHorasCalculando = false
                    )
                }
            } catch (e: CancellationException) {
                // Cancelamento de coroutine é esperado quando a Home recarrega/troca de data.
                // Não deve virar erro fatal nem poluir o Logcat como crash.
                throw e
            } catch (e: Exception) {
                if (e.isCancelamentoCoroutine()) {
                    Timber.d("Cálculo do banco de horas do ciclo cancelado pela navegação/recarga da Home.")
                    return@launch
                }

                Timber.e(e, "Erro ao calcular banco de horas do ciclo atual")
                _uiState.update {
                    it.copy(
                        bancoHorasDiaAnteriorMinutos = null,
                        isBancoHorasCalculando = false
                    )
                }
            }
        }
    }

    private suspend fun calcularBancoHorasDoCicloAteData(
        empregoId: Long,
        dataReferencia: LocalDate
    ): Int = calcularBancoHorasUseCase.calcularBancoHistoricoAteData(empregoId, dataReferencia)

    private fun carregarFechamentoCicloAnterior() {
        viewModelScope.launch {
            val empregoId = _uiState.value.empregoAtivo?.id ?: return@launch
            val dataSelecionada = _uiState.value.dataSelecionada

            val fechamento = fechamentoPeriodoRepository.buscarUltimoFechamentoBancoAteData(
                empregoId = empregoId,
                ateData = dataSelecionada.plusDays(1)
            )

            val fechamentoRelevante = fechamento?.takeIf {
                it.dataFimPeriodo.plusDays(1) == dataSelecionada
            }

            _uiState.update { it.copy(fechamentoCicloAnterior = fechamentoRelevante) }
        }
    }

    private fun recarregarDados() {
        carregarPontosDoDia()
        carregarBancoHoras()
    }

    // ══════════════════════════════════════════════════════════════════════
    // RELÓGIO
    // ══════════════════════════════════════════════════════════════════════

    private fun iniciarRelogioAtualizado() {
        viewModelScope.launch {
            while (true) {
                val agora = LocalTime.now()
                var proximoDelayMs = 60_000L

                _uiState.update { state ->
                    // ProximoPontoCard exibe segundos (HH:mm:ss) sempre que estamos em "hoje" e precisa receber atualização a cada segundo,
                    // então atualizamos a cada 1 s ao ver o dia atual — independente de turno aberto.
                    val deveAtualizarEmTempoReal = state.isHoje
                    val deveAtualizarMinuto = !deveAtualizarEmTempoReal &&
                            (state.horaAtual.hour != agora.hour || state.horaAtual.minute != agora.minute)

                    proximoDelayMs = if (deveAtualizarEmTempoReal) {
                        1_000L
                    } else {
                        60_000L
                    }

                    if (deveAtualizarEmTempoReal || deveAtualizarMinuto) {
                        state.copy(horaAtual = agora)
                    } else {
                        state
                    }
                }

                delay(proximoDelayMs)
            }
        }
    }

    private fun atualizarHora() {
        _uiState.update { it.copy(horaAtual = LocalTime.now()) }
    }

    // ══════════════════════════════════════════════════════════════════════
    // NAVEGAÇÃO POR DATA
    // ══════════════════════════════════════════════════════════════════════

    private fun navegarDiaAnterior() {
        val novaData = _uiState.value.dataSelecionada.minusDays(1)
        if (_uiState.value.podeNavegarAnterior) {
            selecionarData(novaData)
        }
    }

    private fun navegarProximoDia() {
        val novaData = _uiState.value.dataSelecionada.plusDays(1)
        if (_uiState.value.podeNavegarProximo) {
            selecionarData(novaData)
        }
    }

    private fun irParaHoje() {
        selecionarData(LocalDate.now())
    }

    private fun selecionarData(data: LocalDate) {
        // Fechar modais ao trocar de data
        if (_uiState.value.temModalAberto) {
            _uiState.update {
                it.copy(
                    edicaoModal = null,
                    exclusaoModal = null,
                    localizacaoModal = null,
                    fotoModal = null
                )
            }
        }

        // Zera os dados do dia imediatamente para evitar exibir valores da data anterior
        // enquanto os dados da nova data ainda estão carregando.
        _uiState.update {
            it.copy(
                dataSelecionada = data,
                pontosHoje = emptyList(),
                resumoDia = br.com.tlmacedo.meuponto.domain.model.ResumoDia(data = data),
                resumoDiaCompleto = null,
                bancoHoras = BancoHoras(),
                bancoHorasDiaAnteriorMinutos = null,
                feriadosDoDia = emptyList(),
                ausenciasDoDia = emptyList(),
                ausenciaDoDia = null,
                metadataFerias = null,
                /*
                 * Evita exibir alertas da data anterior enquanto a nova data
                 * ainda está carregando e será revalidada.
                 */
                pendenciaDiaSelecionado = null,
                isLoading = true
            )
        }
        carregarPontosDoDia()
        carregarBancoHoras()
        carregarFechamentoCicloAnterior()
    }

    /**
     * CHM-20260808-DEC2531B: preview leve de um dia vizinho para o carrossel de swipe da Home.
     *
     * Diferente de carregarPontosDoDia() (que observa um Flow contínuo via
     * obterResumoDiaCompletoUseCase.observar(...) e atualiza pontosCollectionJob/_uiState),
     * esta função faz uma leitura pontual (obterResumoDiaCompletoUseCase(...), operator invoke
     * suspend) sem afetar o job de observação do dia oficialmente selecionado nem o _uiState.
     * Não calcula banco de horas nem fechamento de ciclo — desnecessários para uma prévia.
     */
    suspend fun carregarPreviaDia(data: LocalDate): DiaPreviewUiState {
        val empregoId = _uiState.value.empregoAtivo?.id
            ?: return DiaPreviewUiState(data = data, carregando = false)

        return try {
            val resumo = obterResumoDiaCompletoUseCase(empregoId, data)
            DiaPreviewUiState(
                data = data,
                carregando = false,
                temPontos = resumo.pontos.isNotEmpty(),
                horasTrabalhadasMinutos = resumo.horasTrabalhadasMinutos,
                saldoDiaMinutos = resumo.saldoDiaMinutos,
                tipoAusencia = resumo.tipoAusencia,
                isFeriado = resumo.temFeriado
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "evento=home_previa_dia_falha func=carregarPreviaDia data=%s", data)
            DiaPreviewUiState(data = data, carregando = false)
        }
    }

    /**
     * Usado pela pesquisa da Home: navega para a data do resultado e destaca o item
     * correspondente na lista (sem abrir modal). Quando pontoId é informado, o
     * item-alvo (turno) só é conhecido após carregar os intervalos do dia.
     */
    private fun selecionarDataEDestacarItem(data: LocalDate, itemKey: String?, pontoId: Long?) {
        Timber.i(
            "evento=home_busca_destacar_item func=selecionarDataEDestacarItem data=%s itemKey=%s pontoId=%s",
            data,
            itemKey,
            pontoId
        )
        if (pontoId != null) {
            pontoIdPendenteDestaque = pontoId
            _uiState.update { it.copy(itemKeyParaDestacar = null) }
        } else {
            _uiState.update { it.copy(itemKeyParaDestacar = itemKey) }
        }
        selecionarData(data)
    }

    // ══════════════════════════════════════════════════════════════════════
    // SELEÇÃO DE EMPREGO
    // ══════════════════════════════════════════════════════════════════════

    private fun abrirSeletorEmprego() {
        _uiState.update { it.copy(showEmpregoSelector = true) }
    }

    private fun fecharSeletorEmprego() {
        _uiState.update { it.copy(showEmpregoSelector = false) }
    }

    private fun selecionarEmprego(emprego: Emprego) {
        viewModelScope.launch {
            // Fechar modais ao trocar de emprego
            if (_uiState.value.temModalAberto) {
                _uiState.update {
                    it.copy(
                        edicaoModal = null,
                        exclusaoModal = null,
                        localizacaoModal = null,
                        fotoModal = null
                    )
                }
            }

            when (val resultado = trocarEmpregoAtivoUseCase(emprego)) {
                is TrocarEmpregoAtivoUseCase.Resultado.Sucesso -> {
                    fecharSeletorEmprego()
                    _uiEvent.emit(HomeUiEvent.EmpregoTrocado(emprego.nome))
                    carregarConfiguracaoEmprego(emprego.id)
                    recarregarDados()
                }

                is TrocarEmpregoAtivoUseCase.Resultado.NaoEncontrado -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro("Emprego não encontrado"))
                }

                is TrocarEmpregoAtivoUseCase.Resultado.EmpregoIndisponivel -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro("Emprego indisponível"))
                }

                is TrocarEmpregoAtivoUseCase.Resultado.Erro -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro(resultado.mensagem))
                }
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // REGISTRO DE PONTO
    // ══════════════════════════════════════════════════════════════════════

    private fun abrirTimePicker() {
        _uiState.update { it.copy(showTimePickerDialog = true) }
    }

    private fun fecharTimePicker() {
        _uiState.update { it.copy(showTimePickerDialog = false) }
    }

    private fun iniciarRegistroPonto(hora: LocalTime) {
        val empregoId = _uiState.value.empregoAtivo?.id
        if (empregoId == null) {
            viewModelScope.launch {
                _uiEvent.emit(HomeUiEvent.MostrarErro("Nenhum emprego ativo selecionado"))
            }
            return
        }

        fecharTimePicker()

        val data = LocalDate.now()
        val dataHora = LocalDateTime.of(data, hora)

        if (_uiState.value.dataSelecionada != data) {
            _uiState.update { it.copy(dataSelecionada = data) }
        }

        abrirRegistrarPontoModal(dataHora)
    }

    // ══════════════════════════════════════════════════════════════════════
    // FOTO DE COMPROVANTE
    // ══════════════════════════════════════════════════════════════════════

    fun criarCameraUri(): Uri? {
        return try {
            val empregoId = _uiState.value.empregoAtivo?.id ?: return null
            val data = _uiState.value.dataSelecionada

            val tempFile = comprovanteImageStorage.createTempFileForCamera(empregoId, data)
            FileProvider.getUriForFile(
                comprovanteImageStorage.appContext,
                "${comprovanteImageStorage.appContext.packageName}.fileprovider",
                tempFile
            )
        } catch (e: Exception) {
            Timber.e(e, "Erro ao criar destino da câmera")
            null
        }
    }

    fun getComprovantesDirectory(): File? {
        return try {
            comprovanteImageStorage.getComprovantesDirectory()
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun registrarSnapshotFotoComprovante(
        pontoId: Long,
        relativePath: String,
        fotoOrigem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem
    ) {
        try {
            val baseDir = comprovanteImageStorage.getComprovantesDirectory()
            val file = if (relativePath.startsWith("/")) File(relativePath)
            else File(baseDir, relativePath)

            if (!file.exists()) {
                Timber.e("Arquivo não encontrado para snapshot")
                return
            }

            val hash = imageHashCalculator.calculateSha256(file) ?: ""
            val size = file.length()

            val ponto = pontoRepository.buscarPorId(pontoId) ?: return
            val empregoId = ponto.empregoId
            val data = ponto.data
            val versao = versaoJornadaRepository.buscarPorEmpregoEData(empregoId, data)

            val resumo = obterResumoDiaCompletoUseCase(empregoId, data)
            val pontosOrdenados = resumo.pontos.sortedBy { it.dataHora }
            val indice = pontosOrdenados.indexOfFirst { it.id == pontoId } + 1

            // Grava EXIF com contexto do registro (funcionário, empresa, tipo Entrada/Saída).
            // Falha aqui não deve impedir o snapshot/registro do ponto.
            try {
                val tipoDescricao = if (indice % 2 == 1) "Entrada" else "Saída"
                val nomeEmpresa = _uiState.value.empregoAtivo?.nomeExibicao
                exifDataWriter.writeMetadata(
                    file,
                    br.com.tlmacedo.meuponto.util.foto.FotoExifMetadata(
                        dateTime = ponto.dataHora,
                        userComment = "ponto:$pontoId;emprego:$empregoId",
                        description = "Comprovante de ponto - $tipoDescricao - $data" +
                                (nomeEmpresa?.let { " - $it" } ?: ""),
                        artist = usuarioLogado?.nome,
                        copyright = nomeEmpresa
                    )
                )
            } catch (e: Exception) {
                Timber.e(e, "Erro ao gravar EXIF do comprovante")
            }

            val saldoBanco = _uiState.value.bancoHoras.saldoTotalMinutos
            val existente = fotoComprovanteDao.buscarPorPontoId(pontoId)

            val entity = FotoComprovanteEntity(
                id = existente?.id ?: 0L,
                pontoId = pontoId,
                empregoId = empregoId,
                data = data,
                diaSemana = data.dayOfWeek,
                hora = ponto.dataHora.toLocalTime(),
                indicePontoDia = if (indice > 0) indice else 0,
                nsr = ponto.nsr,
                versaoJornada = versao?.numeroVersao ?: 0,
                tipoJornadaDia = resumo.tipoAusencia?.toTipoJornadaDia()
                    ?: br.com.tlmacedo.meuponto.domain.model.TipoJornadaDia.NORMAL,
                horasTrabalhadasDiaMinutos = resumo.horasTrabalhadasMinutos.toLong(),
                saldoDiaMinutos = resumo.saldoDiaMinutos.toLong(),
                saldoBancoHorasMinutos = saldoBanco.toLong(),
                fotoPath = relativePath,
                fotoTimestamp = Instant.now(),
                fotoOrigem = fotoOrigem,
                fotoTamanhoBytes = size,
                fotoHashSha256 = hash,
                observacao = ponto.observacao,
                criadoEm = existente?.criadoEm ?: Instant.now(),
                atualizadoEm = Instant.now()
            )

            val fotoId = fotoComprovanteDao.inserir(entity)
            enfileirarUploadImagem(
                entityType = CloudSyncQueueWorker.ENTITY_FOTO_COMPROVANTE,
                entityId = fotoId,
                relativePath = relativePath
            )
        } catch (e: Exception) {
            Timber.e(e, "Erro ao registrar snapshot")
        }
    }

    private suspend fun salvarFotoComprovante(
        uri: Uri,
        pontoId: Long,
        empregoId: Long,
        dataHora: LocalDateTime,
        fotoOrigem: br.com.tlmacedo.meuponto.domain.model.FotoOrigem = br.com.tlmacedo.meuponto.domain.model.FotoOrigem.NENHUMA
    ) {
        try {
            val relativePath = comprovanteImageStorage.saveFromUri(
                uri = uri,
                empregoId = empregoId,
                pontoId = pontoId,
                dataHora = dataHora
            )

            if (relativePath != null) {
                // 1. Atualiza o path no PontoEntity (legado/compatibilidade)
                pontoRepository.atualizarFotoComprovante(pontoId, relativePath, fotoOrigem)

                // 2. Criar Snapshot completo na FotoComprovanteEntity para Auditoria
                registrarSnapshotFotoComprovante(pontoId, relativePath, fotoOrigem)

                Timber.d("Foto salva e snapshot criado")
            } else {
                Timber.w("Falha ao salvar foto")
            }
        } catch (e: Exception) {
            Timber.e(e, "Erro ao salvar foto comprovante")
        }
    }

    private fun abrirFotoSourceDialog() {
        _uiState.update { it.copy(showFotoSourceDialog = true) }
    }

    private fun fecharFotoSourceDialog() {
        _uiState.update { it.copy(showFotoSourceDialog = false) }
    }

    private fun abrirCameraCapture() {
        _uiState.update { it.copy(showCameraCapture = true, showFotoSourceDialog = false) }
    }

    private fun fecharCameraCapture() {
        _uiState.update { it.copy(showCameraCapture = false, ausenciaParaAdicionarImagem = null) }
    }

    private fun confirmarFotoCamera() {
        val uri = _uiState.value.cameraUri ?: return
        fecharFotoSourceDialog()

        if (_uiState.value.registrarPontoModal != null) {
            atualizarFotoRegistroModal(uri, br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA)
        } else if (_uiState.value.edicaoModal != null) {
            atualizarFotoEdicaoModal(uri, br.com.tlmacedo.meuponto.domain.model.FotoOrigem.CAMERA)
        }
    }

    private fun selecionarFotoComprovante(uri: Uri) {
        fecharFotoSourceDialog()

        if (_uiState.value.registrarPontoModal != null) {
            atualizarFotoRegistroModal(
                uri,
                br.com.tlmacedo.meuponto.domain.model.FotoOrigem.GALERIA
            )
        } else if (_uiState.value.edicaoModal != null) {
            atualizarFotoEdicaoModal(uri, br.com.tlmacedo.meuponto.domain.model.FotoOrigem.GALERIA)
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // NAVEGAÇÃO
    // ══════════════════════════════════════════════════════════════════════

    private fun navegarParaEdicao(pontoId: Long) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarPonto(pontoId))
        }
    }

    private fun navegarParaHistorico() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaHistorico)
        }
    }

    private fun navegarParaConfiguracoes() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaConfiguracoes)
        }
    }

    private fun navegarParaBackup() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaBackup)
        }
    }

    private fun navegarParaEditarJornada() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarJornada(empregoId))
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // UTILIDADES
    // ══════════════════════════════════════════════════════════════════════

    private fun limparErro() {
        _uiState.update { it.copy(erro = null) }
    }

    // ══════════════════════════════════════════════════════════════════════
    // DATE PICKER
    // ══════════════════════════════════════════════════════════════════════

    private fun abrirDatePicker() {
        _uiState.update { it.copy(showDatePicker = true) }
    }

    private fun fecharDatePicker() {
        _uiState.update { it.copy(showDatePicker = false) }
    }

    private fun atualizarWidget() {
        val request =
            androidx.work.OneTimeWorkRequestBuilder<br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker>()
                .build()
        // O WorkManager usa o contexto da aplicação para agendar a tarefa de atualização do widget
        androidx.work.WorkManager.getInstance(comprovanteImageStorage.appContext).enqueue(request)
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
                enfileirarUploadImagem(
                    entityType = CloudSyncQueueWorker.ENTITY_AUSENCIA_IMAGEM,
                    entityId = ausencia.id,
                    relativePath = relativePath
                )
                carregarPontosDoDia()
                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Comprovante salvo com sucesso."))
            } else {
                _uiEvent.emit(HomeUiEvent.MostrarMensagem("Erro ao salvar comprovante."))
            }
        }
    }

    private suspend fun enfileirarUploadImagem(
        entityType: String,
        entityId: Long,
        relativePath: String
    ) {
        cloudSyncQueueDao.inserir(
            br.com.tlmacedo.meuponto.data.local.database.entity.CloudSyncQueueEntity(
                entityType = entityType,
                entityId = entityId,
                operation = CloudSyncQueueWorker.OP_UPLOAD_IMAGEM,
                payload = relativePath
            )
        )
        cloudImageSyncScheduler.enqueueIfAutomaticBackupEnabled()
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
                carregarPontosDoDia()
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

    /**
     * Observa a quantidade de documentos das férias do dia selecionado, para o contador no cartão.
     * O dia muda → a lista de ausências muda → a observação é refeita só se o conjunto de férias mudar.
     */
    private fun observarContagemDocumentosFerias() {
        viewModelScope.launch {
            uiState
                .map { it.ausenciasDoDia }
                .distinctUntilChanged()
                .contagemDocumentosFerias(obterDocumentosFeriasUseCase)
                .catch { Timber.w(it, "Falha ao observar documentos das férias") }
                .collect { contagem ->
                    _uiState.update { it.copy(contagemDocumentosFerias = contagem) }
                }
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
                    carregarPontosDoDia()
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

    private fun construirResumoOcr(resultado: br.com.tlmacedo.meuponto.domain.model.PontoOcrResult): String {
        val partes = mutableListOf<String>()
        resultado.hora?.let { partes.add("Hora: ${it.format(DateFormatters.HORA)}") }
        resultado.data?.let { partes.add("Data: ${it.format(DateFormatters.DATA)}") }
        resultado.nsr?.let { partes.add("NSR: $it") }
        resultado.nomeTrabalhador?.let { partes.add("Trabalhador: $it") }
        val empresa = resultado.razaoSocial ?: resultado.nomeEmpresaOcr
        empresa?.let { partes.add("Empresa: $it") }

        return if (partes.isEmpty()) {
            "Dados extraídos com sucesso!"
        } else {
            partes.joinToString(" • ")
        }
    }
}

/**
 * Mantém a lista geral de pendências sincronizada com a validação mais recente
 * do dia selecionado.
 *
 * A Home usa pendenciasGerais para exibir alertas de dias anteriores. Quando uma
 * pendência é justificada no próprio dia, pendenciaDiaSelecionado passa a ser INFO,
 * mas pendenciasGerais pode continuar com a versão antiga bloqueante/pendente.
 * Esta reconciliação substitui a entrada da mesma data pela versão atualizada.
 */
internal fun reconciliarPendenciasGeraisHome(
    atuais: List<PendenciaDia>,
    pendenciaAtualizada: PendenciaDia?,
    dataAtualizada: LocalDate
): List<PendenciaDia> {
    val semDataAtualizada = atuais.filterNot { it.data == dataAtualizada }

    return if (pendenciaAtualizada != null) {
        (semDataAtualizada + pendenciaAtualizada)
    } else {
        semDataAtualizada
    }
        .distinctBy { it.data }
        .sortedByDescending { it.data }
}

