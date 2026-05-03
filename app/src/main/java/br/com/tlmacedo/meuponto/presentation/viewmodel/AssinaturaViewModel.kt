// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/viewmodel/AssinaturaViewModel.kt
package br.com.tlmacedo.meuponto.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.assinatura.AssinaturaUsuario
import br.com.tlmacedo.meuponto.domain.usecase.assinatura.ObservarAssinaturaUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AssinaturaViewModel(
    private val observarAssinaturaUseCase: ObservarAssinaturaUseCase
) : ViewModel() {

    private val _assinatura = MutableStateFlow<AssinaturaUsuario?>(null)
    val assinatura: StateFlow<AssinaturaUsuario?> = _assinatura

    init {
        viewModelScope.launch {
            observarAssinaturaUseCase().collect {
                _assinatura.value = it
            }
        }
    }

    fun isPremium(): Boolean {
        return _assinatura.value?.isPremiumAtivo == true
    }
}