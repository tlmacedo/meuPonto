package br.com.tlmacedo.meuponto.presentation.screen.assinatura

import android.app.Activity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold

/**
 * Paywall completo para assinatura premium. Planos, preços e destaque vêm do Google Play Billing
 * (`ProdutoAssinatura`); nada é fixo na tela.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssinaturaScreen(
    onNavigateBack: () -> Unit,
    viewModel: AssinaturaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                logo = rememberEmpregoAtivoBarra().logo,
                title = stringResource(R.string.assinatura_titulo),
                subtitle = stringResource(R.string.assinatura_subtitulo),
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        AssinaturaCorpo(
            uiState = uiState,
            // A compra exige uma Activity (fluxo do Google Play) e é bloqueada com Premium ativo.
            comprarHabilitado = activity != null && !uiState.isPremiumAtivo,
            onComprar = { produto ->
                activity?.let { viewModel.onAction(AssinaturaAction.Comprar(it, produto)) }
            },
            onRestaurar = { viewModel.onAction(AssinaturaAction.Restaurar) },
            modifier = Modifier.padding(padding)
        )
    }
}
