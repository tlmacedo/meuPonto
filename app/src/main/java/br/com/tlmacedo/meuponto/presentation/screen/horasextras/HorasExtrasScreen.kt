package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TelaAdaptativa
import br.com.tlmacedo.meuponto.presentation.components.entradaEscalonada
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.presentation.theme.AdaptiveRowOrColumn
import br.com.tlmacedo.meuponto.presentation.theme.TipoConteudo
import br.com.tlmacedo.meuponto.presentation.theme.adaptiveCardSpacing
import br.com.tlmacedo.meuponto.util.helper.minutosParaHoraMinuto
import br.com.tlmacedo.meuponto.util.helper.toDatePickerMillis
import br.com.tlmacedo.meuponto.util.helper.toLocalDateFromDatePicker
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HorasExtrasScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: HorasExtrasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var mostrarSeletorDataInicio by remember { mutableStateOf(false) }
    var mostrarSeletorDataFim by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is HorasExtrasEvent.MostrarMensagem ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(evento.mensagem) }
            }
        }
    }

    TelaAdaptativa(
        tipo = TipoConteudo.Lista,
        topBar = {
            MeuPontoTopBar(
                title = "Horas Extras",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())
        ) {
            SeletorPeriodo(
                periodoSelecionado = uiState.periodoSelecionado,
                cicloBancoDisponivel = uiState.cicloBancoDisponivel,
                onSelecionar = { viewModel.onAction(HorasExtrasAction.SelecionarPeriodo(it)) }
            )

            AdaptiveRowOrColumn(
                rowContent = {
                    SeletorData(
                        rotulo = "De: " + (uiState.dataInicio?.format(FORMATO_DATA) ?: "Selecionar data inicial"),
                        modifier = Modifier.weight(1f),
                        onClick = { mostrarSeletorDataInicio = true }
                    )
                    SeletorData(
                        rotulo = "Até: " + (uiState.dataFim?.format(FORMATO_DATA) ?: "Selecionar data final"),
                        modifier = Modifier.weight(1f),
                        onClick = { mostrarSeletorDataFim = true }
                    )
                },
                columnContent = {
                    SeletorData(
                        rotulo = "De: " + (uiState.dataInicio?.format(FORMATO_DATA) ?: "Selecionar data inicial"),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { mostrarSeletorDataInicio = true }
                    )
                    SeletorData(
                        rotulo = "Até: " + (uiState.dataFim?.format(FORMATO_DATA) ?: "Selecionar data final"),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { mostrarSeletorDataFim = true }
                    )
                }
            )

            when {
                uiState.dataInicio == null || uiState.dataFim == null -> {
                    Text(
                        text = "Selecione a data inicial e a data final para gerar o relatório.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.dias.isEmpty() -> {
                    Text(
                        text = "Nenhum dia com hora extra no período selecionado.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(adaptiveCardSpacing())) {
                        itemsIndexed(uiState.dias, key = { _, dia -> dia.data.toString() }) { indice, dia ->
                            Card(modifier = Modifier.fillMaxWidth().entradaEscalonada(indice)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = dia.data.format(FORMATO_DATA),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Hora extra: ${dia.saldoMinutos.minutosParaHoraMinuto()}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = dia.justificativa,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarSeletorDataInicio) {
        val estadoDatePicker = rememberDatePickerState(
            initialSelectedDateMillis = (uiState.dataInicio ?: LocalDate.now()).toDatePickerMillis()
        )
        val confirmarHabilitado by remember { derivedStateOf { estadoDatePicker.selectedDateMillis != null } }
        ThemedDatePickerDialog(
            state = estadoDatePicker,
            onConfirm = {
                estadoDatePicker.selectedDateMillis?.let { millis ->
                    viewModel.onAction(HorasExtrasAction.AlterarDataInicio(millis.toLocalDateFromDatePicker()))
                }
                mostrarSeletorDataInicio = false
            },
            onDismiss = { mostrarSeletorDataInicio = false },
            confirmEnabled = confirmarHabilitado
        )
    }

    if (mostrarSeletorDataFim) {
        val estadoDatePicker = rememberDatePickerState(
            initialSelectedDateMillis = (uiState.dataFim ?: LocalDate.now()).toDatePickerMillis()
        )
        val confirmarHabilitado by remember { derivedStateOf { estadoDatePicker.selectedDateMillis != null } }
        ThemedDatePickerDialog(
            state = estadoDatePicker,
            onConfirm = {
                estadoDatePicker.selectedDateMillis?.let { millis ->
                    viewModel.onAction(HorasExtrasAction.AlterarDataFim(millis.toLocalDateFromDatePicker()))
                }
                mostrarSeletorDataFim = false
            },
            onDismiss = { mostrarSeletorDataFim = false },
            confirmEnabled = confirmarHabilitado
        )
    }
}

/** Botão de seleção de data usado no filtro de período. */
@Composable
private fun SeletorData(rotulo: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier) { Text(text = rotulo) }
}

/**
 * Atalhos de período: mês vigente do RH e ciclo do banco de horas. O chip do banco só aparece
 * quando o emprego tem banco ativo com data de início do ciclo. Editar uma data à mão
 * deixa [periodoSelecionado] como PERSONALIZADO e desmarca ambos. FlowRow quebra linha em
 * 360dp com fonte 2.0×.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeletorPeriodo(
    periodoSelecionado: PeriodoHorasExtras,
    cicloBancoDisponivel: Boolean,
    onSelecionar: (PeriodoHorasExtras) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = periodoSelecionado == PeriodoHorasExtras.MES_RH,
            onClick = { onSelecionar(PeriodoHorasExtras.MES_RH) },
            label = { Text("Mês RH") }
        )
        if (cicloBancoDisponivel) {
            FilterChip(
                selected = periodoSelecionado == PeriodoHorasExtras.CICLO_BANCO,
                onClick = { onSelecionar(PeriodoHorasExtras.CICLO_BANCO) },
                label = { Text("Ciclo do banco") }
            )
        }
    }
}
