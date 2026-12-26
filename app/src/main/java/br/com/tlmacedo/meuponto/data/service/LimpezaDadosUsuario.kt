package br.com.tlmacedo.meuponto.data.service

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.WorkManager
import androidx.work.await
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.data.local.datastore.PreferencesDataStore
import br.com.tlmacedo.meuponto.data.local.preferences.ChamadoSyncPreferences
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.wear.WearSyncService
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidget
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetDetalhado
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetFeriasCountdown
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetRegistroPonto
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetRegistros
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoDia
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetSaldoTotal
import br.com.tlmacedo.meuponto.presentation.widget.MeuPontoWidgetTrabDia
import br.com.tlmacedo.meuponto.presentation.widget.WidgetConfigDefaults
import br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateScheduler
import br.com.tlmacedo.meuponto.util.security.SecureTokenStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remove, na exclusão de conta, tudo do usuário que vive fora do banco.
 *
 * Cada passo é isolado: uma falha é registrada no log e não impede os demais. Só as essenciais
 * (tarefas, preferências, credenciais e pastas do usuário) são devolvidas pelo nome; as de melhor
 * esforço (alarmes, geofence, notificações, cache, widgets e relógio) ficam apenas no log.
 * Backups (nuvem, pasta pública e pasta do app) são preservados de propósito.
 */
@Singleton
@Suppress("DEPRECATION") // o DataStore legado ainda precisa ser apagado
class LimpezaDadosUsuario @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val preferenciasGlobais: PreferenciasGlobaisDataStore,
    private val preferenciasLegadas: PreferencesDataStore,
    private val notificacaoDiaRepository: NotificacaoDiaRepository,
    private val secureTokenStorage: SecureTokenStorage,
    private val chamadoSyncPreferences: ChamadoSyncPreferences,
    private val lembreteAlarmScheduler: LembreteAlarmScheduler,
    private val geofenceManager: GeofenceManager,
    private val wearSyncService: WearSyncService
) {

    /**
     * Cancela o que está agendado ou exibido. Devolve falha só quando as tarefas não puderam ser
     * canceladas; nesse caso nada mais é cancelado, e a exclusão deve parar antes do banco.
     */
    suspend fun cancelarAgendamentos(): List<String> {
        val falhas = mutableListOf<String>()
        passo("agendamento.tarefas", falhas) {
            comLimite { WorkManager.getInstance(context).cancelAllWork().await() }
        }
        if (falhas.isNotEmpty()) return falhas

        // Descarta o histórico, que guarda os dados de entrada das tarefas.
        passo("agendamento.historico") {
            comLimite { WorkManager.getInstance(context).pruneWork().await() }
        }
        passo("agendamento.alarmes") { lembreteAlarmScheduler.cancelarTodos() }
        passo("agendamento.geofence") { comLimite { geofenceManager.pararMonitoramento().await() } }
        passo("agendamento.notificacoes") { NotificationManagerCompat.from(context).cancelAll() }
        return falhas
    }

    /** Apaga preferências, tokens, arquivos, widgets e relógio. Devolve as falhas essenciais. */
    suspend fun apagarDados(): List<String> {
        val falhas = mutableListOf<String>()

        passo("preferencias.app", falhas) { preferenciasRepository.limparTudo() }
        passo("preferencias.globais", falhas) { preferenciasGlobais.limparTudo() }
        passo("preferencias.legadas", falhas) { preferenciasLegadas.limparTudo() }
        passo("preferencias.notificacoes_dia", falhas) { notificacaoDiaRepository.limparTudo() }
        passo("preferencias.widgets", falhas) { WidgetConfigDefaults.limpar(context) }
        passo("credenciais.tokens", falhas) { secureTokenStorage.clearAll() }
        passo("credenciais.chamados", falhas) { chamadoSyncPreferences.resetarEstadoSync() }
        passo("permissoes.pastas", falhas) { liberarPermissoesDePastas() }

        PASTAS_DO_USUARIO.forEach { nome ->
            passo("pasta:$nome", falhas) { apagar(File(context.filesDir, nome)) }
        }
        // Fotos temporárias, cópias de compartilhamento, pacotes e restaurações.
        passo("cache") {
            val arquivos = context.cacheDir.listFiles()
                ?: throw FileSystemException(context.cacheDir, reason = "não foi possível listar")
            arquivos.forEach { arquivo -> passo("cache:${arquivo.name}") { apagar(arquivo) } }
        }

        passo("tela.widgets") { limparWidgets() }
        passo("tela.relogio") { limparRelogio() }
        return falhas
    }

    /** [falhas] nulo marca o passo como de melhor esforço. */
    private suspend fun passo(
        nome: String,
        falhas: MutableList<String>? = null,
        bloco: suspend () -> Unit
    ) {
        try {
            bloco()
        } catch (e: Exception) {
            // Só o cancelamento de quem chamou interrompe; o resto é falha deste passo.
            currentCoroutineContext().ensureActive()
            Timber.e(e, "Exclusão de conta: falha em %s", nome)
            falhas?.add(nome)
        }
    }

    // Uma resposta que nunca chega não pode prender a exclusão, que não é cancelável.
    private suspend fun comLimite(bloco: suspend () -> Unit) {
        withTimeoutOrNull(LIMITE_ESPERA_MS) { bloco() }
            ?: throw IOException("Tempo esgotado")
    }

    // deleteRecursively() não lança exceção: sem checar o retorno, a falha passaria em silêncio.
    private fun apagar(arquivo: File) {
        if (!arquivo.deleteRecursively()) throw FileSystemException(arquivo)
    }

    private fun liberarPermissoesDePastas() {
        val resolver = context.contentResolver
        resolver.persistedUriPermissions.forEach { permissao ->
            var flags = 0
            if (permissao.isReadPermission) flags = flags or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            if (permissao.isWritePermission) flags = flags or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            resolver.releasePersistableUriPermission(permissao.uri, flags)
        }
    }

    private suspend fun limparWidgets() {
        val widgets = listOf(
            MeuPontoWidget(),
            MeuPontoWidgetDetalhado(),
            MeuPontoWidgetSaldoTotal(),
            MeuPontoWidgetSaldoDia(),
            MeuPontoWidgetTrabDia(),
            MeuPontoWidgetFeriasCountdown(),
            MeuPontoWidgetRegistros(),
            MeuPontoWidgetRegistroPonto()
        )
        val manager = GlanceAppWidgetManager(context)
        widgets.forEach { widget ->
            manager.getGlanceIds(widget.javaClass).forEach { id ->
                // Zera tudo: o placeholder "sem emprego" não cobre as chaves de férias.
                updateAppWidgetState(context, id) { it.clear() }
                widget.update(context, id)
            }
        }
        WidgetUpdateScheduler.scheduleNow(context)
    }

    // O último status fica guardado no relógio; sem emprego, o envio normal não o substitui.
    private suspend fun limparRelogio() {
        wearSyncService.syncPontoStatus(
            data = "--/--",
            trabalhado = "--:--",
            saldoDia = "--:--",
            saldoAtual = "--:--",
            ultimoPonto = null,
            ultimoTipo = null,
            emExpediente = false,
            precisaAbrirApp = true
        )
    }

    private companion object {
        const val LIMITE_ESPERA_MS = 10_000L
        val PASTAS_DO_USUARIO = listOf("comprovantes", ".trash", "logos", "chamados", "logs")
    }
}
