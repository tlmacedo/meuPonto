package br.com.tlmacedo.meuponto.presentation.screen.chamado.update

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.SeveridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TipoChamado
import br.com.tlmacedo.meuponto.domain.repository.ChamadoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class ChamadoAtualizarViewModel @Inject constructor(
    private val chamadoRepository: ChamadoRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chamadoId: Long = savedStateHandle[MeuPontoDestinations.ARG_CHAMADO_ID] ?: -1L

    private val _uiState = MutableStateFlow(ChamadoAtualizarUiState())
    val uiState: StateFlow<ChamadoAtualizarUiState> = _uiState.asStateFlow()

    init {
        loadChamado()
    }

    private fun loadChamado() {
        viewModelScope.launch {
            chamadoRepository.observarPorId(chamadoId)
                .catch { e -> Timber.e(e, "Erro ao carregar chamado para atualização") }
                .collect { chamado ->
                    if (chamado != null && _uiState.value.chamado == null) {
                        _uiState.update { it.copy(chamado = chamado) }
                    }
                }
        }
    }

    fun salvar(
        status: StatusChamado,
        tipo: TipoChamado?,
        severidade: SeveridadeChamado?,
        prioridade: PrioridadeChamado,
        area: String?,
        responsavelQA: String?,
        responsavelDev: String?,
        buildEncontrado: String?,
        buildAlvo: String?,
        hipoteseInicial: String?,
        causaRaiz: String?,
        solucaoAplicada: String?,
        criteriosAceite: String?,
        versaoCorrigida: String?,
        resposta: String?,
        mensagemHistorico: String
    ) {
        val chamadoAtual = _uiState.value.chamado ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, erro = null) }
            val chamadoAtualizado = chamadoAtual.copy(
                status = status,
                tipo = tipo,
                severidade = severidade,
                prioridade = prioridade,
                area = area?.ifBlank { null },
                responsavelQA = responsavelQA?.ifBlank { null },
                responsavelDev = responsavelDev?.ifBlank { null },
                buildEncontrado = buildEncontrado?.ifBlank { null },
                buildAlvo = buildAlvo?.ifBlank { null },
                hipoteseInicial = hipoteseInicial?.ifBlank { null },
                causaRaiz = causaRaiz?.ifBlank { null },
                solucaoAplicada = solucaoAplicada?.ifBlank { null },
                criteriosAceite = criteriosAceite?.ifBlank { null },
                versaoCorrigida = versaoCorrigida?.ifBlank { null },
                resposta = resposta?.ifBlank { null }
            )
            chamadoRepository.atualizarCamposQA(chamadoAtualizado, mensagemHistorico)
                .onSuccess {
                    _uiState.update { s -> s.copy(isSaving = false, sucesso = true) }
                }
                .onFailure { e ->
                    _uiState.update { s -> s.copy(isSaving = false, erro = e.message) }
                }
        }
    }

    fun limparSucesso() {
        _uiState.update { it.copy(sucesso = false) }
    }
}

data class ChamadoAtualizarUiState(
    val chamado: Chamado? = null,
    val isSaving: Boolean = false,
    val sucesso: Boolean = false,
    val erro: String? = null
)
