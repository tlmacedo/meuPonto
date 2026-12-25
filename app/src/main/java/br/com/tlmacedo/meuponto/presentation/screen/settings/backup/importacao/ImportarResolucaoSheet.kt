package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.presentation.components.DurationPickerField
import br.com.tlmacedo.meuponto.presentation.components.TimePickerField
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun SecaoTitulo(
    titulo: String,
    descricao: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            descricao,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ResolucaoPendenciaSheet(
    sessao: SessaoImportacaoAssistidaPontoFacil,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    onDismiss: () -> Unit,
    onAplicarDecisao: (DecisaoPendenciaPontoFacil) -> Unit,
) {
    val dia = remember(sessao.id, pendencia.id) {
        sessao.dias.firstOrNull { it.data == pendencia.data }
    }
    val duracaoInicialMinutos = resolverDuracaoInicial(pendencia)
    val saldoInicialMinutos = resolverSaldoInicial(pendencia)
    var tipoAusencia: TipoAusencia by remember(pendencia.id, pendencia.decisao) {
        mutableStateOf(
            (pendencia.decisao as? DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia)?.tipoAusencia
                ?: TipoAusencia.Declaracao
        )
    }
    var horaInicio by remember(pendencia.id, pendencia.decisao) {
        mutableStateOf(
            when (val decisao = pendencia.decisao) {
                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.horaInicio
                is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto -> decisao.horarioNovoPonto
                else -> null
            }
        )
    }
    var duracaoSelecionadaMinutos by remember(pendencia.id, pendencia.decisao) {
        mutableStateOf(duracaoInicialMinutos)
    }
    var observacao by rememberSaveable(pendencia.id, pendencia.decisao) {
        mutableStateOf(
            when (val decisao = pendencia.decisao) {
                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.observacao
                is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> decisao.observacao
                is DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao -> decisao.observacao
                is DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado -> decisao.observacao
                else -> pendencia.descricao
            }
        )
    }
    var saldoMinutos by rememberSaveable(pendencia.id, pendencia.decisao) {
        mutableStateOf(saldoInicialMinutos.toString())
    }
    var abaSelecionada by rememberSaveable(pendencia.id, pendencia.decisao) {
        mutableStateOf(sugerirAbaInicialResolucao(pendencia))
    }
    var confirmacaoPendente by remember { mutableStateOf<ConfirmacaoAcaoImportacao?>(null) }
    val abasDisponiveis = remember(pendencia.tipo) { abasDisponiveis(pendencia.tipo) }
    val ultimaBatida = remember(dia?.batidasArquivo) { dia?.batidasArquivo?.maxOrNull() }
    val validacao = validarResolucao(
        aba = abaSelecionada,
        horaInicio = horaInicio,
        duracaoSelecionadaMinutos = duracaoSelecionadaMinutos,
        saldoMinutos = saldoMinutos,
        ultimaBatida = ultimaBatida,
    )
    val decisaoSelecionada = remember(
        abaSelecionada,
        pendencia,
        tipoAusencia,
        horaInicio,
        duracaoSelecionadaMinutos,
        observacao,
        saldoMinutos,
        ultimaBatida,
    ) {
        construirDecisaoSelecionada(
            aba = abaSelecionada,
            pendencia = pendencia,
            tipoAusencia = tipoAusencia,
            horaInicio = horaInicio,
            duracaoSelecionadaMinutos = duracaoSelecionadaMinutos,
            observacao = observacao,
            saldoMinutos = saldoMinutos,
            ultimaBatida = ultimaBatida,
        )
    }

    if (confirmacaoPendente != null) {
        val confirmacao = confirmacaoPendente
        ThemedAlertDialog(
            onDismissRequest = { confirmacaoPendente = null },
            title = { Text(confirmacao?.titulo.orEmpty()) },
            text = { Text(confirmacao?.descricao.orEmpty()) },
            confirmButton = {
                TextButton(onClick = {
                    confirmacao?.decisao?.let(onAplicarDecisao)
                    confirmacaoPendente = null
                }) {
                    Text(confirmacao?.confirmarLabel.orEmpty())
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmacaoPendente = null }) {
                    Text("Voltar")
                }
            },
        )
    }

    ThemedModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    pendencia.descricao,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${
                        pendencia.data.format(
                            DateTimeFormatter.ofPattern(
                                "dd/MM/yyyy",
                                PT_BR_LOCALE
                            )
                        )
                    } • ${descreverTipoPendencia(pendencia.tipo)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Escolha como o app deve tratar essa pendência. A decisão só entra no banco quando você concluir a importação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ScrollableTabRow(
                selectedTabIndex = abasDisponiveis.indexOf(abaSelecionada).coerceAtLeast(0),
                edgePadding = 0.dp,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                abasDisponiveis.forEach { aba ->
                    Tab(
                        selected = aba == abaSelecionada,
                        onClick = { abaSelecionada = aba },
                        text = {
                            Text(
                                text = aba.rotulo,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                    )
                }
            }

            Surface(
                shape = CardDefaults.shape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        abaSelecionada.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        abaSelecionada.descricao,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (abaSelecionada) {
                ResolucaoAba.APROVAR_ANOTACAO,
                ResolucaoAba.ANOTACAO -> {
                    OutlinedTextField(
                        value = observacao,
                        onValueChange = { observacao = it },
                        label = { Text("Observação") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ResolucaoAba.AUSENCIA -> {
                    SeletorTipoAusencia(
                        valorAtual = tipoAusencia,
                        onSelecionar = { tipoAusencia = it },
                    )
                    TimePickerField(
                        label = "Hora inicial (vazio = última saída)",
                        selectedTime = horaInicio,
                        onTimeSelected = { horaInicio = it },
                        modifier = Modifier.fillMaxWidth(),
                        showClearButton = true,
                        placeholder = "--:--",
                    )
                    DurationPickerField(
                        label = "Duração",
                        selectedDurationMinutes = duracaoSelecionadaMinutos,
                        onDurationSelected = { duracaoSelecionadaMinutos = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = observacao,
                        onValueChange = { observacao = it },
                        label = { Text("Observação") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ResolucaoAba.SALDO -> {
                    OutlinedTextField(
                        value = saldoMinutos,
                        onValueChange = { saldoMinutos = it },
                        label = { Text("Minutos (+/-)") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = saldoMinutos.isNotBlank() && saldoMinutos.toIntOrNull() == null,
                    )
                    OutlinedTextField(
                        value = observacao,
                        onValueChange = { observacao = it },
                        label = { Text("Observação") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ResolucaoAba.ADICIONAR_PONTO -> {
                    TimePickerField(
                        label = "Nova batida",
                        selectedTime = horaInicio ?: LocalTime.of(0, 0),
                        onTimeSelected = { if (it != null) horaInicio = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ResolucaoAba.REMOVER_ULTIMA -> {
                    OutlinedTextField(
                        value = ultimaBatida?.toString().orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Batida a remover") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ResolucaoAba.MANTER_APP,
                ResolucaoAba.SUBSTITUIR_ARQUIVO,
                ResolucaoAba.IGNORAR_BANCO,
                ResolucaoAba.IGNORAR_AJUSTE,
                ResolucaoAba.IGNORAR_DIA,
                ResolucaoAba.IGNORAR_CONFLITO -> Unit
            }

            Surface(
                shape = CardDefaults.shape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "O que acontece agora",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = descreverImpactoResolucao(
                            aba = abaSelecionada,
                            pendencia = pendencia,
                            horaInicio = horaInicio,
                            duracaoSelecionadaMinutos = duracaoSelecionadaMinutos,
                            saldoMinutos = saldoMinutos,
                            ultimaBatida = ultimaBatida,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (validacao != null) {
                Text(
                    validacao,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val decisao = decisaoSelecionada ?: return@Button
                        if (requerConfirmacaoAcao(abaSelecionada, dia)) {
                            confirmacaoPendente = criarConfirmacaoAcao(
                                aba = abaSelecionada,
                                pendencia = pendencia,
                                decisao = decisao,
                            )
                        } else {
                            onAplicarDecisao(decisao)
                        }
                    },
                    enabled = validacao == null && decisaoSelecionada != null,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(abaSelecionada.acaoPrimaria)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeletorTipoAusencia(
    valorAtual: TipoAusencia,
    onSelecionar: (TipoAusencia) -> Unit,
) {
    val tipos = remember {
        listOf(
            TipoAusencia.Declaracao,
            TipoAusencia.Atestado,
            TipoAusencia.Falta.Justificada,
            TipoAusencia.CompensacaoBanco,
        )
    }
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = valorAtual.descricao,
            onValueChange = {},
            readOnly = true,
            label = { Text("Tipo de ausência") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            tipos.forEach { tipo ->
                DropdownMenuItem(
                    text = { Text(tipo.descricao) },
                    onClick = {
                        onSelecionar(tipo)
                        expanded = false
                    },
                )
            }
        }
    }
}
