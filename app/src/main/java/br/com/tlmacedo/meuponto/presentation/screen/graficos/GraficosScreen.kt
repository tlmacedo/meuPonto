// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

@Composable
fun GraficosRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GraficosViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    GraficosScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onSelecionarTipo = viewModel::selecionarTipo,
        onSelecionarModo = viewModel::selecionarModoPeriodo,
        onSelecionarPonto = viewModel::selecionarPonto,
        onPontoAnterior = viewModel::irParaPontoAnterior,
        onPontoProximo = viewModel::irParaProximoPonto,
        onPeriodoAnterior = viewModel::periodoAnterior,
        onProximoPeriodo = viewModel::proximoPeriodo,
        onIrParaHoje = viewModel::irParaHoje,
        modifier = modifier
    )
}

@Composable
fun GraficosScreen(
    state: GraficosUiState,
    onNavigateBack: () -> Unit,
    onSelecionarTipo: (TipoGraficoUi) -> Unit,
    onSelecionarModo: (ModoPeriodoGraficoUi) -> Unit,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    onPontoAnterior: () -> Unit,
    onPontoProximo: () -> Unit,
    onPeriodoAnterior: () -> Unit,
    onProximoPeriodo: () -> Unit,
    onIrParaHoje: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedScaffold(
        showAdBanner = true,
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.graf_titulo),
                subtitle = (state.apelidoEmprego ?: state.nomeEmprego)?.uppercase(),
                logo = state.logoEmprego,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    IconButton(onClick = onIrParaHoje) {
                        Icon(
                            imageVector = IconesApp.Reiniciar,
                            contentDescription = stringResource(R.string.graf_voltar_hoje)
                        )
                    }
                }
            )
        },
        modifier = modifier
    ) { paddingValues ->
        GraficosConteudo(
            state = state,
            onSelecionarTipo = onSelecionarTipo,
            onSelecionarModo = onSelecionarModo,
            onSelecionarPonto = onSelecionarPonto,
            onPontoAnterior = onPontoAnterior,
            onPontoProximo = onPontoProximo,
            onPeriodoAnterior = onPeriodoAnterior,
            onProximoPeriodo = onProximoPeriodo,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

/**
 * Corpo da tela (sem Hilt, sem scaffold): cartão de controles e cartão do gráfico. Extraído para as capturas
 * Roborazzi; rolagem, toque e arrasto do gráfico seguem como antes.
 */
@Composable
internal fun GraficosConteudo(
    state: GraficosUiState,
    onSelecionarTipo: (TipoGraficoUi) -> Unit,
    onSelecionarModo: (ModoPeriodoGraficoUi) -> Unit,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    onPontoAnterior: () -> Unit,
    onPontoProximo: () -> Unit,
    onPeriodoAnterior: () -> Unit,
    onProximoPeriodo: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GraficosControlesCartao(
                state = state,
                onSelecionarModo = onSelecionarModo,
                onSelecionarTipo = onSelecionarTipo,
                onPeriodoAnterior = onPeriodoAnterior,
                onProximoPeriodo = onProximoPeriodo
            )
        }

        item {
            GraficoPrincipalCard(
                state = state,
                onSelecionarPonto = onSelecionarPonto,
                onPontoAnterior = onPontoAnterior,
                onProximoPonto = onPontoProximo
            )
        }
    }
}
