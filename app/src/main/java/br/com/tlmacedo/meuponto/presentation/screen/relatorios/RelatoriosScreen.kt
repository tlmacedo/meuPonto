// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/relatorios/RelatoriosScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.relatorios

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.ads.rememberAdsInterstitialManager
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatoriosScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: RelatoriosViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val (interstitialManager, podeExibirInterstitial) = rememberAdsInterstitialManager()
    val interstitialManagerAtual by rememberUpdatedState(interstitialManager)
    val podeExibirInterstitialAtual by rememberUpdatedState(podeExibirInterstitial)

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let {
            val outputStream = context.contentResolver.openOutputStream(it)
            if (outputStream != null) {
                viewModel.onAction(RelatoriosAction.ExportarPDF(outputStream, it))
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let {
            val outputStream = context.contentResolver.openOutputStream(it)
            if (outputStream != null) {
                viewModel.onAction(RelatoriosAction.ExportarCSV(outputStream, it))
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { event ->
            when (event) {
                is RelatoriosEvent.MostrarMensagem -> snackbarHostState.showSnackbar(event.mensagem)
                is RelatoriosEvent.ExportacaoConcluida -> {
                    interstitialManagerAtual?.tentarExibir(
                        motivo = "relatorio_exportado",
                        podeExibirAnuncios = podeExibirInterstitialAtual
                    )

                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(event.uri, event.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(intent, context.getString(R.string.relatorios_abrir))
                    context.startActivity(chooser)
                }
            }
        }
    }

    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        showAdBanner = true,
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.relatorios_espelho),
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        RelatoriosConteudo(
            uiState = uiState,
            onTipoSelecionado = { viewModel.onAction(RelatoriosAction.AlterarTipoRelatorio(it)) },
            onMesAnterior = { viewModel.onAction(RelatoriosAction.AlterarMes(-1)) },
            onMesSeguinte = { viewModel.onAction(RelatoriosAction.AlterarMes(1)) },
            onExportarPdf = { pdfLauncher.launch("Espelho_Ponto_${sufixoArquivo(uiState)}.pdf") },
            onExportarCsv = { csvLauncher.launch("Ponto_${sufixoArquivo(uiState)}.csv") },
            modifier = Modifier.padding(paddingValues)
        )
    }
}

/** Sufixo do nome do arquivo exportado: a competência no Período RH ou "ciclo_atual" no Ciclo. */
private fun sufixoArquivo(uiState: RelatoriosUiState): String =
    if (uiState.isPeriodoRhSelecionado) uiState.mesSelecionado.toString() else "ciclo_atual"
