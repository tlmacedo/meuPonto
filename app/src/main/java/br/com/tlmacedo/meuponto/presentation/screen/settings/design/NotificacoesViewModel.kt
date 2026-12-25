package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

data class NotificacoesUiState(
    val isLoading: Boolean = true,
    val config: ConfiguracaoNotificacoes = ConfiguracaoNotificacoes(),
    val notificacoesHabilitadas: Boolean = true,
    val vibracaoHabilitada: Boolean = true,
    val somHabilitado: Boolean = true,
    val podeAgendarExato: Boolean = true,
    val podeIgnorarNaoPerturbe: Boolean = false,
    val permitirVerAgendadas: Boolean = false,
    val bancoHorasDisponivel: Boolean = false,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null,
    val tomMensagens: TomMensagensNotificacao = TomMensagensNotificacao.PADRAO
)

sealed interface NotificacoesEvent {
    data class MostrarMensagem(val mensagem: String) : NotificacoesEvent
}

@HiltViewModel
class NotificacoesViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val agendarLembretesUseCase: AgendarLembretesUseCase,
    private val alarmScheduler: LembreteAlarmScheduler,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificacoesUiState())
    val uiState: StateFlow<NotificacoesUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<NotificacoesEvent>()
    val eventos: SharedFlow<NotificacoesEvent> = _eventos.asSharedFlow()

    init {
        observarPreferencias()
        observarEmpregoAtivo()
        atualizarEstadoSistema()
    }

    fun atualizarEstadoSistema() {
        _uiState.update {
            it.copy(
                podeAgendarExato = alarmScheduler.podeAgendarExato(),
                podeIgnorarNaoPerturbe = podeIgnorarModoNaoPerturbe()
            )
        }
    }

    fun alternarNotificacoes() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.notificacoesHabilitadas
            preferenciasRepository.definirNotificacoesHabilitadas(novoValor)
            agendarLembretesUseCase()
            val mensagem = context.getString(
                if (novoValor) R.string.config_notificacoes_ativadas else R.string.config_notificacoes_desativadas
            )
            _eventos.emit(NotificacoesEvent.MostrarMensagem(mensagem))
        }
    }

    fun alternarVibracao() {
        viewModelScope.launch {
            preferenciasRepository.definirVibracao(!_uiState.value.vibracaoHabilitada)
        }
    }

    fun atualizarTomMensagens(tom: TomMensagensNotificacao) {
        viewModelScope.launch {
            preferenciasRepository.definirTomMensagensNotificacao(tom)
            // Os lembretes de hoje já foram agendados com o texto antigo.
            agendarLembretesUseCase()
        }
    }

    fun alternarSom() {
        viewModelScope.launch {
            preferenciasRepository.definirSom(!_uiState.value.somHabilitado)
        }
    }

    fun atualizarPermitirVerAgendadas(ativo: Boolean) {
        salvarConfig(reagendar = false) {
            it.copy(permitirVerAgendadas = ativo)
        }
    }

    fun atualizarTocarIncessantemente(ativo: Boolean) {
        salvarConfig(reagendar = false) {
            it.copy(tocarIncessantemente = ativo)
        }
    }

    fun atualizarHoraComecaAtivo(ativo: Boolean) {
        salvarConfig {
            it.copy(
                horaComecaAtivo = ativo,
                entradaNoHorarioAtivo = ativo
            )
        }
    }

    fun atualizarHoraComecaAntes(minutos: Int) {
        salvarConfig {
            it.copy(
                entradaAntesMinutos = minutos,
                horaComecaAntecedenciaMinutos = minutos
            )
        }
    }

    fun atualizarHoraComecaDepois(minutos: Int) {
        salvarConfig { it.copy(entradaDepoisMinutos = minutos) }
    }

    fun atualizarHoraIntervaloAtivo(ativo: Boolean) {
        salvarConfig {
            it.copy(
                horaIntervaloAtivo = ativo,
                intervaloNoHorarioAtivo = ativo
            )
        }
    }

    fun atualizarHoraIntervaloAntes(minutos: Int) {
        salvarConfig { it.copy(intervaloAntesMinutos = minutos) }
    }

    fun atualizarHoraIntervaloDepois(minutos: Int) {
        salvarConfig { it.copy(intervaloDepoisMinutos = minutos) }
    }

    fun atualizarHoraRetornarAtivo(ativo: Boolean) {
        salvarConfig {
            it.copy(
                horaRetornarAtivo = ativo,
                retornoNoHorarioAtivo = ativo
            )
        }
    }

    fun atualizarHoraRetornarAntes(minutos: Int) {
        salvarConfig {
            it.copy(
                retornoAntesMinutos = minutos,
                horaRetornarAntecedenciaMinutos = minutos
            )
        }
    }

    fun atualizarHoraRetornarDepois(minutos: Int) {
        salvarConfig { it.copy(retornoDepoisMinutos = minutos) }
    }

    fun atualizarHoraSaidaAtivo(ativo: Boolean) {
        salvarConfig {
            it.copy(
                horaIrCasaAtivo = ativo,
                saidaNoHorarioAtivo = ativo
            )
        }
    }

    fun atualizarHoraSaidaAntes(minutos: Int) {
        salvarConfig {
            it.copy(
                saidaAntesMinutos = minutos,
                horaIrCasaAntecedenciaMinutos = minutos
            )
        }
    }

    fun atualizarHoraSaidaDepois(minutos: Int) {
        salvarConfig {
            it.copy(
                saidaDepoisMinutos = minutos,
                horaIrCasaAtrasoMinutos = if (minutos > 0) minutos else -1
            )
        }
    }

    fun atualizarTurnoMaximoAtivo(ativo: Boolean) {
        salvarConfig { it.copy(turnoMaximoExcedidoAtivo = ativo) }
    }

    fun atualizarTurnoMaximoAntecedencia(minutos: Int) {
        salvarConfig { it.copy(turnoMaximoAntecedenciaMinutos = minutos) }
    }

    fun atualizarJornadaMaximaAtivo(ativo: Boolean) {
        salvarConfig { it.copy(jornadaMaximaExcedidaAtivo = ativo) }
    }

    fun atualizarJornadaMaximaAntecedencia(minutos: Int) {
        salvarConfig { it.copy(jornadaMaximaAntecedenciaMinutos = minutos) }
    }

    fun atualizarSaldoPositivoAtivo(ativo: Boolean) {
        if (!_uiState.value.bancoHorasDisponivel) return
        salvarConfig(reagendar = false) { it.copy(bancoHorasPositivoAtivo = ativo) }
    }

    private fun observarPreferencias() {
        viewModelScope.launch {
            preferenciasRepository.observarTomMensagensNotificacao().collect { tom ->
                _uiState.update { it.copy(tomMensagens = tom) }
            }
        }
        viewModelScope.launch {
            combine(
                preferenciasRepository.observarNotificacoesHabilitadas(),
                preferenciasRepository.observarConfiguracaoNotificacoes(),
                preferenciasRepository.observarVibracao(),
                preferenciasRepository.observarSom()
            ) { notificacoesHabilitadas, config, vibracao, som ->
                Quadruple(notificacoesHabilitadas, config, vibracao, som)
            }.collectLatest { (notificacoesHabilitadas, config, vibracao, som) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        config = config,
                        notificacoesHabilitadas = notificacoesHabilitadas,
                        vibracaoHabilitada = vibracao,
                        somHabilitado = som,
                        permitirVerAgendadas = config.permitirVerAgendadas
                    )
                }
            }
        }
    }

    private fun observarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collectLatest { emprego ->
                val versao = emprego?.let { versaoJornadaRepository.buscarVigente(it.id) }
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido,
                        empregoNome = emprego?.nome,
                        empregoLogo = emprego?.logo,
                        bancoHorasDisponivel = versao?.temBancoHoras == true
                    )
                }
            }
        }
    }

    private fun salvarConfig(
        reagendar: Boolean = true,
        transform: (ConfiguracaoNotificacoes) -> ConfiguracaoNotificacoes
    ) {
        viewModelScope.launch {
            val atual = preferenciasRepository.obterConfiguracaoNotificacoes()
            preferenciasRepository.salvarConfiguracaoNotificacoes(transform(atual))
            if (reagendar) {
                agendarLembretesUseCase()
            }
        }
    }

    private fun podeIgnorarModoNaoPerturbe(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager?.isNotificationPolicyAccessGranted == true
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
