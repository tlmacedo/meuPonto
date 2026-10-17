package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.cargos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSalarial
import br.com.tlmacedo.meuponto.domain.usecase.cargo.CalculosSalariais
import br.com.tlmacedo.meuponto.presentation.components.CampoData
import br.com.tlmacedo.meuponto.presentation.components.CampoMoeda
import br.com.tlmacedo.meuponto.presentation.components.CampoPercentual
import br.com.tlmacedo.meuponto.util.helper.MascaraCampo
import br.com.tlmacedo.meuponto.util.helper.paraDatePickerMillisOuHoje
import br.com.tlmacedo.meuponto.util.pluralizar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.CleanOutlinedTextField
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTheme
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

/**
 * Tela de criação/edição de cargo e salário.
 *
 * Permite configurar:
 * - Função/cargo
 * - Salário inicial
 * - Data de início e fim
 * - Ajustes e dissídios salariais
 *
 * @author Thiago
 * @since 29.0.0
 */
@Composable
fun EditarCargoScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarCargoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is EditarCargoEvent.SalvoComSucesso -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                    onNavigateBack()
                }

                is EditarCargoEvent.MostrarErro -> {
                    snackbarHostState.showSnackbar(evento.mensagem)
                }

                is EditarCargoEvent.Voltar -> onNavigateBack()
            }
        }
    }

    EditarCargoContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditarCargoContent(
    uiState: EditarCargoUiState,
    onAction: (EditarCargoAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    // Date Pickers
    if (uiState.showDataInicioPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.dataInicio.paraDatePickerMillisOuHoje()
        )
        ThemedDatePickerDialog(
            state = datePickerState,
            onConfirm = {
                datePickerState.selectedDateMillis?.let {
                    onAction(EditarCargoAction.AlterarDataInicio(it.toLocalDateFromDatePicker()))
                }
            },
            onDismiss = { onAction(EditarCargoAction.FecharDataInicioPicker) },
            confirmLabel = "OK"
        )
    }

    if (uiState.showDataFimPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.dataFim.paraDatePickerMillisOuHoje()
        )
        ThemedDatePickerDialog(
            state = datePickerState,
            onConfirm = {
                datePickerState.selectedDateMillis?.let {
                    onAction(EditarCargoAction.AlterarDataFim(it.toLocalDateFromDatePicker()))
                }
            },
            onDismiss = { onAction(EditarCargoAction.FecharDataFimPicker) },
            confirmLabel = "OK",
            secondaryDismissButton = {
                TextButton(onClick = { onAction(EditarCargoAction.AlterarDataFim(null)) }) {
                    Text("Limpar")
                }
            }
        )
    }

    // Date Pickers para ajustes
    uiState.ajustePickerIndex?.let { idx ->
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.ajustes.getOrNull(idx)?.dataAjuste.paraDatePickerMillisOuHoje()
        )
        ThemedDatePickerDialog(
            state = datePickerState,
            onConfirm = {
                datePickerState.selectedDateMillis?.let {
                    onAction(
                        EditarCargoAction.AlterarDataAjuste(
                            idx,
                            it.toLocalDateFromDatePicker()
                        )
                    )
                }
            },
            onDismiss = { onAction(EditarCargoAction.FecharAjusteDatePicker) },
            confirmLabel = "OK"
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = if (uiState.isNovoCargo) "Novo Cargo" else "Editar Cargo",
                subtitle = uiState.nomeEmprego.uppercase(),
                logo = uiState.empregoLogo,
                showBackButton = true,
                onBackClick = { onAction(EditarCargoAction.Cancelar) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) { CircularProgressIndicator() }
        } else {
            EditarCargoForm(
                uiState = uiState,
                onAction = onAction,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

@Composable
private fun EditarCargoForm(
    uiState: EditarCargoUiState,
    onAction: (EditarCargoAction) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        // ── DADOS DO CARGO ──────────────────────────────────────────
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Work, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Dados do Cargo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    CleanOutlinedTextField(
                        value = uiState.funcao,
                        onValueChange = { onAction(EditarCargoAction.AlterarFuncao(it)) },
                        label = "Função / Cargo",
                        placeholder = "Ex: Analista Pleno, Gerente...",
                        isError = uiState.funcaoErro != null,
                        supportingText = uiState.funcaoErro?.let { { Text(it) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    CampoMoeda(
                        centavos = uiState.salarioInicialCentavos,
                        onCentavosChange = { onAction(EditarCargoAction.AlterarSalarioInicial(it)) },
                        label = "Salário Inicial",
                        isError = uiState.salarioErro != null,
                        supportingText = uiState.salarioErro,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // ── PERÍODO ─────────────────────────────────────────────────
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarMonth, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Período",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    CampoData(
                        data = uiState.dataInicio,
                        onClick = { onAction(EditarCargoAction.AbrirDataInicioPicker) },
                        label = "Data de Início",
                        isError = uiState.dataInicioErro != null,
                        supportingText = uiState.dataInicioErro,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Toggle cargo atual
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cargo atual",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Sem data de término (cargo em exercício)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.isCargoAtual,
                            onCheckedChange = { onAction(EditarCargoAction.ToggleCargoAtual(it)) }
                        )
                    }

                    AnimatedVisibility(
                        visible = !uiState.isCargoAtual,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            CampoData(
                                data = uiState.dataFim,
                                onClick = { onAction(EditarCargoAction.AbrirDataFimPicker) },
                                label = "Data de Término",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // ── REAJUSTES E PREMIAÇÕES ──────────────────────────────────
        item {
            var menuAberto by remember { mutableStateOf(false) }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.BarChart, contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Reajustes e Premiações",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            TextButton(onClick = { menuAberto = true }) {
                                Icon(
                                    Icons.Default.Add, contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Adicionar")
                            }
                            DropdownMenu(
                                expanded = menuAberto,
                                onDismissRequest = { menuAberto = false }
                            ) {
                                TipoAjusteSalarial.entries.forEach { tipo ->
                                    DropdownMenuItem(
                                        text = { Text(tipo.rotulo) },
                                        onClick = {
                                            menuAberto = false
                                            onAction(EditarCargoAction.AdicionarAjuste(tipo))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.ajustes.isEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Nenhum registro salarial. Adicione aumentos, ajustes, dissídios ou premiações.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (uiState.totalDivergencias > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = pluralizar(
                                    uiState.totalDivergencias,
                                    "ajuste com divergência",
                                    "ajustes com divergência"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }

        // Ajustes individuais
        itemsIndexed(uiState.ajustes) { index, ajuste ->
            AjusteFormCard(
                index = index,
                ajuste = ajuste,
                onAlterarTipo = { onAction(EditarCargoAction.AlterarTipoAjuste(index, it)) },
                onAlterarData = { onAction(EditarCargoAction.AbrirAjusteDatePicker(index)) },
                onAlterarPercentual = { onAction(EditarCargoAction.AlterarPercentualAjuste(index, it)) },
                onAlterarValor = { onAction(EditarCargoAction.AlterarValorAjuste(index, it)) },
                onRemover = { onAction(EditarCargoAction.RemoverAjuste(index)) }
            )
        }

        // ── SALVAR ──────────────────────────────────────────────────
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onAction(EditarCargoAction.Salvar) },
                enabled = uiState.formularioValido && !uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (uiState.isNovoCargo) "Criar Cargo" else "Salvar Alterações")
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AjusteFormCard(
    index: Int,
    ajuste: AjusteFormItem,
    onAlterarTipo: (TipoAjusteSalarial) -> Unit,
    onAlterarData: () -> Unit,
    onAlterarPercentual: (Double?) -> Unit,
    onAlterarValor: (Long?) -> Unit,
    onRemover: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${ajuste.tipo.rotulo} ${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRemover,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remover ${ajuste.tipo.rotulo.lowercase()}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TipoAjusteSalarial.entries.forEach { tipo ->
                    FilterChip(
                        selected = ajuste.tipo == tipo,
                        onClick = { onAlterarTipo(tipo) },
                        label = { Text(tipo.rotulo) }
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )

            CampoData(
                data = ajuste.dataAjuste,
                onClick = onAlterarData,
                label = "Data",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (ajuste.tipo.alteraSalario) {
                Text(
                    text = "Salário vigente antes: " +
                        MascaraCampo.formatarMoeda(CalculosSalariais.centavosDe(ajuste.baseVigente)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CampoPercentual(
                        percentual = ajuste.percentual,
                        onPercentualChange = onAlterarPercentual,
                        label = "Reajuste",
                        modifier = Modifier.weight(1f)
                    )
                    CampoMoeda(
                        centavos = ajuste.valorCentavos,
                        onCentavosChange = onAlterarValor,
                        label = "Valor com ajuste",
                        imeAction = ImeAction.Done,
                        modifier = Modifier.weight(1.4f)
                    )
                }
            } else {
                CampoMoeda(
                    centavos = ajuste.valorCentavos,
                    onCentavosChange = onAlterarValor,
                    label = "Valor da premiação",
                    imeAction = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ajuste.divergencia?.let { divergencia ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = divergencia.texto(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}

//@Preview(showBackground = true)
@Composable
private fun EditarCargoContentPreview() {
    val uiState = EditarCargoUiState(
        isLoading = false,
        isNovoCargo = false,
        nomeEmprego = "Empresa de Tecnologia",
        funcao = "Desenvolvedor Android",
        salarioInicialCentavos = 500000L,
        dataInicio = LocalDate.of(2023, 1, 1),
        isCargoAtual = true,
        ajustes = listOf(
            AjusteFormItem(
                id = 1,
                tipo = TipoAjusteSalarial.AUMENTO,
                dataAjuste = LocalDate.of(2023, 7, 1),
                valorCentavos = 550000L,
                percentual = 10.0,
                baseVigente = 5000.0
            )
        ),
        formularioValido = true
    )

    MeuPontoTheme {
        EditarCargoContent(
            uiState = uiState,
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}
