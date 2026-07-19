package br.com.tlmacedo.meuponto.presentation.screen.home.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

internal data class HomeDaySearchContentState(
    val isLoading: Boolean = false,
    val results: List<DiaSearchResult> = emptyList(),
    val error: String? = null
)

/** Estado e carregamento da pesquisa isolados do fluxo crítico de registro de ponto. */
@HiltViewModel
internal class HomeDaySearchViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val listarPendenciasPontoUseCase: ListarPendenciasPontoUseCase
) : ViewModel() {

    val searchActive: StateFlow<Boolean> = savedStateHandle.getStateFlow(SEARCH_ACTIVE_KEY, false)
    val query: StateFlow<String> = savedStateHandle.getStateFlow(SEARCH_QUERY_KEY, "")

    private val _contentState = MutableStateFlow(HomeDaySearchContentState())
    val contentState: StateFlow<HomeDaySearchContentState> = _contentState.asStateFlow()

    private var documents: List<DiaSearchDocument> = emptyList()
    private var loadJob: Job? = null

    init {
        if (searchActive.value) loadIndex()
    }

    fun openSearch() {
        savedStateHandle[SEARCH_ACTIVE_KEY] = true
        loadIndex()
    }

    fun updateQuery(value: String) {
        savedStateHandle[SEARCH_QUERY_KEY] = value
        _contentState.value = _contentState.value.copy(
            results = searchDiaDocuments(documents, value)
        )
    }

    fun closeSearch() {
        loadJob?.cancel()
        loadJob = null
        documents = emptyList()
        savedStateHandle[SEARCH_ACTIVE_KEY] = false
        savedStateHandle[SEARCH_QUERY_KEY] = ""
        _contentState.value = HomeDaySearchContentState()
    }

    fun retry() = loadIndex()

    private fun loadIndex() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _contentState.value = HomeDaySearchContentState(isLoading = true)
            try {
                val emprego = when (val result = obterEmpregoAtivoUseCase()) {
                    is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> result.emprego
                    is ObterEmpregoAtivoUseCase.Resultado.Erro -> error(result.mensagem)
                    ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado ->
                        error("Nenhum emprego ativo para pesquisar")
                }
                val employmentId = emprego.id
                val points = pontoRepository.listarPorEmprego(employmentId).first()
                val absences = ausenciaRepository.buscarPorEmprego(employmentId)
                val holidays = feriadoRepository.buscarPorEmprego(employmentId)
                val today = LocalDate.now()
                val period = determineDiaSearchPeriod(emprego, points, absences, holidays, today)
                val issueEnd = minOf(period.end, today)
                val pendingDays = if (period.start <= issueEnd) {
                    val pending = listarPendenciasPontoUseCase(employmentId, period.start, issueEnd)
                    (pending.bloqueados + pending.pendentes + pending.informativos +
                            pending.emAndamento + pending.normais)
                        .distinctBy { it.data }
                } else {
                    emptyList()
                }

                documents = withContext(Dispatchers.Default) {
                    buildDiaSearchDocuments(
                        emprego = emprego,
                        pontos = points,
                        ausencias = absences,
                        feriados = holidays,
                        pendencias = pendingDays,
                        today = today
                    )
                }
                _contentState.value = HomeDaySearchContentState(
                    isLoading = false,
                    results = searchDiaDocuments(documents, query.value)
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                documents = emptyList()
                _contentState.value = HomeDaySearchContentState(
                    error = exception.message ?: "Não foi possível carregar a pesquisa"
                )
            }
        }
    }

    private companion object {
        const val SEARCH_ACTIVE_KEY = "home_day_search_active"
        const val SEARCH_QUERY_KEY = "home_day_search_query"
    }
}
