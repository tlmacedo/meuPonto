package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.DiaComHoraExtra
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ListarDiasComHoraExtraUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HorasExtrasUiState(
    val isLoading: Boolean = false,
    val dataInicio: LocalDate? = null,
    val dataFim: LocalDate? = null,
    val dias: List<DiaComHoraExtra> = emptyList(),
    val mensagemErro: String? = null
)

sealed interface HorasExtrasAction {
    data class AlterarDataInicio(val data: LocalDate) : HorasExtrasAction
    data class AlterarDataFim(val data: LocalDate) : HorasExtrasAction
}

sealed interface HorasExtrasEvent {
    data class MostrarMensagem(val mensagem: String) : HorasExtrasEvent
}

@HiltViewModel
class HorasExtrasViewModel @Inject constructor(
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val listarDiasComHoraExtraUseCase: ListarDiasComHoraExtraUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HorasExtrasUiState())
    val uiState: StateFlow<HorasExtrasUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<HorasExtrasEvent>()
    val eventos: SharedFlow<HorasExtrasEvent> = _eventos.asSharedFlow()

    // Referência à busca em andamento, para cancelar buscas antigas quando uma nova é iniciada.
    private var buscaJob: Job? = null

    fun onAction(action: HorasExtrasAction) {
        when (action) {
            is HorasExtrasAction.AlterarDataInicio -> {
                _uiState.update { it.copy(dataInicio = action.data) }
                buscarSePeriodoCompleto()
            }

            is HorasExtrasAction.AlterarDataFim -> {
                _uiState.update { it.copy(dataFim = action.data) }
                buscarSePeriodoCompleto()
            }
        }
    }

    private fun buscarSePeriodoCompleto() {
        val estadoAtual = _uiState.value
        val dataInicio = estadoAtual.dataInicio
        val dataFim = estadoAtual.dataFim
        if (dataInicio == null || dataFim == null) return

        if (dataFim.isBefore(dataInicio)) {
            viewModelScope.launch {
                _eventos.emit(
                    HorasExtrasEvent.MostrarMensagem("Data final não pode ser anterior à data inicial.")
                )
            }
            return
        }

        buscaJob?.cancel()
        buscaJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, mensagemErro = null) }

            when (val resultado = obterEmpregoAtivoUseCase()) {
                is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> {
                    try {
                        val dias = listarDiasComHoraExtraUseCase(
                            empregoId = resultado.emprego.id,
                            dataInicio = dataInicio,
                            dataFim = dataFim
                        )
                        _uiState.update { it.copy(isLoading = false, dias = dias) }
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isLoading = false, mensagemErro = e.message) }
                        _eventos.emit(
                            HorasExtrasEvent.MostrarMensagem("Erro ao gerar relatório: ${e.message}")
                        )
                    }
                }

                is ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _eventos.emit(HorasExtrasEvent.MostrarMensagem("Nenhum emprego cadastrado."))
                }

                is ObterEmpregoAtivoUseCase.Resultado.Erro -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _eventos.emit(HorasExtrasEvent.MostrarMensagem(resultado.mensagem))
                }
            }
        }
    }
}
