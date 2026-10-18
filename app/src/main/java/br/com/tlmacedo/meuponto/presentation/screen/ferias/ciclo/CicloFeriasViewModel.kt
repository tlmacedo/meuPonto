package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.usecase.ferias.AjustarFaltasCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DefinirDiasVendidosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DescansoOuFeriadoProvider
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegistrarFeriasNoCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoRegistroFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ResultadoVenda
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject

@HiltViewModel
class CicloFeriasViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val obterCiclos: ObterCiclosFeriasUseCase,
    private val registrarFerias: RegistrarFeriasNoCicloUseCase,
    private val definirVenda: DefinirDiasVendidosUseCase,
    private val ajustarFaltasCiclo: AjustarFaltasCicloUseCase,
    private val descansoOuFeriado: DescansoOuFeriadoProvider
) : ViewModel() {

    private val empregoId: Long? = savedStateHandle.get<Long>(MeuPontoDestinations.ARG_EMPREGO_ID)

    // Argumento vindo da rota como texto ISO: inválido ou ausente vira estado de erro, nunca crash.
    private val inicio: LocalDate? = try {
        savedStateHandle.get<String>(MeuPontoDestinations.ARG_CICLO_INICIO)?.let { LocalDate.parse(it) }
    } catch (e: DateTimeParseException) {
        null
    }

    private val _uiState = MutableStateFlow(CicloFeriasUiState())
    val uiState: StateFlow<CicloFeriasUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<CicloFeriasEvento>()
    val eventos: SharedFlow<CicloFeriasEvento> = _eventos.asSharedFlow()

    private var jobRecarga: Job? = null

    init {
        recarregar()
    }

    fun recarregar() {
        val emprego = empregoId
        val inicioCiclo = inicio
        if (emprego == null || inicioCiclo == null) {
            _uiState.update { it.copy(carregando = false, salvando = false, erro = MENSAGEM_CICLO_INVALIDO) }
            return
        }
        // Evita corrida entre recargas: só a última vale.
        jobRecarga?.cancel()
        jobRecarga = viewModelScope.launch {
            try {
                val visao = obterCiclos(emprego)
                _uiState.update {
                    it.copy(
                        carregando = false,
                        ciclo = visao.ciclos.firstOrNull { c -> c.ciclo.inicioAquisitivo == inicioCiclo },
                        salvando = false,
                        erro = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(carregando = false, salvando = false, erro = "Não foi possível carregar o ciclo de férias.")
                }
            }
        }
    }

    fun salvarPeriodo(dataInicio: LocalDate, dataFim: LocalDate) {
        val ciclo = _uiState.value.ciclo ?: return
        val emprego = empregoId ?: return
        _uiState.update { it.copy(salvando = true, mensagemValidacao = null) }
        viewModelScope.launch {
            try {
                // Véspera de feriado/descanso: usa a jornada do emprego e os feriados do app.
                val descanso = descansoOuFeriado.para(emprego)
                when (val r = registrarFerias(ciclo.ciclo, dataInicio, dataFim, descanso)) {
                    is ResultadoRegistroFerias.Sucesso -> {
                        _eventos.emit(CicloFeriasEvento.Mensagem("Período salvo"))
                        recarregar()
                    }

                    is ResultadoRegistroFerias.Recusado ->
                        _uiState.update { it.copy(salvando = false, mensagemValidacao = r.validacao.mensagem) }

                    is ResultadoRegistroFerias.Erro ->
                        _uiState.update { it.copy(salvando = false, mensagemValidacao = r.mensagem) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(salvando = false, mensagemValidacao = "Não foi possível salvar o período.") }
            }
        }
    }

    fun atualizarVenda(dias: Int, solicitadaEm: LocalDate?) {
        val ciclo = _uiState.value.ciclo ?: return
        viewModelScope.launch {
            try {
                when (val r = definirVenda(ciclo.ciclo, dias, solicitadaEm)) {
                    is ResultadoVenda.Sucesso -> {
                        _uiState.update { it.copy(mensagemValidacao = null, avisoVenda = null) }
                        recarregar()
                    }

                    is ResultadoVenda.Aviso -> {
                        _uiState.update { it.copy(mensagemValidacao = null, avisoVenda = r.validacao.mensagem) }
                        recarregar()
                    }

                    is ResultadoVenda.Recusado ->
                        _uiState.update { it.copy(mensagemValidacao = r.validacao.mensagem) }

                    is ResultadoVenda.Erro ->
                        _uiState.update { it.copy(mensagemValidacao = r.mensagem) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(mensagemValidacao = "Não foi possível atualizar a venda de dias.") }
            }
        }
    }

    /** [faltas] nulo volta à contagem automática. */
    fun ajustarFaltas(faltas: Int?) {
        val ciclo = _uiState.value.ciclo ?: return
        viewModelScope.launch {
            ajustarFaltasCiclo(ciclo.ciclo, faltas).fold(
                onSuccess = {
                    _uiState.update { it.copy(mensagemValidacao = null) }
                    recarregar()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(mensagemValidacao = e.message ?: "Não foi possível ajustar as faltas.")
                    }
                }
            )
        }
    }

    private companion object {
        const val MENSAGEM_CICLO_INVALIDO = "Não foi possível abrir este ciclo de férias."
    }
}
