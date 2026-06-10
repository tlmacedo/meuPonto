package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.EventoBancoHorasResolvidoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.SessaoImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.StatusPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ImportacaoAssistidaPontoFacilEngine
import br.com.tlmacedo.meuponto.presentation.components.DurationPickerField
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.TimePickerField
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportarPontoFacilScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportarPontoFacilViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val fileLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.onAction(ImportarPontoFacilAction.SelecionarArquivo(it)) }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is ImportarPontoFacilEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                ImportarPontoFacilEvent.ImportacaoConcluida -> snackbarHostState.showSnackbar("Importação concluída.")
            }
        }
    }

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Importar do Ponto Fácil",
                showBackButton = true,
                onBackClick = onNavigateBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { padding ->
        AnimatedContent(
            targetState = uiState.fase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            label = "fase_importacao",
        ) { fase ->
            when (fase) {
                FaseImportacao.IDLE -> TelaIdle { fileLauncher.launch("application/*") }
                FaseImportacao.PARSEANDO -> TelaCarregando("Lendo arquivo...")
                FaseImportacao.PREVIEW -> TelaPreview(
                    uiState = uiState,
                    onAlterarEmprego = { viewModel.onAction(ImportarPontoFacilAction.AlterarEmprego(it)) },
                    onAlterarEstrategia = { viewModel.onAction(ImportarPontoFacilAction.AlterarEstrategia(it)) },
                    onIniciarRevisao = {
                        val empregoId = uiState.empregoSelecionadoId ?: return@TelaPreview
                        viewModel.onAction(
                            ImportarPontoFacilAction.IniciarRevisao(
                                empregoId,
                                uiState.estrategia
                            )
                        )
                    },
                    onCancelar = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                )

                FaseImportacao.REVISAO -> TelaRevisao(
                    uiState = uiState,
                    pendenciaSelecionada = viewModel.pendenciaSelecionada(),
                    onAbrirPendencia = { data, pendenciaId ->
                        viewModel.onAction(
                            ImportarPontoFacilAction.AbrirPendencia(
                                data,
                                pendenciaId
                            )
                        )
                    },
                    onFecharPendencia = { viewModel.onAction(ImportarPontoFacilAction.FecharPendencia) },
                    onAplicarDecisao = { decisao ->
                        viewModel.onAction(ImportarPontoFacilAction.AplicarDecisao(decisao))
                    },
                    onConcluir = {
                        val empregoId = uiState.empregoSelecionadoId ?: return@TelaRevisao
                        viewModel.onAction(ImportarPontoFacilAction.ConcluirImportacao(empregoId))
                    },
                    onCancelar = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                )

                FaseImportacao.IMPORTANDO -> TelaCarregando("Aplicando importação...")
                FaseImportacao.CONCLUIDO -> uiState.resultado?.let { resultado ->
                    TelaRelatorio(
                        resultado = resultado,
                        logSalvo = uiState.logSalvo,
                        onConcluir = onNavigateBack,
                        onNovaImportacao = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                        onCompartilhar = { viewModel.formatarRelatorioTexto(resultado) },
                    )
                } ?: TelaCarregando("Finalizando...")

                FaseImportacao.ERRO -> TelaErro(
                    mensagemErro = uiState.mensagemErro,
                    onTentarNovamente = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                    onVoltar = onNavigateBack,
                )
            }
        }
    }
}

@Composable
private fun TelaIdle(onSelecionarArquivo: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Outlined.FileOpen,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Importar do Ponto Fácil",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Selecione o arquivo .xlsx exportado pelo app Ponto Fácil para iniciar a análise e revisão assistida.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = onSelecionarArquivo, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.FileOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Selecionar arquivo .xlsx")
        }
    }
}

@Composable
private fun TelaCarregando(mensagem: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(mensagem)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelaPreview(
    uiState: ImportarPontoFacilUiState,
    onAlterarEmprego: (Long) -> Unit,
    onAlterarEstrategia: (EstrategiaConflitoPonto) -> Unit,
    onIniciarRevisao: () -> Unit,
    onCancelar: () -> Unit,
) {
    val preview = uiState.previewInfo ?: return
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            ResumoArquivoCard(preview)
        }
        item {
            ResumoAnaliseCard(preview)
        }
        item {
            AlertaPendenciasCard(preview)
        }
        item {
            SeletorEmprego(
                empregos = uiState.empregos,
                empregoSelecionadoId = uiState.empregoSelecionadoId,
                onAlterarEmprego = onAlterarEmprego,
            )
        }
        item {
            SeletorEstrategia(
                estrategia = uiState.estrategia,
                onAlterarEstrategia = onAlterarEstrategia,
            )
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onCancelar,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
                Button(
                    onClick = onIniciarRevisao,
                    enabled = uiState.empregoSelecionadoId != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Iniciar revisão")
                }
            }
        }
    }
}

@Composable
private fun TelaRevisao(
    uiState: ImportarPontoFacilUiState,
    pendenciaSelecionada: PendenciaImportacaoAssistidaPontoFacil?,
    onAbrirPendencia: (java.time.LocalDate, String) -> Unit,
    onFecharPendencia: () -> Unit,
    onAplicarDecisao: (DecisaoPendenciaPontoFacil) -> Unit,
    onConcluir: () -> Unit,
    onCancelar: () -> Unit,
) {
    val sessao = uiState.sessaoAssistida ?: return
    val dias = sessao.dias.sortedByDescending { it.data }
    val diasComPendencia = dias.filter { it.temPendenciaAberta }
    val diasResolvidos = dias.filter { !it.temPendenciaAberta && it.decisoes.isNotEmpty() }
    val diasAutomaticos = dias.filter { !it.temPendenciaAberta && it.decisoes.isEmpty() }
    var mostrarDiasAutomaticos by rememberSaveable(sessao.id) { mutableStateOf(false) }

    if (pendenciaSelecionada != null) {
        ResolucaoPendenciaSheet(
            sessao = sessao,
            pendencia = pendenciaSelecionada,
            onDismiss = onFecharPendencia,
            onAplicarDecisao = onAplicarDecisao,
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Resumo da revisão",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    InfoRow("Dias no lote", "${sessao.totalDias}")
                    InfoRow("Dias com pendência", "${diasComPendencia.size}")
                    InfoRow("Dias revisados", "${diasResolvidos.size}")
                    InfoRow("Dias automáticos", "${diasAutomaticos.size}")
                    InfoRow("Pendências abertas", "${sessao.pendenciasAbertas}")
                    InfoRow("Pendências resolvidas", "${sessao.pendenciasResolvidas}")
                }
            }
        }

        if (diasComPendencia.isNotEmpty()) {
            item {
                SecaoTitulo(
                    titulo = "Pendências para resolver",
                    descricao = "Esses dias exigem sua atenção antes da importação final.",
                )
            }
            items(diasComPendencia) { dia ->
                DiaRevisaoCard(
                    dia = dia,
                    onAbrirPendencia = onAbrirPendencia,
                    destaquePendencia = true
                )
            }
        }

        if (diasResolvidos.isNotEmpty()) {
            item {
                SecaoTitulo(
                    titulo = "Dias revisados",
                    descricao = "Dias que já receberam uma decisão manual e estão prontos para importar.",
                )
            }
            items(diasResolvidos) { dia ->
                DiaRevisaoCard(
                    dia = dia,
                    onAbrirPendencia = onAbrirPendencia,
                    destaquePendencia = false
                )
            }
        }

        if (diasAutomaticos.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Importação automática",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Esses dias serão importados automaticamente. Eles ficam recolhidos por padrão para manter o foco nas pendências, mas você pode expandir para conferir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { mostrarDiasAutomaticos = !mostrarDiasAutomaticos },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (mostrarDiasAutomaticos) "Ocultar dias automáticos" else "Mostrar ${diasAutomaticos.size} dia(s) automático(s)")
                        }
                    }
                }
            }
            if (mostrarDiasAutomaticos) {
                items(diasAutomaticos) { dia ->
                    DiaRevisaoCard(
                        dia = dia,
                        onAbrirPendencia = onAbrirPendencia,
                        destaquePendencia = false
                    )
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onCancelar,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
                Button(
                    onClick = onConcluir,
                    enabled = sessao.podeConcluirImportacao,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Concluir importação")
                }
            }
        }
    }
}

@Composable
private fun DiaRevisaoCard(
    dia: DiaImportacaoAssistidaPontoFacil,
    onAbrirPendencia: (java.time.LocalDate, String) -> Unit,
    destaquePendencia: Boolean,
) {
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (destaquePendencia) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "${dia.data.format(fmt)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                dia.status.name.replace("_", " "),
                style = MaterialTheme.typography.labelMedium,
                color = if (destaquePendencia) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
            )
            if (dia.batidasArquivo.isNotEmpty()) {
                Text(
                    "Batidas do arquivo: ${dia.batidasArquivo.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (dia.ausenciasExistentesApp.isNotEmpty()) {
                Text(
                    "Ausências já no app: ${dia.ausenciasExistentesApp.joinToString { it.tipo.descricao }}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (dia.pendencias.isNotEmpty()) {
                HorizontalDivider()
                dia.pendenciasOrdenadas.forEach { pendencia ->
                    ListItem(
                        headlineContent = { Text(pendencia.descricao) },
                        supportingContent = {
                            Text(
                                "${
                                    pendencia.tipo.name.replace(
                                        "_",
                                        " "
                                    )
                                } • ${pendencia.status.name.replace("_", " ")}"
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = when (pendencia.tipo) {
                                    TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> Icons.Outlined.Edit
                                    TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> Icons.Outlined.AccountBalance
                                    TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> Icons.Outlined.HourglassEmpty
                                    else -> Icons.Outlined.Warning
                                },
                                contentDescription = null,
                            )
                        },
                        trailingContent = {
                            if (pendencia.status == StatusPendenciaImportacaoAssistida.ABERTA || pendencia.status.isFinalizada) {
                                OutlinedButton(onClick = {
                                    onAbrirPendencia(
                                        dia.data,
                                        pendencia.id
                                    )
                                }) {
                                    Text(if (pendencia.status == StatusPendenciaImportacaoAssistida.ABERTA) "Resolver" else "Ajustar")
                                }
                            }
                        },
                    )
                }
            }
            if (dia.previa.batidasParaImportar.isNotEmpty() || dia.previa.ausenciasParaCriar.isNotEmpty() || dia.previa.eventosBancoParaCriar.isNotEmpty()) {
                HorizontalDivider()
                Text("Prévia final", style = MaterialTheme.typography.labelLarge)
                if (dia.previa.batidasParaImportar.isNotEmpty()) {
                    Text(
                        "Batidas: ${dia.previa.batidasParaImportar.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (dia.previa.ausenciasParaCriar.isNotEmpty()) {
                    Text(
                        "Ausências: ${
                            dia.previa.ausenciasParaCriar.joinToString(" | ") {
                                formatarPreviaAusencia(
                                    it
                                )
                            }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (dia.previa.eventosBancoParaCriar.isNotEmpty()) {
                    Text(
                        "Eventos de banco: ${
                            dia.previa.eventosBancoParaCriar.joinToString(" | ") {
                                formatarPreviaEventoBanco(
                                    it
                                )
                            }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (dia.previa.anotacoesParaCriar.isNotEmpty()) {
                    Text(
                        "Anotações: ${dia.previa.anotacoesParaCriar.joinToString(" | ") { it.titulo.ifBlank { it.descricao } }}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun SecaoTitulo(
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
private fun ResolucaoPendenciaSheet(
    sessao: SessaoImportacaoAssistidaPontoFacil,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    onDismiss: () -> Unit,
    onAplicarDecisao: (DecisaoPendenciaPontoFacil) -> Unit,
) {
    val duracaoInicialMinutos = when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.duracaoMinutos
        else -> pendencia.duracaoSugeridaMinutos
    }
    val saldoInicialMinutos = when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> decisao.minutos
        else -> ImportacaoAssistidaPontoFacilEngine.inferirMinutosAjuste(
            pendencia.detalheOriginal ?: pendencia.descricao,
            pendencia.duracaoSugeridaMinutos,
        )
    }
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
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                pendencia.descricao,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                pendencia.tipo.name.replace("_", " "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            when (pendencia.tipo) {
                TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> {
                    Button(onClick = {
                        onAplicarDecisao(
                            DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado(
                                pendencia.id,
                                observacao = observacao
                            )
                        )
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Aprovar anotação")
                    }
                    OutlinedButton(onClick = {
                        onAplicarDecisao(DecisaoPendenciaPontoFacil.IgnorarBancoZerado(pendencia.id))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ignorar")
                    }
                }

                TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> {
                    Text("Converter em ausência", style = MaterialTheme.typography.labelLarge)
                    SeletorTipoAusencia(
                        valorAtual = tipoAusencia,
                        onSelecionar = { tipoAusencia = it })
                    TimePickerField(
                        label = "Hora inicial",
                        selectedTime = horaInicio ?: LocalTime.of(0, 0),
                        onTimeSelected = { horaInicio = it },
                        modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onAplicarDecisao(
                                DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia(
                                    pendenciaId = pendencia.id,
                                    tipoAusencia = tipoAusencia,
                                    dataInicio = pendencia.data,
                                    dataFim = pendencia.data,
                                    horaInicio = horaInicio,
                                    duracaoMinutos = duracaoSelecionadaMinutos,
                                    observacao = observacao,
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Salvar como ausência")
                    }
                    HorizontalDivider()
                    Text(
                        "Converter em ajuste manual de saldo",
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedTextField(
                        value = saldoMinutos,
                        onValueChange = { saldoMinutos = it },
                        label = { Text("Minutos (+/-)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val minutos = saldoMinutos.toIntOrNull() ?: 0
                            onAplicarDecisao(
                                DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco(
                                    pendenciaId = pendencia.id,
                                    data = pendencia.data,
                                    minutos = minutos,
                                    inferenciaAutomatica = ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo(
                                        pendencia.detalheOriginal ?: pendencia.descricao
                                    ) != null,
                                    observacao = observacao,
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Salvar como ajuste de saldo")
                    }
                    OutlinedButton(onClick = {
                        onAplicarDecisao(
                            DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao(
                                pendencia.id,
                                observacao = observacao
                            )
                        )
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Aprovar só como anotação")
                    }
                    OutlinedButton(onClick = {
                        onAplicarDecisao(DecisaoPendenciaPontoFacil.IgnorarAjusteManual(pendencia.id))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ignorar")
                    }
                }

                TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> {
                    TimePickerField(
                        label = "Nova batida",
                        selectedTime = horaInicio ?: LocalTime.of(0, 0),
                        onTimeSelected = { horaInicio = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = {
                        val hora = horaInicio ?: return@Button
                        onAplicarDecisao(
                            DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto(
                                pendenciaId = pendencia.id,
                                data = pendencia.data,
                                horarioNovoPonto = hora,
                            )
                        )
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Adicionar ponto")
                    }
                    OutlinedButton(onClick = {
                        val dia = sessao.dias.firstOrNull { it.data == pendencia.data }
                            ?: return@OutlinedButton
                        val ultima = dia.batidasArquivo.maxOrNull() ?: return@OutlinedButton
                        onAplicarDecisao(
                            DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida(
                                pendenciaId = pendencia.id,
                                data = pendencia.data,
                                horarioRemovido = ultima,
                                removerUltimaBatida = true,
                            )
                        )
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Remover última batida")
                    }
                    OutlinedButton(onClick = {
                        onAplicarDecisao(
                            DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar(
                                pendencia.id
                            )
                        )
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ignorar o dia")
                    }
                }

                TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL,
                TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE,
                TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> {
                    Button(onClick = {
                        onAplicarDecisao(DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp(pendencia.id))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Manter dados do app")
                    }
                    OutlinedButton(onClick = {
                        onAplicarDecisao(
                            DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo(
                                pendencia.id
                            )
                        )
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Substituir pelo arquivo")
                    }
                    OutlinedButton(onClick = {
                        onAplicarDecisao(DecisaoPendenciaPontoFacil.IgnorarPendencia(pendencia.id))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ignorar")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorTipoAusencia(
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

@Composable
private fun ResumoArquivoCard(preview: PreviewInfo) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Arquivo reconhecido",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            InfoRow("App de origem", preview.appOrigem)
            InfoRow("Gerado em", preview.geradoEm)
            InfoRow("Período", preview.periodoFormatado)
        }
    }
}

@Composable
private fun ResumoAnaliseCard(preview: PreviewInfo) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Resumo da análise",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            InfoRow("Dias encontrados", "${preview.diasEncontrados}")
            InfoRow("Dias com batidas", "${preview.diasComBatidas}")
            InfoRow("Batidas encontradas", "${preview.pontosEncontrados}")
            InfoRow("Ausências reconhecidas", "${preview.ausenciasImportaveis}")
            InfoRow("Pendências", "${preview.pendencias}")
        }
    }
}

@Composable
private fun AlertaPendenciasCard(preview: PreviewInfo) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "Pendências para revisão",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "A importação final só será habilitada quando todas as pendências estiverem resolvidas ou ignoradas.",
                style = MaterialTheme.typography.bodySmall
            )
            if (preview.pendenciasBancoZerado > 0) InfoRow(
                "Banco zerado",
                "${preview.pendenciasBancoZerado}"
            )
            if (preview.pendenciasAjusteManual > 0) InfoRow(
                "Ajustes manuais",
                "${preview.pendenciasAjusteManual}"
            )
            if (preview.pendenciasBatidaImpar > 0) InfoRow(
                "Batidas ímpares",
                "${preview.pendenciasBatidaImpar}"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorEmprego(
    empregos: List<br.com.tlmacedo.meuponto.domain.model.Emprego>,
    empregoSelecionadoId: Long?,
    onAlterarEmprego: (Long) -> Unit,
) {
    if (empregos.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val empregoAtual = empregos.find { it.id == empregoSelecionadoId }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = empregoAtual?.apelido ?: empregoAtual?.nome ?: "Selecionar emprego",
            onValueChange = {},
            readOnly = true,
            label = { Text("Importar para o emprego") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            empregos.forEach { emprego ->
                DropdownMenuItem(
                    text = { Text(emprego.apelido ?: emprego.nome) },
                    onClick = {
                        onAlterarEmprego(emprego.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorEstrategia(
    estrategia: EstrategiaConflitoPonto,
    onAlterarEstrategia: (EstrategiaConflitoPonto) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = when (estrategia) {
                EstrategiaConflitoPonto.MANTER_ADICIONANDO -> "Manter dados atuais e adicionar novos"
                EstrategiaConflitoPonto.SOBRESCREVER_DIA -> "Sobrescrever registros do dia"
            },
            onValueChange = {},
            readOnly = true,
            label = { Text("Tipo de importação") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Manter dados atuais e adicionar novos") },
                onClick = {
                    onAlterarEstrategia(EstrategiaConflitoPonto.MANTER_ADICIONANDO)
                    expanded = false
                },
            )
            DropdownMenuItem(
                text = { Text("Sobrescrever registros do dia") },
                onClick = {
                    onAlterarEstrategia(EstrategiaConflitoPonto.SOBRESCREVER_DIA)
                    expanded = false
                },
            )
        }
    }
}

@Composable
private fun TelaRelatorio(
    resultado: ResultadoImportacaoPontoFacil,
    logSalvo: Boolean,
    onConcluir: () -> Unit,
    onNovaImportacao: () -> Unit,
    onCompartilhar: () -> String,
) {
    val context = LocalContext.current
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (resultado.sucesso) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (resultado.sucesso) Icons.Outlined.CheckCircle else Icons.Outlined.Error,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (resultado.sucesso) "Importação concluída" else "Importação com erros",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${resultado.periodoInicio?.format(fmt) ?: "?"} → ${
                            resultado.periodoFim?.format(
                                fmt
                            ) ?: "?"
                        }", style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Resumo final",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    InfoRow("Batidas importadas", "${resultado.pontosImportados}")
                    InfoRow("Ausências importadas", "${resultado.ausenciasImportadas}")
                    InfoRow("Eventos de banco", "${resultado.eventosBancoImportados}")
                    InfoRow("Anotações", "${resultado.anotacoesImportadas}")
                    InfoRow("Pendências resolvidas", "${resultado.pendenciasResolvidas}")
                    InfoRow("Erros", "${resultado.erros.size}")
                }
            }
        }
        if (resultado.auditoria.isNotEmpty()) {
            item {
                Text(
                    "Auditoria",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(resultado.auditoria) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "${item.data.format(fmt)} • ${item.acao}",
                            fontWeight = FontWeight.SemiBold
                        )
                        item.valorOriginal?.let {
                            Text(
                                "Original: $it",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        item.valorAplicado?.let {
                            Text(
                                "Aplicado: $it",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        item.observacao?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConcluir,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Concluir") }
                OutlinedButton(onClick = {
                    val shareIntent =
                        android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, onCompartilhar())
                            putExtra(
                                android.content.Intent.EXTRA_SUBJECT,
                                "Relatório de Importação — Ponto Fácil"
                            )
                        }
                    context.startActivity(
                        android.content.Intent.createChooser(
                            shareIntent,
                            "Compartilhar relatório"
                        )
                    )
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Compartilhar relatório")
                }
                OutlinedButton(onClick = onNovaImportacao, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Importar outro arquivo")
                }
                if (logSalvo) {
                    Text(
                        "Relatório salvo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun TelaErro(
    mensagemErro: String?,
    onTentarNovamente: () -> Unit,
    onVoltar: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Error, contentDescription = null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(16.dp))
        Text("Não foi possível processar o arquivo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Verifique se o arquivo é um extrato válido exportado pelo app Ponto Fácil e tente novamente.",
            textAlign = TextAlign.Center
        )
        if (!mensagemErro.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                mensagemErro,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onTentarNovamente, modifier = Modifier.fillMaxWidth()) { Text("Tentar novamente") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onVoltar, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
    }
}

@Composable
private fun InfoRow(label: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

private fun formatarDuracaoHumana(totalMinutos: Long?): String? {
    totalMinutos ?: return null
    val horas = totalMinutos / 60L
    val minutos = totalMinutos % 60L
    return buildString {
        if (horas > 0) append("%02dh".format(Locale("pt", "BR"), horas))
        if (minutos > 0) {
            if (isNotEmpty()) append(' ')
            append("%02dmin".format(Locale("pt", "BR"), minutos))
        }
        if (isEmpty()) append("00min")
    }
}

private fun formatarPreviaAusencia(
    ausencia: br.com.tlmacedo.meuponto.domain.model.importacao.AusenciaResolvidaPontoFacil,
): String {
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    val periodo = when {
        ausencia.dataInicio != ausencia.dataFim -> {
            val dias = java.time.temporal.ChronoUnit.DAYS.between(
                ausencia.dataInicio,
                ausencia.dataFim
            ) + 1
            "${ausencia.dataInicio.format(fmt)} a ${ausencia.dataFim.format(fmt)} • ${dias} dia(s)"
        }

        else -> ausencia.dataInicio.format(fmt)
    }
    val duracao = formatarDuracaoHumana(ausencia.duracaoMinutos)
    return buildString {
        append(ausencia.tipoAusencia.descricao)
        append(" • ")
        append(periodo)
        duracao?.let {
            append(" • ")
            append(it)
        }
        ausencia.horaInicio?.let {
            append(" • início ")
            append(it)
        }
    }
}

private fun formatarPreviaEventoBanco(evento: EventoBancoHorasResolvidoPontoFacil): String {
    val sinal = if (evento.deltaMinutos > 0) "+" else ""
    val duracao = formatarDuracaoHumana(kotlin.math.abs(evento.deltaMinutos.toLong())) ?: "00min"
    return "${evento.tipoEvento.name.replace("_", " ")} • $sinal$duracao"
}

private fun parseHoraOrNull(valor: String): LocalTime? =
    runCatching { LocalTime.parse(valor) }.getOrNull()
