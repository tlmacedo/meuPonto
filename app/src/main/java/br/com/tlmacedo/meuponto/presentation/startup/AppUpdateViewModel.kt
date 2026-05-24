package br.com.tlmacedo.meuponto.presentation.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.datastore.update.AppUpdateDataStore
import br.com.tlmacedo.meuponto.data.update.AppUpdateChecker
import br.com.tlmacedo.meuponto.data.update.AppUpdateSource
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val checkedAtMillis: Long? = null
)

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val appUpdateChecker: AppUpdateChecker,
    private val appUpdateDataStore: AppUpdateDataStore
) : ViewModel() {

    private val _manualUpdateCheck = MutableStateFlow(ManualUpdateCheckUiState())
    val manualUpdateCheck: StateFlow<ManualUpdateCheckUiState> = _manualUpdateCheck.asStateFlow()

    val updateAlert = appUpdateDataStore.state
        .map { state ->
            if (state.deveMostrarAlerta && state.availableVersionCode != null) {
                AppUpdateAlertUiState(
                    versionCode = state.availableVersionCode,
                    versionName = state.availableVersionName
                        ?: "versão ${state.availableVersionCode}"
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

    private fun sourceLabel(source: AppUpdateSource): String {
        return when (source) {
            AppUpdateSource.PLAY_STORE -> "Play Store"
            AppUpdateSource.REMOTE_CONFIG -> "Firebase Remote Config"
            AppUpdateSource.DEFAULT -> "Configuração padrão do app"
            AppUpdateSource.ERROR -> "Erro na verificação"
        }
    }

    private fun detalhesVerificacao(
        source: AppUpdateSource,
        checkedVersionCode: Int?,
        checkedVersionName: String?
    ): String {
        val fonte = sourceLabel(source)
        val versao = if (checkedVersionCode != null) {
            val nome =
                checkedVersionName?.takeIf { it.isNotBlank() } ?: "versão $checkedVersionCode"
            "$nome (build $checkedVersionCode)"
        } else {
            "não informada"
        }

        return "Fonte: $fonte\nVersão detectada: $versao"
    }

    fun verificarAtualizacaoAgora() {
        viewModelScope.launch {
            val resultado = appUpdateChecker.verificarAtualizacaoDisponivel()

            if (resultado.errorMessage != null) {
                return@launch
            }

            if (resultado.updateAvailable && resultado.availableVersionCode != null) {
                appUpdateDataStore.salvarAtualizacaoDisponivel(
                    versionCode = resultado.availableVersionCode,
                    versionName = resultado.availableVersionName
                )
            } else {
                appUpdateDataStore.salvarSemAtualizacaoDisponivel()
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
                val source = resultado.source
                val sourceLabel = sourceLabel(source)

                if (resultado.errorMessage != null) {
                    val detalhes = detalhesVerificacao(
                        source = source,
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName
                    )

                    _manualUpdateCheck.value = ManualUpdateCheckUiState(
                        errorMessage = "${resultado.errorMessage}\n\n$detalhes",
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName,
                        sourceLabel = sourceLabel,
                        checkedAtMillis = checkedAtMillis
                    )
                    return@onSuccess
                }

                if (resultado.updateAvailable && resultado.availableVersionCode != null) {
                    appUpdateDataStore.salvarAtualizacaoDisponivel(
                        versionCode = resultado.availableVersionCode,
                        versionName = resultado.availableVersionName
                    )

                    _manualUpdateCheck.value = ManualUpdateCheckUiState(
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName,
                        sourceLabel = sourceLabel,
                        checkedAtMillis = checkedAtMillis
                    )
                } else {
                    appUpdateDataStore.salvarSemAtualizacaoDisponivel()

                    val detalhes = detalhesVerificacao(
                        source = source,
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName
                    )

                    _manualUpdateCheck.value = ManualUpdateCheckUiState(
                        noUpdateMessage = "Você já está usando a versão mais recente disponível.\n\n$detalhes",
                        checkedVersionCode = resultado.checkedVersionCode,
                        checkedVersionName = resultado.checkedVersionName,
                        sourceLabel = sourceLabel,
                        checkedAtMillis = checkedAtMillis
                    )
                }
            }.onFailure {
                _manualUpdateCheck.value = ManualUpdateCheckUiState(
                    errorMessage = "Não foi possível verificar atualizações agora. Verifique sua conexão e tente novamente.",
                    sourceLabel = "Erro na verificação",
                    checkedAtMillis = System.currentTimeMillis()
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
