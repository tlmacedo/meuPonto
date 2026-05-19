package br.com.tlmacedo.meuponto.presentation.screen.comprovante

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.presentation.components.FotoPontoModal
import java.time.format.DateTimeFormatter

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
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    ponto?.let { p ->
        FotoPontoModal(
            tipoDescricao = "Comprovante",
            subtitulo = "${p.hora.format(timeFormatter)} • ${p.dataHora.format(dateFormatter)}",
            fotoPath = p.fotoComprovantePath,
            onDismiss = onNavigateBack,
            onSalvarFoto = { path -> viewModel.salvarFoto(p.id, path) }
        )
    }
}
