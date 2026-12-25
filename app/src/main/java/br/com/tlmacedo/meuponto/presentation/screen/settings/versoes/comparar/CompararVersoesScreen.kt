package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes.comparar

import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

@Composable
fun CompararVersoesScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompararVersoesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CompararVersoesContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun CompararVersoesContent(
    uiState: CompararVersoesUiState,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.config_comparar_versoes),
                subtitle = uiState.empregoApelido?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        modifier = modifier
    ) { paddingValues ->
        CompararVersoesCorpo(uiState = uiState, modifier = Modifier.padding(paddingValues))
    }
}

/**
 * Corpo sem scaffold nem Hilt (testável e capturável). Tela só de leitura.
 * [secoesAbertasInicial] define quais seções (por índice) começam abertas.
 */
@Composable
internal fun CompararVersoesCorpo(
    uiState: CompararVersoesUiState,
    modifier: Modifier = Modifier,
    secoesAbertasInicial: Set<Int> = setOf(0, 1)
) {
    val v1 = uiState.versao1
    val v2 = uiState.versao2
    when {
        uiState.isLoading -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                CartaoNeutroComparar {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }
            }
        }

        // Sem versões e sem mensagem (antes ficava em branco): tratado como erro, para a tela nunca ficar vazia.
        uiState.errorMessage != null || v1 == null || v2 == null -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                CartaoErroComparacao(uiState.errorMessage ?: stringResource(R.string.config_nao_foi_possivel_carregar_as_versoes))
            }
        }

        else -> {
            val secoes = montarSecoesComparacao(LocalContext.current.resources, v1, v2)
            var abertas by rememberSaveable { mutableStateOf(secoesAbertasInicial.toList()) }
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { CabecalhoComparacao(v1, v2, secoes.sumOf { it.diferencas }) }
                item {
                    CartaoNeutroComparar {
                        Column {
                            secoes.forEachIndexed { i, secao ->
                                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SecaoComparacao(
                                    secao = secao,
                                    expandida = i in abertas,
                                    onAlternar = {
                                        abertas = if (i in abertas) abertas - i else abertas + i
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
