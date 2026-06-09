package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacao
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import kotlinx.coroutines.flow.collectLatest
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun reiniciarApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
    intent?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportarPontoFacilScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportarPontoFacilViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.onAction(ImportarPontoFacilAction.SelecionarArquivo(it)) }
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collectLatest { evento ->
            when (evento) {
                is ImportarPontoFacilEvent.MostrarMensagem -> snackbarHostState.showSnackbar(evento.mensagem)
                is ImportarPontoFacilEvent.SolicitarReinicio -> snackbarHostState.showSnackbar("Importação concluída.")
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
                FaseImportacao.IDLE -> TelaIdle(onSelecionarArquivo = { fileLauncher.launch("application/*") })
                FaseImportacao.PARSEANDO -> TelaCarregando("Lendo arquivo...")
                FaseImportacao.PREVIEW -> TelaPreview(
                    uiState = uiState,
                    onAlterarEmprego = { viewModel.onAction(ImportarPontoFacilAction.AlterarEmprego(it)) },
                    onAlterarEstrategia = { viewModel.onAction(ImportarPontoFacilAction.AlterarEstrategia(it)) },
                    onConfirmar = {
                        val empregoId = uiState.empregoSelecionadoId ?: return@TelaPreview
                        viewModel.onAction(ImportarPontoFacilAction.ConfirmarImportacao(empregoId, uiState.estrategia))
                    },
                    onCancelar = { viewModel.onAction(ImportarPontoFacilAction.Reiniciar) },
                )
                FaseImportacao.IMPORTANDO -> TelaCarregando("Importando registros...")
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
            imageVector = Icons.Outlined.FileOpen,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Importar do Ponto Fácil",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Selecione o arquivo .xlsx exportado pelo app Ponto Fácil para importar seus registros de ponto e ausências.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Como exportar do Ponto Fácil", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "No Ponto Fácil: Menu → Extrato → Exportar → Selecionar período → Exportar como Excel (.xlsx)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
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
            Text(mensagem, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelaPreview(
    uiState: ImportarPontoFacilUiState,
    onAlterarEmprego: (Long) -> Unit,
    onAlterarEstrategia: (EstrategiaConflitoPonto) -> Unit,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    val preview = uiState.previewInfo ?: return

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Arquivo reconhecido", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    InfoRow("App de origem", preview.appOrigem)
                    InfoRow("Gerado em", preview.geradoEm)
                    InfoRow("Período", preview.periodoFormatado)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Resumo da análise",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(8.dp))
                    InfoRow("Dias encontrados", "${preview.diasEncontrados}", MaterialTheme.colorScheme.onPrimaryContainer)
                    InfoRow(
                        "Dias com batidas",
                        "${preview.diasComBatidas}",
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    InfoRow(
                        "Batidas encontradas",
                        "${preview.pontosEncontrados}",
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    InfoRow(
                        "Eventos reconhecidos",
                        "${preview.eventosEspeciais}",
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Será importado com segurança",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(Modifier.height(8.dp))
                    InfoRow(
                        "Batidas de ponto",
                        "${preview.batidasImportaveis}",
                        MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    InfoRow(
                        "Ausências reconhecidas",
                        "${preview.ausenciasImportaveis}",
                        MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    InfoRow(
                        "Total seguro para importação",
                        "${preview.batidasImportaveis + preview.ausenciasImportaveis}",
                        MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Inclui batidas válidas, férias e feriados reconhecidos. Não inclui ajustes manuais nem banco de horas zerado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        if (preview.pendencias > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Pendências para revisão",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(Modifier.height(8.dp))
                        InfoRow(
                            "Total de pendências",
                            "${preview.pendencias}",
                            MaterialTheme.colorScheme.onErrorContainer
                        )

                        if (preview.pendenciasBancoZerado > 0) {
                            InfoRow(
                                "Banco de horas zerado",
                                "${preview.pendenciasBancoZerado}",
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        if (preview.pendenciasAjusteManual > 0) {
                            InfoRow(
                                "Ajustes manuais",
                                "${preview.pendenciasAjusteManual}",
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        if (preview.pendenciasBatidaImpar > 0) {
                            InfoRow(
                                "Dias com batida ímpar",
                                "${preview.pendenciasBatidaImpar}",
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Esses itens exigem decisão manual e não devem ser importados automaticamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }

        if (preview.ignorados > 0 || preview.conflitos > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Itens não importados automaticamente",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))

                        if (preview.ignorados > 0) {
                            InfoRow(
                                "Ignorados por regra",
                                "${preview.ignorados}",
                                MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (preview.conflitos > 0) {
                            InfoRow(
                                "Conflitos detectados",
                                "${preview.conflitos}",
                                MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Dias sem ponto registrado no arquivo não criam ponto, ausência ou pendência. O app calculará o saldo normalmente se for dia útil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Seletor de emprego
        if (uiState.empregos.isNotEmpty()) {
            item {
                var expanded by remember { mutableStateOf(false) }
                val empregoAtual = uiState.empregos.find { it.id == uiState.empregoSelecionadoId }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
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
                        uiState.empregos.forEach { emprego ->
                            DropdownMenuItem(
                                text = { Text(emprego.apelido ?: emprego.nome) },
                                onClick = { onAlterarEmprego(emprego.id); expanded = false },
                            )
                        }
                    }
                }
            }
        }

        // Seletor de estratégia
        item {
            var expanded by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = when (uiState.estrategia) {
                            EstrategiaConflitoPonto.MANTER_ADICIONANDO -> "Manter dados atuais e adicionar novos (recomendado)"
                            EstrategiaConflitoPonto.SOBRESCREVER_DIA -> "Sobrescrever registros pelos do arquivo importado"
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
                            text = { Text("Manter dados atuais e adicionar novos (recomendado)") },
                            onClick = { onAlterarEstrategia(EstrategiaConflitoPonto.MANTER_ADICIONANDO); expanded = false },
                        )
                        DropdownMenuItem(
                            text = { Text("Sobrescrever registros pelos do arquivo importado") },
                            onClick = { onAlterarEstrategia(EstrategiaConflitoPonto.SOBRESCREVER_DIA); expanded = false },
                        )
                    }
                }
                // Descrição da estratégia selecionada
                val descricao = when (uiState.estrategia) {
                    EstrategiaConflitoPonto.MANTER_ADICIONANDO ->
                        "Mantém seus registros atuais e adiciona apenas os novos. Batidas com diferença de até 5 min de uma já existente ficam como Pendência para revisão manual."
                    EstrategiaConflitoPonto.SOBRESCREVER_DIA ->
                        "Para cada dia presente no arquivo, apaga todos os pontos daquele dia no banco e substitui pelos do arquivo. Use com cuidado."
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(descricao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onCancelar, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = onConfirmar,
                    enabled = uiState.empregoSelecionadoId != null,
                    modifier = Modifier.weight(1f)
                ) { Text("Importar registros seguros") }
            }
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
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            val corCard = if (resultado.sucesso) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
            val corTexto = if (resultado.sucesso) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
            Card(colors = CardDefaults.cardColors(containerColor = corCard), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (resultado.sucesso) Icons.Outlined.CheckCircle else Icons.Outlined.Error,
                        contentDescription = null,
                        tint = corTexto,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (resultado.sucesso) "Importação concluída!" else "Importação com erros",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = corTexto,
                    )
                    Text(
                        text = "${resultado.periodoInicio?.format(fmt) ?: "?"} → ${resultado.periodoFim?.format(fmt) ?: "?"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = corTexto,
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Resumo da importação", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    InfoRow("Dias processados", "${resultado.diasProcessados}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    InfoRow("Batidas importadas", "${resultado.pontosImportados}", MaterialTheme.colorScheme.primary)
                    InfoRow("Batidas já existentes", "${resultado.pontosIgnorados}", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (resultado.pontosSubstituidos > 0) {
                        InfoRow("Batidas substituídas", "${resultado.pontosSubstituidos}", MaterialTheme.colorScheme.tertiary)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    InfoRow("Ausências importadas", "${resultado.ausenciasImportadas}", MaterialTheme.colorScheme.primary)
                    InfoRow("Ausências já existentes", "${resultado.ausenciasIgnoradas}", MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (logSalvo) {
            item {
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.width(4.dp))
                    Text("Relatório salvo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        }

        // Pendências
        if (resultado.temPendencias) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pendências (${resultado.pendencias.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Text(
                            "Os itens abaixo não foram importados automaticamente e precisam de revisão manual:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            items(resultado.pendencias) { pendencia ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ListItem(
                        headlineContent = {
                            Column {
                                Text(pendencia.descricao, style = MaterialTheme.typography.bodySmall)
                                if (pendencia.tipo == TipoPendenciaImportacao.DUPLICATA_PROXIMA &&
                                    pendencia.horarioExistente != null && pendencia.horarioImportado != null
                                ) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "Existente: ${pendencia.horarioExistente}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            "Importado: ${pendencia.horarioImportado}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                        },
                        overlineContent = { Text(pendencia.data.format(fmt)) },
                        leadingContent = {
                            Icon(
                                imageVector = when (pendencia.tipo) {
                                    TipoPendenciaImportacao.AJUSTE_MANUAL -> Icons.Outlined.Edit
                                    TipoPendenciaImportacao.BANCO_ZERADO -> Icons.Outlined.AccountBalance
                                    TipoPendenciaImportacao.BATIDA_IMPAR -> Icons.Outlined.HourglassEmpty
                                    TipoPendenciaImportacao.EVENTO_DESCONHECIDO -> Icons.Outlined.HelpOutline
                                    TipoPendenciaImportacao.DUPLICATA_PROXIMA -> Icons.Outlined.CompareArrows
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }

        // Erros
        if (resultado.temErros) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Error, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Erros (${resultado.erros.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
            items(resultado.erros) { erro ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ListItem(
                        headlineContent = { Text(erro.descricao, style = MaterialTheme.typography.bodySmall) },
                        overlineContent = { erro.data?.let { Text(it.format(fmt)) } },
                        leadingContent = { Icon(Icons.Outlined.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onConcluir, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Concluir")
                }
                OutlinedButton(
                    onClick = {
                        val texto = onCompartilhar()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, texto)
                            putExtra(Intent.EXTRA_SUBJECT, "Relatório de Importação — Ponto Fácil")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar relatório"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Compartilhar relatório")
                }
                OutlinedButton(onClick = onNovaImportacao, modifier = Modifier.fillMaxWidth()) {
                    Text("Importar outro arquivo")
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
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!mensagemErro.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Text(text = mensagemErro, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
            }
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = onTentarNovamente, modifier = Modifier.fillMaxWidth()) { Text("Tentar novamente") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onVoltar, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = valueColor)
    }
}
