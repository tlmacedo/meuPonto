package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.repository.AssinaturaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.preferencias.ObterPreferenciasGlobaisUseCase
import br.com.tlmacedo.meuponto.domain.usecase.preferencias.SalvarPreferenciasGlobaisUseCase
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.presentation.theme.AppTheme
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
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
    val apelidoUsuario: String = "",
    val apelidoUsuarioSalvo: String = "",
    val isSavingApelido: Boolean = false,
    val exibirTelaSplash: Boolean = true,
    val temaExpandido: Boolean = false,
    val estiloVisualizacaoTurnoSelecionado: String = EstiloVisualizacaoTurno.TIMELINE.key,
    val estiloVisualSelecionado: String = AppVisualStyle.MATERIAL3.key
)

sealed interface AparenciaAction {
    data class SelecionarTema(val tema: String) : AparenciaAction
    data class PrevisualiarTema(val tema: String) : AparenciaAction
    data object ConfirmarPrevia : AparenciaAction
    data object CancelarPrevia : AparenciaAction
    data class SelecionarEstiloVisualizacaoTurno(val estilo: String) : AparenciaAction
    data class SelecionarEstiloVisual(val estilo: String) : AparenciaAction
    data class ToggleCorDinamica(val ativo: Boolean) : AparenciaAction
    data class ToggleExibirTelaSplash(val exibir: Boolean) : AparenciaAction
    data object ToggleTemaExpandido : AparenciaAction
    data class AtualizarApelidoUsuario(val apelido: String) : AparenciaAction
    data object SalvarApelidoUsuario : AparenciaAction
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
    private val authRepository: br.com.tlmacedo.meuponto.domain.repository.AuthRepository,
    private val obterPreferenciasGlobais: ObterPreferenciasGlobaisUseCase,
    private val salvarPreferenciasGlobais: SalvarPreferenciasGlobaisUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AparenciaUiState())
    val uiState: StateFlow<AparenciaUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<AparenciaEvent>()
    val eventos: SharedFlow<AparenciaEvent> = _eventos.asSharedFlow()

    init {
        observarTema()
        observarEstiloVisual()
        observarEstiloVisualizacaoTurno()
        observarCorDinamica()
        carregarEmpregoAtivo()
        observarAssinatura()
        observarPreferenciasGlobais()
        carregarApelidoUsuario()
    }

    fun onAction(action: AparenciaAction) {
        when (action) {
            is AparenciaAction.SelecionarTema -> selecionarTema(action.tema)
            is AparenciaAction.PrevisualiarTema -> previsualiarTema(action.tema)
            AparenciaAction.ConfirmarPrevia -> confirmarPrevia()
            AparenciaAction.CancelarPrevia -> _uiState.update { it.copy(temaEmPrevia = null) }
            is AparenciaAction.SelecionarEstiloVisualizacaoTurno ->
                selecionarEstiloVisualizacaoTurno(action.estilo)

            is AparenciaAction.SelecionarEstiloVisual -> selecionarEstiloVisual(action.estilo)

            is AparenciaAction.ToggleCorDinamica -> viewModelScope.launch {
                preferenciasRepository.definirCorDinamica(action.ativo)
            }

            is AparenciaAction.ToggleExibirTelaSplash -> alterarExibirTelaSplash(action.exibir)
            AparenciaAction.ToggleTemaExpandido -> _uiState.update {
                it.copy(temaExpandido = !it.temaExpandido)
            }

            is AparenciaAction.AtualizarApelidoUsuario -> _uiState.update {
                it.copy(apelidoUsuario = action.apelido)
            }

            AparenciaAction.SalvarApelidoUsuario -> salvarApelidoUsuario()
        }
    }

    private fun observarPreferenciasGlobais() {
        viewModelScope.launch {
            obterPreferenciasGlobais().collectLatest { preferencias ->
                _uiState.update {
                    it.copy(exibirTelaSplash = preferencias.exibirTelaSplash)
                }
            }
        }
    }

    private fun alterarExibirTelaSplash(exibir: Boolean) {
        viewModelScope.launch {
            salvarPreferenciasGlobais.salvarTelaSplash(exibir)
            _eventos.emit(
                AparenciaEvent.MostrarMensagem(
                    if (exibir) "Telas splash ativadas" else "Telas splash desativadas"
                )
            )
        }
    }

    private fun carregarApelidoUsuario() {
        viewModelScope.launch {
            preferenciasRepository.observarApelidoUsuario().collectLatest { apelido ->
                val valor = apelido.orEmpty()
                _uiState.update {
                    /*
                     * Mantemos o valor salvo separado do valor em edição para evitar
                     * salvar a cada tecla. O botão explícito dá feedback claro ao
                     * usuário e reduz gravações desnecessárias no DataStore.
                     */
                    it.copy(
                        apelidoUsuario = valor,
                        apelidoUsuarioSalvo = valor,
                        isSavingApelido = false
                    )
                }
            }
        }
    }

    private fun salvarApelidoUsuario() {
        val apelido = _uiState.value.apelidoUsuario.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingApelido = true) }

            preferenciasRepository.definirApelidoUsuario(apelido)

            val resultadoAuth = authRepository.atualizarApelido(apelido)
            resultadoAuth.exceptionOrNull()?.let { erro ->
                /*
                 * O apelido local é a fonte usada pela tela e pelo seletor da splash.
                 * Em cenários sem usuário logado, o AuthRepository pode não atualizar
                 * o cadastro, mas isso não deve impedir a persistência local.
                 */
                _eventos.emit(
                    AparenciaEvent.MostrarMensagem(
                        "Apelido salvo localmente. Cadastro não atualizado: ${erro.message ?: "usuário não logado"}"
                    )
                )
            } ?: _eventos.emit(AparenciaEvent.MostrarMensagem("Apelido salvo"))

            _uiState.update {
                it.copy(
                    apelidoUsuario = apelido,
                    apelidoUsuarioSalvo = apelido,
                    isSavingApelido = false
                )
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

    private fun observarEstiloVisual() {
        viewModelScope.launch {
            preferenciasRepository.observarEstiloVisual()
                .collectLatest { estilo ->
                    _uiState.update { it.copy(estiloVisualSelecionado = estilo) }
                }
        }
    }

    private fun selecionarEstiloVisual(estilo: String) {
        viewModelScope.launch {
            val visualStyle = AppVisualStyle.fromKey(estilo)
            preferenciasRepository.definirEstiloVisual(visualStyle.key)
            _eventos.emit(
                AparenciaEvent.MostrarMensagem("Visual do app alterado para ${visualStyle.titulo}")
            )
        }
    }

    private fun observarEstiloVisualizacaoTurno() {
        viewModelScope.launch {
            preferenciasRepository.observarEstiloVisualizacaoTurno()
                .collectLatest { estilo ->
                    _uiState.update { it.copy(estiloVisualizacaoTurnoSelecionado = estilo) }
                }
        }
    }

    private fun selecionarEstiloVisualizacaoTurno(estilo: String) {
        viewModelScope.launch {
            val estiloVisualizacao = EstiloVisualizacaoTurno.fromKey(estilo)
            preferenciasRepository.definirEstiloVisualizacaoTurno(estiloVisualizacao.key)
            _eventos.emit(
                AparenciaEvent.MostrarMensagem(
                    "Visualização de turnos alterada para ${estiloVisualizacao.titulo}"
                )
            )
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
