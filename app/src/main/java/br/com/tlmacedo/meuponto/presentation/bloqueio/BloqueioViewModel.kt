package br.com.tlmacedo.meuponto.presentation.bloqueio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Decisões da tela de bloqueio (C-100): quando pedir a confirmação e o que cada resposta faz.
 *
 * Sobrevive à recriação da Activity, então girar a tela não pede de novo. Depois de morte do processo
 * nasce zerado e volta a pedir.
 */
@HiltViewModel
class BloqueioViewModel @Inject constructor(
    private val controle: ControleDeBloqueio,
    preferencias: PreferenciasRepository,
) : ViewModel() {

    val estado: StateFlow<EstadoBloqueio> = controle.estado

    private val _erro = MutableStateFlow(false)

    /** true depois de uma confirmação cancelada ou que falhou. */
    val erro: StateFlow<Boolean> = _erro.asStateFlow()

    val tema: StateFlow<String> = preferencias.observarTema()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    val corDinamica: StateFlow<Boolean> = preferencias.observarCorDinamica()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private var pedidoAutomaticoFeito = false

    init {
        // Processo restaurado direto nesta tela: ninguém mais chamaria iniciar().
        viewModelScope.launch { controle.iniciar() }
    }

    /** Chamar com a Activity retomada e o estado `BLOQUEADO`: abre a janela sozinha só uma vez. */
    fun aoFicarPronta(abrirJanela: () -> Unit) {
        if (pedidoAutomaticoFeito) return
        pedidoAutomaticoFeito = true
        pedirConfirmacao(abrirJanela)
    }

    /**
     * O botão da tela passa por aqui e não olha se já há pedido em andamento: se o retorno se perder,
     * é ele que tira a pessoa dali (com a janela aberta o Android ignora o segundo pedido).
     */
    fun pedirConfirmacao(abrirJanela: () -> Unit) {
        if (estado.value != EstadoBloqueio.BLOQUEADO) return
        if (controle.liberarSeSemBloqueioDeTela()) return
        abrirJanela()
    }

    fun aoTerminar(resultado: ResultadoAutenticacao) {
        if (resultado == ResultadoAutenticacao.CONFIRMADO) {
            controle.confirmarDesbloqueio()
        } else {
            _erro.value = true
        }
    }
}
