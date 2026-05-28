// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold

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
                title = "Gráficos",
                subtitle = (state.apelidoEmprego ?: state.nomeEmprego)?.uppercase(),
                logo = state.logoEmprego,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    IconButton(onClick = onIrParaHoje) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Voltar para hoje"
                        )
                    }
                }
            )
        },
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPeriodoAnterior) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronLeft,
                                contentDescription = "Período anterior"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.modoPeriodo.titulo,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                            state.periodo?.let {
                                Text(
                                    text = "${it.inicio.formatarDataCurta()} até ${it.fim.formatarDataCurta()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(onClick = onProximoPeriodo) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "Próximo período"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GraficosModeToggle(
                            state = state,
                            onSelecionarModo = onSelecionarModo
                        )
                    }

                    GraficosTipoDropdown(
                        selecionado = state.tipoGrafico,
                        onSelecionar = onSelecionarTipo
                    )
                }
            }

            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GraficoPrincipalCard(
                        state = state,
                        onSelecionarPonto = onSelecionarPonto,
                        onPontoAnterior = onPontoAnterior,
                        onProximoPonto = onPontoProximo
                    )

                    // Loading overlay when switching chart type
                    AnimatedVisibility(
                        visible = state.carregandoTipo,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.matchParentSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Carregando ${state.tipoGrafico.titulo.lowercase()}…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
