package br.com.tlmacedo.meuponto.presentation.screen.settings.feriados.editar

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.feriado.AbrangenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.MonthDay
import javax.inject.Inject

@HiltViewModel
class EditarFeriadoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val feriadoRepository: FeriadoRepository,
    private val empregoRepository: EmpregoRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditarFeriadoUiState())
    val uiState: StateFlow<EditarFeriadoUiState> = _uiState.asStateFlow()

    private val feriadoId: Long? =
        savedStateHandle.get<Long>(MeuPontoDestinations.ARG_FERIADO_ID)?.takeIf { it > 0 }
    private var feriadoOriginal: Feriado? = null

    init {
        carregarEmpregos()
        carregarEmpregoAtivo()
        feriadoId?.let { carregarFeriado(it) } ?: run {
            savedStateHandle.get<String>(MeuPontoDestinations.ARG_DATA)?.let { dataStr ->
                try {
                    val date = LocalDate.parse(dataStr)
                    _uiState.update {
                        it.copy(
                            dataEspecifica = date,
                            diaMes = MonthDay.from(date),
                            recorrencia = RecorrenciaFeriado.UNICO
                        )
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Erro ao parsear data recebida: $dataStr")
                }
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collect { emprego ->
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido ?: "",
                        empregoLogo = emprego?.logo
                    )
                }
            }
        }
    }

    private fun carregarEmpregos() {
        viewModelScope.launch {
            empregoRepository.observarAtivos().collect { empregos ->
                _uiState.update { it.copy(empregosDisponiveis = empregos) }
            }
        }
    }

    private fun carregarFeriado(id: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                feriadoRepository.buscarPorId(id)?.let { feriado ->
                    feriadoOriginal = feriado
                    val emprego = feriado.empregoId?.let { empregoId ->
                        empregoRepository.buscarPorId(empregoId)
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            feriadoId = feriado.id,
                            nome = feriado.nome,
                            tipo = feriado.tipo,
                            recorrencia = feriado.recorrencia,
                            abrangencia = feriado.abrangencia,
                            diaMes = feriado.diaMes,
                            dataEspecifica = feriado.dataEspecifica,
                            uf = feriado.uf,
                            municipio = feriado.municipio,
                            empregoSelecionado = emprego,
                            observacao = feriado.observacao ?: "",
                            ativo = feriado.ativo
                        ).let { carregado -> carregado.copy(salvo = carregado.comoSalvo()) }
                    }
                } ?: run {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = context.getString(R.string.config_feriado_nao_encontrado)
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = context.getString(R.string.config_erro_ao_carregar_feriado, textos.deFalha(e))
                    )
                }
            }
        }
    }

    fun onNomeChange(nome: String) {
        _uiState.update {
            it.copy(
                nome = nome,
                nomeError = if (nome.isBlank()) context.getString(R.string.config_nome_obrigatorio) else null
            )
        }
    }

    fun onTipoChange(tipo: TipoFeriado) {
        _uiState.update {
            /*
             * Dia ponte não deve ser salvo como recorrente anual. A data de ponte
             * depende do calendário de cada ano, então ao selecionar esse tipo
             * o formulário migra automaticamente para Data única.
             */
            val recorrenciaAjustada =
                if (tipo == TipoFeriado.PONTE) RecorrenciaFeriado.UNICO else it.recorrencia

            it.copy(
                tipo = tipo,
                recorrencia = recorrenciaAjustada,
                diaMes = if (recorrenciaAjustada == RecorrenciaFeriado.ANUAL) it.diaMes else null,
                dataEspecifica = if (recorrenciaAjustada == RecorrenciaFeriado.UNICO) it.dataEspecifica else null,
                uf = if (tipo == TipoFeriado.ESTADUAL || tipo == TipoFeriado.MUNICIPAL) it.uf else null,
                municipio = if (tipo == TipoFeriado.MUNICIPAL) it.municipio else null,
                dataError = null,
                ufError = null,
                municipioError = null
            )
        }
    }

    fun onRecorrenciaChange(recorrencia: RecorrenciaFeriado) {
        _uiState.update {
            val recorrenciaAjustada =
                if (it.tipo == TipoFeriado.PONTE && recorrencia == RecorrenciaFeriado.ANUAL) {
                    RecorrenciaFeriado.UNICO
                } else {
                    recorrencia
                }

            it.copy(
                recorrencia = recorrenciaAjustada,
                diaMes = if (recorrenciaAjustada == RecorrenciaFeriado.ANUAL) it.diaMes else null,
                dataEspecifica = if (recorrenciaAjustada == RecorrenciaFeriado.UNICO) it.dataEspecifica else null,
                dataError = null
            )
        }
    }

    fun onAbrangenciaChange(abrangencia: AbrangenciaFeriado) {
        _uiState.update {
            it.copy(
                abrangencia = abrangencia,
                empregoSelecionado = if (abrangencia == AbrangenciaFeriado.EMPREGO_ESPECIFICO) it.empregoSelecionado else null,
                empregoError = null
            )
        }
    }

    fun onDiaMesChange(diaMes: MonthDay) {
        _uiState.update { it.copy(diaMes = diaMes, dataError = null) }
    }

    fun onDataEspecificaChange(data: LocalDate) {
        _uiState.update { it.copy(dataEspecifica = data, dataError = null) }
    }

    fun onUfChange(uf: String) {
        _uiState.update {
            it.copy(
                uf = uf,
                ufError = null,
                municipio = if (uf != it.uf) null else it.municipio
            )
        }
    }

    fun onMunicipioChange(municipio: String) {
        _uiState.update {
            it.copy(
                municipio = municipio,
                municipioError = if (municipio.isBlank()) context.getString(R.string.config_municipio_obrigatorio) else null
            )
        }
    }

    fun onEmpregoSelecionado(emprego: Emprego) {
        _uiState.update {
            it.copy(
                empregoSelecionado = emprego,
                empregoError = null,
                showEmpregoSelector = false
            )
        }
    }

    fun onObservacaoChange(observacao: String) {
        _uiState.update { it.copy(observacao = observacao) }
    }

    fun onAtivoChange(ativo: Boolean) {
        _uiState.update { it.copy(ativo = ativo) }
    }

    fun showEmpregoSelector() {
        _uiState.update { it.copy(showEmpregoSelector = true) }
    }

    fun hideEmpregoSelector() {
        _uiState.update { it.copy(showEmpregoSelector = false) }
    }

    fun showUfSelector() {
        _uiState.update { it.copy(showUfSelector = true) }
    }

    fun hideUfSelector() {
        _uiState.update { it.copy(showUfSelector = false) }
    }

    fun showDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteConfirmation = true) }
    }

    fun hideDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteConfirmation = false) }
    }

    /** Descartar: volta ao evento salvo; a contagem zera e a barra de salvar some. */
    fun descartar() {
        _uiState.update { it.descartado() }
    }

    /** Grava e sai da tela (aviso de saída: "Salvar e sair"); só sai se gravar. */
    fun salvarESair() = salvar(sair = true)

    /**
     * Grava o evento. Criação sai da tela ao gravar. Edição fica na tela e passa a tratar o gravado como o novo "salvo"
     * (a barra some); com [sair] volta só se gravar.
     */
    fun salvar(sair: Boolean = false) {
        val state = _uiState.value
        if (state.isSaving) return

        if (state.tipo == TipoFeriado.PONTE && state.recorrencia == RecorrenciaFeriado.ANUAL) {
            _uiState.update {
                it.copy(errorMessage = context.getString(R.string.config_dia_ponte_data_unica))
            }
            return
        }

        if (!state.isFormValid) {
            _uiState.update { it.copy(errorMessage = context.getString(R.string.config_preencha_campos_obrigatorios)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val feriado = Feriado(
                    id = state.feriadoId ?: 0,
                    nome = state.nome.trim(),
                    tipo = state.tipo,
                    recorrencia = state.recorrencia,
                    abrangencia = state.abrangencia,
                    diaMes = if (state.recorrencia == RecorrenciaFeriado.ANUAL) state.diaMes else null,
                    dataEspecifica = if (state.recorrencia == RecorrenciaFeriado.UNICO) state.dataEspecifica else null,
                    anoReferencia = if (state.recorrencia == RecorrenciaFeriado.UNICO) state.dataEspecifica?.year else null,
                    uf = state.uf,
                    municipio = state.municipio,
                    empregoId = if (state.abrangencia == AbrangenciaFeriado.EMPREGO_ESPECIFICO) state.empregoSelecionado?.id else null,
                    ativo = state.ativo,
                    observacao = state.observacao.trim().ifBlank { null },
                    criadoEm = feriadoOriginal?.criadoEm ?: LocalDateTime.now(),
                    atualizadoEm = LocalDateTime.now()
                )

                if (state.isEditing) feriadoRepository.atualizar(feriado) else feriadoRepository.inserir(
                    feriado
                )

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        successMessage = context.getString(
                            if (state.isEditing) R.string.config_feriado_atualizado else R.string.config_feriado_criado
                        ),
                        shouldNavigateBack = !state.isEditing || sair,
                        // Edição que fica na tela: o que acabou de ser gravado vira o "salvo".
                        salvo = if (state.isEditing) state.comoSalvo() else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = context.getString(R.string.config_erro_ao_salvar_feriado, textos.deFalha(e))
                    )
                }
            }
        }
    }

    fun excluir() {
        val feriadoId = _uiState.value.feriadoId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, showDeleteConfirmation = false) }
            try {
                feriadoRepository.excluirPorId(feriadoId)
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        successMessage = context.getString(R.string.config_feriado_excluido),
                        shouldNavigateBack = true
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        errorMessage = context.getString(R.string.config_erro_ao_excluir_feriado, textos.deFalha(e))
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun onNavigateBackHandled() {
        _uiState.update { it.copy(shouldNavigateBack = false) }
    }
}
