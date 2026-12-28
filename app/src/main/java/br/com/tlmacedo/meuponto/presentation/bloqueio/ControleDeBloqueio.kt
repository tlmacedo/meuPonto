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
 * Só [confirmarDesbloqueio] leva de `BLOQUEADO` a `ABERTO`, salvo o aparelho ficar sem bloqueio de tela. Os métodos de ciclo de vida não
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

    /** A saída registrada em [saiuEm] foi para buscar um resultado (câmera, seletor, login da nuvem). */
    private var saiuEsperandoResultado = false

    /** Instante da marca de [marcarSaidaEsperandoResultado]; só vale para uma saída logo em seguida. */
    private var marcadaEm: Long? = null

    /** Última volta liberada só pela tolerância; vale por [JANELA_DO_AVISO_ATRASADO_MS] (C-112). */
    private var voltaTolerada: VoltaTolerada? = null

    /** Decide a abertura do processo. Chamadas repetidas não mudam o estado. */
    suspend fun iniciar() = inicio.withLock {
        if (_estado.value != EstadoBloqueio.CARREGANDO) return@withLock

        var lida = configuracoes().first()
        if (lida.biometria && autenticador.semBloqueioDeTela()) {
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
        // Antes das saídas antecipadas: serve para conferir no aparelho o que para o app.
        registrarCiclo("segundo_plano")
        // Sair pela tela de bloqueio não renova o tempo.
        val agora = relogio.agora()
        val marca = marcadaEm
        marcadaEm = null
        // Saída nova: um aviso de tela apagada daqui em diante é dela, não da volta anterior.
        voltaTolerada = null
        if (_estado.value != EstadoBloqueio.ABERTO) return
        saiuEm = agora
        // Marca velha (a tela aberta não tirou o app da frente) não vale para uma saída posterior.
        saiuEsperandoResultado = marca != null && agora - marca in 0..VALIDADE_DA_MARCA_MS
    }

    fun aoVoltarAoPrimeiroPlano() {
        decidirAVolta()
        registrarCiclo("primeiro_plano")
    }

    private fun registrarCiclo(fase: String) {
        Timber.d("evento=bloqueio_ciclo fase=%s estado=%s", fase, _estado.value)
    }

    private fun decidirAVolta() {
        val esperandoResultado = saiuEsperandoResultado
        saiuEsperandoResultado = false
        // Volta nova: o registro da anterior não pode sobrar por nenhuma das saídas antecipadas abaixo.
        voltaTolerada = null
        if (liberarSeSemBloqueioDeTela()) return
        // Sem saída registrada não há o que avaliar (ex.: confirmação entregue antes do ON_START).
        val saida = saiuEm ?: return
        saiuEm = null
        val agora = relogio.agora()
        if (PoliticaDeBloqueio.bloquearAoVoltar(configuracao, saida, agora, esperandoResultado)) {
            _estado.value = EstadoBloqueio.BLOQUEADO
        } else if (esperandoResultado) {
            // Guardada para o aviso de tela apagada que chegar atrasado (ver [aoApagarATela]).
            voltaTolerada = VoltaTolerada(saiuEm = saida, voltouEm = agora)
        }
    }

    /**
     * O bloqueio de tela foi removido com o app vivo: não há como confirmar. Abre, desliga e avisa.
     * Não decide nada enquanto a preferência não foi lida.
     *
     * @return true se liberou
     */
    fun liberarSeSemBloqueioDeTela(): Boolean {
        if (_estado.value == EstadoBloqueio.CARREGANDO) return false
        if (!configuracao.biometria || !autenticador.semBloqueioDeTela()) return false
        saiuEm = null
        escopo.launch { desligarPorFaltaDeCredencial() }
        if (_estado.value == EstadoBloqueio.BLOQUEADO) _estado.value = EstadoBloqueio.ABERTO
        return true
    }

    /**
     * O app vai abrir outra tela para buscar um resultado. Vale só se a saída vier em até
     * [VALIDADE_DA_MARCA_MS] e só para a volta dessa saída.
     */
    fun marcarSaidaEsperandoResultado() {
        marcadaEm = relogio.agora()
    }

    /** O resultado chegou sem o app ter saído da frente: a marca deixa de valer. */
    fun cancelarMarcaDeSaida() {
        marcadaEm = null
    }

    /**
     * A tela do aparelho apagou (C-112). Quem largou o celular com a câmera ou o seletor aberto não
     * está mais "buscando um resultado": a tolerância dessa saída cai e a volta segue o tempo de
     * "Bloquear depois de". A marca ainda não consumida cai junto, porque a tela pode apagar antes de
     * o processo avisar que parou. Com o app fora só tira a dispensa; o único bloqueio feito aqui é o
     * da volta que acabou de ser tolerada ([reavaliarVoltaTolerada]).
     */
    fun aoApagarATela() {
        Timber.d(
            "evento=bloqueio_ciclo fase=tela_apagada estado=%s tolerancia=%s",
            _estado.value, saiuEsperandoResultado || marcadaEm != null,
        )
        marcadaEm = null
        saiuEsperandoResultado = false
        reavaliarVoltaTolerada()
    }

    /**
     * O Android pode segurar o aviso de tela apagada enquanto o app está parado e entregá-lo só na
     * volta, depois de a tolerância já ter sido aplicada. Aviso que chega logo após uma volta tolerada
     * é tratado como dessa ausência: a volta é reavaliada sem a tolerância. Fora dessa janela curta a
     * tela apagou com o app na frente, e o `ON_STOP` cuida do caso.
     */
    private fun reavaliarVoltaTolerada() {
        val volta = voltaTolerada ?: return
        voltaTolerada = null
        if (_estado.value != EstadoBloqueio.ABERTO) return
        if (relogio.agora() - volta.voltouEm !in 0..JANELA_DO_AVISO_ATRASADO_MS) return
        // Sem bloqueio de tela não há como confirmar: nunca bloquear por aqui (mesma regra da volta).
        if (liberarSeSemBloqueioDeTela()) return
        if (PoliticaDeBloqueio.bloquearAoVoltar(configuracao, volta.saiuEm, volta.voltouEm, false)) {
            Timber.d("evento=bloqueio_ciclo fase=tela_apagada_atrasada estado=BLOQUEADO")
            _estado.value = EstadoBloqueio.BLOQUEADO
        }
    }

    private data class VoltaTolerada(val saiuEm: Long, val voltouEm: Long)

    /**
     * Sem bloqueio de tela não há como confirmar: abrir é melhor que trancar o dono fora. Só é
     * chamado com a ausência confirmada pelo Android ([AutenticadorDoAparelho.semBloqueioDeTela]).
     */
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
        const val VALIDADE_DA_MARCA_MS = 10_000L

        /** Até quando, depois de uma volta tolerada, um aviso de tela apagada é dessa ausência. */
        const val JANELA_DO_AVISO_ATRASADO_MS = 2_000L
    }
}
