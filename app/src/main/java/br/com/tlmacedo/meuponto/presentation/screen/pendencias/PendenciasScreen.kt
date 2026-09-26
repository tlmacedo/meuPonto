// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/pendencias/PendenciasScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.pendencias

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

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy")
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
            snackbarHostState.showSnackbar(it)
            viewModel.onEvent(PendenciasEvent.LimparSucesso)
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
            "${pluralizarPendencia(abertas)} aberta(s) · ${pluralizarPendencia(justificadas)} justificada(s)"

        abertas > 0 ->
            "${pluralizarPendencia(abertas)} aberta(s)"

        justificadas > 0 ->
            "${pluralizarPendencia(justificadas)} justificada(s)"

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

private fun pluralizarPendencia(quantidade: Int): String =
    "$quantidade ${if (quantidade == 1) "pendência" else "pendências"}"


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JustificativaBottomSheet(
    dialogo: DialogoJustificativaState,
    isSalvando: Boolean,
    onDismiss: () -> Unit,
    onTextoAlterado: (String) -> Unit,
    onSugestaoSelecionada: (String) -> Unit,
    onConfirmar: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Justificar pendências",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Dia ${dialogo.pendencia.data.format(DATE_FORMATTER)} · ${dialogo.pendencia.inconsistencias.size} inconsistência(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            Text(
                text = "Sugestões",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SugestoesChips(
                sugestoes = dialogo.sugestoes,
                textoAtual = dialogo.textoAtual,
                onSugestaoSelecionada = onSugestaoSelecionada
            )

            CleanOutlinedTextField(
                value = dialogo.textoAtual,
                onValueChange = onTextoAlterado,
                label = "Justificativa",
                placeholder = "Descreva o motivo da pendência...",
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, enabled = !isSalvando) {
                    Text("Cancelar")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onConfirmar,
                    enabled = dialogo.textoAtual.isNotBlank() && !isSalvando
                ) {
                    if (isSalvando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Salvar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SugestoesChips(
    sugestoes: List<String>,
    textoAtual: String,
    onSugestaoSelecionada: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        sugestoes.forEach { sugestao ->
            FilterChip(
                selected = textoAtual == sugestao,
                onClick = { onSugestaoSelecionada(sugestao) },
                label = {
                    Text(
                        text = sugestao,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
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
                            modifier = Modifier.padding(end = if (contador > 0) 8.dp else 0.dp)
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
private fun PendenciaCard(
    dia: PendenciaDia,
    expandido: Boolean,
    onToggleExpand: () -> Unit,
    onDiaClick: () -> Unit,
    onJustificar: () -> Unit
) {
    val cor = corDoStatus(dia.status)
    val icone = iconeDoStatus(dia.status)
    val animatedBorderColor by animateColorAsState(
        targetValue = cor,
        animationSpec = tween(300),
        label = "borderColor"
    )

    ThemedSectionSurface(
        modifier = Modifier.fillMaxWidth(),
        accentColor = cor
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDiaClick, role = Role.Button)
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(96.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                        .background(animatedBorderColor)
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(cor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icone,
                        contentDescription = null,
                        tint = cor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dia.data.format(DATE_FORMATTER),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = diaSemanaFormatado(dia.data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    /*
                     * Resumo visível no card recolhido para evitar que o usuário
                     * precise expandir cada pendência apenas para descobrir o motivo.
                     */
                    PendenciaResumoRecolhido(
                        dia = dia,
                        cor = cor
                    )
                }
                StatusChip(status = dia.status, cor = cor)
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expandido) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expandido) "Recolher" else "Expandir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(onClick = onToggleExpand, role = Role.Button)
                        .padding(4.dp)
                )
                Spacer(Modifier.width(8.dp))
            }

            AnimatedVisibility(
                visible = expandido,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    InconsistenciasLista(
                        inconsistencias = dia.inconsistencias,
                        temJustificativa = dia.temJustificativa,
                        justificativa = dia.justificativa,
                        onJustificar = onJustificar
                    )
                }
            }
        }
    }
}

@Composable
private fun PendenciaResumoRecolhido(
    dia: PendenciaDia,
    cor: Color
) {
    val motivoPrincipal = dia.inconsistencias
        .firstOrNull()
        ?.inconsistencia
        ?.descricao
        ?: dia.status.label

    val quantidadeExtra = (dia.inconsistencias.size - 1).coerceAtLeast(0)

    Column(
        modifier = Modifier.padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = motivoPrincipal,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dia.temJustificativa) {
                PendenciaResumoChip(
                    texto = "Justificada",
                    cor = MaterialTheme.colorScheme.tertiary
                )
            }

            if (quantidadeExtra > 0) {
                PendenciaResumoChip(
                    texto = "+$quantidadeExtra itens",
                    cor = cor
                )
            }
        }
    }
}

@Composable
private fun PendenciaResumoChip(
    texto: String,
    cor: Color
) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelSmall,
        color = cor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(cor.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}


@Composable
private fun InconsistenciasLista(
    inconsistencias: List<InconsistenciaDetectada>,
    temJustificativa: Boolean,
    justificativa: String?,
    onJustificar: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        inconsistencias.forEach { item ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val cor = corDaSeveridade(item)
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(cor)
                        .align(Alignment.CenterVertically)
                )
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.inconsistencia.descricao,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.detalhes?.let { detalhe ->
                        Text(
                            text = detalhe,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        /*
         * O bloco de justificativa não deve dividir a mesma linha com textos longos
         * e o botão de ação. Em telas estreitas, isso fazia o botão "Editar"
         * quebrar verticalmente e sobrepor/cortar a justificativa.
         */
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (temJustificativa) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Justificativa registrada",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AcaoJustificativaPendencia(
                        temJustificativa = true,
                        onJustificar = onJustificar
                    )
                }

                justificativa
                    ?.takeIf { it.isNotBlank() }
                    ?.let { textoJustificativa ->
                        Text(
                            text = textoJustificativa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    AcaoJustificativaPendencia(
                        temJustificativa = false,
                        onJustificar = onJustificar
                    )
                }
            }
        }
    }
}

@Composable
private fun AcaoJustificativaPendencia(
    temJustificativa: Boolean,
    onJustificar: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onJustificar, role = Role.Button)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = if (temJustificativa) "Editar" else "Justificar",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}


@Composable
private fun StatusChip(status: StatusDiaPonto, cor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(cor.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = cor,
            fontWeight = FontWeight.Medium
        )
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
private fun corDaSeveridade(inconsistencia: InconsistenciaDetectada): Color {
    return when {
        inconsistencia.isBloqueante -> MaterialTheme.colorScheme.error
        inconsistencia.isPendente -> warningColor()
        else -> MaterialTheme.colorScheme.tertiary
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

@Composable
private fun corDoStatus(status: StatusDiaPonto): Color {
    return when (status) {
        StatusDiaPonto.BLOQUEADO -> MaterialTheme.colorScheme.error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> warningColor()
        StatusDiaPonto.EM_ANDAMENTO -> MaterialTheme.colorScheme.primary
        StatusDiaPonto.INFO -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outline
    }
}

private fun iconeDoStatus(status: StatusDiaPonto): ImageVector {
    return when (status) {
        StatusDiaPonto.BLOQUEADO -> Icons.Outlined.Error
        StatusDiaPonto.PENDENTE_JUSTIFICATIVA -> Icons.Outlined.Warning
        StatusDiaPonto.EM_ANDAMENTO -> Icons.Outlined.Schedule
        StatusDiaPonto.INFO -> Icons.Outlined.Info
        else -> Icons.Outlined.CheckCircle
    }
}

private fun diaSemanaFormatado(data: LocalDate): String {
    val diaSemana = data.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"))
    return diaSemana.replaceFirstChar { it.uppercase() }
}
