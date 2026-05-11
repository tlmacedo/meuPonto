package br.com.tlmacedo.meuponto.presentation.components.ads

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Host responsável por aplicar a regra Free/Premium antes de renderizar o banner.
 *
 * Premium ativo:
 * - não compõe o AdView;
 * - não reserva espaço residual no layout.
 */
@Composable
fun AdBannerHost(
    modifier: Modifier = Modifier,
    viewModel: AdsViewModel = hiltViewModel()
) {
    val podeExibirAnuncios by viewModel.podeExibirAnuncios.collectAsStateWithLifecycle()

    AnimatedVisibility(
        visible = podeExibirAnuncios,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        AdBannerComposable(modifier = modifier)
    }
}
