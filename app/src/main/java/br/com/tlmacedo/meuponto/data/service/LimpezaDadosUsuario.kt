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
import br.com.tlmacedo.meuponto.data.local.restauracao.PastasRestauracao
import br.com.tlmacedo.meuponto.data.service.wear.WearSyncConstants
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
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
 * Cada passo é isolado: uma falha é registrada no log e não impede os demais. O limite de tempo só
 * vale para as esperas que suspendem (WorkManager, DataStore, Play Services, widgets). Código
 * bloqueante (apagar arquivos, alarmes, abrir as preferências cifradas) não é interrompido por ele.
 * Só as essenciais (tarefas, geofence, preferências, credenciais, pastas do usuário e cache) são
 * devolvidas pelo nome; as de melhor esforço (alarmes, notificações, widgets e relógio) ficam apenas
 * no log.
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
    private val wearSyncService: WearSyncService,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository
) {

    /**
     * Cancela o que está agendado ou exibido. Se [PASSO_TAREFAS] vier no retorno, as tarefas não
     * puderam ser canceladas: nada mais é cancelado, e a exclusão deve parar antes do banco.
     * As demais falhas devolvidas não interrompem a exclusão.
     */
    suspend fun cancelarAgendamentos(): List<String> {
        val falhas = mutableListOf<String>()
        passo(PASSO_TAREFAS, falhas) {
            WorkManager.getInstance(context).cancelAllWork().await()
        }
        if (falhas.isNotEmpty()) return falhas

        // Descarta o histórico, que guarda os dados de entrada das tarefas.
        passo("agendamento.historico") { WorkManager.getInstance(context).pruneWork().await() }
        passo("agendamento.alarmes") { lembreteAlarmScheduler.cancelarTodos() }
        passo("agendamento.geofence", falhas) { geofenceManager.pararMonitoramento().await() }
        passo("agendamento.notificacoes") { NotificationManagerCompat.from(context).cancelAll() }
        return falhas
    }

    /**
     * Registra de novo o geofence quando a exclusão é abortada depois de removê-lo. O identificador
     * é único, então vale o último local configurado. Os lembretes voltam pelo agendador.
     */
    suspend fun reporGeofence() {
        passo("reposicao.geofence") {
            configuracaoEmpregoRepository.listarTodas()
                .filter { it.localizacaoAutomatica }
                .forEach { config ->
                    val latitude = config.latitude ?: return@forEach
                    val longitude = config.longitude ?: return@forEach
                    geofenceManager.monitorarTrabalho(latitude, longitude, config.raioGeofencing.toFloat())
                }
        }
    }

    /** Apaga preferências, tokens, arquivos, widgets e relógio. Devolve as falhas essenciais. */
    suspend fun apagarDados(): List<String> {
        val falhas = mutableListOf<String>()

        passo("preferencias.app", falhas) { preferenciasRepository.limparTudo() }
        passo("preferencias.globais", falhas) { preferenciasGlobais.limparTudo() }
        passo("preferencias.legadas", falhas) { preferenciasLegadas.limparTudo() }
        passo("preferencias.notificacoes_dia", falhas) { notificacaoDiaRepository.limparTudo() }
        passo("preferencias.widgets", falhas) { WidgetConfigDefaults.limpar(context) }
        passo("credenciais.tokens", falhas) { secureTokenStorage.limparParaExclusaoConta() }
        passo("credenciais.chamados", falhas) { chamadoSyncPreferences.limparParaExclusaoConta() }
        passo("permissoes.pastas", falhas) { liberarPermissoesDePastas() }

        PASTAS_DO_USUARIO.forEach { nome ->
            passo("pasta:$nome", falhas) { apagar(File(context.filesDir, nome)) }
        }
        // Um backup em preparo ou o estado antigo de uma restauração seriam cópias dos dados (C-122). Só esta pasta: ao lado
        // dela, em `no_backup/`, está o marcador da própria exclusão.
        passo("pasta:${PastasRestauracao.NOME_TRABALHO}", falhas) {
            apagar(File(context.noBackupFilesDir, PastasRestauracao.NOME_TRABALHO))
        }
        // Fotos da câmera, cópias de comprovantes, CSV e zips do banco.
        passo("cache", falhas) {
            val arquivos = context.cacheDir.listFiles()
                ?: throw FileSystemException(context.cacheDir, reason = "cache_nao_listavel")
            arquivos.forEach { arquivo -> passo("cache:${arquivo.name}", falhas) { apagar(arquivo) } }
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
            // Uma resposta que nunca chega não pode prender a exclusão, que não é cancelável.
            // Só alcança pontos de suspensão: chamada bloqueante roda até terminar.
            withTimeoutOrNull(LIMITE_ESPERA_MS) { bloco() } ?: throw IOException("tempo_esgotado")
        } catch (e: Exception) {
            // Só o cancelamento de quem chamou interrompe; o resto é falha deste passo.
            currentCoroutineContext().ensureActive()
            Timber.e(e, "Exclusão de conta: falha em %s", nome)
            falhas?.add(nome)
        }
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
            trabalhado = WearSyncConstants.VALOR_SEM_DADO,
            saldoDia = WearSyncConstants.VALOR_SEM_DADO,
            saldoAtual = WearSyncConstants.VALOR_SEM_DADO,
            ultimoPonto = null,
            ultimoTipo = null,
            emExpediente = false,
            precisaAbrirApp = true
        )
    }

    companion object {
        const val PASSO_TAREFAS = "agendamento.tarefas"
        private const val LIMITE_ESPERA_MS = 10_000L
        private val PASTAS_DO_USUARIO = listOf("comprovantes", ".trash", "logos", "chamados", "logs")
    }
}
