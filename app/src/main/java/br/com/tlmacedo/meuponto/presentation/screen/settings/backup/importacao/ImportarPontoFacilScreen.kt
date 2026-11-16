package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import br.com.tlmacedo.meuponto.util.pluralizar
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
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
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChip
import br.com.tlmacedo.meuponto.presentation.components.filter.AppFilterChipFlow
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedModalBottomSheet
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PT_BR_LOCALE: Locale = Locale.forLanguageTag("pt-BR")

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
                title = "Importar do Ponto Fácil", logo = br.com.tlmacedo.meuponto.presentation.components.rememberEmpregoAtivoBarra().logo,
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
                FaseImportacao.PARSEANDO -> TelaCarregando(
                    uiState.mensagemProcessamento
                        ?: "Processando arquivo…"
                )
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
    var filtroSelecionado by rememberSaveable(sessao.id) {
        mutableStateOf(RevisaoFiltro.PENDENCIAS)
    }

    // Se o filtro atual ficar vazio por causa de uma resolução, e houver pendências em outros filtros,
    // não mudamos automaticamente para não confundir o usuário, mas o filtro de Pendências
    // agora está mais robusto: um dia só sai dele quando TODAS as pendências do dia forem resolvidas.

    if (pendenciaSelecionada != null) {
        ResolucaoPendenciaSheet(
            sessao = sessao,
            pendencia = pendenciaSelecionada,
            onDismiss = onFecharPendencia,
            onAplicarDecisao = onAplicarDecisao,
        )
    }

    val diasFiltrados = when (filtroSelecionado) {
        RevisaoFiltro.PENDENCIAS -> diasComPendencia
        RevisaoFiltro.REVISADOS -> diasResolvidos
        RevisaoFiltro.AUTOMATICOS -> diasAutomaticos
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            ResumoRevisaoCard(
                sessao = sessao,
                diasComPendencia = diasComPendencia.size,
                diasResolvidos = diasResolvidos.size,
                diasAutomaticos = diasAutomaticos.size,
            )
        }
        item {
            RevisaoFiltroRow(
                filtroSelecionado = filtroSelecionado,
                diasComPendencia = diasComPendencia.size,
                diasResolvidos = diasResolvidos.size,
                diasAutomaticos = diasAutomaticos.size,
                onFiltroSelecionado = { filtroSelecionado = it },
            )
        }

        item {
            SecaoTitulo(
                titulo = filtroSelecionado.titulo,
                descricao = when (filtroSelecionado) {
                    RevisaoFiltro.PENDENCIAS -> "Resolva ou ignore esses pontos para liberar a importação final."
                    RevisaoFiltro.REVISADOS -> "Esses dias já receberam uma decisão manual e estão prontos para seguir."
                    RevisaoFiltro.AUTOMATICOS -> "Dias sem conflito, já validados para importação automática."
                },
            )
        }

        if (diasFiltrados.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Nada por aqui",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Nenhum dia se encaixa nesse filtro no momento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(diasFiltrados) { dia ->
                DiaRevisaoCard(
                    dia = dia,
                    onAbrirPendencia = onAbrirPendencia,
                    destaquePendencia = filtroSelecionado == RevisaoFiltro.PENDENCIAS && dia.temPendenciaAberta,
                )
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
private fun ResumoRevisaoCard(
    sessao: SessaoImportacaoAssistidaPontoFacil,
    diasComPendencia: Int,
    diasResolvidos: Int,
    diasAutomaticos: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Central de revisão",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Revise apenas o que precisa de intervenção. Nada é gravado no app antes de concluir a importação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoMetricCard("Dias no lote", "${sessao.totalDias}", Modifier.weight(1f))
                    ResumoMetricCard(
                        "Pendências abertas",
                        "${sessao.pendenciasAbertas}",
                        Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoMetricCard("Dias com pendência", "$diasComPendencia", Modifier.weight(1f))
                    ResumoMetricCard("Dias revisados", "$diasResolvidos", Modifier.weight(1f))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ResumoMetricCard("Dias automáticos", "$diasAutomaticos", Modifier.weight(1f))
                    ResumoMetricCard(
                        "Pendências resolvidas",
                        "${sessao.pendenciasResolvidas}",
                        Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumoMetricCard(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CardDefaults.shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                valor,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                titulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RevisaoFiltroRow(
    filtroSelecionado: RevisaoFiltro,
    diasComPendencia: Int,
    diasResolvidos: Int,
    diasAutomaticos: Int,
    onFiltroSelecionado: (RevisaoFiltro) -> Unit,
) {
    AppFilterChipFlow {
        RevisaoFiltro.entries.forEach { filtro ->
            val contador = when (filtro) {
                RevisaoFiltro.PENDENCIAS -> diasComPendencia
                RevisaoFiltro.REVISADOS -> diasResolvidos
                RevisaoFiltro.AUTOMATICOS -> diasAutomaticos
            }
            BadgeFilterChip(
                label = filtro.rotulo,
                contador = contador,
                selected = filtroSelecionado == filtro,
                onClick = { onFiltroSelecionado(filtro) },
            )
        }
    }
}

@Composable
private fun BadgeFilterChip(
    label: String,
    contador: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    AppFilterChip(
        selected = selected,
        label = "$label ($contador)",
        onClick = onClick,
    )
}

@Composable
private fun DiaRevisaoCard(
    dia: DiaImportacaoAssistidaPontoFacil,
    onAbrirPendencia: (java.time.LocalDate, String) -> Unit,
    destaquePendencia: Boolean,
) {
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (destaquePendencia) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.62f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        dia.data.format(fmt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    StatusChipImportacao(
                        texto = descreverStatusDia(dia),
                        destaque = destaquePendencia,
                    )
                }
                if (dia.pendencias.isNotEmpty()) {
                    Badge(
                        containerColor = if (destaquePendencia) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ) {
                        Text("${dia.pendencias.count { it.status == StatusPendenciaImportacaoAssistida.ABERTA }}")
                    }
                }
            }
            if (dia.batidasArquivo.isNotEmpty()) {
                Text(
                    "Batidas do arquivo: ${dia.batidasArquivo.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (
                dia.pontosExistentesApp.isNotEmpty() ||
                dia.ausenciasExistentesApp.isNotEmpty()
            ) {
                DadosAtuaisAppCard(
                    pontos = dia.pontosExistentesApp,
                    ausencias = dia.ausenciasExistentesApp,
                )
            }
            if (dia.pendencias.isNotEmpty()) {
                HorizontalDivider()
                dia.pendenciasOrdenadas.forEach { pendencia ->
                    ListItem(
                        headlineContent = { Text(pendencia.descricao) },
                        supportingContent = {
                            Text(
                                "${descreverTipoPendencia(pendencia.tipo)} • ${
                                    descreverStatusPendencia(
                                        pendencia.status
                                    )
                                }"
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
                                    Text(if (pendencia.status == StatusPendenciaImportacaoAssistida.ABERTA) "Resolver" else "Revisar")
                                }
                            }
                        },
                    )
                }
            }
            if (dia.previa.batidasParaImportar.isNotEmpty() || dia.previa.ausenciasParaCriar.isNotEmpty() || dia.previa.eventosBancoParaCriar.isNotEmpty() || dia.previa.anotacoesParaCriar.isNotEmpty()) {
                Surface(
                    shape = CardDefaults.shape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "Prévia do que será aplicado",
                            style = MaterialTheme.typography.labelLarge
                        )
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
    }
}

/**
 * Exibe os dados já cadastrados no aplicativo para apoiar a decisão do
 * usuário durante a revisão da importação.
 *
 * A seção é apenas informativa: não altera as regras de conflito nem os
 * objetos que serão persistidos.
 */
@Composable
private fun DadosAtuaisAppCard(
    pontos: List<Ponto>,
    ausencias: List<Ausencia>,
) {
    Surface(
        shape = CardDefaults.shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(
            alpha = 0.52f
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Dados atuais no app",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )

            if (pontos.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = if (pontos.size == 1) {
                            "1 registro de ponto"
                        } else {
                            "${pontos.size} registros de ponto"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    pontos
                        .sortedBy { it.dataHora }
                        .forEach { ponto ->
                            Text(
                                text = formatarPontoExistente(ponto),
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                }
            }

            if (pontos.isNotEmpty() && ausencias.isNotEmpty()) {
                HorizontalDivider()
            }

            if (ausencias.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (ausencias.size == 1) {
                            "1 ausência cadastrada"
                        } else {
                            "${ausencias.size} ausências cadastradas"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    ausencias
                        .sortedWith(
                            compareBy<Ausencia> { it.dataInicio }
                                .thenBy { it.tipo.descricao }
                        )
                        .forEach { ausencia ->
                            Surface(
                                shape = CardDefaults.shape,
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = ausencia.tipo.descricao,
                                        style =
                                            MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )

                                    formatarPeriodoAusencia(
                                        ausencia
                                    ).forEach { linha ->
                                        Text(
                                            text = linha,
                                            style =
                                                MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}

private fun formatarPontoExistente(
    ponto: Ponto,
): String = buildString {
    append("• ")
    append(ponto.horaFormatada)

    if (ponto.temAjusteTolerancia) {
        append(" → considerado ")
        append(ponto.horaConsideradaFormatada)
    }

    ponto.nsr
        ?.takeIf { it.isNotBlank() }
        ?.let {
            append(" • NSR ")
            append(it)
        }

    if (ponto.isEditadoManualmente) {
        append(" • editado manualmente")
    }

    ponto.observacao
        ?.takeIf { it.isNotBlank() }
        ?.let {
            append("\n  Observação: ")
            append(it)
        }

    ponto.endereco
        ?.takeIf { it.isNotBlank() }
        ?.let {
            append("\n  Local: ")
            append(it)
        }
}

private fun formatarPeriodoAusencia(
    ausencia: Ausencia,
): List<String> {
    val dataFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)

    val linhas = mutableListOf<String>()

    val periodo = if (
        ausencia.dataInicio == ausencia.dataFim
    ) {
        ausencia.dataInicio.format(dataFormatter)
    } else {
        "${ausencia.dataInicio.format(dataFormatter)} a " +
                ausencia.dataFim.format(dataFormatter)
    }

    linhas += "Período: $periodo"

    ausencia.horaInicio?.let { inicio ->
        val duracao = ausencia.duracaoDeclaracaoMinutos

        if (duracao != null && duracao > 0) {
            val fim = inicio.plusMinutes(duracao.toLong())

            linhas += buildString {
                append("Horário: ")
                append(inicio)
                append(" às ")
                append(fim)
                append(" • ")
                append(formatarMinutosAusencia(duracao))
            }
        } else {
            linhas += "Início: $inicio"
        }
    }

    ausencia.duracaoAbonoMinutos
        ?.takeIf { it > 0 }
        ?.let {
            linhas += "Abono: ${formatarMinutosAusencia(it)}"
        }

    ausencia.descricao
        ?.takeIf {
            it.isNotBlank() &&
                    !it.equals(
                        ausencia.tipo.descricao,
                        ignoreCase = true
                    )
        }
        ?.let {
            linhas += "Descrição: $it"
        }

    ausencia.observacao
        ?.takeIf { it.isNotBlank() }
        ?.let {
            linhas += "Observação: $it"
        }

    val periodoAquisitivo = when {
        ausencia.dataInicioPeriodoAquisitivo != null &&
                ausencia.dataFimPeriodoAquisitivo != null -> {
            ausencia.dataInicioPeriodoAquisitivo.format(
                dataFormatter
            ) + " a " +
                    ausencia.dataFimPeriodoAquisitivo.format(
                        dataFormatter
                    )
        }

        !ausencia.periodoAquisitivo.isNullOrBlank() -> {
            ausencia.periodoAquisitivo
        }

        else -> null
    }

    periodoAquisitivo?.let {
        linhas += "Período aquisitivo: $it"
    }

    if (!ausencia.imagemUri.isNullOrBlank()) {
        linhas += "Anexo: imagem disponível"
    }

    if (!ausencia.ativo) {
        linhas += "Situação: desativada"
    }

    return linhas
}

private fun formatarMinutosAusencia(
    totalMinutos: Int,
): String {
    val horas = totalMinutos / 60
    val minutos = totalMinutos % 60

    return when {
        horas > 0 && minutos > 0 ->
            "${horas}h ${minutos.toString().padStart(2, '0')}min"

        horas > 0 ->
            "${horas}h"

        else ->
            "${minutos}min"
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

private enum class RevisaoFiltro(
    val rotulo: String,
    val titulo: String,
) {
    PENDENCIAS("Pendências", "Pendências para resolver"),
    REVISADOS("Revisados", "Dias revisados"),
    AUTOMATICOS("Automáticos", "Dias automáticos"),
}

internal enum class ResolucaoAba(
    val rotulo: String,
    val titulo: String,
    val descricao: String,
    val acaoPrimaria: String,
) {
    APROVAR_ANOTACAO(
        rotulo = "Aprovar anotação",
        titulo = "Registrar anotação informativa",
        descricao = "Mantém o registro do banco zerado como anotação e evento neutro de auditoria.",
        acaoPrimaria = "Aprovar",
    ),
    IGNORAR_BANCO(
        rotulo = "Ignorar",
        titulo = "Ignorar banco zerado",
        descricao = "Descarta essa informação do arquivo sem criar anotação no app.",
        acaoPrimaria = "Ignorar",
    ),
    AUSENCIA(
        rotulo = "Ausência",
        titulo = "Converter em ausência",
        descricao = "Cria uma ausência no dia com horário e duração revisados por você.",
        acaoPrimaria = "Salvar ausência",
    ),
    SALDO(
        rotulo = "Saldo",
        titulo = "Converter em ajuste de saldo",
        descricao = "Cria um evento de banco de horas com crédito ou débito manual.",
        acaoPrimaria = "Salvar saldo",
    ),
    ANOTACAO(
        rotulo = "Anotação",
        titulo = "Aprovar apenas como anotação",
        descricao = "Guarda o ajuste manual só como referência, sem impactar ausências ou saldo.",
        acaoPrimaria = "Salvar anotação",
    ),
    IGNORAR_AJUSTE(
        rotulo = "Ignorar",
        titulo = "Ignorar ajuste manual",
        descricao = "Descarta esse ajuste do arquivo e não cria nenhum dado no app.",
        acaoPrimaria = "Ignorar ajuste",
    ),
    ADICIONAR_PONTO(
        rotulo = "Adicionar ponto",
        titulo = "Completar a sequência de batidas",
        descricao = "Adiciona uma nova batida para deixar o dia consistente antes da importação.",
        acaoPrimaria = "Adicionar ponto",
    ),
    REMOVER_ULTIMA(
        rotulo = "Remover última",
        titulo = "Remover a última batida do arquivo",
        descricao = "Descarta a batida final identificada no arquivo para corrigir a quantidade ímpar.",
        acaoPrimaria = "Remover batida",
    ),
    IGNORAR_DIA(
        rotulo = "Ignorar dia",
        titulo = "Ignorar as batidas deste dia",
        descricao = "Descarta todas as batidas importáveis deste dia e mantém o restante como está.",
        acaoPrimaria = "Ignorar dia",
    ),
    MANTER_APP(
        rotulo = "Manter app",
        titulo = "Preservar o que já existe no app",
        descricao = "Mantém os dados atuais do app e descarta os itens conflitantes do arquivo.",
        acaoPrimaria = "Manter dados",
    ),
    SUBSTITUIR_ARQUIVO(
        rotulo = "Substituir arquivo",
        titulo = "Usar os dados do arquivo",
        descricao = "Prioriza o conteúdo importado do Ponto Fácil para este dia.",
        acaoPrimaria = "Substituir",
    ),
    IGNORAR_CONFLITO(
        rotulo = "Ignorar",
        titulo = "Ignorar pendência",
        descricao = "Descarta os dados conflitantes deste item e segue sem importar esse trecho.",
        acaoPrimaria = "Ignorar",
    ),
}

private data class ConfirmacaoAcaoImportacao(
    val titulo: String,
    val descricao: String,
    val confirmarLabel: String,
    val decisao: DecisaoPendenciaPontoFacil,
)

internal fun resolverDuracaoInicial(pendencia: PendenciaImportacaoAssistidaPontoFacil): Long? =
    when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.duracaoMinutos
        else -> pendencia.duracaoSugeridaMinutos
    }

internal fun resolverSaldoInicial(pendencia: PendenciaImportacaoAssistidaPontoFacil): Int =
    when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> decisao.minutos
        else -> ImportacaoAssistidaPontoFacilEngine.inferirMinutosAjuste(
            pendencia.detalheOriginal ?: pendencia.descricao,
            pendencia.duracaoSugeridaMinutos,
        )
    }

internal fun sugerirAbaInicialResolucao(
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
): ResolucaoAba =
    when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado -> ResolucaoAba.APROVAR_ANOTACAO
        is DecisaoPendenciaPontoFacil.IgnorarBancoZerado -> ResolucaoAba.IGNORAR_BANCO
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> ResolucaoAba.AUSENCIA
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> ResolucaoAba.SALDO
        is DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao -> ResolucaoAba.ANOTACAO
        is DecisaoPendenciaPontoFacil.IgnorarAjusteManual -> ResolucaoAba.IGNORAR_AJUSTE
        is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto -> ResolucaoAba.ADICIONAR_PONTO
        is DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida -> ResolucaoAba.REMOVER_ULTIMA
        is DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar -> ResolucaoAba.IGNORAR_DIA
        is DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp -> ResolucaoAba.MANTER_APP
        is DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo -> ResolucaoAba.SUBSTITUIR_ARQUIVO
        is DecisaoPendenciaPontoFacil.IgnorarPendencia -> ResolucaoAba.IGNORAR_CONFLITO
        null -> when (pendencia.tipo) {
            TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> ResolucaoAba.APROVAR_ANOTACAO
            TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> when {
                pendencia.duracaoSugeridaMinutos != null -> ResolucaoAba.AUSENCIA
                ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo(
                    pendencia.detalheOriginal ?: pendencia.descricao
                ) != null -> ResolucaoAba.SALDO

                else -> ResolucaoAba.ANOTACAO
            }

            TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> ResolucaoAba.ADICIONAR_PONTO
            TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL,
            TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE,
            TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> ResolucaoAba.MANTER_APP
        }
    }

private fun abasDisponiveis(
    tipo: TipoPendenciaImportacaoAssistida,
): List<ResolucaoAba> =
    when (tipo) {
        TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> listOf(
            ResolucaoAba.APROVAR_ANOTACAO,
            ResolucaoAba.IGNORAR_BANCO,
        )

        TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> listOf(
            ResolucaoAba.AUSENCIA,
            ResolucaoAba.SALDO,
            ResolucaoAba.ANOTACAO,
            ResolucaoAba.IGNORAR_AJUSTE,
        )

        TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> listOf(
            ResolucaoAba.ADICIONAR_PONTO,
            ResolucaoAba.REMOVER_ULTIMA,
            ResolucaoAba.IGNORAR_DIA,
        )

        TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL,
        TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE,
        TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> listOf(
            ResolucaoAba.MANTER_APP,
            ResolucaoAba.SUBSTITUIR_ARQUIVO,
            ResolucaoAba.IGNORAR_CONFLITO,
        )
    }

private fun validarResolucao(
    aba: ResolucaoAba,
    horaInicio: LocalTime?,
    duracaoSelecionadaMinutos: Long?,
    saldoMinutos: String,
    ultimaBatida: LocalTime?,
): String? =
    when (aba) {
        ResolucaoAba.AUSENCIA -> when {
            duracaoSelecionadaMinutos == null || duracaoSelecionadaMinutos <= 0L -> "Informe uma duração válida para a ausência."
            else -> null
        }

        ResolucaoAba.SALDO -> if (saldoMinutos.toIntOrNull() == null) {
            "Digite um valor numérico em minutos para o ajuste de saldo."
        } else {
            null
        }

        ResolucaoAba.ADICIONAR_PONTO -> if (horaInicio == null) {
            "Escolha o horário da nova batida antes de aplicar."
        } else {
            null
        }

        ResolucaoAba.REMOVER_ULTIMA -> if (ultimaBatida == null) {
            "Não foi possível localizar a última batida do arquivo para remover."
        } else {
            null
        }

        else -> null
    }

private fun construirDecisaoSelecionada(
    aba: ResolucaoAba,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    tipoAusencia: TipoAusencia,
    horaInicio: LocalTime?,
    duracaoSelecionadaMinutos: Long?,
    observacao: String,
    saldoMinutos: String,
    ultimaBatida: LocalTime?,
): DecisaoPendenciaPontoFacil? =
    when (aba) {
        ResolucaoAba.APROVAR_ANOTACAO -> DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado(
            pendencia.id,
            observacao = observacao,
        )

        ResolucaoAba.IGNORAR_BANCO -> DecisaoPendenciaPontoFacil.IgnorarBancoZerado(pendencia.id)
        ResolucaoAba.AUSENCIA -> {
            val duracao = duracaoSelecionadaMinutos ?: return null
            DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia(
                pendenciaId = pendencia.id,
                tipoAusencia = tipoAusencia,
                dataInicio = pendencia.data,
                dataFim = pendencia.data,
                horaInicio = horaInicio,
                duracaoMinutos = duracao,
                observacao = observacao,
            )
        }

        ResolucaoAba.SALDO -> {
            val minutos = saldoMinutos.toIntOrNull() ?: return null
            DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco(
                pendenciaId = pendencia.id,
                data = pendencia.data,
                minutos = minutos,
                inferenciaAutomatica = ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo(
                    pendencia.detalheOriginal ?: pendencia.descricao
                ) != null,
                observacao = observacao,
            )
        }

        ResolucaoAba.ANOTACAO -> DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao(
            pendencia.id,
            observacao = observacao,
        )

        ResolucaoAba.IGNORAR_AJUSTE -> DecisaoPendenciaPontoFacil.IgnorarAjusteManual(pendencia.id)
        ResolucaoAba.ADICIONAR_PONTO -> {
            val hora = horaInicio ?: return null
            DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto(
                pendenciaId = pendencia.id,
                data = pendencia.data,
                horarioNovoPonto = hora,
            )
        }

        ResolucaoAba.REMOVER_ULTIMA -> {
            val ultima = ultimaBatida ?: return null
            DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida(
                pendenciaId = pendencia.id,
                data = pendencia.data,
                horarioRemovido = ultima,
                removerUltimaBatida = true,
            )
        }

        ResolucaoAba.IGNORAR_DIA -> DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar(pendencia.id)
        ResolucaoAba.MANTER_APP -> DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp(pendencia.id)
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo(
            pendencia.id
        )

        ResolucaoAba.IGNORAR_CONFLITO -> DecisaoPendenciaPontoFacil.IgnorarPendencia(pendencia.id)
    }

internal fun requerConfirmacaoAcao(
    aba: ResolucaoAba,
    dia: DiaImportacaoAssistidaPontoFacil?,
): Boolean =
    when (aba) {
        ResolucaoAba.SUBSTITUIR_ARQUIVO,
        ResolucaoAba.REMOVER_ULTIMA,
        ResolucaoAba.IGNORAR_DIA,
        ResolucaoAba.IGNORAR_AJUSTE,
        ResolucaoAba.IGNORAR_CONFLITO -> true

        ResolucaoAba.MANTER_APP -> !dia?.batidasArquivo.isNullOrEmpty() || !dia?.eventosArquivo.isNullOrEmpty()
        else -> false
    }

private fun criarConfirmacaoAcao(
    aba: ResolucaoAba,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    decisao: DecisaoPendenciaPontoFacil,
): ConfirmacaoAcaoImportacao =
    when (aba) {
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> ConfirmacaoAcaoImportacao(
            titulo = "Substituir dados do app por dados do arquivo?",
            descricao = "Essa escolha prioriza o conteúdo importado para ${
                pendencia.data.format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
                )
            }. Revise se o arquivo está correto antes de seguir.",
            confirmarLabel = "Substituir",
            decisao = decisao,
        )

        ResolucaoAba.MANTER_APP -> ConfirmacaoAcaoImportacao(
            titulo = "Manter somente os dados atuais do app?",
            descricao = "As batidas importáveis desse dia serão descartadas para preservar o que já existe no app.",
            confirmarLabel = "Manter app",
            decisao = decisao,
        )

        ResolucaoAba.REMOVER_ULTIMA -> ConfirmacaoAcaoImportacao(
            titulo = "Remover a última batida do arquivo?",
            descricao = "Essa ação descarta uma batida da importação para corrigir a sequência do dia.",
            confirmarLabel = "Remover",
            decisao = decisao,
        )

        ResolucaoAba.IGNORAR_DIA -> ConfirmacaoAcaoImportacao(
            titulo = "Ignorar todas as batidas deste dia?",
            descricao = "As batidas importáveis desse dia não serão aplicadas no app.",
            confirmarLabel = "Ignorar dia",
            decisao = decisao,
        )

        ResolucaoAba.IGNORAR_AJUSTE,
        ResolucaoAba.IGNORAR_CONFLITO -> ConfirmacaoAcaoImportacao(
            titulo = "Ignorar esta pendência?",
            descricao = "Os dados relacionados a essa pendência serão descartados da importação.",
            confirmarLabel = "Ignorar",
            decisao = decisao,
        )

        else -> error("A confirmação só deve ser criada para ações destrutivas.")
    }

private fun descreverImpactoResolucao(
    aba: ResolucaoAba,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    horaInicio: LocalTime?,
    duracaoSelecionadaMinutos: Long?,
    saldoMinutos: String,
    ultimaBatida: LocalTime?,
): String =
    when (aba) {
        ResolucaoAba.APROVAR_ANOTACAO -> "Será criada uma anotação de banco zerado para manter o histórico dessa importação."
        ResolucaoAba.IGNORAR_BANCO -> "Nenhuma anotação será criada para este banco zerado."
        ResolucaoAba.AUSENCIA -> {
            val hora = horaInicio?.toString() ?: "hora a definir"
            val duracao = formatarDuracaoHumana(duracaoSelecionadaMinutos) ?: "duração a definir"
            "Será criada uma ausência no dia ${
                pendencia.data.format(
                    DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy",
                        PT_BR_LOCALE
                    )
                )
            } com início às $hora e duração de $duracao."
        }

        ResolucaoAba.SALDO -> {
            val minutos = saldoMinutos.toIntOrNull()
            val sinal = if ((minutos ?: 0) > 0) "+" else ""
            val duracao = formatarDuracaoHumana(kotlin.math.abs((minutos ?: 0).toLong())) ?: "00min"
            "Será criado um evento de banco de horas de $sinal$duracao."
        }

        ResolucaoAba.ANOTACAO -> "Será registrada apenas uma anotação informativa, sem alterar banco de horas nem ausências."
        ResolucaoAba.IGNORAR_AJUSTE -> "O ajuste manual do arquivo será descartado."
        ResolucaoAba.ADICIONAR_PONTO -> "Será adicionada uma nova batida em ${horaInicio?.toString() ?: "horário a definir"} para completar a sequência do dia."
        ResolucaoAba.REMOVER_ULTIMA -> "A batida ${ultimaBatida?.toString() ?: "final"} será removida do lote importado."
        ResolucaoAba.IGNORAR_DIA -> "Todas as batidas importáveis deste dia serão ignoradas."
        ResolucaoAba.MANTER_APP -> "Os dados atuais do app serão preservados e os dados conflitantes do arquivo serão descartados."
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> "O app passará a considerar os dados do arquivo como referência principal deste dia."
        ResolucaoAba.IGNORAR_CONFLITO -> "Essa pendência será descartada e nenhum novo dado desse conflito será importado."
    }

private fun descreverStatusDia(dia: DiaImportacaoAssistidaPontoFacil): String =
    when {
        dia.temPendenciaAberta -> "Aguardando decisão"
        dia.decisoes.isNotEmpty() -> "Revisado e pronto"
        else -> "Pronto automaticamente"
    }

private fun descreverStatusPendencia(status: StatusPendenciaImportacaoAssistida): String =
    when (status) {
        StatusPendenciaImportacaoAssistida.ABERTA -> "Aguardando decisão"
        StatusPendenciaImportacaoAssistida.RESOLVIDA -> "Resolvida"
        StatusPendenciaImportacaoAssistida.IGNORADA -> "Ignorada"
        StatusPendenciaImportacaoAssistida.APROVADA_COM_ANOTACAO -> "Aprovada com anotação"
        StatusPendenciaImportacaoAssistida.CONVERTIDA_EM_AUSENCIA -> "Convertida em ausência"
        StatusPendenciaImportacaoAssistida.AJUSTADA_COM_BATIDA_MANUAL -> "Corrigida manualmente"
        StatusPendenciaImportacaoAssistida.DESCARTADA -> "Descartada"
    }

private fun descreverTipoPendencia(tipo: TipoPendenciaImportacaoAssistida): String =
    when (tipo) {
        TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> "Banco zerado"
        TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> "Ajuste manual"
        TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> "Batida ímpar"
        TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL -> "Duplicata provável"
        TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE -> "Conflito com ausência"
        TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> "Evento desconhecido"
    }

@Composable
private fun StatusChipImportacao(
    texto: String,
    destaque: Boolean,
) {
    androidx.compose.material3.FilterChip(
        selected = true,
        onClick = {},
        enabled = false,
        label = { Text(texto) },
        colors = FilterChipDefaults.filterChipColors(
            disabledContainerColor = if (destaque) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            },
            disabledLabelColor = if (destaque) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
        ),
    )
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
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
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
        if (resultado.diasRecalculados > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Recálculo de integridade",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "As batidas importadas passaram pelo motor de tolerâncias do app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        InfoRow("Dias processados", "${resultado.diasRecalculados}")
                        InfoRow("Pontos validados", "${resultado.pontosRecalculados}")
                        InfoRow(
                            "Tolerâncias aplicadas",
                            "${resultado.pontosComHoraConsideradaAtualizada}"
                        )
                    }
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
        if (horas > 0) append("%02dh".format(PT_BR_LOCALE, horas))
        if (minutos > 0) {
            if (isNotEmpty()) append(' ')
            append("%02dmin".format(PT_BR_LOCALE, minutos))
        }
        if (isEmpty()) append("00min")
    }
}

private fun formatarPreviaAusencia(
    ausencia: br.com.tlmacedo.meuponto.domain.model.importacao.AusenciaResolvidaPontoFacil,
): String {
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
    val periodo = when {
        ausencia.dataInicio != ausencia.dataFim -> {
            val dias = java.time.temporal.ChronoUnit.DAYS.between(
                ausencia.dataInicio,
                ausencia.dataFim
            ) + 1
            "${ausencia.dataInicio.format(fmt)} a ${ausencia.dataFim.format(fmt)} • ${pluralizar(dias, "dia", "dias")}"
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
