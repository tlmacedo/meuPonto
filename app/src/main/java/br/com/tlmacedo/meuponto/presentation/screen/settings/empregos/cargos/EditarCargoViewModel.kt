package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.AjusteSalarial
import br.com.tlmacedo.meuponto.domain.model.HistoricoCargo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.HistoricoCargoRepository
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel para criação/edição de cargo e salário.
 *
 * Os valores monetários ficam em centavos e o percentual em Double; a base de
 * cada ajuste e o alerta de divergência de cascata são recalculados a cada
 * mudança (o valor gravado é a verdade; divergência é só alerta).
 *
 * @author Thiago
 * @since 29.0.0
 */
@HiltViewModel
class EditarCargoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val empregoRepository: EmpregoRepository,
    private val historicoCargoRepository: HistoricoCargoRepository
) : ViewModel() {

    private val empregoId: Long =
        savedStateHandle.get<Long>(MeuPontoDestinations.ARG_EMPREGO_ID) ?: -1L

    private val cargoId: Long =
        savedStateHandle.get<Long>(MeuPontoDestinations.ARG_CARGO_ID) ?: -1L

    private val _uiState = MutableStateFlow(EditarCargoUiState())
    val uiState: StateFlow<EditarCargoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<EditarCargoEvent>()
    val eventos: SharedFlow<EditarCargoEvent> = _eventos.asSharedFlow()

    init {
        carregarDados()
    }

    fun onAction(action: EditarCargoAction) {
        when (action) {
            is EditarCargoAction.AlterarFuncao -> alterarFuncao(action.valor)
            is EditarCargoAction.AlterarSalarioInicial -> alterarSalarioInicial(action.centavos)
            is EditarCargoAction.AbrirDataInicioPicker -> _uiState.update {
                it.copy(
                    showDataInicioPicker = true
                )
            }

            is EditarCargoAction.FecharDataInicioPicker -> _uiState.update {
                it.copy(
                    showDataInicioPicker = false
                )
            }

            is EditarCargoAction.AlterarDataInicio -> alterarDataInicio(action.data)
            is EditarCargoAction.AbrirDataFimPicker -> _uiState.update { it.copy(showDataFimPicker = true) }
            is EditarCargoAction.FecharDataFimPicker -> _uiState.update { it.copy(showDataFimPicker = false) }
            is EditarCargoAction.AlterarDataFim -> alterarDataFim(action.data)
            is EditarCargoAction.ToggleCargoAtual -> toggleCargoAtual(action.isAtual)
            is EditarCargoAction.AdicionarAjuste -> adicionarAjuste(action.tipo)
            is EditarCargoAction.RemoverAjuste -> removerAjuste(action.index)
            is EditarCargoAction.AbrirAjusteDatePicker -> _uiState.update {
                it.copy(
                    ajustePickerIndex = action.index
                )
            }

            is EditarCargoAction.FecharAjusteDatePicker -> _uiState.update {
                it.copy(
                    ajustePickerIndex = null
                )
            }

            is EditarCargoAction.AlterarDataAjuste -> alterarDataAjuste(action.index, action.data)
            is EditarCargoAction.AlterarTipoAjuste -> alterarTipoAjuste(action.index, action.tipo)
            is EditarCargoAction.AlterarPercentualAjuste -> alterarPercentualAjuste(
                action.index,
                action.percentual
            )

            is EditarCargoAction.AlterarValorAjuste -> alterarValorAjuste(action.index, action.centavos)
            is EditarCargoAction.Salvar -> salvar()
            is EditarCargoAction.Cancelar -> viewModelScope.launch { _eventos.emit(EditarCargoEvent.Voltar) }
        }
    }

    private fun carregarDados() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val emprego = empregoRepository.buscarPorId(empregoId)
                _uiState.update {
                    it.copy(
                        nomeEmprego = emprego?.apelido ?: emprego?.nome ?: "",
                        empregoLogo = emprego?.logo
                    )
                }

                if (cargoId > 0L) {
                    // Modo edição
                    val cargo = historicoCargoRepository.buscarPorId(cargoId)
                    if (cargo != null) {
                        val ajustes = historicoCargoRepository.listarAjustes(cargoId).first()
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                isNovoCargo = false,
                                cargoId = cargoId,
                                funcao = cargo.funcao,
                                salarioInicialCentavos = CalculosSalariais.centavosDe(cargo.salarioInicial),
                                dataInicio = cargo.dataInicio,
                                dataFim = cargo.dataFim,
                                isCargoAtual = cargo.dataFim == null,
                                ajustes = ajustes.sortedWith(compareBy({ it.dataAjuste }, { it.id })).map { aj ->
                                    AjusteFormItem(
                                        id = aj.id,
                                        tipo = aj.tipo,
                                        dataAjuste = aj.dataAjuste,
                                        valorCentavos = CalculosSalariais.centavosDe(aj.novoSalario),
                                        percentual = aj.percentual,
                                        observacao = aj.observacao
                                    )
                                }
                            ).recalculado()
                        }
                        validarFormulario()
                    } else {
                        _uiState.update { it.copy(isLoading = false) }
                    }
                } else {
                    // Modo criação
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isNovoCargo = true,
                            dataInicio = LocalDate.now(),
                            isCargoAtual = true
                        )
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar dados do cargo")
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun alterarFuncao(valor: String) {
        _uiState.update { it.copy(funcao = valor, funcaoErro = null) }
        validarFormulario()
    }

    private fun alterarSalarioInicial(centavos: Long?) {
        _uiState.update {
            it.copy(salarioInicialCentavos = centavos, salarioErro = null).recalculado()
        }
        validarFormulario()
    }

    private fun alterarDataInicio(data: LocalDate) {
        _uiState.update {
            it.copy(
                dataInicio = data,
                showDataInicioPicker = false,
                dataInicioErro = null
            )
        }
        validarFormulario()
    }

    private fun alterarDataFim(data: LocalDate?) {
        _uiState.update {
            it.copy(
                dataFim = data,
                showDataFimPicker = false
            )
        }
    }

    private fun toggleCargoAtual(isAtual: Boolean) {
        _uiState.update {
            it.copy(
                isCargoAtual = isAtual,
                dataFim = if (isAtual) null else it.dataFim
            )
        }
    }

    private fun adicionarAjuste(tipo: TipoAjusteSalarial) {
        val novoAjuste = AjusteFormItem(
            id = 0L,
            tipo = tipo,
            dataAjuste = LocalDate.now()
        )
        _uiState.update { it.copy(ajustes = it.ajustes + novoAjuste).recalculado() }
        validarFormulario()
    }

    private fun removerAjuste(index: Int) {
        _uiState.update { state ->
            if (index !in state.ajustes.indices) return@update state
            state.copy(
                ajustes = state.ajustes.toMutableList().also { list -> list.removeAt(index) }
            ).recalculado()
        }
        validarFormulario()
    }

    /** Aplica [transformar] ao ajuste e recalcula base e divergências de todos. */
    private fun atualizarAjuste(index: Int, transformar: (AjusteFormItem) -> AjusteFormItem) {
        _uiState.update { state ->
            if (index !in state.ajustes.indices) return@update state
            val ajustes = state.ajustes.toMutableList()
            ajustes[index] = transformar(ajustes[index])
            state.copy(ajustes = ajustes).recalculado()
        }
        validarFormulario()
    }

    private fun alterarDataAjuste(index: Int, data: LocalDate) {
        _uiState.update { state ->
            if (index !in state.ajustes.indices) return@update state
            val ajustes = state.ajustes.toMutableList()
            ajustes[index] = ajustes[index].copy(dataAjuste = data)
            // Com a nova data a base muda; o valor fica e o percentual é recalculado.
            val comBase = state.copy(ajustes = ajustes, ajustePickerIndex = null).recalculado()
            val item = comBase.ajustes[index]
            val centavos = item.valorCentavos
            val ajustado = if (item.tipo.alteraSalario && centavos != null) {
                item.copy(
                    percentual = CalculosSalariais.percentualPorValor(
                        item.baseVigente,
                        CalculosSalariais.paraDouble(centavos)
                    )
                )
            } else item
            comBase.copy(
                ajustes = comBase.ajustes.toMutableList().also { it[index] = ajustado }
            ).recalculado()
        }
        validarFormulario()
    }

    private fun alterarTipoAjuste(index: Int, tipo: TipoAjusteSalarial) {
        atualizarAjuste(index) { a ->
            val centavos = a.valorCentavos
            val percentual = when {
                !tipo.alteraSalario -> null
                centavos != null -> CalculosSalariais.percentualPorValor(
                    a.baseVigente,
                    CalculosSalariais.paraDouble(centavos)
                )

                else -> a.percentual
            }
            a.copy(tipo = tipo, percentual = percentual)
        }
    }

    private fun alterarPercentualAjuste(index: Int, percentual: Double?) {
        atualizarAjuste(index) { a ->
            if (!a.tipo.alteraSalario) return@atualizarAjuste a
            val novoValor = percentual?.let {
                CalculosSalariais.centavosDe(CalculosSalariais.valorPorPercentual(a.baseVigente, it))
            }
            a.copy(percentual = percentual, valorCentavos = novoValor ?: a.valorCentavos)
        }
    }

    private fun alterarValorAjuste(index: Int, centavos: Long?) {
        atualizarAjuste(index) { a ->
            val percentual = if (a.tipo.alteraSalario && centavos != null) {
                CalculosSalariais.percentualPorValor(a.baseVigente, CalculosSalariais.paraDouble(centavos))
            } else null
            a.copy(valorCentavos = centavos, percentual = percentual)
        }
    }

    private fun validarFormulario() {
        val state = _uiState.value
        val funcaoValida = state.funcao.isNotBlank()
        val salarioValido = (state.salarioInicialCentavos ?: 0L) > 0L
        val dataInicioValida = state.dataInicio != null
        val ajustesValidos = state.ajustes.all { (it.valorCentavos ?: 0L) > 0L }

        _uiState.update {
            it.copy(formularioValido = funcaoValida && salarioValido && dataInicioValida && ajustesValidos)
        }
    }

    private fun salvar() {
        val state = _uiState.value

        // Validações
        var hasError = false
        if (state.funcao.isBlank()) {
            _uiState.update { it.copy(funcaoErro = "Informe a função/cargo") }
            hasError = true
        }
        val salarioCentavos = state.salarioInicialCentavos
        if (salarioCentavos == null || salarioCentavos <= 0L) {
            _uiState.update { it.copy(salarioErro = "Informe um salário válido") }
            hasError = true
        }
        if (state.dataInicio == null) {
            _uiState.update { it.copy(dataInicioErro = "Informe a data de início") }
            hasError = true
        }
        if (state.ajustes.any { (it.valorCentavos ?: 0L) <= 0L }) {
            viewModelScope.launch { _eventos.emit(EditarCargoEvent.MostrarErro("Informe o valor de todos os ajustes")) }
            hasError = true
        }

        // Validar se as datas dos ajustes são posteriores à data de início do cargo
        state.ajustes.forEachIndexed { index, ajuste ->
            if (state.dataInicio != null && ajuste.dataAjuste.isBefore(state.dataInicio)) {
                viewModelScope.launch { _eventos.emit(EditarCargoEvent.MostrarErro("O ajuste ${index + 1} não pode ser anterior ao início do cargo")) }
                hasError = true
            }
        }

        if (hasError) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val cargo = HistoricoCargo(
                    id = if (state.isNovoCargo) 0L else state.cargoId,
                    empregoId = empregoId,
                    funcao = state.funcao.trim(),
                    salarioInicial = CalculosSalariais.paraDouble(salarioCentavos!!),
                    dataInicio = state.dataInicio!!,
                    dataFim = if (state.isCargoAtual) null else state.dataFim
                )

                val savedCargoId = if (state.isNovoCargo) {
                    historicoCargoRepository.salvar(cargo)
                } else {
                    historicoCargoRepository.salvar(cargo)
                    state.cargoId
                }

                // Ajustes no banco de dados para este cargo
                val ajustesAtuais = if (!state.isNovoCargo) {
                    historicoCargoRepository.listarAjustes(state.cargoId).first()
                } else emptyList()

                // IDs dos ajustes que permaneceram na UI
                val idsAjustesUI = state.ajustes.map { it.id }.toSet()

                // Excluir ajustes que foram removidos na UI
                ajustesAtuais.forEach { ajusteBD ->
                    if (ajusteBD.id !in idsAjustesUI) {
                        historicoCargoRepository.excluirAjuste(ajusteBD)
                    }
                }

                // Salvar/Atualizar ajustes da UI
                state.ajustes.forEach { ajusteForm ->
                    val centavos = ajusteForm.valorCentavos ?: return@forEach
                    val ajuste = AjusteSalarial(
                        id = ajusteForm.id,
                        historicoCargoId = savedCargoId,
                        dataAjuste = ajusteForm.dataAjuste,
                        novoSalario = CalculosSalariais.paraDouble(centavos),
                        observacao = ajusteForm.observacao,
                        tipo = ajusteForm.tipo,
                        percentual = ajusteForm.percentual
                    )
                    historicoCargoRepository.salvarAjuste(ajuste)
                }

                _uiState.update { it.copy(isSaving = false) }
                _eventos.emit(
                    EditarCargoEvent.SalvoComSucesso(
                        if (state.isNovoCargo) "Cargo criado com sucesso" else "Cargo atualizado com sucesso"
                    )
                )
            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar cargo")
                _uiState.update { it.copy(isSaving = false) }
                _eventos.emit(EditarCargoEvent.MostrarErro("Erro ao salvar cargo: ${e.message}"))
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════════
// CÁLCULO DE BASE E DIVERGÊNCIA
// ════════════════════════════════════════════════════════════════════════════════

private fun AjusteFormItem.paraItem(chave: Long) = CalculosSalariais.ItemCascata(
    chave = chave,
    data = dataAjuste,
    tipo = tipo,
    valor = valorCentavos?.let(CalculosSalariais::paraDouble),
    percentual = percentual
)

/** Recalcula a base vigente e a divergência de cada ajuste (chave = posição na lista). */
private fun EditarCargoUiState.recalculado(): EditarCargoUiState {
    val inicial = CalculosSalariais.paraDouble(salarioInicialCentavos ?: 0L)
    val itens = ajustes.mapIndexed { i, a -> a.paraItem(i.toLong()) }
    val divergencias = CalculosSalariais.divergencias(inicial, itens)
    return copy(
        ajustes = ajustes.mapIndexed { i, a ->
            a.copy(
                baseVigente = CalculosSalariais.baseAntesDe(inicial, itens, i.toLong()),
                divergencia = divergencias[i.toLong()]
            )
        }
    )
}

// ════════════════════════════════════════════════════════════════════════════════
// DATA CLASSES
// ════════════════════════════════════════════════════════════════════════════════

data class AjusteFormItem(
    val id: Long = 0L,
    val tipo: TipoAjusteSalarial = TipoAjusteSalarial.AJUSTE,
    val dataAjuste: LocalDate,
    val valorCentavos: Long? = null,
    val percentual: Double? = null,
    val observacao: String? = null,
    /** Salário vigente imediatamente antes deste ajuste (calculado). */
    val baseVigente: Double = 0.0,
    /** Preenchido quando o valor gravado não bate com percentual × base (calculado). */
    val divergencia: CalculosSalariais.DivergenciaCascata? = null
)

data class EditarCargoUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isNovoCargo: Boolean = true,
    val nomeEmprego: String = "",
    val empregoLogo: String? = null,
    val cargoId: Long = 0L,
    val funcao: String = "",
    val funcaoErro: String? = null,
    val salarioInicialCentavos: Long? = null,
    val salarioErro: String? = null,
    val dataInicio: LocalDate? = null,
    val dataInicioErro: String? = null,
    val dataFim: LocalDate? = null,
    val isCargoAtual: Boolean = true,
    val ajustes: List<AjusteFormItem> = emptyList(),
    val ajustePickerIndex: Int? = null,
    val showDataInicioPicker: Boolean = false,
    val showDataFimPicker: Boolean = false,
    val formularioValido: Boolean = false
) {
    val totalDivergencias: Int get() = ajustes.count { it.divergencia != null }
}

// ════════════════════════════════════════════════════════════════════════════════
// ACTIONS
// ════════════════════════════════════════════════════════════════════════════════

sealed interface EditarCargoAction {
    data class AlterarFuncao(val valor: String) : EditarCargoAction
    data class AlterarSalarioInicial(val centavos: Long?) : EditarCargoAction
    data object AbrirDataInicioPicker : EditarCargoAction
    data object FecharDataInicioPicker : EditarCargoAction
    data class AlterarDataInicio(val data: LocalDate) : EditarCargoAction
    data object AbrirDataFimPicker : EditarCargoAction
    data object FecharDataFimPicker : EditarCargoAction
    data class AlterarDataFim(val data: LocalDate?) : EditarCargoAction
    data class ToggleCargoAtual(val isAtual: Boolean) : EditarCargoAction
    data class AdicionarAjuste(val tipo: TipoAjusteSalarial) : EditarCargoAction
    data class RemoverAjuste(val index: Int) : EditarCargoAction
    data class AbrirAjusteDatePicker(val index: Int) : EditarCargoAction
    data object FecharAjusteDatePicker : EditarCargoAction
    data class AlterarDataAjuste(val index: Int, val data: LocalDate) : EditarCargoAction
    data class AlterarTipoAjuste(val index: Int, val tipo: TipoAjusteSalarial) : EditarCargoAction
    data class AlterarPercentualAjuste(val index: Int, val percentual: Double?) : EditarCargoAction
    data class AlterarValorAjuste(val index: Int, val centavos: Long?) : EditarCargoAction
    data object Salvar : EditarCargoAction
    data object Cancelar : EditarCargoAction
}

// ════════════════════════════════════════════════════════════════════════════════
// EVENTS
// ════════════════════════════════════════════════════════════════════════════════

sealed interface EditarCargoEvent {
    data class SalvoComSucesso(val mensagem: String) : EditarCargoEvent
    data class MostrarErro(val mensagem: String) : EditarCargoEvent
    data object Voltar : EditarCargoEvent
}
