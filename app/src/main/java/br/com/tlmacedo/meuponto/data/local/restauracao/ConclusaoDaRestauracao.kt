package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.work.await
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.data.service.MarcadorExclusaoConta
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.MigracaoManager
import br.com.tlmacedo.meuponto.worker.ChamadoSyncScheduler
import br.com.tlmacedo.meuponto.worker.CloudImageSyncScheduler
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** O diálogo que a primeira tela mostra. [concluindo]: a pessoa já tocou em "Entendi" e os passos ainda não acabaram (P35). */
data class AvisoDaRestauracao(val concluida: Boolean, val concluindo: Boolean = false)

/**
 * O que roda depois de o portão abrir (C-122, spec §7.6): apaga o estado anterior, termina o que a restauração deixou para
 * depois, enfileira o trabalho e decide o aviso da primeira tela. Tudo pode repetir sem outro efeito; o que não der certo
 * deixa a pasta no disco, e a próxima partida tenta de novo.
 */
@Singleton
class ConclusaoDaRestauracao internal constructor(
    private val context: Context,
    private val migracaoManager: MigracaoManager,
    private val preferencias: PreferenciasRepository,
    private val preferenciasGlobais: PreferenciasGlobaisDataStore,
    private val chamados: ChamadoSyncScheduler,
    private val fotos: CloudImageSyncScheduler,
    private val marcadorExclusao: MarcadorExclusaoConta,
    private val disco: OperacoesDisco
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        migracaoManager: MigracaoManager,
        preferencias: PreferenciasRepository,
        preferenciasGlobais: PreferenciasGlobaisDataStore,
        chamados: ChamadoSyncScheduler,
        fotos: CloudImageSyncScheduler,
        marcadorExclusao: MarcadorExclusaoConta
    ) : this(context, migracaoManager, preferencias, preferenciasGlobais, chamados, fotos, marcadorExclusao, DiscoDoSistema())

    private val _aviso = MutableStateFlow<AvisoDaRestauracao?>(null)
    val aviso: StateFlow<AvisoDaRestauracao?> = _aviso.asStateFlow()

    private val pastas by lazy { PastasRestauracao.de(context) }

    /** O que esta partida ainda faz. `true`: a pasta do estado já pode sair. */
    private class Passos(val escopo: CoroutineScope, val estado: EstadoRestauracao, val podeLimpar: Deferred<Boolean>)

    @Volatile
    private var passos: Passos? = null

    /** A única bifurcação pelo que a partida encontrou (tabela da spec §7.6). Chamada uma vez, com o portão aberto. */
    fun iniciar(escopo: CoroutineScope) {
        when (PortaoDaPartida.resultado) {
            ResultadoDaPartida.Aplicada -> {
                // As migrações vão dentro, depois das ações: o banco restaurado pode nunca ter passado por elas.
                passos = Passos(escopo, EstadoRestauracao.APLICADO, escopo.async { concluirAplicada() })
                _aviso.value = AvisoDaRestauracao(concluida = true)
            }
            ResultadoDaPartida.NaoConcluida -> {
                // A lista do pacote não é lida: ela pode estar completa, e as ações dela não são deste banco.
                escopo.launch { migrar() }
                passos = Passos(escopo, EstadoRestauracao.PREPARANDO, escopo.async { enfileirar() })
                _aviso.value = AvisoDaRestauracao(concluida = false)
            }
            else -> {
                escopo.launch { migrar() }
                // Vazia: a limpeza anterior parou entre apagar o estado e a pasta de trabalho, ou o preparo falhou.
                if (!comprovadamenteAusente(pastas.trabalho)) {
                    escopo.launch { if (enfileirar()) removerSeVazia(pastas.trabalho) }
                }
            }
        }
    }

    /**
     * A pessoa viu o aviso. Ele fica em "Concluindo…" até os passos acabarem e fecha mesmo que algum falhe: a pasta fica,
     * e a próxima partida repete. Roda no escopo da aplicação, para girar a tela não o cortar.
     */
    fun entendi() {
        val atual = _aviso.value ?: return
        val passos = passos ?: return
        if (atual.concluindo || !_aviso.compareAndSet(atual, atual.copy(concluindo = true))) return
        passos.escopo.launch {
            try {
                // Só a pasta do estado encontrado.
                if (passos.podeLimpar.await() && disco.apagarTudo(pastas.de(passos.estado))) removerSeVazia(pastas.trabalho)
            } catch (e: Throwable) {
                Timber.e(e, textoTecnico("Restauração local: limpeza não concluída"))
            } finally {
                // O diálogo não se dispensa: aconteça o que acontecer, ele fecha.
                _aviso.value = null
            }
        }
    }

    /** Passos 1 a 4, nesta ordem e numa corrotina só. Um que falha não impede os seguintes, só a limpeza. */
    private suspend fun concluirAplicada(): Boolean {
        val semAntigo = tentar(textoTecnico("apagar o estado anterior")) { apagarAntigo() }
        val acoesFeitas = tentar(textoTecnico("ações da restauração")) { executarAcoes() }
        migrar()
        val enfileirado = enfileirar()
        return semAntigo && acoesFeitas && enfileirado
    }

    /**
     * Só depois de o nome `aplicado/` estar no disco: se ele voltasse no tempo numa queda de energia, `antigo/` seria o
     * único estado inteiro. Recusada a sincronização, fica para a próxima partida.
     */
    private fun apagarAntigo() {
        disco.sincronizarPasta(pastas.trabalho)
        val sobrou = listOf(pastas.antigo(EstadoRestauracao.APLICADO), pastas.novo(EstadoRestauracao.APLICADO))
            .filterNot(disco::apagarTudo)
        if (sobrou.isNotEmpty()) throw IOException(textoTecnico("não saiu: ${sobrou.joinToString { it.name }}"))
    }

    /** A lista só some com todas as ações feitas. Sem ela, nada é refeito (S20). */
    private suspend fun executarAcoes() {
        val arquivo = pastas.lista(EstadoRestauracao.APLICADO)
        if (!existe(arquivo)) return
        val lista = when (val leitura = lerListaDoPacote(arquivo)) {
            is LeituraDaLista.Lida -> leitura.lista
            is LeituraDaLista.Ilegivel -> throw IOException(leitura.motivo)
        }
        // Todas são tentadas antes de olhar o resultado: uma que falha não segura as outras.
        val feitas = lista.aoConcluir.map { acao -> tentar(acao.nome) { executar(acao) } }
        if (false in feitas) throw IOException(textoTecnico("há ação pendente"))
        if (!disco.apagarTudo(arquivo)) throw IOException(textoTecnico("a lista não saiu"))
    }

    private suspend fun executar(acao: AcaoAoConcluir) = when (acao) {
        AcaoAoConcluir.ONBOARDING_CONCLUIDO -> preferencias.marcarOnboardingConcluido()
        AcaoAoConcluir.LIMPAR_REFERENCIAS -> preferenciasGlobais.limparReferenciasBackup()
        AcaoAoConcluir.REFAZER_RECALCULOS -> migracaoManager.desmarcarRecalculos()
    }

    private suspend fun migrar() {
        tentar(textoTecnico("migrações pendentes")) { migracaoManager.executarMigracoesPendentes() }
    }

    /**
     * Passo 4: widgets com os dados de agora e as duas filas avulsas, que a partida parada pode ter deixado sem trabalho
     * no sistema (P18). Cada pedido é isolado, e só conta o que o WorkManager confirmou ter gravado.
     */
    private suspend fun enfileirar(): Boolean {
        val widgets = tentar(textoTecnico("widgets")) { WidgetUpdateScheduler.scheduleNow(context).await() }
        // A exclusão de conta pendente cancela as filas: trocá-las as traria de volta.
        if (marcadorExclusao.existe()) return widgets
        val envioDeChamados = tentar(textoTecnico("fila de chamados")) { chamados.trocarSyncImediato()?.await() }
        val envioDeFotos = tentar(textoTecnico("fila de fotos")) { fotos.trocarFilaSeHaBackup()?.await() }
        return widgets && envioDeChamados && envioDeFotos
    }

    /** Nada daqui pode derrubar o app nem segurar o passo seguinte: a falha vai para o log e a pasta fica. */
    private suspend fun tentar(passo: String, bloco: suspend () -> Unit): Boolean = try {
        bloco()
        true
    } catch (e: Exception) {
        // Um cancelamento que veio de dentro do passo é falha dele; só o do próprio escopo interrompe.
        currentCoroutineContext().ensureActive()
        Timber.e(e, textoTecnico("Restauração local, depois de aplicar: %s não concluído"), passo)
        false
    }
}
