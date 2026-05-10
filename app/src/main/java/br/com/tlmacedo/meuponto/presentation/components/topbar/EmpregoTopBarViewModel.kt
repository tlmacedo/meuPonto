// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/topbar/EmpregoTopBarViewModel.kt
package br.com.tlmacedo.meuponto.presentation.components.topbar

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EmpregoTopBarUiState(
    val nome: String? = null,
    val apelido: String? = null,
    val logo: String? = null
) {
    val subtitle: String?
        get() = apelido?.takeIf { it.isNotBlank() }
            ?: nome?.takeIf { it.isNotBlank() }
}

@HiltViewModel
class EmpregoTopBarViewModel @Inject constructor(
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmpregoTopBarUiState())
    val uiState: StateFlow<EmpregoTopBarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collect { emprego ->
                _uiState.update {
                    it.copy(
                        nome = emprego?.nome,
                        apelido = emprego?.apelido,
                        logo = emprego?.logo
                    )
                }
            }
        }
    }
}

@Composable
fun rememberEmpregoTopBarState(
    viewModel: EmpregoTopBarViewModel = hiltViewModel()
): EmpregoTopBarUiState {
    return viewModel.uiState.collectAsStateWithLifecycle().value
}
