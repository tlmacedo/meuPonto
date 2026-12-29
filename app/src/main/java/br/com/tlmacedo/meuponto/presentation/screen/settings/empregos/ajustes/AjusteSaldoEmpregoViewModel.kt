package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ajustes

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.ExcluirAjusteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.ListarAjustesUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.RegistrarAjusteSaldoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ajuste.VerificarAjusteEditavelUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

@HiltViewModel
class AjusteSaldoEmpregoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    savedStateHandle: SavedStateHandle,
    private val empregoRepository: EmpregoRepository,
    private val listarAjustesUseCase: ListarAjustesUseCase,
    private val registrarAjusteUseCase: RegistrarAjusteSaldoUseCase,
    private val excluirAjusteUseCase: ExcluirAjusteUseCase,
    private val verificarAjusteEditavel: VerificarAjusteEditavelUseCase,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
) : ViewModel() {

    private val empregoId: Long =
        savedStateHandle.get<Long>(MeuPontoDestinations.ARG_EMPREGO_ID) ?: -1L

    private val _uiState = MutableStateFlow(AjusteSaldoEmpregoUiState())
    val uiState: StateFlow<AjusteSaldoEmpregoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<AjusteSaldoEmpregoEvent>()
    val eventos: SharedFlow<AjusteSaldoEmpregoEvent> = _eventos.asSharedFlow()

    init {
        if (empregoId > 0L) {
            observarEmprego()
            observarAjustes()
        } else {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onAction(action: AjusteSaldoEmpregoAction) {
        when (action) {
            is AjusteSaldoEmpregoAction.NovoAjuste -> novoAjuste()
            is AjusteSaldoEmpregoAction.EditarAjuste -> editarAjuste(action.ajuste)
            is AjusteSaldoEmpregoAction.SolicitarExclusao -> _uiState.update { it.copy(ajusteParaExcluir = action.ajuste) }
            is AjusteSaldoEmpregoAction.ConfirmarExclusao -> confirmarExclusao()
            is AjusteSaldoEmpregoAction.CancelarExclusao -> _uiState.update { it.copy(ajusteParaExcluir = null) }
            is AjusteSaldoEmpregoAction.FecharDialog -> fecharDialog()
            is AjusteSaldoEmpregoAction.SalvarAjuste -> salvarAjuste()
            is AjusteSaldoEmpregoAction.AlterarData -> _uiState.update { it.copy(formData = action.data, formErro = null) }
            is AjusteSaldoEmpregoAction.AlterarDuracao -> _uiState.update {
                it.copy(formHoras = action.minutos / 60, formMinutos = action.minutos % 60, formErro = null)
            }
            is AjusteSaldoEmpregoAction.AlterarIsCredito -> _uiState.update { it.copy(formIsCredito = action.credito, formErro = null) }
            is AjusteSaldoEmpregoAction.AlterarTipo -> _uiState.update { it.copy(formTipo = action.tipo, formErro = null) }
            is AjusteSaldoEmpregoAction.AlterarJustificativa -> _uiState.update { it.copy(formJustificativa = action.texto, formErro = null) }
        }
    }

    private fun observarEmprego() {
        viewModelScope.launch {
            empregoRepository.observarPorId(empregoId).collect { emprego ->
                _uiState.update { state ->
                    state.copy(empregoApelido = emprego?.nomeExibicao ?: "")
                }
            }
        }
    }

    private fun observarAjustes() {
        viewModelScope.launch {
            listarAjustesUseCase.observarResumo(empregoId).collect { resumo ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        ajustes = resumo.ajustes,
                        resumo = resumo,
                    )
                }
            }
        }
    }

    private fun novoAjuste() {
        _uiState.update {
            it.copy(
                mostrarDialogNovo = true,
                mostrarDialogEditar = false,
                ajusteEmEdicao = null,
                formData = LocalDate.now(),
                formHoras = 0,
                formMinutos = 0,
                formIsCredito = true,
                formTipo = TipoAjusteSaldo.MANUAL,
                formJustificativa = "",
                formErro = null,
            )
        }
    }

    private fun editarAjuste(ajuste: AjusteSaldo) {
        val absMinutos = kotlin.math.abs(ajuste.minutos)
        _uiState.update {
            it.copy(
                mostrarDialogNovo = false,
                mostrarDialogEditar = true,
                ajusteEmEdicao = ajuste,
                formData = ajuste.data,
                formHoras = absMinutos / 60,
                formMinutos = absMinutos % 60,
                formIsCredito = ajuste.isPositivo || ajuste.isNeutro,
                formTipo = ajuste.tipo,
                formJustificativa = ajuste.justificativa,
                formErro = null,
            )
        }
    }

    private fun salvarAjuste() {
        val state = _uiState.value
        val minutos = state.formMinutosTotal

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, formErro = null) }

            val ajusteEmEdicao = state.ajusteEmEdicao
            if (ajusteEmEdicao != null) {
                // motivoDoBloqueio trata exceção como bloqueio (texto do domínio + Timber.e), nunca como liberação.
                val bloqueio = verificarAjusteEditavel.motivoDoBloqueio(ajusteEmEdicao)
                if (bloqueio != null) {
                    _uiState.update { it.copy(isSaving = false, formErro = textos.de(bloqueio)) }
                    return@launch
                }
                try {
                    ajusteSaldoRepository.atualizar(
                        ajusteEmEdicao.atualizar(
                            minutos = minutos,
                            tipo = state.formTipo,
                            justificativa = state.formJustificativa.trim(),
                        )
                    )
                    fecharDialog()
                } catch (e: Exception) {
                    Timber.e(e, "Erro ao atualizar ajuste")
                    _uiState.update { it.copy(isSaving = false, formErro = context.getString(
                        R.string.config_erro_ao_salvar,
                        textos.deFalha(e),
                    )) }
                }
            } else {
                val resultado = registrarAjusteUseCase(
                    empregoId = empregoId,
                    data = state.formData,
                    minutos = minutos,
                    justificativa = state.formJustificativa.trim(),
                )
                when (resultado) {
                    is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Sucesso -> fecharDialog()
                    is RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro -> {
                        _uiState.update { it.copy(isSaving = false, formErro = textos.de(resultado.texto)) }
                    }
                }
            }
        }
    }

    private fun confirmarExclusao() {
        val ajuste = _uiState.value.ajusteParaExcluir ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(ajusteParaExcluir = null) }
            when (val resultado = excluirAjusteUseCase(ajuste.id)) {
                is ExcluirAjusteUseCase.Resultado.Sucesso -> {
                    _eventos.emit(AjusteSaldoEmpregoEvent.MostrarMensagem(context.getString(R.string.config_ajuste_excluido)))
                }
                is ExcluirAjusteUseCase.Resultado.Erro -> {
                    _eventos.emit(AjusteSaldoEmpregoEvent.MostrarMensagem(textos.de(resultado.texto)))
                }
                is ExcluirAjusteUseCase.Resultado.NaoEncontrado -> {
                    _eventos.emit(AjusteSaldoEmpregoEvent.MostrarMensagem(context.getString(R.string.config_ajuste_nao_encontrado)))
                }
            }
        }
    }

    private fun fecharDialog() {
        _uiState.update {
            it.copy(
                mostrarDialogNovo = false,
                mostrarDialogEditar = false,
                ajusteEmEdicao = null,
                isSaving = false,
                formErro = null,
            )
        }
    }
}
