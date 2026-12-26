package br.com.tlmacedo.meuponto.presentation.screen.ferias.hub

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.qualifiers.ApplicationContext

@HiltViewModel
class FeriasHubViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val obterCiclos: ObterCiclosFeriasUseCase
) : ViewModel() {

    private val empregoId: Long = checkNotNull(savedStateHandle[MeuPontoDestinations.ARG_EMPREGO_ID])

    private val _uiState = MutableStateFlow(FeriasHubUiState(empregoId = empregoId))
    val uiState: StateFlow<FeriasHubUiState> = _uiState.asStateFlow()

    init {
        recarregar()
    }

    private var jobRecarga: Job? = null

    /** Chamada ao abrir a tela e ao voltar das telas de detalhe/ajustes. */
    fun recarregar() {
        // Evita corrida entre o init e o ON_RESUME: só a última leitura vale.
        jobRecarga?.cancel()
        jobRecarga = viewModelScope.launch {
            try {
                val visao = obterCiclos(empregoId)
                val (ignorados, ativos) = visao.ciclos.partition { it.estado == EstadoCiclo.IGNORADO }
                _uiState.update {
                    it.copy(
                        carregando = false,
                        admissao = visao.admissao,
                        // mais recente primeiro: é o que o usuário mais consulta
                        ciclosAtivos = ativos.sortedByDescending { c -> c.ciclo.inicioAquisitivo },
                        ciclosIgnorados = ignorados.sortedByDescending { c -> c.ciclo.inicioAquisitivo },
                        feriasSemCiclo = visao.feriasSemCiclo,
                        erro = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(carregando = false, erro = context.resources.getString(R.string.ferias_erro_carregar)) }
            }
        }
    }

    fun alternarIgnorados() = _uiState.update { it.copy(mostrarIgnorados = !it.mostrarIgnorados) }
}
