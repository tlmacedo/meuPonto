package br.com.tlmacedo.meuponto.presentation.screen.chamado.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.tlmacedo.meuponto.domain.model.chamado.Chamado
import br.com.tlmacedo.meuponto.domain.model.chamado.PrioridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.SeveridadeChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import br.com.tlmacedo.meuponto.domain.model.chamado.TipoChamado
import br.com.tlmacedo.meuponto.presentation.components.MeuPontoTopBar
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedScaffold
import br.com.tlmacedo.meuponto.presentation.components.topbar.rememberEmpregoTopBarState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChamadoAtualizarScreen(
    onNavigateBack: () -> Unit,
    viewModel: ChamadoAtualizarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.sucesso) {
        if (uiState.sucesso) {
            viewModel.limparSucesso()
            onNavigateBack()
        }
    }

    val chamado = uiState.chamado
    if (chamado == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    ChamadoAtualizarContent(
        chamado = chamado,
        isSaving = uiState.isSaving,
        erro = uiState.erro,
        onBackClick = onNavigateBack,
        onSalvar = { status, tipo, severidade, prioridade, area, rqa, rdev, be, ba, hi, cr, sa, ca, vc, resp, msg ->
            viewModel.salvar(
                status, tipo, severidade, prioridade, area, rqa, rdev, be, ba, hi, cr, sa, ca, vc, resp, msg
            )
        }
    )
}

@Composable
fun ChamadoAtualizarContent(
    chamado: Chamado,
    isSaving: Boolean,
    erro: String?,
    onBackClick: () -> Unit,
    onSalvar: (StatusChamado, TipoChamado?, SeveridadeChamado?, PrioridadeChamado, String?, String?, String?, String?, String?, String?, String?, String?, String?, String?, String?, String) -> Unit
) {
    var status by remember { mutableStateOf(chamado.status) }
    var tipo by remember { mutableStateOf(chamado.tipo) }
    var severidade by remember { mutableStateOf(chamado.severidade) }
    var prioridade by remember { mutableStateOf(chamado.prioridade) }
    var area by remember { mutableStateOf(chamado.area ?: "") }
    var responsavelQA by remember { mutableStateOf(chamado.responsavelQA ?: "") }
    var responsavelDev by remember { mutableStateOf(chamado.responsavelDev ?: "") }
    var buildEncontrado by remember { mutableStateOf(chamado.buildEncontrado ?: "") }
    var buildAlvo by remember { mutableStateOf(chamado.buildAlvo ?: "") }
    var hipoteseInicial by remember { mutableStateOf(chamado.hipoteseInicial ?: "") }
    var causaRaiz by remember { mutableStateOf(chamado.causaRaiz ?: "") }
    var solucaoAplicada by remember { mutableStateOf(chamado.solucaoAplicada ?: "") }
    var criteriosAceite by remember { mutableStateOf(chamado.criteriosAceite ?: "") }
    var versaoCorrigida by remember { mutableStateOf(chamado.versaoCorrigida ?: "") }
    var resposta by remember { mutableStateOf(chamado.resposta ?: "") }
    var mensagemHistorico by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()
    val topBarState = rememberEmpregoTopBarState()

    ThemedScaffold(
        topBar = {
            MeuPontoTopBar(
                title = "Triar / Atualizar",
                subtitle = chamado.identificador,
                logo = topBarState.logo,
                showBackButton = true,
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionLabel("Status")
            EnumDropdown(
                label = status.label,
                entries = StatusChamado.entries.filter { it !in LEGACY_STATUS },
                labelOf = { it.label },
                onSelected = { status = it }
            )

            SectionLabel("Tipo")
            EnumDropdown(
                label = tipo?.label ?: "Selecione",
                entries = TipoChamado.entries,
                labelOf = { it.label },
                onSelected = { tipo = it }
            )

            SectionLabel("Severidade")
            EnumDropdown(
                label = severidade?.label ?: "Selecione",
                entries = SeveridadeChamado.entries,
                labelOf = { it.label },
                onSelected = { severidade = it }
            )

            SectionLabel("Prioridade")
            EnumDropdown(
                label = prioridade.label,
                entries = PrioridadeChamado.entries,
                labelOf = { it.label },
                onSelected = { prioridade = it }
            )

            OutlinedTextField(
                value = area, onValueChange = { area = it },
                label = { Text("Área do app") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            SectionLabel("Responsáveis")
            OutlinedTextField(
                value = responsavelQA, onValueChange = { responsavelQA = it },
                label = { Text("Responsável QA") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            OutlinedTextField(
                value = responsavelDev, onValueChange = { responsavelDev = it },
                label = { Text("Responsável Dev") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            SectionLabel("Builds")
            OutlinedTextField(
                value = buildEncontrado, onValueChange = { buildEncontrado = it },
                label = { Text("Build onde foi encontrado") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            OutlinedTextField(
                value = buildAlvo, onValueChange = { buildAlvo = it },
                label = { Text("Build alvo da correção") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            OutlinedTextField(
                value = versaoCorrigida, onValueChange = { versaoCorrigida = it },
                label = { Text("Versão corrigida") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            SectionLabel("Análise técnica")
            OutlinedTextField(
                value = hipoteseInicial, onValueChange = { hipoteseInicial = it },
                label = { Text("Hipótese inicial") }, modifier = Modifier.fillMaxWidth(), minLines = 2
            )
            OutlinedTextField(
                value = causaRaiz, onValueChange = { causaRaiz = it },
                label = { Text("Causa raiz") }, modifier = Modifier.fillMaxWidth(), minLines = 2
            )
            OutlinedTextField(
                value = solucaoAplicada, onValueChange = { solucaoAplicada = it },
                label = { Text("Solução aplicada") }, modifier = Modifier.fillMaxWidth(), minLines = 2
            )
            OutlinedTextField(
                value = criteriosAceite, onValueChange = { criteriosAceite = it },
                label = { Text("Critérios de aceite") }, modifier = Modifier.fillMaxWidth(), minLines = 2
            )
            OutlinedTextField(
                value = resposta, onValueChange = { resposta = it },
                label = { Text("Resposta para o solicitante") }, modifier = Modifier.fillMaxWidth(), minLines = 2
            )

            SectionLabel("Histórico")
            OutlinedTextField(
                value = mensagemHistorico, onValueChange = { mensagemHistorico = it },
                label = { Text("Mensagem de histórico (se status mudou)") },
                modifier = Modifier.fillMaxWidth(), minLines = 2
            )

            if (erro != null) {
                Text(
                    text = erro,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    onSalvar(
                        status, tipo, severidade, prioridade,
                        area, responsavelQA, responsavelDev,
                        buildEncontrado, buildAlvo,
                        hipoteseInicial, causaRaiz, solucaoAplicada,
                        criteriosAceite, versaoCorrigida, resposta,
                        mensagemHistorico
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Salvar")
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun <T> EnumDropdown(
    label: String,
    entries: List<T>,
    labelOf: (T) -> String,
    onSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(labelOf(entry)) },
                    onClick = { onSelected(entry); expanded = false }
                )
            }
        }
    }
}

private val LEGACY_STATUS = setOf(
    StatusChamado.EM_ANALISE,
    StatusChamado.EM_PROGRESSO,
    StatusChamado.AGUARDANDO_USUARIO,
    StatusChamado.RESOLVIDO,
    StatusChamado.FECHADO
)
