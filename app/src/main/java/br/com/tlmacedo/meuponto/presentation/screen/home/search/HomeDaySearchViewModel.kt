package br.com.tlmacedo.meuponto.presentation.screen.home.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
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
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext

internal data class HomeDaySearchContentState(
    val isLoading: Boolean = false,
    val results: List<DiaSearchResult> = emptyList(),
    val error: String? = null
)

/** Estado e carregamento da pesquisa isolados do fluxo crítico de registro de ponto. */
@HiltViewModel
internal class HomeDaySearchViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val savedStateHandle: SavedStateHandle,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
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
            val inicioMs = System.currentTimeMillis()
            Timber.i("evento=home_busca_index_inicio func=loadIndex")
            _contentState.value = HomeDaySearchContentState(isLoading = true)
            try {
                val emprego = when (val result = obterEmpregoAtivoUseCase()) {
                    is ObterEmpregoAtivoUseCase.Resultado.Sucesso -> result.emprego
                    // A frase da chave é resolvida no catch, por textos.mensagem.
                    is ObterEmpregoAtivoUseCase.Resultado.Erro -> throw FalhaDominio(result.texto)
                    ObterEmpregoAtivoUseCase.Resultado.NenhumEmpregoCadastrado ->
                        error(context.getString(R.string.home_nenhum_emprego_ativo_para_pesquisar))
                }
                val employmentId = emprego.id
                val points = pontoRepository.listarPorEmprego(employmentId).first()
                val absences = ausenciaRepository.buscarPorEmprego(employmentId)
                val holidays = feriadoRepository.buscarPorEmprego(employmentId)
                val adjustments = ajusteSaldoRepository.buscarPorEmprego(employmentId)
                val today = LocalDate.now()
                val period = determineDiaSearchPeriod(
                    emprego, points, absences, holidays, adjustments, today
                )
                val issueEnd = minOf(period.end, today)
                val pendingDays = if (period.start <= issueEnd) {
                    val pending = listarPendenciasPontoUseCase.invokeComPrecarregados(
                        empregoId = employmentId,
                        emprego = emprego,
                        dataInicio = period.start,
                        dataFim = issueEnd,
                        pontos = points,
                        ausencias = absences,
                        feriados = holidays
                    )
                    (pending.bloqueados + pending.pendentes + pending.informativos +
                            pending.emAndamento + pending.normais)
                        .distinctBy { it.data }
                } else {
                    emptyList()
                }

                documents = withContext(Dispatchers.Default) {
                    buildDiaSearchDocuments(
                        res = context.resources,
                        textos = textos,
                        emprego = emprego,
                        pontos = points,
                        ausencias = absences,
                        feriados = holidays,
                        pendencias = pendingDays,
                        ajustesSaldo = adjustments,
                        today = today
                    )
                }
                _contentState.value = HomeDaySearchContentState(
                    isLoading = false,
                    results = searchDiaDocuments(documents, query.value)
                )
                Timber.i(
                    "evento=home_busca_index_fim func=loadIndex duracaoMs=%d documentos=%d",
                    System.currentTimeMillis() - inicioMs,
                    documents.size
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "evento=home_busca_index_erro func=loadIndex")
                documents = emptyList()
                _contentState.value = HomeDaySearchContentState(
                    error = textos.mensagem(exception, R.string.home_nao_foi_possivel_carregar_a_pesquisa)
                )
            }
        }
    }

    private companion object {
        const val SEARCH_ACTIVE_KEY = "home_day_search_active"
        const val SEARCH_QUERY_KEY = "home_day_search_query"
    }
}
