package br.com.tlmacedo.meuponto.presentation.screen.relatorios

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.ads.rememberAdsInterstitialManager
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import java.time.format.DateTimeFormatter
import java.util.Locale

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

    val mesFormatter = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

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

                    // Abrir o relatório automaticamente após gerar
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(event.uri, event.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(intent, "Abrir Relatório")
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
                title = "Relatórios",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Escolha o período",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            // Seletor de Mês
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { viewModel.onAction(RelatoriosAction.AlterarMes(-1)) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBackIos, null)
                }

                Text(
                    text = uiState.mesSelecionado.format(mesFormatter)
                        .replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                IconButton(onClick = { viewModel.onAction(RelatoriosAction.AlterarMes(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null)
                }
            }

            Spacer(Modifier.height(48.dp))

            // Opções de Exportação
            Text(
                text = "Formatos disponíveis",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val fileName = "Espelho_Ponto_${uiState.mesSelecionado}.pdf"
                    pdfLauncher.launch(fileName)
                },
                enabled = !uiState.isExportando
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Description,
                        null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Espelho de Ponto (PDF)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Relatório oficial formatado para impressão.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (uiState.isExportando) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Default.FileDownload, null)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val fileName = "Ponto_${uiState.mesSelecionado}.csv"
                    csvLauncher.launch(fileName)
                },
                enabled = !uiState.isExportando
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.FileDownload,
                        null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Exportar CSV", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Ideal para abrir no Excel ou Planilhas Google.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (uiState.isExportando) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Default.FileDownload, null)
                    }
                }
            }
        }
    }
}
