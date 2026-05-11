package br.com.tlmacedo.meuponto.presentation.components.ads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.usecase.ads.PodeExibirAnunciosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel pequeno e reutilizável para hosts de anúncio.
 *
 * A regra vem do domínio para garantir:
 * - Free vê anúncio;
 * - Premium ativo não vê anúncio;
 * - decisão funciona offline via cache local da assinatura.
 */
@HiltViewModel
class AdsViewModel @Inject constructor(
    podeExibirAnunciosUseCase: PodeExibirAnunciosUseCase
) : ViewModel() {

    val podeExibirAnuncios: StateFlow<Boolean> = podeExibirAnunciosUseCase()
        .onEach { podeExibir ->
            Timber.d("AdsViewModel: podeExibirAnuncios=%s", podeExibir)
        }
        .catch { erro ->
            Timber.w(erro, "Falha ao observar regra de anúncios; anúncios ocultados por segurança.")
            emit(false)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )
}
