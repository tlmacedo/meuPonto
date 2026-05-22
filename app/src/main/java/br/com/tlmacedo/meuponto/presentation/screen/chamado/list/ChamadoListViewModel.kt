package br.com.tlmacedo.meuponto.presentation.screen.chamado.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.domain.usecase.chamado.BacklogSeedUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class ChamadoListViewModel @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    private val backlogSeedUseCase: BacklogSeedUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChamadoListUiState>(ChamadoListUiState.Loading)
    val uiState: StateFlow<ChamadoListUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                backlogSeedUseCase()
            } catch (e: Exception) {
                Timber.e(e, "Erro ao popular backlog inicial")
            }
        }
        loadChamados()
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            loadChamados()
            _isRefreshing.value = false
        }
    }

    fun loadChamados() {
        chamadoRepository.observarTodos()
            .map { chamados ->
                if (chamados.isEmpty()) {
                    ChamadoListUiState.Empty
                } else {
                    ChamadoListUiState.Success(chamados.sortedByDescending { it.criadoEm })
                }
            }
            .onStart { if (!_isRefreshing.value) _uiState.value = ChamadoListUiState.Loading }
            .catch { e ->
                Timber.e(e, "Erro ao carregar chamados")
                _uiState.value =
                    ChamadoListUiState.Error("Erro ao carregar chamados: ${e.localizedMessage}")
            }
            .onEach { state -> _uiState.value = state }
            .launchIn(viewModelScope)
    }
}

sealed class ChamadoListUiState {
    object Loading : ChamadoListUiState()
    object Empty : ChamadoListUiState()
    data class Success(val chamados: List<Chamado>) : ChamadoListUiState()
    data class Error(val message: String) : ChamadoListUiState()
}
