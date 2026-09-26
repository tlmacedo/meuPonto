package br.com.tlmacedo.meuponto.presentation.screen.horasextras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedDatePickerDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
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

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Horas Extras",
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { mostrarSeletorDataInicio = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "De: " + (uiState.dataInicio?.format(FORMATO_DATA) ?: "Selecionar data inicial")
                    )
                }
                OutlinedButton(
                    onClick = { mostrarSeletorDataFim = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Até: " + (uiState.dataFim?.format(FORMATO_DATA) ?: "Selecionar data final")
                    )
                }
            }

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
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.dias, key = { it.data.toString() }) { dia ->
                            Card(modifier = Modifier.fillMaxWidth()) {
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
