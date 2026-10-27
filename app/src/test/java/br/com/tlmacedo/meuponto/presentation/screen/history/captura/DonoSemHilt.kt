package br.com.tlmacedo.meuponto.presentation.screen.history.captura

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import br.com.tlmacedo.meuponto.presentation.components.ads.AdsViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Dono de ViewModels para os testes de tela do Histórico. O ThemedScaffold chama hiltViewModel()
 * (AdBannerHost), que exige uma Activity Hilt; este dono já traz um AdsViewModel falso no store e,
 * sem HasDefaultViewModelProviderFactory, o hiltViewModel() cai no store e devolve o falso.
 * Anúncios ficam desligados em debug.
 */
internal fun donoDeViewModelsSemHilt(): ViewModelStoreOwner = object : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore().also { store ->
        val falso = mockk<AdsViewModel>(relaxed = true) {
            every { podeExibirAnuncios } returns MutableStateFlow(false)
        }
        val fabrica = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = falso as T
        }
        ViewModelProvider(store, fabrica)[AdsViewModel::class.java]
    }
}
