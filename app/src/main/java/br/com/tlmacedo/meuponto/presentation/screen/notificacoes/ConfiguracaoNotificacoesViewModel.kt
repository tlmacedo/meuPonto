package br.com.tlmacedo.meuponto.presentation.screen.notificacoes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConfiguracaoNotificacoesUiState(
    val isLoading: Boolean = true,
    val config: ConfiguracaoNotificacoes = ConfiguracaoNotificacoes(),
    val paginaAtual: Int = 0
)

sealed interface ConfiguracaoNotificacoesEvent {
    data class MostrarMensagem(val mensagem: String) : ConfiguracaoNotificacoesEvent
    data object Salvo : ConfiguracaoNotificacoesEvent
}

@HiltViewModel
class ConfiguracaoNotificacoesViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val agendarLembretesUseCase: AgendarLembretesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfiguracaoNotificacoesUiState())
    val uiState: StateFlow<ConfiguracaoNotificacoesUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<ConfiguracaoNotificacoesEvent>()
    val eventos: SharedFlow<ConfiguracaoNotificacoesEvent> = _eventos.asSharedFlow()

    private var salvarConfigJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            preferenciasRepository.observarConfiguracaoNotificacoes().collectLatest { config ->
                _uiState.update { it.copy(isLoading = false, config = config) }
            }
        }
    }

    fun atualizarConfig(config: ConfiguracaoNotificacoes) {
        _uiState.update { it.copy(config = config) }

        // Autosave com pequeno debounce: cada switch/slider deixa de depender
        // apenas do botão final de salvar e passa a persistir no DataStore.
        salvarConfigJob?.cancel()
        salvarConfigJob = viewModelScope.launch {
            kotlinx.coroutines.delay(250)
            try {
                preferenciasRepository.salvarConfiguracaoNotificacoes(config)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _eventos.emit(
                    ConfiguracaoNotificacoesEvent.MostrarMensagem(
                        "Erro ao salvar configuração: ${e.message}"
                    )
                )
            }
        }
    }

    fun salvar() {
        viewModelScope.launch {
            val config = _uiState.value.config
            preferenciasRepository.salvarConfiguracaoNotificacoes(config)
            agendarLembretesUseCase()
            _eventos.emit(ConfiguracaoNotificacoesEvent.MostrarMensagem("Configurações salvas"))
            _eventos.emit(ConfiguracaoNotificacoesEvent.Salvo)
        }
    }
}
