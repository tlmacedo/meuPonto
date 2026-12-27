package br.com.tlmacedo.meuponto.presentation.bloqueio

import br.com.tlmacedo.meuponto.di.EscopoBloqueio
import br.com.tlmacedo.meuponto.domain.model.privacidade.ConfiguracaoBloqueio
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.privacidade.PoliticaDeBloqueio
import br.com.tlmacedo.meuponto.domain.util.RelogioMonotonico
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

/**
 * Guarda, uma vez por processo, se o app está aberto ou bloqueado (C-100).
 *
 * Só [confirmarDesbloqueio] leva de `BLOQUEADO` a `ABERTO`. Os métodos de ciclo de vida não
 * suspendem: decidem com a configuração em memória, para o estado já valer antes de algo ser
 * desenhado. Devem ser chamados na thread principal.
 */
@Singleton
class ControleDeBloqueio @Inject constructor(
    private val preferencias: PreferenciasRepository,
    private val autenticador: AutenticadorDoAparelho,
    private val relogio: RelogioMonotonico,
    @EscopoBloqueio private val escopo: CoroutineScope,
) {
    private val _estado = MutableStateFlow(EstadoBloqueio.CARREGANDO)
    val estado: StateFlow<EstadoBloqueio> = _estado.asStateFlow()

    private val inicio = Mutex()

    @Volatile
    private var configuracao = ConfiguracaoBloqueio()

    /** Instante em que o app saiu da tela estando aberto; nulo = nenhuma saída a avaliar. */
    private var saiuEm: Long? = null
    private var saidaEsperandoResultado = false

    /** Decide a abertura do processo. Chamadas repetidas não mudam o estado. */
    suspend fun iniciar() = inicio.withLock {
        if (_estado.value != EstadoBloqueio.CARREGANDO) return@withLock

        var lida = configuracoes().first()
        if (lida.biometria && !autenticador.temCredencial()) {
            desligarPorFaltaDeCredencial()
            lida = lida.copy(biometria = false, automatico = false)
        }
        configuracao = lida
        // Daqui em diante acompanha a tela de Privacidade. Mudar a configuração nunca muda o estado.
        escopo.launch { configuracoes().collect { configuracao = it } }
        _estado.value = if (PoliticaDeBloqueio.bloquearAoAbrirProcesso(lida)) {
            EstadoBloqueio.BLOQUEADO
        } else {
            EstadoBloqueio.ABERTO
        }
    }

    /** Chamar só depois de a credencial do aparelho ter sido confirmada. */
    fun confirmarDesbloqueio() {
        if (_estado.value != EstadoBloqueio.BLOQUEADO) return
        // A saída anterior à confirmação já foi resolvida por ela.
        saiuEm = null
        _estado.value = EstadoBloqueio.ABERTO
    }

    fun aoIrParaSegundoPlano() {
        // Sair pela tela de bloqueio não renova o tempo.
        if (_estado.value == EstadoBloqueio.ABERTO) saiuEm = relogio.agora()
    }

    fun aoVoltarAoPrimeiroPlano() {
        val esperandoResultado = saidaEsperandoResultado
        saidaEsperandoResultado = false
        // Sem saída registrada não há o que avaliar (ex.: confirmação entregue antes do ON_START).
        val saida = saiuEm ?: return
        saiuEm = null
        if (PoliticaDeBloqueio.bloquearAoVoltar(configuracao, saida, relogio.agora(), esperandoResultado)) {
            _estado.value = EstadoBloqueio.BLOQUEADO
        }
    }

    /** O app vai abrir outra tela para buscar um resultado; vale só para a próxima volta. */
    fun marcarSaidaEsperandoResultado() {
        saidaEsperandoResultado = true
    }

    /** Sem bloqueio de tela não há como confirmar: abrir é melhor que trancar o dono fora. */
    private suspend fun desligarPorFaltaDeCredencial() {
        try {
            // Aviso primeiro: se o processo morrer no meio, a próxima abertura refaz os dois.
            preferencias.definirAvisoBloqueioDesligadoPendente(true)
            preferencias.definirBloqueioPorBiometria(false)
        } catch (erro: IOException) {
            Timber.e(erro, "evento=bloqueio_desligamento_nao_gravado")
        }
    }

    /** Falha de leitura mantém o app fechado (`CARREGANDO`) e tenta de novo, com espera crescente. */
    private fun configuracoes() = preferencias.observarConfiguracaoBloqueio()
        .retryWhen { erro, tentativa ->
            if (erro !is IOException) return@retryWhen false
            Timber.e(erro, "evento=bloqueio_leitura_falhou tentativa=%d", tentativa)
            delay(minOf(ESPERA_INICIAL_MS shl tentativa.coerceAtMost(5).toInt(), ESPERA_MAXIMA_MS))
            true
        }

    private companion object {
        const val ESPERA_INICIAL_MS = 500L
        const val ESPERA_MAXIMA_MS = 10_000L
    }
}
