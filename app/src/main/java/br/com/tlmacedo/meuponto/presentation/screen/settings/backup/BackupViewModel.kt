package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import br.com.tlmacedo.meuponto.data.analytics.AnalyticsHelper
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.CloudBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.CloudFile
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.LocalBackupFile
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.backup.RestaurarBackupComIntegridadeUseCase
import br.com.tlmacedo.meuponto.domain.usecase.backup.SincronizarBackupNuvemUseCase
import br.com.tlmacedo.meuponto.domain.usecase.backup.TestarIntegridadeBackupUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.preferencias.SalvarPreferenciasGlobaisUseCase
import br.com.tlmacedo.meuponto.util.formatarTamanho
import br.com.tlmacedo.meuponto.worker.CloudBackupWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Estado da tela de backup.
 */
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
    val backupNuvemAtivo: Boolean = false,
    val ultimoBackupLocal: Long? = null,
    val ultimoBackupNuvem: Long? = null,
    val contaGoogle: String? = null,
    val isGoogleAutenticado: Boolean = false,
    val backupsLocais: List<LocalBackupFile> = emptyList(),
    val backupsNuvem: List<CloudFile> = emptyList(),
    val mesesParaLimpeza: Int = 24,
    val totalImagens: Int = 0,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null
)

/**
 * Ações da tela de backup.
 */
sealed interface BackupAction {
    data class ExportarBackup(val outputStream: OutputStream) : BackupAction
    data class ExportarImagens(val outputStream: OutputStream) : BackupAction
    data class ImportarBackup(val inputStream: InputStream) : BackupAction
    data object LimparDadosAntigos : BackupAction
    data object Recarregar : BackupAction
    data object BackupNuvemAgora : BackupAction
    data class ToggleBackupNuvem(val ativo: Boolean) : BackupAction
    data object AutenticarGoogle : BackupAction
    data object DeslogarGoogle : BackupAction
    data class RestaurarBackupNuvem(val fileId: String) : BackupAction
    data class RestaurarBackupLocal(val nomeArquivo: String) : BackupAction
    data class TestarIntegridadeLocal(val nomeArquivo: String) : BackupAction
    data class ExcluirBackupLocal(val nomeArquivo: String) : BackupAction
    data object ExcluirTodosBackupsLocais : BackupAction
    data class ExcluirBackupNuvem(val fileId: String) : BackupAction
    data object ExcluirTodosBackupsNuvem : BackupAction
    data class AlterarMesesLimpeza(val meses: Int) : BackupAction
    data class ImportarImagens(val inputStream: InputStream) : BackupAction
}

/**
 * Eventos da tela de backup.
 */
sealed interface BackupEvent {
    data class MostrarMensagem(val mensagem: String) : BackupEvent
    data object ExportacaoConcluida : BackupEvent
    data object ImportacaoConcluida : BackupEvent
    data class LimpezaConcluida(val registrosRemovidos: Int) : BackupEvent
    data object SolicitarDestinoExportacao : BackupEvent
    data object SolicitarOrigemImportacao : BackupEvent
    data object SolicitarAutenticacaoGoogle : BackupEvent
    data object SolicitarDestinoExportacaoImagens : BackupEvent
    data class ExportacaoImagensConcluida(val total: Int) : BackupEvent
    data object SolicitarOrigemImportacaoImagens : BackupEvent
    data class ImportacaoImagensConcluida(val total: Int) : BackupEvent
}

/**
 * ViewModel da tela de backup e dados.
 *
 * @author Thiago
 * @since 9.1.0
 * @updated 14.2.0 - Adicionado suporte a integridade e restauração assistida
 */
@HiltViewModel
@Suppress("DEPRECATION") // observarTodos é usado intencionalmente para backup completo
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MeuPontoDatabase,
    private val backupRepository: BackupRepository,
    private val cloudBackupRepository: CloudBackupRepository,
    private val empregoRepository: EmpregoRepository,
    private val pontoRepository: PontoRepository,
    private val feriadoRepository: FeriadoRepository,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
    private val salvarPreferenciasGlobaisUseCase: SalvarPreferenciasGlobaisUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val sincronizarBackupNuvemUseCase: SincronizarBackupNuvemUseCase,
    private val restaurarBackupComIntegridadeUseCase: RestaurarBackupComIntegridadeUseCase,
    private val testarIntegridadeBackupUseCase: TestarIntegridadeBackupUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<BackupEvent>()
    val eventos: SharedFlow<BackupEvent> = _eventos.asSharedFlow()

    init {
        carregarEstatisticas()
        observarPreferencias()
        carregarEmpregoAtivo()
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
        viewModelScope.launch {
            // Sincroniza status real da nuvem logo ao abrir
            sincronizarBackupNuvemUseCase()

            preferencesDataStore.preferenciasGlobais.collectLatest { prefs ->
                _uiState.update {
                    it.copy(
                        backupNuvemAtivo = prefs.backupNuvemAtivo,
                        contaGoogle = prefs.contaGoogleConectada,
                        isGoogleAutenticado = prefs.contaGoogleConectada != null,
                        ultimoBackupLocal = if (prefs.ultimoBackupLocal > 0) prefs.ultimoBackupLocal else null,
                        ultimoBackupNuvem = if (prefs.ultimoBackupNuvem > 0) prefs.ultimoBackupNuvem else null
                    )
                }

                val contaLogada = cloudBackupRepository.getContaConectada()
                val isAutenticadoReal = if (contaLogada != null) {
                    cloudBackupRepository.testarConexao().isSuccess
                } else {
                    false
                }

                val ultimoLocalReal = backupRepository.obterDataUltimoBackupLocal() ?: 0L

                if (isAutenticadoReal && contaLogada != prefs.contaGoogleConectada) {
                    preferencesDataStore.salvarBackup(
                        backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                        backupNuvemAtivo = prefs.backupNuvemAtivo,
                        contaGoogle = contaLogada
                    )
                } else if (!isAutenticadoReal && prefs.contaGoogleConectada != null && contaLogada == null) {
                    preferencesDataStore.salvarBackup(
                        backupAutomaticoAtivo = false,
                        backupNuvemAtivo = false,
                        contaGoogle = ""
                    )
                    cancelarBackupNuvem()
                }

                if (ultimoLocalReal == 0L && prefs.ultimoBackupLocal != 0L) {
                    preferencesDataStore.salvarBackup(
                        backupAutomaticoAtivo = prefs.backupAutomaticoAtivo,
                        ultimoBackup = 0L
                    )
                }

                _uiState.update {
                    it.copy(
                        isGoogleAutenticado = isAutenticadoReal,
                        contaGoogle = if (isAutenticadoReal) contaLogada else prefs.contaGoogleConectada,
                        backupNuvemAtivo = if (isAutenticadoReal) prefs.backupNuvemAtivo else false,
                        ultimoBackupLocal = if (ultimoLocalReal > 0) ultimoLocalReal else null
                    )
                }

                if (isAutenticadoReal) {
                    cloudBackupRepository.listarBackupsNuvem().onSuccess { backups ->
                        val ultimoNuvemReal =
                            backups.maxByOrNull { it.modifiedTime }?.modifiedTime ?: 0L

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
                    }
                } else {
                    _uiState.update { it.copy(backupsNuvem = emptyList()) }
                }
            }
        }
    }

    private fun carregarBackupsNuvem() {
        viewModelScope.launch {
            cloudBackupRepository.listarBackupsNuvem()
                .onSuccess { backups ->
                    _uiState.update { it.copy(backupsNuvem = backups) }
                }
                .onFailure { e ->
                    Timber.e(e, "Erro ao carregar lista de backups")
                }
        }
    }

    fun onAction(action: BackupAction) {
        when (action) {
            is BackupAction.ExportarBackup -> exportarBackup(action.outputStream)
            is BackupAction.ExportarImagens -> exportarImagens(action.outputStream)
            is BackupAction.ImportarBackup -> importarBackup(action.inputStream)
            BackupAction.LimparDadosAntigos -> limparDadosAntigos()
            BackupAction.Recarregar -> carregarEstatisticas()
            BackupAction.BackupNuvemAgora -> backupNuvemAgora()
            is BackupAction.ToggleBackupNuvem -> toggleBackupNuvem(action.ativo)
            BackupAction.AutenticarGoogle -> {
                _uiState.update {
                    it.copy(
                        isProcessando = true,
                        operacaoAtual = "autenticar_google"
                    )
                }
                viewModelScope.launch {
                    try {
                        _eventos.emit(BackupEvent.SolicitarAutenticacaoGoogle)
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                        _eventos.emit(BackupEvent.MostrarMensagem("Erro ao iniciar autenticação"))
                    }
                }
            }

            BackupAction.DeslogarGoogle -> deslogarGoogle()
            is BackupAction.RestaurarBackupNuvem -> restaurarBackupNuvem(action.fileId)
            is BackupAction.RestaurarBackupLocal -> restaurarBackupLocal(action.nomeArquivo)
            is BackupAction.TestarIntegridadeLocal -> testarIntegridadeLocal(action.nomeArquivo)
            is BackupAction.ExcluirBackupLocal -> excluirBackupLocal(action.nomeArquivo)
            BackupAction.ExcluirTodosBackupsLocais -> excluirTodosBackupsLocais()
            is BackupAction.ExcluirBackupNuvem -> excluirBackupNuvem(action.fileId)
            BackupAction.ExcluirTodosBackupsNuvem -> excluirTodosBackupsNuvem()
            is BackupAction.AlterarMesesLimpeza -> {
                _uiState.update { it.copy(mesesParaLimpeza = action.meses) }
            }
            is BackupAction.ImportarImagens -> importarImagens(action.inputStream)
        }
    }

    fun onGoogleAuthResult() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "validando_conexao") }
            kotlinx.coroutines.delay(1000)

            val contaLogada = cloudBackupRepository.getContaConectada()
            val sucesso = if (contaLogada != null) {
                cloudBackupRepository.testarConexao().isSuccess
            } else {
                false
            }

            if (sucesso) {
                _uiState.update {
                    it.copy(
                        isGoogleAutenticado = true,
                        contaGoogle = contaLogada,
                        isProcessando = false,
                        operacaoAtual = null
                    )
                }
                carregarBackupsNuvem()
                _eventos.emit(BackupEvent.MostrarMensagem("Google Drive conectado com sucesso!"))
            } else {
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
                _eventos.emit(BackupEvent.MostrarMensagem("Não foi possível confirmar a conexão"))
            }
        }
    }

    fun iniciarExportacao() {
        viewModelScope.launch {
            _eventos.emit(BackupEvent.SolicitarDestinoExportacao)
        }
    }

    fun iniciarExportacaoImagens() {
        viewModelScope.launch {
            _eventos.emit(BackupEvent.SolicitarDestinoExportacaoImagens)
        }
    }

    fun iniciarImportacaoImagens() {
        viewModelScope.launch {
            _eventos.emit(BackupEvent.SolicitarOrigemImportacaoImagens)
        }
    }

    fun iniciarImportacao() {
        viewModelScope.launch {
            _eventos.emit(BackupEvent.SolicitarOrigemImportacao)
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
                var totalImagens = 0
                val tamanhoFotosBytes = if (baseDirImagens.exists()) {
                    val arquivos = baseDirImagens.walkTopDown().filter { it.isFile }.toList()
                    totalImagens = arquivos.size
                    arquivos.sumOf { it.length() }
                } else 0L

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
                _eventos.emit(BackupEvent.MostrarMensagem("Erro ao carregar estatísticas"))
            }
        }
    }


    private fun exportarBackup(outputStream: OutputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "exportar") }
            backupRepository.realizarBackupLocal()
            backupRepository.exportarBanco(outputStream)
                .onSuccess {
                    AnalyticsHelper.logBackupRealizado("local")
                    _eventos.emit(BackupEvent.ExportacaoConcluida)
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao exportar: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun exportarImagens(outputStream: OutputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "exportar_imagens") }
            backupRepository.exportarImagens(outputStream)
                .onSuccess { total ->
                    _eventos.emit(BackupEvent.ExportacaoImagensConcluida(total))
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao exportar imagens: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun importarBackup(inputStream: InputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "importar") }
            backupRepository.importarBanco(inputStream)
                .onSuccess {
                    _eventos.emit(BackupEvent.ImportacaoConcluida)
                    carregarEstatisticas()
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao importar: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun importarImagens(inputStream: InputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "importar_imagens") }
            backupRepository.importarImagens(inputStream)
                .onSuccess { total ->
                    _eventos.emit(BackupEvent.ImportacaoImagensConcluida(total))
                    carregarEstatisticas()
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao importar imagens: ${e.message}")) }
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
                _eventos.emit(BackupEvent.MostrarMensagem("Erro ao limpar: ${e.message}"))
            } finally {
                _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
            }
        }
    }

    private fun backupNuvemAgora() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "backup_nuvem") }
            cloudBackupRepository.uploadBackup()
                .onSuccess {
                    _eventos.emit(BackupEvent.MostrarMensagem("Backup na nuvem concluído!"))
                    carregarBackupsNuvem()
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro no backup: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun toggleBackupNuvem(ativo: Boolean) {
        viewModelScope.launch {
            val currentPrefs = preferencesDataStore.preferenciasGlobais.first()
            preferencesDataStore.salvarBackup(
                backupAutomaticoAtivo = currentPrefs.backupAutomaticoAtivo,
                backupNuvemAtivo = ativo
            )
        }
        if (ativo) {
            agendarBackupNuvem()
            agendarBackupLocal()
        } else {
            cancelarBackupNuvem()
            cancelarBackupLocal()
        }
    }

    private fun agendarBackupLocal() {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<br.com.tlmacedo.meuponto.worker.LocalBackupWorker>(
            24,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            br.com.tlmacedo.meuponto.worker.LocalBackupWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun cancelarBackupLocal() {
        WorkManager.getInstance(context)
            .cancelUniqueWork(br.com.tlmacedo.meuponto.worker.LocalBackupWorker.WORK_NAME)
    }

    private fun agendarBackupNuvem() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<CloudBackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            CloudBackupWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun cancelarBackupNuvem() {
        WorkManager.getInstance(context).cancelUniqueWork(CloudBackupWorker.WORK_NAME)
    }

    private fun restaurarBackupNuvem(fileId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "restaurar_nuvem") }
            when (val res = restaurarBackupComIntegridadeUseCase(fileId = fileId)) {
                is RestaurarBackupComIntegridadeUseCase.Resultado.Sucesso -> {
                    _eventos.emit(BackupEvent.MostrarMensagem("Backup restaurado com sucesso!"))
                    carregarEstatisticas()
                }

                is RestaurarBackupComIntegridadeUseCase.Resultado.Erro -> {
                    _eventos.emit(BackupEvent.MostrarMensagem("Erro na restauração: ${res.mensagem}"))
                }
            }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun restaurarBackupLocal(nomeArquivo: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "restaurar_local") }
            when (val res = restaurarBackupComIntegridadeUseCase(localFileName = nomeArquivo)) {
                is RestaurarBackupComIntegridadeUseCase.Resultado.Sucesso -> {
                    _eventos.emit(BackupEvent.MostrarMensagem("Backup restaurado com sucesso!"))
                    carregarEstatisticas()
                }

                is RestaurarBackupComIntegridadeUseCase.Resultado.Erro -> {
                    _eventos.emit(BackupEvent.MostrarMensagem("Erro na restauração: ${res.mensagem}"))
                }
            }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun testarIntegridadeLocal(nomeArquivo: String) {
        viewModelScope.launch {
            val backup = _uiState.value.backupsLocais.find { it.nome == nomeArquivo }
            if (backup == null) {
                _eventos.emit(BackupEvent.MostrarMensagem("Arquivo não encontrado"))
                return@launch
            }
            val result = testarIntegridadeBackupUseCase(backup.caminho)
            if (result.isSuccess) {
                _eventos.emit(BackupEvent.MostrarMensagem("Backup íntegro! Pronto para uso."))
            } else {
                _eventos.emit(BackupEvent.MostrarMensagem("Atenção: Este arquivo parece estar corrompido."))
            }
        }
    }

    private fun deslogarGoogle() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "deslogar_google") }
            cloudBackupRepository.desconectarConta()
                .onSuccess {
                    preferencesDataStore.salvarBackup(
                        backupAutomaticoAtivo = false,
                        backupNuvemAtivo = false,
                        contaGoogle = ""
                    )
                    cancelarBackupNuvem()
                    _uiState.update {
                        it.copy(
                            isGoogleAutenticado = false,
                            contaGoogle = null,
                            backupNuvemAtivo = false,
                            backupsNuvem = emptyList()
                        )
                    }
                    _eventos.emit(BackupEvent.MostrarMensagem("Conta Google desconectada"))
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao desconectar: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun excluirBackupLocal(nomeArquivo: String) {
        viewModelScope.launch {
            backupRepository.excluirBackupLocal(nomeArquivo)
                .onSuccess {
                    _eventos.emit(BackupEvent.MostrarMensagem("Backup excluído"))
                    carregarEstatisticas()
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao excluir: ${e.message}")) }
        }
    }

    private fun excluirTodosBackupsLocais() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessando = true,
                    operacaoAtual = "excluir_todos_locais"
                )
            }
            backupRepository.excluirTodosBackupsLocais()
                .onSuccess {
                    _eventos.emit(BackupEvent.MostrarMensagem("Todos os backups locais foram excluídos"))
                    carregarEstatisticas()
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao excluir todos: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun excluirBackupNuvem(fileId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_nuvem") }
            cloudBackupRepository.excluirBackupNuvem(fileId)
                .onSuccess {
                    _eventos.emit(BackupEvent.MostrarMensagem("Backup removido da nuvem"))
                    carregarBackupsNuvem()
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao excluir da nuvem: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }

    private fun excluirTodosBackupsNuvem() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessando = true, operacaoAtual = "excluir_todos_nuvem") }
            cloudBackupRepository.excluirTodosBackupsNuvem()
                .onSuccess {
                    _eventos.emit(BackupEvent.MostrarMensagem("Todos os backups da nuvem foram excluídos"))
                    carregarBackupsNuvem()
                }
                .onFailure { e -> _eventos.emit(BackupEvent.MostrarMensagem("Erro ao excluir todos da nuvem: ${e.message}")) }
            _uiState.update { it.copy(isProcessando = false, operacaoAtual = null) }
        }
    }
}
