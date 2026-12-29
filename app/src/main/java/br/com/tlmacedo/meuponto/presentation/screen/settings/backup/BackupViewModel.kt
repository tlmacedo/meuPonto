package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.util.RestauracaoNuvemException
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.presentation.util.reiniciarAplicativoAposRestauracao
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.analytics.AnalyticsHelper
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.model.PreferenciasGlobais.BackupPeriodo
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.LOG_TAG_BACKUP_NUVEM
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.backup.BackupNuvemCoordinator
import br.com.tlmacedo.meuponto.domain.usecase.backup.RestaurarBackupComIntegridadeUseCase
import br.com.tlmacedo.meuponto.domain.usecase.backup.SincronizarBackupNuvemUseCase
import br.com.tlmacedo.meuponto.domain.usecase.backup.TestarIntegridadeBackupUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.preferencias.SalvarPreferenciasGlobaisUseCase
import br.com.tlmacedo.meuponto.util.formatarTamanho
import br.com.tlmacedo.meuponto.util.oauth.DropboxInvalidGrantException
import br.com.tlmacedo.meuponto.util.oauth.DropboxOAuthHelper
import br.com.tlmacedo.meuponto.util.oauth.GoogleDriveInvalidGrantException
import br.com.tlmacedo.meuponto.util.oauth.GoogleDriveOAuthHelper
import br.com.tlmacedo.meuponto.util.oauth.OneDriveOAuthHelper
import br.com.tlmacedo.meuponto.util.oauth.PkceHelper
import br.com.tlmacedo.meuponto.worker.BackupScheduler
import br.com.tlmacedo.meuponto.worker.DropboxBackupWorker
import br.com.tlmacedo.meuponto.worker.GoogleDriveBackupWorker
import br.com.tlmacedo.meuponto.worker.OAuthTokenExchangeWorker
import br.com.tlmacedo.meuponto.worker.OneDriveBackupWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

private const val VERIFICACAO_CONEXAO_TIMEOUT_MS = 15_000L
private const val LOGIN_NUVEM_TIMEOUT_MS = 30_000L

data class BackupUiState(
    val isLoading: Boolean = true,
    val isProcessando: Boolean = false,
    val operacaoAtual: String? = null,
    val totalEmpregos: Int = 0,
    val totalPontos: Int = 0,
    val totalFeriados: Int = 0,
    val tamanhoEstimado: String = "...",
    val tamanhoBanco: String = "0B",
    val tamanhoImagens: String = "0B",
    // Agendamento global (local + nuvem)
    val backupAutomaticoLocalAtivo: Boolean = false,
    val backupPeriodo: BackupPeriodo = BackupPeriodo.DIARIO,
    val backupHora: Int = 23,
    val backupMinuto: Int = 0,
    // Google Drive
    val backupNuvemAtivo: Boolean = false,
    val backupApenasWifi: Boolean = true,
    val ultimoBackupLocal: Long? = null,
    val ultimoBackupNuvem: Long? = null,
    val contaGoogle: String? = null,
    val isGoogleAutenticado: Boolean = false,
    val verificandoGoogle: Boolean = true,
    val backupsLocais: List<LocalBackupFile> = emptyList(),
    /** True quando o usuário já concedeu acesso à pasta pública de backups (ex.: Download/MeuPonto). */
    val pastaPublicaConfigurada: Boolean = false,
    val backupsNuvem: List<CloudFile> = emptyList(),
    // Dropbox
    val isDropboxAutenticado: Boolean = false,
    val verificandoDropbox: Boolean = true,
    val contaDropbox: String? = null,
    val backupsDropbox: List<CloudFile> = emptyList(),
    val ultimoBackupDropbox: Long? = null,
    val backupDropboxAtivo: Boolean = false,
    // OneDrive
    val isOneDriveAutenticado: Boolean = false,
    val verificandoOneDrive: Boolean = true,
    val contaOneDrive: String? = null,
    val backupsOneDrive: List<CloudFile> = emptyList(),
    val ultimoBackupOneDrive: Long? = null,
    val backupOneDriveAtivo: Boolean = false,
    // Resumo global
    val ultimoBackupQualquerNuvem: Long? = null,
    val ultimoBackupProvedor: String? = null,
    val mesesParaLimpeza: Int = 24,
    val totalImagens: Int = 0,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null
)

sealed interface BackupAction {
    data class ExportarBackup(val outputStream: OutputStream) : BackupAction
    data class ImportarBackup(val inputStream: InputStream) : BackupAction
    data object LimparDadosAntigos : BackupAction
    data object Recarregar : BackupAction
    // Google Drive
    data object BackupNuvemAgora : BackupAction
    data class ToggleBackupApenasWifi(val apenasWifi: Boolean) : BackupAction
    data class ToggleBackupNuvem(val ativo: Boolean) : BackupAction
    data class ToggleBackupAutomaticoLocal(val ativo: Boolean) : BackupAction
    data class AlterarAgendamentoBackup(
        val periodo: BackupPeriodo,
        val hora: Int,
        val minuto: Int
    ) : BackupAction
    data object AutenticarGoogle : BackupAction
    data object DeslogarGoogle : BackupAction
    data class RestaurarBackupNuvem(val fileId: String) : BackupAction
    data class RestaurarBackupLocal(val nomeArquivo: String) : BackupAction
    data class DefinirPastaPublica(val uri: android.net.Uri) : BackupAction
    data class TestarIntegridadeLocal(val nomeArquivo: String) : BackupAction
    data class ExcluirBackupLocal(val nomeArquivo: String) : BackupAction
    data object ExcluirTodosBackupsLocais : BackupAction
    data class ExcluirBackupNuvem(val fileId: String) : BackupAction
    data object ExcluirTodosBackupsNuvem : BackupAction
    data class AlterarMesesLimpeza(val meses: Int) : BackupAction
    // Dropbox
    data object AutenticarDropbox : BackupAction
    data object DeslogarDropbox : BackupAction
    data object BackupDropboxAgora : BackupAction
    data class ToggleBackupDropbox(val ativo: Boolean) : BackupAction
    data class RestaurarBackupDropbox(val fileId: String) : BackupAction
    data class ExcluirBackupDropbox(val fileId: String) : BackupAction
    data object ExcluirTodosBackupsDropbox : BackupAction
    // OneDrive
    data object AutenticarOneDrive : BackupAction
    data object DeslogarOneDrive : BackupAction
    data object BackupOneDriveAgora : BackupAction
    data class ToggleBackupOneDrive(val ativo: Boolean) : BackupAction
    data class RestaurarBackupOneDrive(val fileId: String) : BackupAction
    data class ExcluirBackupOneDrive(val fileId: String) : BackupAction
    data object ExcluirTodosBackupsOneDrive : BackupAction
}

sealed interface BackupEvent {
    data class MostrarMensagem(val mensagem: String) : BackupEvent
    data object ExportacaoConcluida : BackupEvent
    data object ImportacaoConcluida : BackupEvent
    data object ReiniciarApp : BackupEvent
    data class LimpezaConcluida(val registrosRemovidos: Int) : BackupEvent
    data object SolicitarDestinoExportacao : BackupEvent
    data object SolicitarOrigemImportacao : BackupEvent
    data class SolicitarAutenticacaoGoogleDrive(val authUrl: String, val codeVerifier: String) :
        BackupEvent
    data class SolicitarAutenticacaoDropbox(val authUrl: String, val codeVerifier: String) : BackupEvent
    data class SolicitarAutenticacaoOneDrive(val authUrl: String, val codeVerifier: String) : BackupEvent
}

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    private val database: MeuPontoDatabase,
    private val backupRepository: BackupRepository,
    private val googleDriveBackupRepository: GoogleDriveBackupRepository,
    private val dropboxBackupRepository: DropboxBackupRepository,
    private val oneDriveBackupRepository: OneDriveBackupRepository,
    private val empregoRepository: EmpregoRepository,
    private val pontoRepository: PontoRepository,
    private val feriadoRepository: FeriadoRepository,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val salvarPreferenciasGlobaisUseCase: SalvarPreferenciasGlobaisUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val sincronizarBackupNuvemUseCase: SincronizarBackupNuvemUseCase,
    private val restaurarBackupComIntegridadeUseCase: RestaurarBackupComIntegridadeUseCase,
    private val testarIntegridadeBackupUseCase: TestarIntegridadeBackupUseCase,
    private val dropboxOAuthHelper: DropboxOAuthHelper,
    private val oneDriveOAuthHelper: OneDriveOAuthHelper,
    private val googleDriveOAuthHelper: GoogleDriveOAuthHelper,
    private val backupNuvemCoordinator: BackupNuvemCoordinator,
    private val backupScheduler: BackupScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<BackupEvent>()
    val eventos: SharedFlow<BackupEvent> = _eventos.asSharedFlow()

    private var reinicioPosRestauracaoSolicitado = false

    init {
        carregarEstatisticas()
        observarPreferencias()
        carregarEmpregoAtivo()
        verificarConexoesIniciais()
    }

    /**
     * Confirma via rede (testarConexao) se a sessão salva de cada provedor ainda é
     * válida, uma única vez por abertura da tela. Enquanto isso não termina, a UI
     * mostra um loading em vez do botão "Conectar" — sem isso, o card mostrava
     * brevemente o estado "desconectado" (baseado só no e-mail em cache, antes da
     * primeira emissão do DataStore) e o usuário podia tocar em conectar por engano,
     * gerando conflito com a sessão que na verdade já estava válida.
     */
    private fun verificarConexoesIniciais() {
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferenciasGlobais.first()

            launch {
                if (prefs.contaGoogleConectada.isNullOrBlank() && prefs.googleDriveAccessToken.isNullOrBlank() && prefs.googleDriveRefreshToken.isNullOrBlank()) {
                    _uiState.update { it.copy(verificandoGoogle = false) }
                } else {
                    // withTimeoutOrNull garante que o loading nunca fica preso pra
                    // sempre — se a rede travar, a tela desiste depois de 15s e trata
                    // como "não confirmado" em vez de girar o spinner indefinidamente.
                    val resultado = withTimeoutOrNull(VERIFICACAO_CONEXAO_TIMEOUT_MS) {
                        googleDriveBackupRepository.testarConexao()
                    }
                    if (resultado == null || resultado.isFailure) {
                        Timber.w("Google Drive: sessão salva parece inválida ao abrir a tela de backup")
                        // invalid_grant já limpou as credenciais dentro do repositório
                        // (refreshTokenSeNecessario) — aqui só avisamos o usuário, para não
                        // deixar a reconexão necessária silenciosa (CHM-20260811-99D8F123).
                        if (resultado?.exceptionOrNull() is GoogleDriveInvalidGrantException) {
                            _eventos.emit(
                                BackupEvent.MostrarMensagem(
                                    context.getString(R.string.backup_sessao_do_google_drive_expirou)
                                )
                            )
                        }
                    }
                    _uiState.update { it.copy(verificandoGoogle = false) }
                }
            }
            launch {
                if (prefs.dropboxAccessToken.isNullOrBlank() && prefs.dropboxRefreshToken.isNullOrBlank()) {
                    _uiState.update { it.copy(verificandoDropbox = false) }
                } else {
                    val resultado = withTimeoutOrNull(VERIFICACAO_CONEXAO_TIMEOUT_MS) {
                        dropboxBackupRepository.testarConexao()
                    }
                    if (resultado == null || resultado.isFailure) {
                        Timber.w("Dropbox: sessão salva parece inválida ao abrir a tela de backup")
                        if (resultado?.exceptionOrNull() is DropboxInvalidGrantException) {
                            _eventos.emit(
                                BackupEvent.MostrarMensagem(
                                    context.getString(R.string.backup_sessao_do_dropbox_expirou_reconecte)
                                )
                            )
                        }
                    }
                    _uiState.update { it.copy(verificandoDropbox = false) }
                }
            }
            launch {
                if (prefs.oneDriveAccessToken.isNullOrBlank() && prefs.oneDriveRefreshToken.isNullOrBlank()) {
                    _uiState.update { it.copy(verificandoOneDrive = false) }
                } else {
                    val ok = withTimeoutOrNull(VERIFICACAO_CONEXAO_TIMEOUT_MS) {
                        oneDriveBackupRepository.testarConexao().isSuccess
                    } ?: false
                    if (!ok) Timber.w("OneDrive: sessão salva parece inválida ao abrir a tela de backup")
                    _uiState.update { it.copy(verificandoOneDrive = false) }
                }
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collectLatest { emprego ->
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido,
                        empregoNome = emprego?.nome,
                        empregoLogo = emprego?.logo
                    )
                }
            }
        }
    }

    private fun observarPreferencias() {
        // sincronizarBackupNuvemUseCase() faz uma chamada de rede ao Google Drive (sem
        // timeout, podia levar até os 120s de read timeout do OkHttp). Antes rodava
        // ANTES do collectLatest abaixo, bloqueando toda a tela — inclusive o status de
        // Dropbox/OneDrive, que não tem nada a ver com Google Drive — até essa chamada
        // terminar. Por isso agora roda em paralelo, numa coroutine própria e com um
        // limite de tempo, sem travar a leitura do estado local (que é só disco).
        viewModelScope.launch {
            withTimeoutOrNull(VERIFICACAO_CONEXAO_TIMEOUT_MS) { sincronizarBackupNuvemUseCase() }
        }

        viewModelScope.launch {
            preferencesDataStore.preferenciasGlobais.collectLatest { prefs ->
                _uiState.update {
                    it.copy(
                        backupAutomaticoLocalAtivo = prefs.backupAutomaticoAtivo,
                        backupPeriodo = prefs.backupPeriodo,
                        backupHora = prefs.backupHora,
                        backupMinuto = prefs.backupMinuto,
                        backupNuvemAtivo = prefs.backupNuvemAtivo,
                        backupApenasWifi = prefs.backupApenasWifi,
                        contaGoogle = prefs.contaGoogleConectada,
                        isGoogleAutenticado = !prefs.googleDriveAccessToken.isNullOrBlank() || !prefs.googleDriveRefreshToken.isNullOrBlank() || !prefs.contaGoogleConectada.isNullOrBlank(),
                        ultimoBackupLocal = if (prefs.ultimoBackupLocal > 0) prefs.ultimoBackupLocal else null,
                        ultimoBackupNuvem = if (prefs.ultimoBackupNuvem > 0) prefs.ultimoBackupNuvem else null,
                        contaDropbox = prefs.contaDropboxConectada,
                        isDropboxAutenticado = !prefs.dropboxAccessToken.isNullOrBlank() || !prefs.dropboxRefreshToken.isNullOrBlank(),
                        ultimoBackupDropbox = if (prefs.ultimoBackupDropbox > 0) prefs.ultimoBackupDropbox else null,
                        backupDropboxAtivo = prefs.backupDropboxAtivo,
                        contaOneDrive = prefs.contaOneDriveConectada,
                        isOneDriveAutenticado = !prefs.oneDriveAccessToken.isNullOrBlank() || !prefs.oneDriveRefreshToken.isNullOrBlank(),
                        ultimoBackupOneDrive = if (prefs.ultimoBackupOneDrive > 0) prefs.ultimoBackupOneDrive else null,
                        backupOneDriveAtivo = prefs.backupOneDriveAtivo
                    )
                }

                // Confia no e-mail armazenado para determinar o estado de auth no UI.
                // Não chama testarConexao() aqui para evitar fazer chamadas de rede a cada
                // mudança de preferência, o que pode revelar falsamente o usuário como
                // desconectado quando o token ainda está sendo renovado pelo GMS.
                val contaGoogle = googleDriveBackupRepository.getContaConectada()
                val isGoogleReal =
                    !prefs.googleDriveAccessToken.isNullOrBlank() || !prefs.googleDriveRefreshToken.isNullOrBlank() || !contaGoogle.isNullOrBlank() || !prefs.contaGoogleConectada.isNullOrBlank()
                val backupsLocaisReais = backupRepository.obterBackupsLocais()
                val ultimoLocalReal = backupsLocaisReais.firstOrNull()?.dataCriacao
                    ?: backupRepository.obterDataUltimoBackupLocal()
                    ?: 0L

                Timber.tag("MeuPontoBackup").i(
                    "ui_observar_preferencias_backups_locais quantidade=%d ultimo=%d",
                    backupsLocaisReais.size,
                    ultimoLocalReal
                )

                if (ultimoLocalReal == 0L && prefs.ultimoBackupLocal != 0L) {
                    preferencesDataStore.salvarBackup(
                        backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                        ultimoBackup = 0L
                    )
                }

                _uiState.update {
                    it.copy(
                        isGoogleAutenticado = isGoogleReal,
                        contaGoogle = contaGoogle ?: prefs.contaGoogleConectada,
                        backupNuvemAtivo = if (isGoogleReal) prefs.backupNuvemAtivo else false,
                        ultimoBackupLocal = if (ultimoLocalReal > 0) ultimoLocalReal else null,
                        backupsLocais = backupsLocaisReais,
                        pastaPublicaConfigurada = !prefs.backupPastaPublicaUri.isNullOrBlank()
                    )
                }

                if (isGoogleReal) {
                    googleDriveBackupRepository.listarBackupsNuvem().onSuccess { backups ->
                        val ultimoNuvemReal = backups.maxByOrNull { it.modifiedTime }?.modifiedTime ?: 0L
                        _uiState.update {
                            it.copy(
                                backupsNuvem = backups,
                                ultimoBackupNuvem = if (ultimoNuvemReal > 0) ultimoNuvemReal else null
                            )
                        }
                        if (ultimoNuvemReal != prefs.ultimoBackupNuvem) {
                            preferencesDataStore.salvarBackup(
                                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                                ultimoBackupNuvem = ultimoNuvemReal
                            )
                        }
                    }.onFailure {
                        Timber.w(it, "Falha ao listar backups Google Drive — token pode estar expirado")
                    }
                } else {
                    _uiState.update { it.copy(backupsNuvem = emptyList()) }
                }

                // Carrega listas Dropbox e OneDrive se autenticados
                if (!prefs.dropboxAccessToken.isNullOrBlank() || !prefs.dropboxRefreshToken.isNullOrBlank()) {
                    carregarBackupsDropbox()
                }
                if (!prefs.oneDriveAccessToken.isNullOrBlank() || !prefs.oneDriveRefreshToken.isNullOrBlank()) {
                    carregarBackupsOneDrive()
                }

                atualizarResumoGlobal()
            }
        }
    }

    private fun atualizarResumoGlobal() {
        val state = _uiState.value
        val candidates = listOfNotNull(
            state.ultimoBackupNuvem?.let { it to "google_drive" },
            state.ultimoBackupDropbox?.let { it to "dropbox" },
            state.ultimoBackupOneDrive?.let { it to "onedrive" },
            // Backup local/interno também conta: sem nuvem conectada, o resumo
            // global mostra o backup local mais recente em vez de sumir da tela.
            state.ultimoBackupLocal?.let { it to "local" }
        )
        val melhor = candidates.maxByOrNull { it.first }
        _uiState.update {
            it.copy(
                ultimoBackupQualquerNuvem = melhor?.first,
                ultimoBackupProvedor = melhor?.second
            )
        }
    }

    private fun carregarBackupsNuvem() {
        viewModelScope.launch {
            googleDriveBackupRepository.listarBackupsNuvem()
                .onSuccess { backups -> _uiState.update { it.copy(backupsNuvem = backups) } }
                .onFailure { e -> Timber.e(e, "Erro ao carregar backups Google Drive") }
        }
    }

    private fun carregarBackupsDropbox() {
        viewModelScope.launch {
            dropboxBackupRepository.listarBackupsNuvem()
                .onSuccess { backups ->
                    _uiState.update { it.copy(backupsDropbox = backups) }
                    atualizarResumoGlobal()
                }
                .onFailure { e -> Timber.e(e, "Erro ao carregar backups Dropbox") }
        }
    }

    private fun carregarBackupsOneDrive() {
        viewModelScope.launch {
            oneDriveBackupRepository.listarBackupsNuvem()
                .onSuccess { backups ->
                    _uiState.update { it.copy(backupsOneDrive = backups) }
                    atualizarResumoGlobal()
                }
                .onFailure { e -> Timber.e(e, "Erro ao carregar backups OneDrive") }
        }
    }

    fun onAction(action: BackupAction) {
        when (action) {
            is BackupAction.ExportarBackup -> exportarBackup(action.outputStream)
            is BackupAction.ImportarBackup -> importarBackup(action.inputStream)
            BackupAction.LimparDadosAntigos -> limparDadosAntigos()
            BackupAction.Recarregar -> carregarEstatisticas()
            // Google Drive
            BackupAction.BackupNuvemAgora -> backupNuvemAgora()
            is BackupAction.ToggleBackupApenasWifi -> toggleBackupApenasWifi(action.apenasWifi)
            is BackupAction.ToggleBackupNuvem -> toggleBackupNuvem(action.ativo)
            is BackupAction.ToggleBackupAutomaticoLocal -> toggleBackupAutomaticoLocal(action.ativo)
            is BackupAction.AlterarAgendamentoBackup ->
                alterarAgendamentoBackup(action.periodo, action.hora, action.minuto)
            BackupAction.AutenticarGoogle -> iniciarAutenticacaoGoogleDrive()
            BackupAction.DeslogarGoogle -> deslogarGoogle()
            is BackupAction.RestaurarBackupNuvem -> restaurarBackupNuvem(action.fileId)
            is BackupAction.RestaurarBackupLocal -> restaurarBackupLocal(action.nomeArquivo)
            is BackupAction.DefinirPastaPublica -> definirPastaPublica(action.uri)
            is BackupAction.TestarIntegridadeLocal -> testarIntegridadeLocal(action.nomeArquivo)
            is BackupAction.ExcluirBackupLocal -> excluirBackupLocal(action.nomeArquivo)
            BackupAction.ExcluirTodosBackupsLocais -> excluirTodosBackupsLocais()
            is BackupAction.ExcluirBackupNuvem -> excluirBackupNuvem(action.fileId)
            BackupAction.ExcluirTodosBackupsNuvem -> excluirTodosBackupsNuvem()
            is BackupAction.AlterarMesesLimpeza -> _uiState.update { it.copy(mesesParaLimpeza = action.meses) }
            // Dropbox
            BackupAction.AutenticarDropbox -> iniciarAutenticacaoDropbox()
            BackupAction.DeslogarDropbox -> deslogarDropbox()
            BackupAction.BackupDropboxAgora -> backupDropboxAgora()
            is BackupAction.ToggleBackupDropbox -> toggleBackupDropbox(action.ativo)
            is BackupAction.RestaurarBackupDropbox -> restaurarBackupDropbox(action.fileId)
            is BackupAction.ExcluirBackupDropbox -> excluirBackupDropbox(action.fileId)
            BackupAction.ExcluirTodosBackupsDropbox -> excluirTodosBackupsDropbox()
            // OneDrive
            BackupAction.AutenticarOneDrive -> iniciarAutenticacaoOneDrive()
            BackupAction.DeslogarOneDrive -> deslogarOneDrive()
            BackupAction.BackupOneDriveAgora -> backupOneDriveAgora()
            is BackupAction.ToggleBackupOneDrive -> toggleBackupOneDrive(action.ativo)
            is BackupAction.RestaurarBackupOneDrive -> restaurarBackupOneDrive(action.fileId)
            is BackupAction.ExcluirBackupOneDrive -> excluirBackupOneDrive(action.fileId)
            BackupAction.ExcluirTodosBackupsOneDrive -> excluirTodosBackupsOneDrive()
        }
    }

    fun onGoogleDriveAuthResult(code: String?, codeVerifier: String) {
        Timber.i(
            "evento=backup_ui_auth_callback provider=GOOGLE_DRIVE codePresente=%s",
            (!code.isNullOrBlank()).toString()
        )
        viewModelScope.launch {
            if (code.isNullOrBlank()) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i("evento=backup_nuvem_login_cancelado provider=GOOGLE_DRIVE")
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_autenticacao_google_drive_cancelada)))
                return@launch
            }
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "validando_google") }
            // withTimeoutOrNull evita que uma espera travada prenda isProcessando=true
            // pra sempre na UI — mas a troca do código em si roda em um Worker com
            // serviço de primeiro plano (trocarCodigoPorTokenViaWorker), não mais direto
            // aqui na ViewModel, porque o Android pode congelar/matar o processo do app
            // assim que ele perde o foco ao voltar do navegador, interrompendo a troca
            // no meio sem erro nenhum. Mesmo se a UI desistir de esperar, o Worker
            // continua em segundo plano e conclui o login de qualquer forma.
            val resultado = withTimeoutOrNull(LOGIN_NUVEM_TIMEOUT_MS) {
                trocarCodigoPorTokenViaWorker("GOOGLE_DRIVE", code, codeVerifier)
            } ?: Result.failure(Exception(context.getString(R.string.backup_tempo_esgotado_ao_conectar_com)))
            resultado
                .onSuccess {
                    val conta = googleDriveBackupRepository.getContaConectada()
                    _uiState.update {
                        it.copy(
                            isGoogleAutenticado = true,
                            contaGoogle = conta,
                            isProcessando = false,
                            operacaoAtual = null
                        )
                    }
                    carregarBackupsNuvem()
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_google_drive_conectado_com_sucesso)))
                }
                .onFailure { e ->
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .e(
                            e,
                            "evento=backup_nuvem_login_falha provider=GOOGLE_DRIVE motivo=%s",
                            e.message
                        )
                    _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_conectar_google_drive, textos.deFalha(e))))
                }
        }
    }

    fun onDropboxAuthResult(code: String?, codeVerifier: String) {
        Timber.i(
            "evento=backup_ui_auth_callback provider=DROPBOX codePresente=%s",
            (!code.isNullOrBlank()).toString()
        )
        viewModelScope.launch {
            if (code.isNullOrBlank()) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i("evento=backup_nuvem_login_cancelado provider=DROPBOX")
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_autenticacao_dropbox_cancelada)))
                return@launch
            }
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "validando_dropbox") }
            val resultado = withTimeoutOrNull(LOGIN_NUVEM_TIMEOUT_MS) {
                trocarCodigoPorTokenViaWorker("DROPBOX", code, codeVerifier)
            } ?: Result.failure(Exception(context.getString(R.string.backup_tempo_esgotado_ao_conectar_com_2)))
            resultado
                .onSuccess {
                    val conta = dropboxBackupRepository.getContaConectada()
                    _uiState.update {
                        it.copy(
                            isDropboxAutenticado = true,
                            contaDropbox = conta,
                            isProcessando = false,
                            operacaoAtual = null
                        )
                    }
                    carregarBackupsDropbox()
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_dropbox_conectado_com_sucesso)))
                }
                .onFailure { e ->
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .e(
                            e,
                            "evento=backup_nuvem_login_falha provider=DROPBOX motivo=%s",
                            e.message
                        )
                    _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_conectar_dropbox, textos.deFalha(e))))
                }
        }
    }

    fun onOneDriveAuthResult(code: String?, codeVerifier: String) {
        Timber.i(
            "evento=backup_ui_auth_callback provider=ONEDRIVE codePresente=%s",
            (!code.isNullOrBlank()).toString()
        )
        viewModelScope.launch {
            if (code.isNullOrBlank()) {
                Timber.tag(LOG_TAG_BACKUP_NUVEM)
                    .i("evento=backup_nuvem_login_cancelado provider=ONEDRIVE")
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_autenticacao_onedrive_cancelada)))
                return@launch
            }
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "validando_onedrive") }
            val resultado = withTimeoutOrNull(LOGIN_NUVEM_TIMEOUT_MS) {
                trocarCodigoPorTokenViaWorker("ONEDRIVE", code, codeVerifier)
            } ?: Result.failure(Exception(context.getString(R.string.backup_tempo_esgotado_ao_conectar_com_3)))
            resultado
                .onSuccess {
                    val conta = oneDriveBackupRepository.getContaConectada()
                    _uiState.update {
                        it.copy(
                            isOneDriveAutenticado = true,
                            contaOneDrive = conta,
                            isProcessando = false,
                            operacaoAtual = null
                        )
                    }
                    carregarBackupsOneDrive()
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_onedrive_conectado_com_sucesso)))
                }
                .onFailure { e ->
                    Timber.tag(LOG_TAG_BACKUP_NUVEM)
                        .e(
                            e,
                            "evento=backup_nuvem_login_falha provider=ONEDRIVE motivo=%s",
                            e.message
                        )
                    _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_conectar_onedrive, textos.deFalha(e))))
                }
        }
    }

    /**
     * Enfileira a troca do código OAuth por token via [OAuthTokenExchangeWorker] (serviço de
     * primeiro plano) em vez de chamar o repositório direto aqui — ver comentário em
     * [onGoogleDriveAuthResult] para o motivo (congelamento/morte do processo em segundo
     * plano). Como o work é único por provedor, mesmo que a UI desista de esperar (timeout),
     * o worker segue rodando e conclui o login de qualquer forma.
     */
    private suspend fun trocarCodigoPorTokenViaWorker(
        provider: String,
        code: String,
        codeVerifier: String
    ): Result<Unit> {
        val workManager = WorkManager.getInstance(context)
        val workName = OAuthTokenExchangeWorker.workName(provider)
        val request = OneTimeWorkRequestBuilder<OAuthTokenExchangeWorker>()
            .setInputData(
                workDataOf(
                    OAuthTokenExchangeWorker.KEY_PROVIDER to provider,
                    OAuthTokenExchangeWorker.KEY_CODE to code,
                    OAuthTokenExchangeWorker.KEY_CODE_VERIFIER to codeVerifier
                )
            )
            .build()
        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
        val info = workManager.getWorkInfosForUniqueWorkFlow(workName)
            .map { it.firstOrNull() }
            .first { it == null || it.state.isFinished }
        return when (info?.state) {
            WorkInfo.State.SUCCEEDED -> Result.success(Unit)
            WorkInfo.State.FAILED -> {
                val erro = info.outputData.getString(OAuthTokenExchangeWorker.KEY_ERRO)
                    ?: context.getString(R.string.backup_falha_ao_conectar)
                Result.failure(Exception(erro))
            }

            else -> Result.failure(Exception(context.getString(R.string.backup_login_cancelado)))
        }
    }

    fun iniciarExportacao() { viewModelScope.launch { _eventos.emit(BackupEvent.SolicitarDestinoExportacao) } }
    fun iniciarImportacao() { viewModelScope.launch { _eventos.emit(BackupEvent.SolicitarOrigemImportacao) } }

    private fun iniciarAutenticacaoGoogleDrive() {
        Timber.i("evento=backup_ui_auth_inicio provider=GOOGLE_DRIVE")
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isProcessando = true,
                        operacaoAtual = "autenticar_google"
                    )
                }
                val verifier = PkceHelper.generateCodeVerifier()
                val challenge = PkceHelper.generateCodeChallenge(verifier)
                val state = PkceHelper.generateState()
                val url = googleDriveOAuthHelper.buildAuthUrl(challenge, state)
                _eventos.emit(BackupEvent.SolicitarAutenticacaoGoogleDrive(url, verifier))
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_iniciar_google_drive, textos.deFalha(e))))
            }
        }
    }

    private fun iniciarAutenticacaoDropbox() {
        Timber.i("evento=backup_ui_auth_inicio provider=DROPBOX")
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isProcessando = true,
                        operacaoAtual = "autenticar_dropbox"
                    )
                }
                val verifier = PkceHelper.generateCodeVerifier()
                val challenge = PkceHelper.generateCodeChallenge(verifier)
                val state = PkceHelper.generateState()
                val url = dropboxOAuthHelper.buildAuthUrl(challenge, state)
                _eventos.emit(BackupEvent.SolicitarAutenticacaoDropbox(url, verifier))
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_iniciar_dropbox, textos.deFalha(e))))
            }
        }
    }

    private fun iniciarAutenticacaoOneDrive() {
        Timber.i("evento=backup_ui_auth_inicio provider=ONEDRIVE")
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isProcessando = true,
                        operacaoAtual = "autenticar_onedrive"
                    )
                }
                val verifier = PkceHelper.generateCodeVerifier()
                val challenge = PkceHelper.generateCodeChallenge(verifier)
                val state = PkceHelper.generateState()
                val url = oneDriveOAuthHelper.buildAuthUrl(challenge, state)
                _eventos.emit(BackupEvent.SolicitarAutenticacaoOneDrive(url, verifier))
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_iniciar_onedrive, textos.deFalha(e))))
            }
        }
    }

    private fun solicitarReinicioAposRestauracao(
        mensagem: String = context.getString(R.string.backup_backup_restaurado_com_sucesso_reabrindo)
    ) {
        if (reinicioPosRestauracaoSolicitado) return
        reinicioPosRestauracaoSolicitado = true
        // O reinício não depende da tela nem do escopo (o evento sem coletor se perderia): sem ele o banco fica fechado.
        viewModelScope.launch(NonCancellable) {
            _eventos.emit(BackupEvent.MostrarMensagem(mensagem))
            delay(700)
            context.reiniciarAplicativoAposRestauracao()
        }
    }

    private fun carregarEstatisticas() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val totalEmpregos = empregoRepository.contarTodos()
                val pontos = pontoRepository.observarTodos().first()
                val totalPontos = pontos.size
                val feriados = feriadoRepository.buscarTodos()
                val totalFeriados = feriados.size
                val backupsLocais = backupRepository.obterBackupsLocais()

                val dbFile = context.getDatabasePath(MeuPontoDatabase.DATABASE_NAME)
                var tamanhoBancoBytes = if (dbFile.exists()) dbFile.length() else 0L
                val walFile = java.io.File(dbFile.path + "-wal")
                val shmFile = java.io.File(dbFile.path + "-shm")
                if (walFile.exists()) tamanhoBancoBytes += walFile.length()
                if (shmFile.exists()) tamanhoBancoBytes += shmFile.length()

                val baseDirImagens = java.io.File(context.filesDir, "comprovantes")
                val baseDirLogos = java.io.File(context.filesDir, "logos")
                var totalImagens = 0
                var tamanhoFotosBytes = 0L
                if (baseDirImagens.exists()) {
                    val arquivos = baseDirImagens.walkTopDown().filter { it.isFile }.toList()
                    totalImagens += arquivos.size
                    tamanhoFotosBytes += arquivos.sumOf { it.length() }
                }
                if (baseDirLogos.exists()) {
                    val logos = baseDirLogos.walkTopDown().filter { it.isFile }.toList()
                    totalImagens += logos.size
                    tamanhoFotosBytes += logos.sumOf { it.length() }
                }

                val tamanhoTotalBytes = tamanhoBancoBytes + tamanhoFotosBytes

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        totalEmpregos = totalEmpregos,
                        totalPontos = totalPontos,
                        totalFeriados = totalFeriados,
                        totalImagens = totalImagens,
                        backupsLocais = backupsLocais,
                        tamanhoEstimado = tamanhoTotalBytes.formatarTamanho(),
                        tamanhoBanco = tamanhoBancoBytes.formatarTamanho(),
                        tamanhoImagens = tamanhoFotosBytes.formatarTamanho()
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar estatísticas")
                _uiState.update { it.copy(isLoading = false) }
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_carregar_estatisticas)))
            }
        }
    }

    private fun exportarBackup(outputStream: OutputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "exportar") }

            Timber.tag("MeuPontoBackup").i("ui_exportar_backup_inicio")

            // A exportação manual grava somente o pacote no destino escolhido pelo usuário.
            // Os backups internos continuam sendo gerados exclusivamente pelos fluxos locais/automáticos.
            backupRepository.exportarBanco(outputStream)
                .onSuccess {
                    AnalyticsHelper.logBackupRealizado("local")
                    carregarEstatisticas()
                    Timber.tag("MeuPontoBackup").i("ui_exportar_backup_concluido")
                    _eventos.emit(BackupEvent.ExportacaoConcluida)
                }
                .onFailure { e ->
                    Timber.tag("MeuPontoBackup")
                        .e(e, "ui_exportar_backup_falha motivo=%s", e.message)
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_exportar_pacote_completo, textos.deFalha(e))))
                }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun importarBackup(inputStream: InputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "importar") }
            backupRepository.importarBanco(inputStream)
                .onSuccess { solicitarReinicioAposRestauracao() }
                .onFailure { e ->
                    Timber.tag("MeuPontoBackup")
                        .e(e, "ui_importar_backup_falha motivo=%s", e.message)
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_importar_pacote_completo, textos.deFalha(e))))
                }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun limparDadosAntigos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "limpar") }
            try {
                val meses = _uiState.value.mesesParaLimpeza
                val dataLimite = LocalDate.now().minus(meses.toLong(), ChronoUnit.MONTHS)
                val registrosRemovidos = pontoRepository.excluirPontosAnterioresA(dataLimite)
                _eventos.emit(BackupEvent.LimpezaConcluida(registrosRemovidos))
                carregarEstatisticas()
            } catch (e: Exception) {
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_limpar, textos.deFalha(e))))
            } finally {
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
            }
        }
    }

    // ── Google Drive ────────────────────────────────────────────────────────

    private fun backupNuvemAgora() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "backup_nuvem") }
            val workManager = WorkManager.getInstance(context)
            workManager.enqueueUniqueWork(
                GoogleDriveBackupWorker.WORK_NAME_MANUAL,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<GoogleDriveBackupWorker>()
                    .setInputData(workDataOf(GoogleDriveBackupWorker.INPUT_FORCAR to true))
                    .build()
            )
            /*
             * Observa pelo NOME do work, não pelo id da requisição que acabamos de montar:
             * com ExistingWorkPolicy.KEEP, se já havia um backup manual em andamento (ex:
             * toque duplo, ou um clique anterior ainda rodando), essa nova requisição é
             * descartada e seu id nunca chega a existir de verdade — observar por id
             * faria a tela "desistir" na hora, mesmo com o backup de verdade ainda
             * rodando em segundo plano.
             */
            val resultado =
                workManager.getWorkInfosForUniqueWorkFlow(GoogleDriveBackupWorker.WORK_NAME_MANUAL)
                    .map { it.firstOrNull() }
                    .first { it == null || it.state.isFinished }
            if (resultado?.state == WorkInfo.State.SUCCEEDED) {
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_backup_no_google_drive_concluido)))
                carregarBackupsNuvem()
                atualizarResumoGlobal()
            } else {
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_no_backup_google_drive)))
            }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun toggleBackupNuvem(ativo: Boolean) {
        viewModelScope.launch {
            val currentPrefs = preferencesDataStore.preferenciasGlobais.first()
            preferencesDataStore.salvarBackup(backupAutomaticoAtivo = currentPrefs.backupAutomaticoAtivo, backupNuvemAtivo = ativo)
            if (ativo) backupScheduler.agendarBackupNuvem() else backupScheduler.cancelarBackupNuvem()
        }
    }

    /**
     * Liga/desliga o backup local automático de forma independente da nuvem — antes
     * só era possível ativá-lo como efeito colateral de ligar algum provedor de nuvem.
     */
    private fun toggleBackupAutomaticoLocal(ativo: Boolean) {
        Timber.tag("MeuPontoBackup").i("toggle_backup_local_solicitado ativo=%s", ativo)
        viewModelScope.launch {
            preferencesDataStore.salvarBackup(backupAutomaticoAtivo = ativo)
            if (ativo) backupScheduler.agendarBackupLocal() else backupScheduler.cancelarBackupLocal()
        }
    }

    /** Muda o agendamento global (período/horário) e reagenda os destinos já ativos. */
    private fun alterarAgendamentoBackup(periodo: BackupPeriodo, hora: Int, minuto: Int) {
        Timber.tag("MeuPontoBackup").i(
            "agendamento_backup_alterado_solicitado periodo=%s hora=%02d:%02d",
            periodo,
            hora,
            minuto
        )
        viewModelScope.launch {
            preferencesDataStore.salvarAgendamentoBackup(periodo, hora, minuto)
            backupScheduler.reagendarTodosAtivos()
        }
    }

    private fun toggleBackupApenasWifi(apenasWifi: Boolean) {
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferenciasGlobais.first()
            preferencesDataStore.salvarBackup(
                backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                backupApenasWifi = apenasWifi
            )
            backupScheduler.reagendarTodosAtivos()
        }
    }

    private fun deslogarGoogle() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "deslogar_google") }
            googleDriveBackupRepository.desconectarConta()
                .onSuccess {
                    backupScheduler.cancelarBackupNuvem()
                    _uiState.update { it.copy(isGoogleAutenticado = false, contaGoogle = null, backupNuvemAtivo = false, backupsNuvem = emptyList()) }
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_conta_google_desconectada)))
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_desconectar, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    // Sair da tela não pode interromper a restauração: ela fecha e troca o banco e exige reiniciar o app.
    private fun restaurarDaNuvem(operacao: String, @StringRes erro: Int, baixar: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = operacao) }
            withContext(NonCancellable) {
                baixar()
                    .onSuccess { solicitarReinicioAposRestauracao() }
                    .onFailure { e ->
                        val tratada = reiniciarSeFalhouComBancoFechadoSemTela(context, e, _eventos.subscriptionCount.value > 0)
                        if (!tratada) _eventos.emit(BackupEvent.MostrarMensagem(context.getString(erro, textos.deFalha(e))))
                    }
            }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun restaurarBackupNuvem(fileId: String) = restaurarDaNuvem("restaurar_nuvem", R.string.backup_erro_na_restauracao) {
        when (val res = restaurarBackupComIntegridadeUseCase(fileId = fileId)) {
            is RestaurarBackupComIntegridadeUseCase.Resultado.Sucesso -> Result.success(Unit)
            is RestaurarBackupComIntegridadeUseCase.Resultado.Erro -> Result.failure(RestauracaoNuvemException(textos.de(res.texto), bancoFechado = res.exigeReinicio))
        }
    }

    private fun excluirBackupNuvem(fileId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_nuvem") }
            googleDriveBackupRepository.excluirBackupNuvem(fileId)
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_backup_removido_do_google_drive))); carregarBackupsNuvem() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_excluir, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun excluirTodosBackupsNuvem() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_todos_nuvem") }
            googleDriveBackupRepository.excluirTodosBackupsNuvem()
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_todos_os_backups_do_google))); carregarBackupsNuvem() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_generico, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    // ── Dropbox ─────────────────────────────────────────────────────────────

    private fun backupDropboxAgora() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "backup_dropbox") }
            val workManager = WorkManager.getInstance(context)
            workManager.enqueueUniqueWork(
                DropboxBackupWorker.WORK_NAME_MANUAL,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<DropboxBackupWorker>()
                    .setInputData(workDataOf(DropboxBackupWorker.INPUT_FORCAR to true))
                    .build()
            )
            val resultado =
                workManager.getWorkInfosForUniqueWorkFlow(DropboxBackupWorker.WORK_NAME_MANUAL)
                    .map { it.firstOrNull() }
                .first { it == null || it.state.isFinished }
            if (resultado?.state == WorkInfo.State.SUCCEEDED) {
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_backup_no_dropbox_concluido)))
                carregarBackupsDropbox()
            } else {
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_no_backup_dropbox_verifique)))
            }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun toggleBackupDropbox(ativo: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.salvarDropbox(backupAtivo = ativo)
            if (ativo) backupScheduler.agendarBackupDropbox() else backupScheduler.cancelarBackupDropbox()
        }
    }

    private fun deslogarDropbox() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "deslogar_dropbox") }
            dropboxBackupRepository.desconectarConta()
                .onSuccess {
                    backupScheduler.cancelarBackupDropbox()
                    _uiState.update {
                        it.copy(isDropboxAutenticado = false, contaDropbox = null, backupDropboxAtivo = false, backupsDropbox = emptyList(), ultimoBackupDropbox = null)
                    }
                    atualizarResumoGlobal()
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_dropbox_desconectado)))
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_desconectar, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun restaurarBackupDropbox(fileId: String) =
        restaurarDaNuvem("restaurar_dropbox", R.string.backup_erro_na_restauracao_dropbox) { dropboxBackupRepository.downloadERestaurarBackup(fileId) }

    private fun excluirBackupDropbox(fileId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_dropbox") }
            dropboxBackupRepository.excluirBackupNuvem(fileId)
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_backup_removido_do_dropbox))); carregarBackupsDropbox() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_generico, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun excluirTodosBackupsDropbox() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_todos_dropbox") }
            dropboxBackupRepository.excluirTodosBackupsNuvem()
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_todos_os_backups_dropbox_foram))); carregarBackupsDropbox() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_generico, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    // ── OneDrive ─────────────────────────────────────────────────────────────

    private fun backupOneDriveAgora() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "backup_onedrive") }
            val workManager = WorkManager.getInstance(context)
            workManager.enqueueUniqueWork(
                OneDriveBackupWorker.WORK_NAME_MANUAL,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<OneDriveBackupWorker>()
                    .setInputData(workDataOf(OneDriveBackupWorker.INPUT_FORCAR to true))
                    .build()
            )
            val resultado =
                workManager.getWorkInfosForUniqueWorkFlow(OneDriveBackupWorker.WORK_NAME_MANUAL)
                    .map { it.firstOrNull() }
                    .first { it == null || it.state.isFinished }
            if (resultado?.state == WorkInfo.State.SUCCEEDED) {
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_backup_no_onedrive_concluido)))
                carregarBackupsOneDrive()
            } else {
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_no_backup_onedrive_verifique)))
            }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun toggleBackupOneDrive(ativo: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.salvarOneDrive(backupAtivo = ativo)
            if (ativo) backupScheduler.agendarBackupOneDrive() else backupScheduler.cancelarBackupOneDrive()
        }
    }

    private fun deslogarOneDrive() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "deslogar_onedrive") }
            oneDriveBackupRepository.desconectarConta()
                .onSuccess {
                    backupScheduler.cancelarBackupOneDrive()
                    _uiState.update {
                        it.copy(isOneDriveAutenticado = false, contaOneDrive = null, backupOneDriveAtivo = false, backupsOneDrive = emptyList(), ultimoBackupOneDrive = null)
                    }
                    atualizarResumoGlobal()
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_onedrive_desconectado)))
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_desconectar, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun restaurarBackupOneDrive(fileId: String) =
        restaurarDaNuvem("restaurar_onedrive", R.string.backup_erro_na_restauracao_onedrive) { oneDriveBackupRepository.downloadERestaurarBackup(fileId) }

    private fun excluirBackupOneDrive(fileId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_onedrive") }
            oneDriveBackupRepository.excluirBackupNuvem(fileId)
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_backup_removido_do_onedrive))); carregarBackupsOneDrive() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_generico, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun excluirTodosBackupsOneDrive() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_todos_onedrive") }
            oneDriveBackupRepository.excluirTodosBackupsNuvem()
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_todos_os_backups_onedrive_foram))); carregarBackupsOneDrive() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_generico, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    // ── Backups locais ───────────────────────────────────────────────────────

    private fun restaurarBackupLocal(nomeArquivo: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "restaurar_local") }
            when (val res = restaurarBackupComIntegridadeUseCase(localFileName = nomeArquivo)) {
                is RestaurarBackupComIntegridadeUseCase.Resultado.Sucesso ->
                    solicitarReinicioAposRestauracao()
                is RestaurarBackupComIntegridadeUseCase.Resultado.Erro ->
                    _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_na_restauracao, textos.de(res.texto))))
            }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    /**
     * Persiste o acesso à pasta pública de backups escolhida no seletor do
     * Android (ex.: Download/MeuPonto) e atualiza a lista imediatamente.
     *
     * O DataStore também reemite a preferência depois, mas depender apenas
     * dessa reemissão deixa a tela atual com a lista antiga até sair e voltar.
     * Por isso o scan é executado logo após salvar a URI escolhida.
     */
    private fun definirPastaPublica(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                preferencesDataStore.salvarBackupPastaPublicaUri(uri.toString())

                val backupsLocais = backupRepository.obterBackupsLocais()
                val ultimoLocal = backupsLocais.firstOrNull()?.dataCriacao
                    ?: backupRepository.obterDataUltimoBackupLocal()
                    ?: 0L

                _uiState.update {
                    it.copy(
                        backupsLocais = backupsLocais,
                        ultimoBackupLocal = if (ultimoLocal > 0L) ultimoLocal else null,
                        pastaPublicaConfigurada = true
                    )
                }
                atualizarResumoGlobal()

                Timber.tag("MeuPontoBackup").i(
                    "pasta_publica_definida uri=%s backups=%d ultimo=%d",
                    uri,
                    backupsLocais.size,
                    ultimoLocal
                )
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_pasta_de_backups_configurada)))
            } catch (e: Exception) {
                Timber.tag("MeuPontoBackup").e(e, "pasta_publica_falha uri=%s", uri)
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_nao_foi_possivel_acessar_a)))
            }
        }
    }

    private fun testarIntegridadeLocal(nomeArquivo: String) {
        viewModelScope.launch {
            val backup = _uiState.value.backupsLocais.find { it.nome == nomeArquivo }

            if (backup == null) {
                Timber.tag("MeuPontoBackup").w(
                    "validacao_ui_arquivo_nao_encontrado nome=%s totalListados=%d",
                    nomeArquivo,
                    _uiState.value.backupsLocais.size
                )
                _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_arquivo_nao_encontrado)))
                return@launch
            }

            Timber.tag("MeuPontoBackup").i(
                "validacao_ui_solicitada nome=%s caminho=%s tamanho=%d dataCriacao=%d",
                backup.nome,
                backup.caminho,
                backup.tamanho,
                backup.dataCriacao
            )

            val result = testarIntegridadeBackupUseCase(backup.caminho)

            val mensagem = result.fold(
                onSuccess = { context.getString(R.string.backup_backup_integro_pronto_para_uso) },
                onFailure = { context.getString(R.string.backup_atencao_backup_invalido_motivo, textos.mensagem(it, R.string.backup_falha_nao_identificada)) }
            )

            _eventos.emit(BackupEvent.MostrarMensagem(mensagem))
        }
    }

    private fun excluirBackupLocal(nomeArquivo: String) {
        viewModelScope.launch {
            backupRepository.excluirBackupLocal(nomeArquivo)
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_backup_excluido))); carregarEstatisticas() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_ao_excluir, textos.deFalha(e)))) }
        }
    }

    private fun excluirTodosBackupsLocais() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_todos_locais") }
            backupRepository.excluirTodosBackupsLocais()
                .onSuccess { _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_todos_os_backups_locais_foram))); carregarEstatisticas() }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem(context.getString(R.string.backup_erro_generico, textos.deFalha(e)))) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

}
