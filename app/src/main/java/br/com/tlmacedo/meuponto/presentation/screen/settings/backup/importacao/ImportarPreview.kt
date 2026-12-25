package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.importacao.EstrategiaConflitoPonto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TelaPreview(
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
internal fun ResumoArquivoCard(preview: PreviewInfo) {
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
internal fun ResumoAnaliseCard(preview: PreviewInfo) {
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
internal fun AlertaPendenciasCard(preview: PreviewInfo) {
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
internal fun SeletorEmprego(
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
internal fun SeletorEstrategia(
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
