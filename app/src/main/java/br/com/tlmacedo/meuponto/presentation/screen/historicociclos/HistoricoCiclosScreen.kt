// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/historicociclos/HistoricoCiclosScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.historicociclos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.LoadingIndicator
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/**
 * Tela de Histórico de Ciclos do Banco de Horas.
 *
 * Exibe todos os ciclos do banco de horas, incluindo o ciclo atual
 * e os ciclos históricos (já fechados).
 *
 * @param onNavigateBack Callback para voltar à tela anterior
 * @param viewModel ViewModel da tela
 *
 * @author Thiago
 * @since 9.0.0
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoricoCiclosScreen(
    onNavigateBack: () -> Unit,
    viewModel: HistoricoCiclosViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparErro()
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.ciclos_titulo),
                subtitle = uiState.empregoApelido.ifEmpty { uiState.empregoNome }.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        HistoricoCiclosCorpo(
            uiState = uiState,
            onToggleCiclo = viewModel::toggleCicloExpandido,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

/**
 * Corpo da tela sem Hilt/Scaffold (também usado nas capturas): carregando, vazio ou resumo + lista de ciclos.
 * Um ciclo aberto por vez; `key` e `cicloExpandido` continuam por índice, como antes.
 */
@Composable
internal fun HistoricoCiclosCorpo(
    uiState: HistoricoCiclosUiState,
    onToggleCiclo: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        uiState.isLoading -> LoadingIndicator(modifier = modifier)

        !uiState.hasCiclos -> EstadoVazioCiclos(modifier = modifier)

        else -> LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxSize()
        ) {
            item(key = "resumo") {
                ResumoGeralCiclos(
                    totalCiclos = uiState.ciclos.size,
                    ciclosFechados = uiState.totalCiclosFechados,
                    empregoNome = uiState.empregoNome
                )
            }
            item(key = "ciclos") {
                CartaoNeutroCiclos {
                    uiState.ciclos.forEachIndexed { index, ciclo ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LinhaCiclo(
                            ciclo = ciclo,
                            isExpandido = uiState.cicloExpandido == index,
                            onToggleExpansao = { onToggleCiclo(index) },
                            extremos = uiState.extremosPorCiclo[index],
                            carregandoExtremos = index in uiState.carregandoExtremos
                        )
                    }
                }
            }
        }
    }
}

/** Cartão neutro padrão da tela (mesmo desenho do CartaoDoAno): superfície elevada com borda fina. */
@Composable
internal fun CartaoNeutroCiclos(
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        // A Surface empilha os filhos no mesmo lugar; a coluna põe um ciclo abaixo do outro (C-118).
        Column { conteudo() }
    }
}

/** Estado vazio em cartão neutro (só nesta tela; o EmptyState compartilhado não muda). */
@Composable
private fun EstadoVazioCiclos(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        CartaoNeutroCiclos {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp)
            ) {
                Icon(
                    imageVector = IconesApp.Historico,
                    contentDescription = null,
                    tint = acentoSecundario(),
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = stringResource(R.string.ciclos_vazio),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.ciclos_vazio_msg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
