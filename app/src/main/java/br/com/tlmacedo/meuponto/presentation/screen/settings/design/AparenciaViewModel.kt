package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.presentation.theme.AppTheme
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

data class AparenciaUiState(
    val isLoading: Boolean = true,
    val temaSelecionado: String = "system",
    val temaEmPrevia: String? = null,
    val isPremiumAtivo: Boolean = false,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null,
    val corDinamicaAtiva: Boolean = false,
    val apelidoUsuario: String = ""
)

sealed interface AparenciaAction {
    data class SelecionarTema(val tema: String) : AparenciaAction
    data class PrevisualiarTema(val tema: String) : AparenciaAction
    data object ConfirmarPrevia : AparenciaAction
    data object CancelarPrevia : AparenciaAction
    data class ToggleCorDinamica(val ativo: Boolean) : AparenciaAction
    data class AtualizarApelidoUsuario(val apelido: String) : AparenciaAction
}

sealed interface AparenciaEvent {
    data class MostrarMensagem(val mensagem: String) : AparenciaEvent
    data object NavParaAssinatura : AparenciaEvent
}

@HiltViewModel
class AparenciaViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val assinaturaRepository: AssinaturaRepository,
    private val authRepository: br.com.tlmacedo.meuponto.domain.repository.AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AparenciaUiState())
    val uiState: StateFlow<AparenciaUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<AparenciaEvent>()
    val eventos: SharedFlow<AparenciaEvent> = _eventos.asSharedFlow()

    init {
        observarTema()
        observarCorDinamica()
        carregarEmpregoAtivo()
        observarAssinatura()
        carregarApelidoUsuario()
    }

    fun onAction(action: AparenciaAction) {
        when (action) {
            is AparenciaAction.SelecionarTema -> selecionarTema(action.tema)
            is AparenciaAction.PrevisualiarTema -> previsualiarTema(action.tema)
            AparenciaAction.ConfirmarPrevia -> confirmarPrevia()
            AparenciaAction.CancelarPrevia -> _uiState.update { it.copy(temaEmPrevia = null) }
            is AparenciaAction.ToggleCorDinamica -> viewModelScope.launch {
                preferenciasRepository.definirCorDinamica(action.ativo)
            }

            is AparenciaAction.AtualizarApelidoUsuario -> viewModelScope.launch {
                preferenciasRepository.definirApelidoUsuario(action.apelido)
                authRepository.atualizarApelido(action.apelido)
            }
        }
    }

    private fun carregarApelidoUsuario() {
        viewModelScope.launch {
            preferenciasRepository.observarApelidoUsuario().collectLatest { apelido ->
                _uiState.update { it.copy(apelidoUsuario = apelido ?: "") }
            }
        }
    }

    private fun observarCorDinamica() {
        viewModelScope.launch {
            preferenciasRepository.observarCorDinamica()
                .collectLatest { ativo ->
                    _uiState.update { it.copy(corDinamicaAtiva = ativo) }
                }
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

    private fun observarTema() {
        viewModelScope.launch {
            preferenciasRepository.observarTema()
                .collectLatest { tema ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            temaSelecionado = tema
                        )
                    }
                }
        }
    }

    private fun observarAssinatura() {
        viewModelScope.launch {
            assinaturaRepository.observarAssinatura().collectLatest { assinatura ->
                _uiState.update { it.copy(isPremiumAtivo = assinatura.isPremiumAtivo) }
            }
        }
    }

    private fun previsualiarTema(tema: String) {
        val appTheme = AppTheme.fromKey(tema)
        if (appTheme.isPremium && !_uiState.value.isPremiumAtivo) {
            viewModelScope.launch { _eventos.emit(AparenciaEvent.NavParaAssinatura) }
            return
        }
        _uiState.update { it.copy(temaEmPrevia = tema) }
    }

    private fun confirmarPrevia() {
        val tema = _uiState.value.temaEmPrevia ?: return
        _uiState.update { it.copy(temaEmPrevia = null) }
        selecionarTema(tema)
    }

    private fun selecionarTema(tema: String) {
        viewModelScope.launch {
            val appTheme = AppTheme.fromKey(tema)

            if (appTheme.isPremium && !_uiState.value.isPremiumAtivo) {
                _eventos.emit(AparenciaEvent.NavParaAssinatura)
                return@launch
            }

            preferenciasRepository.definirTema(appTheme.key)
            _eventos.emit(AparenciaEvent.MostrarMensagem("Tema alterado para ${appTheme.titulo}"))
        }
    }
}
