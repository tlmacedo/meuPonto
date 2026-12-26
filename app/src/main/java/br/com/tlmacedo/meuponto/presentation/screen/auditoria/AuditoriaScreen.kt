// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/auditoria/AuditoriaScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.auditoria

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/**
 * Tela de Auditoria para visualizar histórico de alterações.
 *
 * @author Thiago
 * @since 11.0.0
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditoriaScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAssinatura: () -> Unit = {},
    viewModel: AuditoriaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { safeUri ->
            context.contentResolver.openOutputStream(safeUri)?.let { stream ->
                viewModel.salvarCsvEmStream(stream)
            }
        }
    }

    val recursos = context.resources
    LaunchedEffect(Unit) {
        viewModel.uiEvento.collect { evento ->
            when (evento) {
                AuditoriaUiEvento.SolicitarArquivoExportacao -> {
                    val nome = "auditoria_${LocalDate.now()}.csv"
                    csvLauncher.launch(nome)
                }

                AuditoriaUiEvento.ExportacaoConcluida ->
                    snackbarHostState.showSnackbar(recursos.getString(R.string.audit_exportacao_concluida))

                is AuditoriaUiEvento.MostrarMensagem ->
                    snackbarHostState.showSnackbar(evento.mensagem)
            }
        }
    }

    // Mostrar erros
    LaunchedEffect(uiState.mensagemErro) {
        uiState.mensagemErro?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(AuditoriaEvent.LimparMensagem)
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = stringResource(R.string.audit_titulo),
                subtitle = uiState.empregoApelido?.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    if (uiState.temLogs) {
                        IconButton(
                            onClick = { viewModel.solicitarExportacao() },
                            enabled = !uiState.isExportando
                        ) {
                            if (uiState.isExportando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = IconesApp.ExportarArquivo,
                                    contentDescription = stringResource(R.string.audit_exportar_csv)
                                )
                            }
                        }
                    }
                    if (uiState.filtroAtivo.temFiltrosAtivos) {
                        IconButton(onClick = { viewModel.onEvent(AuditoriaEvent.LimparFiltros) }) {
                            Icon(
                                imageVector = IconesApp.FiltroDesligado,
                                contentDescription = stringResource(R.string.audit_limpar_filtros)
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.onEvent(AuditoriaEvent.ToggleFiltros) }) {
                        Icon(
                            imageVector = IconesApp.Filtro,
                            contentDescription = stringResource(R.string.audit_filtros),
                            tint = if (uiState.filtroAtivo.temFiltrosAtivos) {
                                acentoSecundario()
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AuditoriaCorpo(
                uiState = uiState,
                onNavigateToAssinatura = onNavigateToAssinatura,
                onFiltroChanged = { viewModel.onEvent(AuditoriaEvent.AtualizarFiltro(it)) },
                onLogClick = { viewModel.onEvent(AuditoriaEvent.SelecionarLog(it)) }
            )
        }

        // Bottom sheet de detalhes
        uiState.logSelecionado?.let { log ->
            LogDetalhesBottomSheet(
                log = log,
                onDismiss = { viewModel.onEvent(AuditoriaEvent.FecharDetalhes) }
            )
        }
    }
}

/**
 * Corpo da tela, sem ViewModel nem Scaffold (testável sem Hilt): faixa Free, resumo, painel de filtros
 * e a lista/estado vazio/carregando.
 */
@Composable
internal fun AuditoriaCorpo(
    uiState: AuditoriaUiState,
    onNavigateToAssinatura: () -> Unit,
    onFiltroChanged: (FiltroAuditoria) -> Unit,
    onLogClick: (AuditLog) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Faixa Free: histórico limitado a 7 dias (clicável, leva à Assinatura)
        if (!uiState.isPremiumAtivo) {
            FaixaPlanoFree(
                onClick = onNavigateToAssinatura,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Resumo (apenas Premium)
        if (uiState.isPremiumAtivo && uiState.temStats) {
            AuditoriaStatsCard(
                total = uiState.quantidadeLogs,
                inserts = uiState.totalInserts,
                updates = uiState.totalUpdates,
                deletes = uiState.totalDeletes,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        AnimatedVisibility(
            visible = uiState.showFiltros,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            FiltrosPanel(
                filtro = uiState.filtroAtivo,
                onFiltroChanged = onFiltroChanged,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                !uiState.temLogs -> AuditoriaVazia(modifier = Modifier.align(Alignment.Center))
                else -> AuditoriaContent(logsAgrupados = uiState.logsAgrupados, onLogClick = onLogClick)
            }
        }
    }
}
