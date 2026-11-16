// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/ciclos/IniciosCicloBancoScreen.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.ciclos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TimePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.util.helper.toDatePickerMillis
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun IniciosCicloBancoScreen(
    onNavigateBack: () -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    viewModel: IniciosCicloBancoViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.mensagem, uiState.erro) {
        val texto = uiState.mensagem ?: uiState.erro
        if (!texto.isNullOrBlank()) {
            snackbarHostState.showSnackbar(texto)
            viewModel.mensagemConsumida()
        }
    }

    IniciosCicloBancoContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onAbrirDia = onAbrirDia,
        onRevalidar = viewModel::revalidarCiclos,
        onCriarEventoManual = viewModel::criarEventoManual
    )
}

@Composable
private fun IniciosCicloBancoContent(
    uiState: IniciosCicloBancoUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAbrirDia: (LocalDate) -> Unit,
    onRevalidar: () -> Unit,
    onCriarEventoManual: (TipoAjusteSaldo, LocalDate, Int, String) -> Unit
) {
    var mostrarNovoEventoDialog by rememberSaveable { mutableStateOf(false) }

    if (mostrarNovoEventoDialog) {
        NovoEventoSaldoDialog(
            onDismiss = { mostrarNovoEventoDialog = false },
            onConfirm = { tipo, data, minutos, justificativa ->
                onCriarEventoManual(tipo, data, minutos, justificativa)
                mostrarNovoEventoDialog = false
            }
        )
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Eventos de saldo", logo = br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra().logo,
                subtitle = uiState.emprego?.apelido?.uppercase(),
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (uiState.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Validando eventos de saldo do banco...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@ThemedScaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ResumoIniciosCicloCard(
                    total = uiState.totalCiclos,
                    cicloAtual = uiState.cicloAtual,
                    onRevalidar = onRevalidar,
                    onNovoEvento = { mostrarNovoEventoDialog = true }
                )
            }

            if (uiState.ciclos.isEmpty()) {
                item {
                    EstadoVazioCiclosCard()
                }
            } else {
                items(
                    items = uiState.ciclos,
                    key = { it.id }
                ) { ciclo ->
                    InicioCicloItem(
                        ciclo = ciclo,
                        isAtual = ciclo.id == uiState.cicloAtual?.id,
                        onClick = { onAbrirDia(ciclo.data) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumoIniciosCicloCard(
    total: Int,
    cicloAtual: AjusteSaldo?,
    onRevalidar: () -> Unit,
    onNovoEvento: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eventos de saldo do banco",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ajustes, saldos iniciais e reinícios que impactam o banco de horas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))

            Text(
                text = "Total de eventos registrados: $total",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            cicloAtual?.let {
                Text(
                    text = "Evento mais recente: ${it.data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onNovoEvento,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Novo evento")
            }

            FilledTonalButton(
                onClick = onRevalidar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Revalidar eventos")
            }
        }
    }
}

@Composable
private fun InicioCicloItem(
    ciclo: AjusteSaldo,
    isAtual: Boolean,
    onClick: () -> Unit
) {
    val isMarcadorZeramento = ciclo.tipo.name.startsWith("ZERAR_BANCO")
    val valorTexto = if (isMarcadorZeramento) {
        "Reinício"
    } else {
        ciclo.minutosFormatadosExtenso
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isAtual) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isAtual) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.RestartAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        text = ciclo.data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (isAtual) {
                        AssistChip(
                            onClick = {},
                            label = { Text("Ciclo atual") }
                        )
                    }

                    AssistChip(
                        onClick = {},
                        label = { Text(valorTexto) }
                    )
                }

                Text(
                    text = ciclo.tipo.descricao,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = ciclo.justificativa.ifBlank {
                        when {
                            ciclo.tipo.name == "SALDO_INICIAL" ->
                                "Saldo inicial do banco de horas."

                            ciclo.tipo.name == "ZERAR_BANCO_MANUAL" ->
                                "Zeramento manual do banco de horas."

                            ciclo.tipo.name.startsWith("ZERAR_BANCO") ->
                                "Reinício automático do banco de horas no início do ciclo."

                            else ->
                                "Evento de saldo do banco de horas."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EstadoVazioCiclosCard() {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Nenhum evento de saldo registrado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Revalide os eventos ou confira se o banco de horas está habilitado na versão atual.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NovoEventoSaldoDialog(
    onDismiss: () -> Unit,
    onConfirm: (TipoAjusteSaldo, LocalDate, Int, String) -> Unit
) {
    var tipoSelecionadoName by rememberSaveable { mutableStateOf(TipoAjusteSaldo.MANUAL.name) }
    var dataSelecionada by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var justificativa by rememberSaveable { mutableStateOf("") }
    var horas by rememberSaveable { mutableStateOf(0) }
    var minutos by rememberSaveable { mutableStateOf(0) }
    var isCredito by rememberSaveable { mutableStateOf(true) }
    var tipoMenuAberto by rememberSaveable { mutableStateOf(false) }
    var mostrarDatePicker by rememberSaveable { mutableStateOf(false) }
    var mostrarTimePicker by rememberSaveable { mutableStateOf(false) }

    val tipoSelecionado = TipoAjusteSaldo.fromName(tipoSelecionadoName)
    val isZeramentoManual = tipoSelecionado == TipoAjusteSaldo.ZERAR_BANCO_MANUAL
    val exigeValor = !isZeramentoManual
    val valorAbsolutoMinutos = horas * 60 + minutos
    val minutosComSinal = when {
        tipoSelecionado == TipoAjusteSaldo.ZERAR_BANCO_MANUAL -> 0
        tipoSelecionado == TipoAjusteSaldo.ABONO -> valorAbsolutoMinutos
        tipoSelecionado == TipoAjusteSaldo.DESCONTO -> -valorAbsolutoMinutos
        isCredito -> valorAbsolutoMinutos
        else -> -valorAbsolutoMinutos
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dataSelecionada.toDatePickerMillis()
        )

        ThemedDatePickerDialog(
            state = datePickerState,
            onConfirm = {
                datePickerState.selectedDateMillis?.toLocalDateFromDatePicker()?.let {
                    dataSelecionada = it
                }
                mostrarDatePicker = false
            },
            onDismiss = { mostrarDatePicker = false },
            content = { DatePicker(state = datePickerState) }
        )
    }

    if (mostrarTimePicker) {
        TimePickerDialog(
            titulo = "Valor do evento",
            horasIniciais = horas,
            minutosIniciais = minutos,
            maxHoras = 999,
            onConfirmDuration = { novasHoras, novosMinutos ->
                horas = novasHoras
                minutos = novosMinutos
                mostrarTimePicker = false
            },
            onDismiss = { mostrarTimePicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Novo evento de saldo",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "O evento será registrado no banco de horas e entrará na auditoria.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box {
                    OutlinedButton(
                        onClick = { tipoMenuAberto = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${tipoSelecionado.emoji} ${tipoSelecionado.descricao}",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = null
                        )
                    }

                    DropdownMenu(
                        expanded = tipoMenuAberto,
                        onDismissRequest = { tipoMenuAberto = false }
                    ) {
                        TipoAjusteSaldo.disponiveisParaUsuario.forEach { tipo ->
                            DropdownMenuItem(
                                text = { Text("${tipo.emoji} ${tipo.descricao}") },
                                onClick = {
                                    tipoSelecionadoName = tipo.name
                                    tipoMenuAberto = false

                                    if (tipo == TipoAjusteSaldo.ABONO) {
                                        isCredito = true
                                    }

                                    if (tipo == TipoAjusteSaldo.DESCONTO) {
                                        isCredito = false
                                    }
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { mostrarDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DateRange,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(dataSelecionada.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                }

                if (exigeValor) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = isCredito,
                            onClick = { isCredito = true },
                            label = { Text("Crédito") },
                            enabled = tipoSelecionado != TipoAjusteSaldo.DESCONTO
                        )

                        FilterChip(
                            selected = !isCredito,
                            onClick = { isCredito = false },
                            label = { Text("Débito") },
                            enabled = tipoSelecionado != TipoAjusteSaldo.ABONO
                        )
                    }

                    OutlinedButton(
                        onClick = { mostrarTimePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("%02d:%02d".format(horas, minutos))
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Zerar Banco Manual é um marcador de reinício. Ele não soma nem subtrai minutos.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = justificativa,
                    onValueChange = { justificativa = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Justificativa obrigatória") },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        tipoSelecionado,
                        dataSelecionada,
                        minutosComSinal,
                        justificativa
                    )
                },
                enabled = justificativa.isNotBlank() &&
                        (!exigeValor || valorAbsolutoMinutos > 0)
            ) {
                Text("Criar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
