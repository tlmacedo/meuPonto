// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/calendario/CalendarioViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.calendario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.presentation.screen.history.MontarDiasHistoricoUseCase
import br.com.tlmacedo.meuponto.presentation.screen.history.PeriodoHistorico
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class CalendarioViewModel @Inject constructor(
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val montarDiasHistoricoUseCase: MontarDiasHistoricoUseCase,
    private val preferenciasRepository: PreferenciasRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarioUiState())
    val uiState: StateFlow<CalendarioUiState> = _uiState.asStateFlow()

    private var empregoIdAtual: Long? = null
    private var empregoAtual: Emprego? = null
    private var carregarJob: Job? = null

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(visualizacaoLista = preferenciasRepository.isCalendarioGeralVisualizacaoLista()) }
        }
        observarEmpregoAtivo()
    }

    private fun observarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collect { emprego ->
                val empregoId = emprego?.id
                empregoIdAtual = empregoId
                empregoAtual = emprego
                if (empregoId == null) {
                    carregarJob?.cancel()
                    _uiState.update {
                        it.copy(isLoading = false, nomeEmprego = null, diasHistorico = emptyList())
                    }
                    return@collect
                }
                _uiState.update { it.copy(nomeEmprego = emprego.nome) }
                carregar(empregoId, emprego)
            }
        }
    }

    private fun carregar(empregoId: Long, emprego: Emprego) {
        carregarJob?.cancel()
        carregarJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val configuracaoEmprego = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
                val estadoAtual = _uiState.value
                val dataInicio = estadoAtual.mesMaisAntigoCarregado.atDay(1)
                val dataFim = estadoAtual.mesMaisRecenteCarregado.atEndOfMonth()

                combine(
                    pontoRepository.observarPorEmpregoEPeriodo(empregoId, dataInicio, dataFim),
                    ausenciaRepository.observarAtivasPorEmprego(empregoId),
                    feriadoRepository.observarTodosAtivos(),
                    ajusteSaldoRepository.observarPorEmprego(empregoId)
                ) { pontos, ausencias, feriados, ajustes ->
                    montarDiasHistoricoUseCase(
                        empregoId = empregoId,
                        emprego = emprego,
                        configuracaoEmprego = configuracaoEmprego,
                        dataInicio = dataInicio,
                        dataFim = dataFim,
                        periodosSelecionados = listOf(PeriodoHistorico(dataInicio, dataFim)),
                        pontos = pontos,
                        ausencias = ausencias,
                        feriados = feriados,
                        ajustes = ajustes,
                        saldoInicialPeriodo = 0
                    )
                }.collect { resultado ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            diasHistorico = resultado.diasHistorico,
                            feriados = resultado.todosFeriados,
                            ausencias = resultado.todasAusencias
                        )
                    }
                }
            } catch (e: CancellationException) {
                // Cancelamento é esperado a cada paginação (carregarJob?.cancel()); não é erro
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar calendário")
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    fun alternarCamada(camada: CamadaCalendario) {
        _uiState.update { estado ->
            val novasCamadas = when (camada) {
                CamadaCalendario.TODOS -> setOf(CamadaCalendario.TODOS)
                else -> {
                    val semTodos = estado.camadasAtivas - CamadaCalendario.TODOS
                    val atualizado = if (camada in semTodos) semTodos - camada else semTodos + camada
                    atualizado.ifEmpty { setOf(CamadaCalendario.TODOS) }
                }
            }
            estado.copy(camadasAtivas = novasCamadas)
        }
    }

    fun alternarVisualizacao() {
        val novoValor = !_uiState.value.visualizacaoLista
        _uiState.update { it.copy(visualizacaoLista = novoValor) }
        viewModelScope.launch {
            preferenciasRepository.definirCalendarioGeralVisualizacaoLista(novoValor)
        }
    }

    fun carregarMesAnterior() {
        _uiState.update { it.copy(mesMaisAntigoCarregado = it.mesMaisAntigoCarregado.minusMonths(1)) }
        recarregarComEstadoAtual()
    }

    fun carregarProximoMes() {
        val estado = _uiState.value
        if (!estado.podeAvancarMes) return
        _uiState.update { it.copy(mesMaisRecenteCarregado = it.mesMaisRecenteCarregado.plusMonths(1)) }
        recarregarComEstadoAtual()
    }

    /**
     * Recarrega os dados do calendário usando o emprego atualmente observado.
     *
     * Usa os últimos valores não nulos vistos em [observarEmpregoAtivo] (evita
     * reler o Flow para não escapar do escopo de coleta de forma artificial).
     */
    private fun recarregarComEstadoAtual() {
        val empregoId = empregoIdAtual ?: return
        val emprego = empregoAtual ?: return
        carregar(empregoId, emprego)
    }
}
