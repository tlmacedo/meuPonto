package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter

@Composable
internal fun TelaIdle(onSelecionarArquivo: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            IconesApp.ImportarArquivo,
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
            Icon(IconesApp.ImportarArquivo, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Selecionar arquivo .xlsx")
        }
    }
}

@Composable
internal fun TelaCarregando(mensagem: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(mensagem)
        }
    }
}

@Composable
internal fun TelaRelatorio(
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
                        imageVector = if (resultado.sucesso) IconesApp.UsarItem else IconesApp.Erro,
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
                    Icon(IconesApp.Compartilhar, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Compartilhar relatório")
                }
                OutlinedButton(onClick = onNovaImportacao, modifier = Modifier.fillMaxWidth()) {
                    Icon(IconesApp.Reiniciar, contentDescription = null)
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
internal fun TelaErro(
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
        Icon(IconesApp.Erro, contentDescription = null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.error)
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
