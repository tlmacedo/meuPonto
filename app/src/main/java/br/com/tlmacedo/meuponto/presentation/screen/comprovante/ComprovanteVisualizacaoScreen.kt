package br.com.tlmacedo.meuponto.presentation.screen.comprovante

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.presentation.components.FotoPontoModal

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ComprovanteVisualizacaoScreen(
    pontoId: Long,
    viewModel: ComprovanteVisualizacaoViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onNavigateBack: () -> Unit
) {
    val ponto by viewModel.ponto.collectAsState()

    ponto?.let { p ->
        FotoPontoModal(
            ponto = p,
            tipoDescricao = "Comprovante",
            fotoPath = p.fotoComprovantePath,
            onDismiss = onNavigateBack,
            onSalvarFoto = { id, path -> viewModel.salvarFoto(id, path) }
        )
    }
}
