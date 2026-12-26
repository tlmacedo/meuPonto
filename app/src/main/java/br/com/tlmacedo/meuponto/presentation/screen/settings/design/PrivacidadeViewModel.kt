package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ResultadoExclusaoConta
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.ExportarDadosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

data class PrivacidadeUiState(
    val biometriaHabilitada: Boolean = false,
    val bloqueioAutomatico: Boolean = false,
    val ocultarPreview: Boolean = false,
    val isExportando: Boolean = false,
    val isExcluindo: Boolean = false,
    val mostrarDialogExclusao: Boolean = false,
    val textoConfirmacao: String = "",
    val erroExclusao: String? = null,
    /** Exclusão concluída com pendências: mostrado antes de ir ao início. */
    val avisoExclusao: ResultadoExclusaoConta? = null,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null
) {
    val confirmacaoValida: Boolean get() = textoConfirmacao.trim().uppercase() == "EXCLUIR"
}

@HiltViewModel
class PrivacidadeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val exportarDadosUseCase: ExportarDadosUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrivacidadeUiState())
    val uiState: StateFlow<PrivacidadeUiState> = _uiState.asStateFlow()

    init {
        carregarPreferencias()
        carregarEmpregoAtivo()
    }

    private fun carregarPreferencias() {
        viewModelScope.launch {
            preferenciasRepository.observarBiometriaHabilitada().collectLatest { habilitada ->
                _uiState.update { it.copy(biometriaHabilitada = habilitada) }
            }
        }
        viewModelScope.launch {
            preferenciasRepository.observarBloqueioAutomaticoHabilitado()
                .collectLatest { habilitada ->
                    _uiState.update { it.copy(bloqueioAutomatico = habilitada) }
                }
        }
        viewModelScope.launch {
            preferenciasRepository.observarOcultarPreviewHabilitado().collectLatest { habilitada ->
                _uiState.update { it.copy(ocultarPreview = habilitada) }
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

    fun toggleBiometria(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirBiometriaHabilitada(habilitado)
            if (!habilitado) {
                preferenciasRepository.definirBloqueioAutomaticoHabilitado(false)
            }
        }
    }

    fun toggleBloqueioAutomatico(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirBloqueioAutomaticoHabilitado(habilitado)
        }
    }

    fun toggleOcultarPreview(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirOcultarPreviewHabilitado(habilitado)
        }
    }

    fun exportarDados(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportando = true) }
            val resultado = context.contentResolver.openOutputStream(uri)?.use { stream ->
                exportarDadosUseCase.executar(stream)
            } ?: Result.failure(IllegalStateException("Não foi possível abrir o destino do arquivo"))

            resultado.onFailure { Timber.e(it, "Erro ao exportar dados LGPD") }
            _uiState.update { it.copy(isExportando = false) }
        }
    }

    // ════════════════════════════════════════════════════════════════
    // EXCLUSÃO DE CONTA (LGPD Art. 17)
    // ════════════════════════════════════════════════════════════════

    fun abrirDialogExclusao() {
        _uiState.update { it.copy(mostrarDialogExclusao = true, textoConfirmacao = "", erroExclusao = null) }
    }

    fun fecharDialogExclusao() {
        // A exclusão não pode ser interrompida: o diálogo (voltar, toque fora, Cancelar) fica aberto.
        if (_uiState.value.isExcluindo) return
        _uiState.update { it.copy(mostrarDialogExclusao = false, textoConfirmacao = "", erroExclusao = null) }
    }

    fun atualizarTextoConfirmacao(texto: String) {
        _uiState.update { it.copy(textoConfirmacao = texto) }
    }

    fun excluirConta(onContaExcluida: () -> Unit) {
        if (!_uiState.value.confirmacaoValida) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExcluindo = true, erroExclusao = null) }
            authRepository.excluirConta().fold(
                onSuccess = { resultado ->
                    _uiState.update {
                        it.copy(
                            isExcluindo = false,
                            mostrarDialogExclusao = false,
                            avisoExclusao = resultado.takeIf { r -> r.temAviso }
                        )
                    }
                    if (!resultado.temAviso) onContaExcluida()
                },
                onFailure = { e ->
                    Timber.e(e, "Erro ao excluir conta")
                    _uiState.update {
                        it.copy(
                            isExcluindo = false,
                            erroExclusao = context.getString(R.string.config_erro_ao_excluir_conta_tente_novamente)
                        )
                    }
                }
            )
        }
    }

    fun confirmarAvisoExclusao(onContaExcluida: () -> Unit) {
        if (_uiState.value.avisoExclusao == null) return
        _uiState.update { it.copy(avisoExclusao = null) }
        authRepository.liberarNavegacaoAposExclusao()
        onContaExcluida()
    }

    // Se a tela sumir sem o "Entendi", a navegação não pode ficar presa.
    override fun onCleared() = authRepository.liberarNavegacaoAposExclusao()
}
