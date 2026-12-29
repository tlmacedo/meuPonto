package br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.DefinirPontoDeCorteUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.IgnorarCicloUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ObterCiclosFeriasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ferias.ReativarCicloUseCase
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
import javax.inject.Inject
import dagger.hilt.android.qualifiers.ApplicationContext

@HiltViewModel
class AjustesFeriasViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    savedStateHandle: SavedStateHandle,
    private val obterCiclos: ObterCiclosFeriasUseCase,
    private val definirPontoDeCorte: DefinirPontoDeCorteUseCase,
    private val ignorarCiclo: IgnorarCicloUseCase,
    private val reativarCiclo: ReativarCicloUseCase
) : ViewModel() {

    private val empregoId: Long? = savedStateHandle.get<Long>(MeuPontoDestinations.ARG_EMPREGO_ID)

    private val _uiState = MutableStateFlow(AjustesFeriasUiState())
    val uiState: StateFlow<AjustesFeriasUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<AjustesFeriasEvento>(extraBufferCapacity = 1)
    val eventos: SharedFlow<AjustesFeriasEvento> = _eventos.asSharedFlow()

    private var jobRecarga: Job? = null

    init {
        recarregar()
    }

    fun recarregar() {
        val emprego = empregoId
        if (emprego == null) {
            _uiState.update { it.copy(carregando = false, salvando = false, erro = context.resources.getString(R.string.ferias_erro_abrir_ajustes)) }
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
                        ciclos = visao.ciclos.sortedBy { c -> c.ciclo.inicioAquisitivo },
                        controlarAPartirDe = visao.configuracao.controlarAPartirDe,
                        salvando = false,
                        erro = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(carregando = false, salvando = false, erro = context.resources.getString(R.string.ferias_erro_carregar_ajustes))
                }
            }
        }
    }

    /** Define "controlar a partir de" no início de um ciclo; `null` volta a controlar todos os ciclos. */
    fun definirCorte(inicioCiclo: LocalDate?) {
        val emprego = empregoId ?: return
        if (!iniciarEnvio()) return
        viewModelScope.launch {
            try {
                definirPontoDeCorte(emprego, inicioCiclo)
                val aviso = if (inicioCiclo == null) R.string.ferias_todos_controlados else R.string.ferias_corte_atualizado
                sucesso(context.resources.getString(aviso))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                falha(context.resources.getString(R.string.ferias_erro_salvar_corte), OrigemMensagemAjustes.CORTE)
            }
        }
    }

    fun ignorar(ciclo: CicloComSaldo, motivo: String?) {
        if (!iniciarEnvio()) return
        viewModelScope.launch {
            try {
                ignorarCiclo(ciclo.ciclo, motivo).fold(
                    onSuccess = { sucesso(context.resources.getString(R.string.ferias_ciclo_ignorado_ok, ciclo.ciclo.numero)) },
                    onFailure = { e -> falha(textos.deFalha(e) ?: context.resources.getString(R.string.ferias_erro_ignorar), OrigemMensagemAjustes.CICLOS) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                falha(context.resources.getString(R.string.ferias_erro_ignorar), OrigemMensagemAjustes.CICLOS)
            }
        }
    }

    fun reativar(ciclo: CicloComSaldo) {
        // Ciclo fora do controle pelo corte não se reativa aqui: a ação correta é mudar o corte.
        if (ciclo.ignoradoPorCorte) {
            _uiState.update {
                it.copy(
                    mensagem = context.resources.getString(R.string.ferias_antes_do_corte),
                    origemMensagem = OrigemMensagemAjustes.CICLOS
                )
            }
            return
        }
        if (!iniciarEnvio()) return
        viewModelScope.launch {
            try {
                reativarCiclo(ciclo.ciclo).fold(
                    onSuccess = { sucesso(context.resources.getString(R.string.ferias_ciclo_reativado, ciclo.ciclo.numero)) },
                    onFailure = { e -> falha(textos.deFalha(e) ?: context.resources.getString(R.string.ferias_erro_reativar), OrigemMensagemAjustes.CICLOS) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                falha(context.resources.getString(R.string.ferias_erro_reativar), OrigemMensagemAjustes.CICLOS)
            }
        }
    }

    /** Guarda de execução: recusa novos toques até a alteração anterior terminar e a tela recarregar. */
    private fun iniciarEnvio(): Boolean {
        if (_uiState.value.salvando) return false
        _uiState.update { it.copy(salvando = true, mensagem = null, origemMensagem = null) }
        return true
    }

    private fun sucesso(texto: String) {
        // Recarrega primeiro: um snackbar ainda visível não pode atrasar a leitura.
        recarregar()
        _eventos.tryEmit(AjustesFeriasEvento.Mensagem(texto))
    }

    private fun falha(texto: String, origem: OrigemMensagemAjustes) {
        _uiState.update { it.copy(salvando = false, mensagem = texto, origemMensagem = origem) }
    }
}
