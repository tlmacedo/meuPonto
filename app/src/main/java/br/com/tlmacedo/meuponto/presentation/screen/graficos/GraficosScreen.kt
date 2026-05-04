// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold

/**
 * Rota da tela de gráficos.
 *
 * Mantém o padrão visual do projeto:
 * - ThemedScaffold;
 * - MeuPontoTopBar;
 * - MaterialTheme;
 * - componentes desacoplados.
 */
@Composable
fun GraficosRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GraficosViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    GraficosScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onSelecionarTipo = viewModel::selecionarTipo,
        onSelecionarModo = viewModel::selecionarModoPeriodo,
        onSelecionarPonto = viewModel::selecionarPonto,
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
    onPeriodoAnterior: () -> Unit,
    onProximoPeriodo: () -> Unit,
    onIrParaHoje: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrarTipoSheet by remember { mutableStateOf(false) }

    if (mostrarTipoSheet) {
        TipoGraficoBottomSheet(
            selecionado = state.tipoGrafico,
            onDismiss = { mostrarTipoSheet = false },
            onSelecionar = {
                onSelecionarTipo(it)
                mostrarTipoSheet = false
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Gráficos",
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
                GraficosResumoHeader(state = state)
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onPeriodoAnterior) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronLeft,
                                contentDescription = "Período anterior"
                            )
                        }

                        Column {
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

                    GraficosPeriodoControls(
                        state = state,
                        onSelecionarModo = onSelecionarModo
                    )
                }
            }

            item {
                GraficosTipoChips(
                    selecionado = state.tipoGrafico,
                    onSelecionar = onSelecionarTipo
                )
            }

            item {
                GraficoPrincipalCard(
                    state = state,
                    onSelecionarPonto = onSelecionarPonto,
                    onAbrirTipo = { mostrarTipoSheet = true }
                )
            }

            item {
                FilledTonalButton(
                    onClick = { mostrarTipoSheet = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Escolher outro gráfico")
                }
            }
        }
    }
}
