// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/relatorios/RelatoriosScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.relatorios

import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarRelatorioMensalUseCase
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
                text = "Tipo de relatório",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TipoRelatorioCard(
                    modifier = Modifier.weight(1f),
                    titulo = "Período RH",
                    descricao = "Gera por competência usando a data de fechamento do RH.",
                    selecionado = uiState.isPeriodoRhSelecionado,
                    icon = {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        viewModel.onAction(
                            RelatoriosAction.AlterarTipoRelatorio(
                                GerarRelatorioMensalUseCase.TipoRelatorio.PERIODO_RH
                            )
                        )
                    }
                )

                TipoRelatorioCard(
                    modifier = Modifier.weight(1f),
                    titulo = "Ciclo",
                    descricao = "Gera pelo ciclo atual do banco de horas.",
                    selecionado = uiState.isCicloSelecionado,
                    icon = {
                        Icon(
                            Icons.Default.Loop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        viewModel.onAction(
                            RelatoriosAction.AlterarTipoRelatorio(
                                GerarRelatorioMensalUseCase.TipoRelatorio.CICLO_BANCO_HORAS
                            )
                        )
                    }
                )
            }

            Spacer(Modifier.height(24.dp))

            if (uiState.isPeriodoRhSelecionado) {
                Text(
                    text = "Competência",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { viewModel.onAction(RelatoriosAction.AlterarMes(-1)) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBackIos,
                            contentDescription = "Mês anterior"
                        )
                    }

                    Text(
                        text = uiState.mesSelecionado.format(mesFormatter)
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    IconButton(onClick = { viewModel.onAction(RelatoriosAction.AlterarMes(1)) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Próximo mês"
                        )
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Ciclo atual do banco de horas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "O período será calculado pela configuração vigente do emprego. O relatório vai até hoje quando o ciclo ainda estiver aberto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            Text(
                text = "Formatos disponíveis",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val sufixo = if (uiState.isPeriodoRhSelecionado) {
                        uiState.mesSelecionado.toString()
                    } else {
                        "ciclo_atual"
                    }
                    pdfLauncher.launch("Espelho_Ponto_$sufixo.pdf")
                },
                enabled = !uiState.isExportando
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Espelho de Ponto (PDF)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Inclui real, considerado, abono, total considerado e saldo.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (uiState.isExportandoPdf) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Default.FileDownload, contentDescription = null)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val sufixo = if (uiState.isPeriodoRhSelecionado) {
                        uiState.mesSelecionado.toString()
                    } else {
                        "ciclo_atual"
                    }
                    csvLauncher.launch("Ponto_$sufixo.csv")
                },
                enabled = !uiState.isExportando
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Exportar CSV", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Ideal para conferir a contabilidade no Excel ou Planilhas Google.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (uiState.isExportandoCsv) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Default.FileDownload, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun TipoRelatorioCard(
    modifier: Modifier = Modifier,
    titulo: String,
    descricao: String,
    selecionado: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    // A seleção troca de cor com transição curta, sem salto entre os dois cartões.
    val corBorda by animateColorAsState(
        if (selecionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(200),
        label = "bordaTipoRelatorio"
    )
    val corFundo by animateColorAsState(
        if (selecionado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(200),
        label = "fundoTipoRelatorio"
    )
    val border = BorderStroke(if (selecionado) 2.dp else 1.dp, corBorda)
    val colors = CardDefaults.cardColors(containerColor = corFundo)

    Card(
        modifier = modifier,
        onClick = onClick,
        border = border,
        colors = colors
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon()
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = descricao,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
