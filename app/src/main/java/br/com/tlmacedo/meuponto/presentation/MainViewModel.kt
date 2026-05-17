package br.com.tlmacedo.meuponto.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.local.datastore.PreferenciasGlobaisDataStore
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel global para gerenciar o estado do aplicativo que deve persistir
 * entre diferentes telas, como o tema selecionado.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val preferencesDataStore: PreferenciasGlobaisDataStore,
) : ViewModel() {

    private val _temImportacaoPendente = MutableStateFlow(false)
    val temImportacaoPendente: StateFlow<Boolean> = _temImportacaoPendente.asStateFlow()

    init {
        viewModelScope.launch {
            _temImportacaoPendente.value = preferencesDataStore.obterImportacaoPendente() != null
        }
    }

    private val _oauthDeepLink = MutableSharedFlow<Uri>(extraBufferCapacity = 1)
    val oauthDeepLink: SharedFlow<Uri> = _oauthDeepLink.asSharedFlow()

    fun onOAuthDeepLink(uri: Uri) {
        viewModelScope.launch { _oauthDeepLink.emit(uri) }
    }

    private val _widgetRegistrarPonto = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val widgetRegistrarPonto: SharedFlow<Unit> = _widgetRegistrarPonto.asSharedFlow()

    fun onWidgetRegistrarPonto() {
        viewModelScope.launch { _widgetRegistrarPonto.emit(Unit) }
    }

    val corDinamica: StateFlow<Boolean> = preferenciasRepository.observarCorDinamica()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    /**
     * Observa o tema configurado nas preferências.
     */
    val tema: StateFlow<String> = preferenciasRepository.observarTema()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "system"
        )

    /**
     * Determina se é a primeira execução.
     * Considera 'true' apenas se:
     * 1. A flag de onboarding não estiver concluída nas preferências.
     * 2. NÃO existirem empregos cadastrados no banco de dados.
     */
    val isPrimeiraExecucao: StateFlow<Boolean> = combine(
        preferenciasRepository.observarPrimeiraExecucao(),
        empregoRepository.observarTodos().map { it.isEmpty() }
    ) { flagPref, semEmpregos ->
        flagPref && semEmpregos
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )
}
