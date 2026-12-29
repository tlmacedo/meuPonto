package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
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
import dagger.hilt.android.qualifiers.ApplicationContext

@HiltViewModel
class CicloFeriasViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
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

    private val _eventos = MutableSharedFlow<CicloFeriasEvento>(extraBufferCapacity = 1)
    val eventos: SharedFlow<CicloFeriasEvento> = _eventos.asSharedFlow()

    private var jobRecarga: Job? = null

    init {
        recarregar()
    }

    fun recarregar() {
        val emprego = empregoId
        val inicioCiclo = inicio
        if (emprego == null || inicioCiclo == null) {
            _uiState.update { it.copy(carregando = false, salvando = false, salvandoVenda = false, erro = context.resources.getString(R.string.ferias_erro_abrir_ciclo)) }
            return
        }
        // Evita corrida entre recargas: só a última vale.
        jobRecarga?.cancel()
        // Uma recusa antiga não deve sobreviver a uma nova leitura (ex.: ao voltar do formulário).
        _uiState.update { it.copy(mensagemValidacao = null, origemMensagem = null) }
        jobRecarga = viewModelScope.launch {
            try {
                val visao = obterCiclos(emprego)
                _uiState.update {
                    it.copy(
                        carregando = false,
                        ciclo = visao.ciclos.firstOrNull { c -> c.ciclo.inicioAquisitivo == inicioCiclo },
                        salvando = false,
                        salvandoVenda = false,
                        erro = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(carregando = false, salvando = false, salvandoVenda = false, erro = context.resources.getString(R.string.ferias_erro_carregar_ciclo))
                }
            }
        }
    }

    fun abrirFaltas() {
        _uiState.update { it.copy(mostrarFaltas = true) }
    }

    fun fecharFaltas() {
        _uiState.update { it.copy(mostrarFaltas = false) }
    }

    fun salvarPeriodo(dataInicio: LocalDate, dataFim: LocalDate) = registrarPeriodo(dataInicio, dataFim, confirmado = false)

    /** O usuário confirmou o aviso do art. 134 §3º: reenvia o período pendente. */
    fun confirmarPeriodo() {
        val pendente = _uiState.value.confirmacaoPeriodo ?: return
        _uiState.update { it.copy(confirmacaoPeriodo = null) }
        registrarPeriodo(pendente.inicio, pendente.fim, confirmado = true)
    }

    fun cancelarConfirmacaoPeriodo() {
        _uiState.update { it.copy(confirmacaoPeriodo = null) }
    }

    private fun registrarPeriodo(dataInicio: LocalDate, dataFim: LocalDate, confirmado: Boolean) {
        // Guarda de envio duplo no ViewModel (a tela também desabilita o botão).
        if (_uiState.value.salvando) return
        val ciclo = _uiState.value.ciclo ?: return
        val emprego = empregoId ?: return
        _uiState.update { it.copy(salvando = true, mensagemValidacao = null, origemMensagem = null) }
        viewModelScope.launch {
            try {
                // Véspera de feriado/descanso: usa a jornada do emprego e os feriados do app.
                val descanso = descansoOuFeriado.para(emprego)
                when (val r = registrarFerias(ciclo.ciclo, dataInicio, dataFim, descanso, confirmarInicioProximoDescanso = confirmado)) {
                    is ResultadoRegistroFerias.Sucesso -> {
                        // Recarrega primeiro: um snackbar ainda visível não pode atrasar a leitura.
                        recarregar()
                        _eventos.emit(CicloFeriasEvento.Mensagem(context.resources.getString(R.string.ferias_periodo_salvo)))
                    }

                    is ResultadoRegistroFerias.Recusado ->
                        _uiState.update { it.copy(salvando = false, mensagemValidacao = r.validacao.texto?.let(textos::de), origemMensagem = OrigemMensagem.PERIODO) }

                    // Aviso do art. 134 §3º: nada gravado; a tela pergunta "Registrar mesmo assim?".
                    is ResultadoRegistroFerias.ConfirmarInicioProximoDescanso ->
                        _uiState.update { it.copy(salvando = false, confirmacaoPeriodo = PeriodoPendente(dataInicio, dataFim)) }

                    is ResultadoRegistroFerias.Erro ->
                        _uiState.update { it.copy(salvando = false, mensagemValidacao = textos.de(r.texto), origemMensagem = OrigemMensagem.PERIODO) }

                    // A criação da ausência ainda devolve a frase pronta (C-88, PR 16).
                    is ResultadoRegistroFerias.ErroDaAusencia ->
                        _uiState.update { it.copy(salvando = false, mensagemValidacao = r.mensagem, origemMensagem = OrigemMensagem.PERIODO) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(salvando = false, mensagemValidacao = context.resources.getString(R.string.ferias_erro_salvar_periodo), origemMensagem = OrigemMensagem.PERIODO) }
            }
        }
    }

    fun atualizarVenda(dias: Int, solicitadaEm: LocalDate?) {
        val ciclo = _uiState.value.ciclo ?: return
        // Guarda de execução: ignora novos toques até a venda anterior terminar e a tela recarregar.
        if (_uiState.value.salvandoVenda) return
        _uiState.update { it.copy(salvandoVenda = true, mensagemValidacao = null, origemMensagem = null) }
        viewModelScope.launch {
            try {
                when (val r = definirVenda(ciclo.ciclo, dias, solicitadaEm)) {
                    is ResultadoVenda.Sucesso -> {
                        _uiState.update { it.copy(avisoVenda = null) }
                        recarregar()
                    }

                    is ResultadoVenda.Aviso -> {
                        _uiState.update { it.copy(avisoVenda = r.validacao.texto?.let(textos::de)) }
                        recarregar()
                    }

                    is ResultadoVenda.Recusado ->
                        _uiState.update {
                            it.copy(salvandoVenda = false, mensagemValidacao = r.validacao.texto?.let(textos::de), origemMensagem = OrigemMensagem.VENDA)
                        }

                    is ResultadoVenda.Erro ->
                        _uiState.update {
                            it.copy(salvandoVenda = false, mensagemValidacao = textos.de(r.texto), origemMensagem = OrigemMensagem.VENDA)
                        }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(salvandoVenda = false, mensagemValidacao = context.resources.getString(R.string.ferias_erro_atualizar_venda), origemMensagem = OrigemMensagem.VENDA)
                }
            }
        }
    }

    /** [faltas] nulo volta à contagem automática. */
    fun ajustarFaltas(faltas: Int?) {
        val ciclo = _uiState.value.ciclo ?: return
        // Guarda de execução e ciclo ignorado (não entra no saldo).
        if (_uiState.value.salvandoFaltas || ciclo.ciclo.estaIgnorado) return
        _uiState.update { it.copy(salvandoFaltas = true) }
        viewModelScope.launch {
            ajustarFaltasCiclo(ciclo.ciclo, faltas).fold(
                onSuccess = {
                    _uiState.update { it.copy(salvandoFaltas = false, mensagemValidacao = null, origemMensagem = null) }
                    recarregar()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            salvandoFaltas = false,
                            mensagemValidacao = textos.deFalha(e) ?: context.resources.getString(R.string.ferias_erro_ajustar_faltas),
                            origemMensagem = OrigemMensagem.FALTAS
                        )
                    }
                }
            )
        }
    }
}
