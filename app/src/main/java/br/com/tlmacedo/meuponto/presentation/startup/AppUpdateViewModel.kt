package br.com.tlmacedo.meuponto.presentation.startup

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.data.local.datastore.update.AppUpdateDataStore
import br.com.tlmacedo.meuponto.data.update.AppUpdateChecker
import br.com.tlmacedo.meuponto.data.update.AppUpdateSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppUpdateAlertUiState(
    val versionCode: Int,
    val versionName: String
)

data class ManualUpdateCheckUiState(
    val isChecking: Boolean = false,
    val noUpdateMessage: String? = null,
    val errorMessage: String? = null,
    val checkedVersionCode: Int? = null,
    val checkedVersionName: String? = null,
    val sourceLabel: String? = null,
    val checkedAtMillis: Long? = null,
    val canOpenPlayStore: Boolean = false
)

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appUpdateChecker: AppUpdateChecker,
    private val appUpdateDataStore: AppUpdateDataStore
) : ViewModel() {

    private val _manualUpdateCheck = MutableStateFlow(ManualUpdateCheckUiState())
    val manualUpdateCheck: StateFlow<ManualUpdateCheckUiState> = _manualUpdateCheck.asStateFlow()

    /**
     * Estado persistido da última verificação de atualização, lido do DataStore.
     * Disponível imediatamente ao abrir o app, mesmo antes de qualquer check manual.
     * A tela usa este valor quando [manualUpdateCheck] ainda não tem dados da sessão atual.
     */
    val persistedUpdateInfo: StateFlow<ManualUpdateCheckUiState> = appUpdateDataStore.state
        .map { s ->
            ManualUpdateCheckUiState(
                checkedAtMillis    = s.checkedAtMillis.takeIf { it > 0L },
                sourceLabel        = s.lastCheckSourceLabel,
                checkedVersionCode = s.lastCheckVersionCode,
                checkedVersionName = s.lastCheckVersionName
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ManualUpdateCheckUiState()
        )

    val updateAlert = appUpdateDataStore.state
        .map { state ->
            if (state.deveMostrarAlerta && state.availableVersionCode != null) {
                AppUpdateAlertUiState(
                    versionCode = state.availableVersionCode,
                    versionName = state.availableVersionName
                        ?: context.getString(R.string.atualizacao_versao_numero, state.availableVersionCode)
                )
            } else {
                null
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private fun sourceLabel(source: AppUpdateSource): String = when (source) {
        AppUpdateSource.PLAY_STORE    -> "Play Store"
        AppUpdateSource.REMOTE_CONFIG -> "Firebase Remote Config"
        AppUpdateSource.ERROR         -> "Erro na verificação"
    }

    fun verificarAtualizacaoAgora() {
        viewModelScope.launch {
            val resultado = appUpdateChecker.verificarAtualizacaoDisponivel()
            val label = sourceLabel(resultado.source)

            if (resultado.errorMessage != null) {
                // Persiste o timestamp mesmo em caso de erro, para registrar a tentativa.
                appUpdateDataStore.salvarResultadoVerificacao(sourceLabel = label)
                return@launch
            }

            if (resultado.updateAvailable && resultado.availableVersionCode != null) {
                appUpdateDataStore.salvarAtualizacaoDisponivel(
                    versionCode = resultado.availableVersionCode,
                    versionName = resultado.availableVersionName,
                    sourceLabel = label
                )
            } else {
                appUpdateDataStore.salvarSemAtualizacaoDisponivel(
                    sourceLabel        = label,
                    checkedVersionCode = resultado.checkedVersionCode,
                    checkedVersionName = resultado.checkedVersionName
                )
            }
        }
    }

    fun buscarAtualizacaoManual() {
        viewModelScope.launch {
            _manualUpdateCheck.value = ManualUpdateCheckUiState(isChecking = true)

            runCatching {
                appUpdateChecker.verificarAtualizacaoDisponivel()
            }.onSuccess { resultado ->
                val checkedAtMillis = System.currentTimeMillis()
                val source          = resultado.source
                val label           = sourceLabel(source)

                if (resultado.errorMessage != null) {
                    // Persiste o timestamp para que o card "Última verificação" fique
                    // atualizado mesmo quando ambas as fontes falham.
                    appUpdateDataStore.salvarResultadoVerificacao(
                        sourceLabel        = label,
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName
                    )

                    _manualUpdateCheck.value = ManualUpdateCheckUiState(
                        errorMessage       = resultado.errorMessage,
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName,
                        sourceLabel        = label,
                        checkedAtMillis    = checkedAtMillis,
                        canOpenPlayStore   = source == AppUpdateSource.PLAY_STORE ||
                                source == AppUpdateSource.ERROR
                    )
                    return@onSuccess
                }

                if (resultado.updateAvailable && resultado.availableVersionCode != null) {
                    appUpdateDataStore.salvarAtualizacaoDisponivel(
                        versionCode = resultado.availableVersionCode,
                        versionName = resultado.availableVersionName,
                        sourceLabel = label
                    )

                    _manualUpdateCheck.value = ManualUpdateCheckUiState(
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName,
                        sourceLabel        = label,
                        checkedAtMillis    = checkedAtMillis
                    )
                } else {
                    appUpdateDataStore.salvarSemAtualizacaoDisponivel(
                        sourceLabel        = label,
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName
                    )

                    val versaoInfo = if (resultado.checkedVersionCode != null) {
                        val nome = resultado.checkedVersionName
                            ?.takeIf { it.isNotBlank() }
                            ?: context.getString(R.string.atualizacao_versao_numero, resultado.checkedVersionCode)
                        " ($nome)"
                    } else ""

                    _manualUpdateCheck.value = ManualUpdateCheckUiState(
                        noUpdateMessage    = context.getString(R.string.atualizacao_ja_na_recente, versaoInfo),
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName,
                        sourceLabel        = label,
                        checkedAtMillis    = checkedAtMillis
                    )
                }
            }.onFailure {
                val checkedAtMillis = System.currentTimeMillis()
                appUpdateDataStore.salvarResultadoVerificacao(
                    sourceLabel = "Erro na verificação"
                )
                _manualUpdateCheck.value = ManualUpdateCheckUiState(
                    errorMessage     = context.getString(R.string.atualizacao_nao_foi_possivel),
                    sourceLabel      = "Erro na verificação",
                    checkedAtMillis  = checkedAtMillis,
                    canOpenPlayStore = true
                )
            }
        }
    }

    fun limparResultadoBuscaManual() {
        _manualUpdateCheck.value = ManualUpdateCheckUiState()
    }

    fun marcarAlertaAtualizacaoExibido(versionCode: Int) {
        viewModelScope.launch {
            if (versionCode > BuildConfig.VERSION_CODE) {
                appUpdateDataStore.marcarAlertaExibido(versionCode)
            }
        }
    }
}
