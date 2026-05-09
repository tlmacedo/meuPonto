package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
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

/**
 * Estado da tela de notificações.
 */
data class NotificacoesUiState(
    val isLoading: Boolean = true,
    val notificacoesHabilitadas: Boolean = true,
    val lembreteEntrada: Boolean = true,
    val lembreteSaida: Boolean = true,
    val lembreteIntervalo: Boolean = false,
    val alertaHoraExtra: Boolean = true,
    val alertaJornadaMaxima: Boolean = true,
    val vibracaoHabilitada: Boolean = true,
    val somHabilitado: Boolean = true,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null
)

/**
 * Ações da tela de notificações.
 */
sealed interface NotificacoesAction {
    data object ToggleNotificacoes : NotificacoesAction
    data object ToggleLembreteEntrada : NotificacoesAction
    data object ToggleLembreteSaida : NotificacoesAction
    data object ToggleLembreteIntervalo : NotificacoesAction
    data object ToggleAlertaHoraExtra : NotificacoesAction
    data object ToggleAlertaJornadaMaxima : NotificacoesAction
    data object ToggleVibracao : NotificacoesAction
    data object ToggleSom : NotificacoesAction
}

/**
 * Eventos da tela de notificações.
 */
sealed interface NotificacoesEvent {
    data class MostrarMensagem(val mensagem: String) : NotificacoesEvent
}

/**
 * ViewModel da tela de notificações.
 *
 * @author Thiago
 * @since 9.0.0
 */
@HiltViewModel
class NotificacoesViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificacoesUiState())
    val uiState: StateFlow<NotificacoesUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<NotificacoesEvent>()
    val eventos: SharedFlow<NotificacoesEvent> = _eventos.asSharedFlow()

    init {
        carregarPreferencias()
        carregarEmpregoAtivo()
    }

    fun onAction(action: NotificacoesAction) {
        when (action) {
            NotificacoesAction.ToggleNotificacoes -> toggleNotificacoes()
            NotificacoesAction.ToggleLembreteEntrada -> toggleLembreteEntrada()
            NotificacoesAction.ToggleLembreteSaida -> toggleLembreteSaida()
            NotificacoesAction.ToggleLembreteIntervalo -> toggleLembreteIntervalo()
            NotificacoesAction.ToggleAlertaHoraExtra -> toggleAlertaHoraExtra()
            NotificacoesAction.ToggleAlertaJornadaMaxima -> toggleAlertaJornadaMaxima()
            NotificacoesAction.ToggleVibracao -> toggleVibracao()
            NotificacoesAction.ToggleSom -> toggleSom()
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collectLatest { emprego ->
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido,
                        empregoNome = emprego?.nome,
                        empregoLogo = emprego?.logo
                    )
                }
            }
        }
    }

    private fun carregarPreferencias() {
        viewModelScope.launch {
            combine(
                preferenciasRepository.observarNotificacoesHabilitadas(),
                preferenciasRepository.observarLembreteEntrada(),
                preferenciasRepository.observarLembreteSaida(),
                preferenciasRepository.observarLembreteIntervalo(),
                preferenciasRepository.observarAlertaHoraExtra(),
                preferenciasRepository.observarAlertaJornadaMaxima(),
                preferenciasRepository.observarVibracao(),
                preferenciasRepository.observarSom()
            ) { values ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        notificacoesHabilitadas = values[0] as Boolean,
                        lembreteEntrada = values[1] as Boolean,
                        lembreteSaida = values[2] as Boolean,
                        lembreteIntervalo = values[3] as Boolean,
                        alertaHoraExtra = values[4] as Boolean,
                        alertaJornadaMaxima = values[5] as Boolean,
                        vibracaoHabilitada = values[6] as Boolean,
                        somHabilitado = values[7] as Boolean
                    )
                }
            }.collectLatest { }
        }
    }

    private fun toggleNotificacoes() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.notificacoesHabilitadas
            preferenciasRepository.definirNotificacoesHabilitadas(novoValor)
            val mensagem = if (novoValor) "Notificações ativadas" else "Notificações desativadas"
            _eventos.emit(NotificacoesEvent.MostrarMensagem(mensagem))
        }
    }

    private fun toggleLembreteEntrada() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.lembreteEntrada
            preferenciasRepository.definirLembreteEntrada(novoValor)
        }
    }

    private fun toggleLembreteSaida() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.lembreteSaida
            preferenciasRepository.definirLembreteSaida(novoValor)
        }
    }

    private fun toggleLembreteIntervalo() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.lembreteIntervalo
            preferenciasRepository.definirLembreteIntervalo(novoValor)
        }
    }

    private fun toggleAlertaHoraExtra() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.alertaHoraExtra
            preferenciasRepository.definirAlertaHoraExtra(novoValor)
        }
    }

    private fun toggleAlertaJornadaMaxima() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.alertaJornadaMaxima
            preferenciasRepository.definirAlertaJornadaMaxima(novoValor)
        }
    }

    private fun toggleVibracao() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.vibracaoHabilitada
            preferenciasRepository.definirVibracao(novoValor)
        }
    }

    private fun toggleSom() {
        viewModelScope.launch {
            val novoValor = !_uiState.value.somHabilitado
            preferenciasRepository.definirSom(novoValor)
        }
    }
}
