// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/ciclos/IniciosCicloBancoViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.usecase.banco.GerenciarCicloBancoHorasUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class IniciosCicloBancoUiState(
    val isLoading: Boolean = true,
    val emprego: Emprego? = null,
    val ciclos: List<AjusteSaldo> = emptyList(),
    val mensagem: String? = null,
    val erro: String? = null
) {
    val totalCiclos: Int get() = ciclos.size
    val cicloAtual: AjusteSaldo? get() = ciclos.maxByOrNull { it.data }
    val ciclosPassados: List<AjusteSaldo> get() = ciclos.dropLast(1)
}

@HiltViewModel
class IniciosCicloBancoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val empregoRepository: EmpregoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val gerenciarCicloBancoHorasUseCase: GerenciarCicloBancoHorasUseCase
) : ViewModel() {

    private val empregoId: Long =
        savedStateHandle[MeuPontoDestinations.ARG_EMPREGO_ID] ?: -1L

    private val _uiState = MutableStateFlow(IniciosCicloBancoUiState())
    val uiState: StateFlow<IniciosCicloBancoUiState> = _uiState.asStateFlow()

    init {
        carregar()
    }

    fun carregar() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, erro = null, mensagem = null) }

            runCatching {
                val emprego = empregoRepository.buscarPorId(empregoId)

                if (emprego == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            erro = "Emprego não encontrado."
                        )
                    }
                    return@launch
                }

                // Revalida antes de listar para garantir que ciclos passados já alcançados
                // tenham seus marcadores automáticos criados sem duplicidade.
                gerenciarCicloBancoHorasUseCase(empregoId)

                val ciclos = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                    .filter { ajuste ->
                        ajuste.tipo == TipoAjusteSaldo.ZERAR_BANCO ||
                                ajuste.tipo == TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO
                    }
                    .filter { ajuste -> !ajuste.data.isAfter(LocalDate.now()) }
                    .sortedBy { it.data }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        emprego = emprego,
                        ciclos = ciclos,
                        mensagem = null,
                        erro = null
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = throwable.message ?: "Erro ao carregar inícios de ciclo."
                    )
                }
            }
        }
    }

    fun revalidarCiclos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, erro = null, mensagem = null) }

            runCatching {
                gerenciarCicloBancoHorasUseCase(empregoId)

                val ciclos = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                    .filter { ajuste ->
                        ajuste.tipo == TipoAjusteSaldo.ZERAR_BANCO ||
                                ajuste.tipo == TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO
                    }
                    .filter { ajuste -> !ajuste.data.isAfter(LocalDate.now()) }
                    .sortedBy { it.data }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        ciclos = ciclos,
                        mensagem = "Inícios de ciclo revalidados.",
                        erro = null
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = throwable.message ?: "Erro ao revalidar ciclos."
                    )
                }
            }
        }
    }

    fun mensagemConsumida() {
        _uiState.update { it.copy(mensagem = null, erro = null) }
    }
}
