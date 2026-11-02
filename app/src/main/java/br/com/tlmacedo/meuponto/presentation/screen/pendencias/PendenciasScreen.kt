// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedSectionSurface
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState
import br.com.tlmacedo.meuponto.presentation.theme.warningColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val MONTH_YEAR_FORMATTER =
    DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendenciasScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToDia: (LocalDate) -> Unit = {},
    viewModel: PendenciasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val topBarState = rememberEmpregoTopBarState()

    LaunchedEffect(uiState.mensagemErro) {
        uiState.mensagemErro?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(PendenciasEvent.LimparErro)
        }
    }

    LaunchedEffect(uiState.mensagemSucesso) {
        uiState.mensagemSucesso?.let {
            val desfazer = snackbarHostState.mostrarComDesfazer(it, uiState.ultimoLote != null)
            viewModel.onEvent(PendenciasEvent.LimparSucesso)
            if (desfazer) viewModel.onEvent(PendenciasEvent.DesfazerLote)
        }
    }

    ThemedScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection), topBar = {
            MeuPontoTopBar(
                title = "Pendências",
                subtitle = topBarState.subtitle,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onNavigateBack,
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            uiState.saude?.let { saude ->
                SaudeCard(
                    saude = saude,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            PeriodoSelector(
                mesReferencia = uiState.mesReferencia,
                onMesAlterado = { viewModel.onEvent(PendenciasEvent.AlterarMes(it)) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            PendenciasLoteAcoes(uiState.temDiaParaLote) { viewModel.onEvent(PendenciasEvent.AbrirLote) }

            PendenciasTabRow(
                uiState = uiState,
                onTabSelected = { viewModel.onEvent(PendenciasEvent.SelecionarTab(it)) }
            )

            when {
                uiState.isLoading -> PendenciasLoading()
                !uiState.temPendencias && uiState.resultado != null -> PendenciasVazia(uiState.tabSelecionada)
                else -> PendenciasLista(
                    dias = uiState.diasExibidos,
                    onDiaClick = onNavigateToDia,
                    onJustificar = { viewModel.onEvent(PendenciasEvent.AbrirDialogoJustificativa(it)) }
                )
            }
        }
    }

    PendenciasLoteHost(uiState, viewModel::onEvent)
    uiState.dialogoJustificativa?.let { dialogo ->
        JustificativaBottomSheet(
            dialogo = dialogo,
            isSalvando = uiState.isSalvandoJustificativa,
            onDismiss = { viewModel.onEvent(PendenciasEvent.FecharDialogoJustificativa) },
            onTextoAlterado = { viewModel.onEvent(PendenciasEvent.AlterarTextoJustificativa(it)) },
            onSugestaoSelecionada = { viewModel.onEvent(PendenciasEvent.SelecionarSugestao(it)) },
            onConfirmar = {
                viewModel.onEvent(
                    PendenciasEvent.ConfirmarJustificativa(
                        data = dialogo.pendencia.data,
                        justificativa = dialogo.textoAtual
                    )
                )
            }
        )
    }
}

@Composable
private fun PeriodoSelector(
    mesReferencia: YearMonth,
    onMesAlterado: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    ThemedSectionSurface(
        modifier = modifier.fillMaxWidth(),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onMesAlterado(-1L) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                    contentDescription = "Mês anterior",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = mesReferencia.format(MONTH_YEAR_FORMATTER)
                    .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            IconButton(onClick = { onMesAlterado(1L) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "Próximo mês",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SaudeCard(
    saude: br.com.tlmacedo.meuponto.domain.usecase.pendencias.CalcularSaudeDoEmpregoUseCase.SaudeEmprego,
    modifier: Modifier = Modifier
) {
    val corSaude = when {
        saude.percentualSaude >= 90 -> MaterialTheme.colorScheme.tertiary
        saude.percentualSaude >= 70 -> warningColor()
        else -> MaterialTheme.colorScheme.error
    }

    ThemedSectionSurface(
        modifier = modifier.fillMaxWidth(),
        accentColor = corSaude
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(64.dp)
            ) {
                CircularProgressIndicator(
                    progress = { saude.percentualSaude / 100f },
                    modifier = Modifier.fillMaxSize(),
                    color = corSaude,
                    strokeWidth = 6.dp,
                    trackColor = corSaude.copy(alpha = 0.1f),
                )
                Text(
                    text = "${saude.percentualSaude}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = corSaude
                )
            }

            Spacer(Modifier.width(20.dp))

            Column {
                Text(
                    text = "Saúde do seu Ponto",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val mensagemSaude = mensagemSaudePonto(saude)
                Text(
                    text = mensagemSaude,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (val backup = saude.backupStatus) {
                    is br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarBackupSaudavelUseCase.StatusBackup.Atrasado -> {
                        Text(
                            text = "⚠️ Backup atrasado (${backup.diasDesdeUltimo} dias)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    is br.com.tlmacedo.meuponto.domain.usecase.backup.VerificarBackupSaudavelUseCase.StatusBackup.NuncaRealizado -> {
                        Text(
                            text = "❌ Backup nunca realizado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    else -> {}
                }
            }
        }
    }
}

private fun mensagemSaudePonto(
    saude: br.com.tlmacedo.meuponto.domain.usecase.pendencias.CalcularSaudeDoEmpregoUseCase.SaudeEmprego
): String {
    val abertas = saude.totalPendenciasAbertas
    val justificadas = saude.totalPendenciasJustificadas

    /*
     * A mensagem diferencia pendências abertas das já justificadas para não
     * passar a impressão de que um item tratado continua prejudicando a saúde.
     */
    val resumoPendencias = when {
        abertas > 0 && justificadas > 0 ->
            "${pluralizar(abertas, "pendência aberta", "pendências abertas")} · ${pluralizar(justificadas, "justificada", "justificadas")}"

        abertas > 0 ->
            pluralizar(abertas, "pendência aberta", "pendências abertas")

        justificadas > 0 ->
            pluralizar(justificadas, "pendência justificada", "pendências justificadas")

        else -> null
    }

    return when {
        abertas > 0 && saude.percentualSaude < 70 ->
            "Crítico: $resumoPendencias."

        abertas > 0 ->
            "Atenção: $resumoPendencias."

        justificadas > 0 && saude.percentualSaude >= 90 ->
            "Tudo certo: $resumoPendencias."

        saude.percentualSaude >= 90 ->
            "Excelente! Tudo em dia."

        else ->
            "Atenção: Sincronize seu backup na nuvem."
    }
}

@Composable
private fun PendenciasTabRow(
    uiState: PendenciasUiState,
    onTabSelected: (TabPendencias) -> Unit
) {
    val tabs = TabPendencias.entries
    val selectedIndex = tabs.indexOf(uiState.tabSelecionada)

    ScrollableTabRow(
        selectedTabIndex = selectedIndex,
        edgePadding = 16.dp,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        tabs.forEachIndexed { index, tab ->
            val contador = uiState.contadorPorTab[tab] ?: 0
            Tab(
                selected = index == selectedIndex,
                onClick = { onTabSelected(tab) },
                text = {
                    BadgedBox(
                        badge = {
                            if (contador > 0) {
                                Badge(
                                    containerColor = corDoTab(tab),
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text(
                                        text = contador.toString(),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(end = if (contador > 0) 16.dp else 0.dp)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun PendenciasLista(
    dias: List<PendenciaDia>,
    onDiaClick: (LocalDate) -> Unit,
    onJustificar: (PendenciaDia) -> Unit
) {
    val expandidos = remember { mutableStateMapOf<LocalDate, Boolean>() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(dias, key = { it.data }) { dia ->
            PendenciaCard(
                dia = dia,
                expandido = expandidos[dia.data] ?: false,
                onToggleExpand = { expandidos[dia.data] = !(expandidos[dia.data] ?: false) },
                onDiaClick = { onDiaClick(dia.data) },
                onJustificar = { onJustificar(dia) }
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun PendenciasLoading() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Verificando pendências...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PendenciasVazia(tab: TabPendencias) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = when (tab) {
                    TabPendencias.BLOQUEADOS -> "Nenhum item bloqueado"
                    TabPendencias.PENDENTES -> "Nenhum item pendente"
                    TabPendencias.EM_ANDAMENTO -> "Nenhuma jornada em aberto"
                    TabPendencias.INFORMATIVOS -> "Nenhum informativo"
                    TabPendencias.TODOS -> "Tudo em ordem"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Nenhuma pendência encontrada no período.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun corDoTab(tab: TabPendencias): Color {
    return when (tab) {
        TabPendencias.BLOQUEADOS -> MaterialTheme.colorScheme.error
        TabPendencias.PENDENTES -> warningColor()
        TabPendencias.EM_ANDAMENTO -> MaterialTheme.colorScheme.primary
        TabPendencias.INFORMATIVOS -> MaterialTheme.colorScheme.tertiary
        TabPendencias.TODOS -> MaterialTheme.colorScheme.outline
    }
}
