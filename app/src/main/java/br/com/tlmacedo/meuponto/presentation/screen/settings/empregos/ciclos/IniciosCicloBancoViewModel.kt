// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/ciclos/IniciosCicloBancoViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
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
import java.time.LocalDateTime
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

data class IniciosCicloBancoUiState(
    val isLoading: Boolean = true,
    val emprego: Emprego? = null,
    val ciclos: List<AjusteSaldo> = emptyList(),
    val mensagem: String? = null,
    val erro: String? = null
) {
    val totalCiclos: Int get() = ciclos.size
    val cicloAtual: AjusteSaldo? get() = ciclos.firstOrNull()
    val ciclosPassados: List<AjusteSaldo> get() = ciclos.drop(1)
}

@HiltViewModel
class IniciosCicloBancoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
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
                            erro = context.getString(R.string.config_emprego_nao_encontrado_2)
                        )
                    }
                    return@launch
                }

                // Revalida antes de listar para garantir que ciclos passados já alcançados
                // tenham seus marcadores automáticos criados sem duplicidade.
                gerenciarCicloBancoHorasUseCase(empregoId)

                val ciclos = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                    .filter { ajuste -> !ajuste.data.isAfter(LocalDate.now()) }
                    .sortedWith(
                        compareByDescending<AjusteSaldo> { it.data }
                            .thenByDescending { it.criadoEm }
                            .thenByDescending { it.id }
                    )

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
                        erro = textos.mensagem(throwable, R.string.config_erro_ao_carregar_eventos_de_saldo)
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
                    .filter { ajuste -> !ajuste.data.isAfter(LocalDate.now()) }
                    .sortedWith(
                        compareByDescending<AjusteSaldo> { it.data }
                            .thenByDescending { it.criadoEm }
                            .thenByDescending { it.id }
                    )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        ciclos = ciclos,
                        mensagem = context.getString(R.string.config_eventos_de_saldo_revalidados),
                        erro = null
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = textos.mensagem(throwable, R.string.config_erro_ao_revalidar_ciclos)
                    )
                }
            }
        }
    }

    fun criarEventoManual(
        tipo: TipoAjusteSaldo,
        data: LocalDate,
        minutos: Int,
        justificativa: String
    ) {
        viewModelScope.launch {
            val textoJustificativa = justificativa.trim()

            if (textoJustificativa.isBlank()) {
                _uiState.update {
                    it.copy(erro = context.getString(R.string.config_informe_uma_justificativa_para_criar_o_evento))
                }
                return@launch
            }

            if (data.isAfter(LocalDate.now())) {
                _uiState.update {
                    it.copy(erro = context.getString(R.string.config_nao_e_permitido_criar_evento_de_saldo))
                }
                return@launch
            }

            if (tipo == TipoAjusteSaldo.ZERAR_BANCO_AUTOMATICO || tipo == TipoAjusteSaldo.ZERAR_BANCO) {
                _uiState.update {
                    it.copy(erro = context.getString(R.string.config_zeramento_automatico_e_criado_pelo_sistema_use))
                }
                return@launch
            }

            val minutosPersistidos = when (tipo) {
                TipoAjusteSaldo.ZERAR_BANCO_MANUAL -> 0
                TipoAjusteSaldo.ABONO -> kotlin.math.abs(minutos)
                TipoAjusteSaldo.DESCONTO -> -kotlin.math.abs(minutos)
                else -> minutos
            }

            if (
                tipo != TipoAjusteSaldo.ZERAR_BANCO_MANUAL &&
                minutosPersistidos == 0
            ) {
                _uiState.update {
                    it.copy(erro = context.getString(R.string.config_informe_um_valor_diferente_de_zero_para))
                }
                return@launch
            }

            if (tipo == TipoAjusteSaldo.SALDO_INICIAL) {
                val jaExisteSaldoInicial = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                    .any { it.tipo == TipoAjusteSaldo.SALDO_INICIAL }

                if (jaExisteSaldoInicial) {
                    _uiState.update {
                        it.copy(erro = context.getString(R.string.config_ja_existe_um_saldo_inicial_edite_ou))
                    }
                    return@launch
                }
            }

            runCatching {
                ajusteSaldoRepository.inserir(
                    AjusteSaldo(
                        empregoId = empregoId,
                        data = data,
                        minutos = minutosPersistidos,
                        tipo = tipo,
                        justificativa = textoJustificativa,
                        criadoEm = LocalDateTime.now()
                    )
                )

                val ciclos = ajusteSaldoRepository.buscarPorEmprego(empregoId)
                    .filter { ajuste -> !ajuste.data.isAfter(LocalDate.now()) }
                    .sortedWith(
                        compareByDescending<AjusteSaldo> { it.data }
                            .thenByDescending { it.criadoEm }
                            .thenByDescending { it.id }
                    )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        ciclos = ciclos,
                        mensagem = context.getString(R.string.config_evento_de_saldo_criado),
                        erro = null
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erro = textos.mensagem(throwable, R.string.config_erro_ao_criar_evento_de_saldo)
                    )
                }
            }
        }
    }

    fun mensagemConsumida() {
        _uiState.update { it.copy(mensagem = null, erro = null) }
    }
}
