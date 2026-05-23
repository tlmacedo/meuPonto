package br.com.tlmacedo.meuponto.presentation.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.BuildConfig
import br.com.tlmacedo.meuponto.data.local.datastore.update.AppUpdateDataStore
import br.com.tlmacedo.meuponto.data.update.AppUpdateChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppUpdateAlertUiState(
    val versionCode: Int,
    val versionName: String
)

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val appUpdateChecker: AppUpdateChecker,
    private val appUpdateDataStore: AppUpdateDataStore
) : ViewModel() {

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

    fun verificarAtualizacaoAgora() {
        viewModelScope.launch {
            val resultado = appUpdateChecker.verificarAtualizacaoDisponivel()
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

    fun marcarAlertaAtualizacaoExibido(versionCode: Int) {
        viewModelScope.launch {
            if (versionCode > BuildConfig.VERSION_CODE) {
                appUpdateDataStore.marcarAlertaExibido(versionCode)
            }
        }
    }
}
