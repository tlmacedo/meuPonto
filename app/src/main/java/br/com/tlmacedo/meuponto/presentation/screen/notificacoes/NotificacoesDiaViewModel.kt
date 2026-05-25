package br.com.tlmacedo.meuponto.presentation.screen.notificacoes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.usecase.notificacao.AgendarLembretesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class NotificacoesDiaUiState(
    val isLoading: Boolean = true,
    val podeAgendarExato: Boolean = true,
    val notificacoes: List<NotificacaoDia> = emptyList()
)

@HiltViewModel
class NotificacoesDiaViewModel @Inject constructor(
    private val notificacaoDiaRepository: NotificacaoDiaRepository,
    private val alarmScheduler: LembreteAlarmScheduler,
    private val agendarLembretesUseCase: AgendarLembretesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificacoesDiaUiState())
    val uiState: StateFlow<NotificacoesDiaUiState> = _uiState.asStateFlow()

    init {
        atualizar()
        viewModelScope.launch {
            notificacaoDiaRepository.observar(LocalDate.now()).collectLatest { notificacoes ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        podeAgendarExato = alarmScheduler.podeAgendarExato(),
                        notificacoes = notificacoes
                    )
                }
            }
        }
    }

    fun atualizar() {
        viewModelScope.launch {
            agendarLembretesUseCase()
            _uiState.update { it.copy(podeAgendarExato = alarmScheduler.podeAgendarExato()) }
        }
    }
}
