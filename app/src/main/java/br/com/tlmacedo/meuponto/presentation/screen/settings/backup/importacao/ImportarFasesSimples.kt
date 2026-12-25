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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.importacao.ResultadoImportacaoPontoFacil
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoPrincipal
import br.com.tlmacedo.meuponto.presentation.components.botoes.BotaoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter

@Composable
internal fun TelaIdle(onSelecionarArquivo: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            IconesApp.ImportarArquivo,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = acentoSecundario(),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Importar do Ponto Fácil",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Selecione o arquivo .xlsx exportado pelo app Ponto Fácil para iniciar a análise e revisão assistida.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        BotaoPrincipal(
            texto = "Selecionar arquivo .xlsx",
            onClick = onSelecionarArquivo,
            icone = IconesApp.ImportarArquivo,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun TelaCarregando(mensagem: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = acentoSecundario())
            Spacer(Modifier.height(16.dp))
            Text(mensagem, textAlign = TextAlign.Center)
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
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Erro por ícone e texto, sem container vermelho.
        Icon(
            IconesApp.Erro,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Não foi possível processar o arquivo",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Verifique se o arquivo é um extrato válido exportado pelo app Ponto Fácil e tente novamente.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!mensagemErro.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                mensagemErro,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        BotaoPrincipal(texto = "Tentar novamente", onClick = onTentarNovamente, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        BotaoSecundario(texto = "Voltar", onClick = onVoltar, modifier = Modifier.fillMaxWidth())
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
            CartaoFaseImportacao {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Sucesso/erro por ícone + texto; sem container verde nem vermelho.
                    Icon(
                        imageVector = if (resultado.sucesso) IconesApp.UsarItem else IconesApp.Erro,
                        contentDescription = null,
                        tint = if (resultado.sucesso) acentoSecundario() else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        if (resultado.sucesso) "Importação concluída" else "Importação com erros",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "${resultado.periodoInicio?.format(fmt) ?: "?"} → ${resultado.periodoFim?.format(fmt) ?: "?"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        item {
            CartaoFaseImportacao {
                TituloCartaoImportacao("Resumo final", IconesApp.UsarItem)
                LinhaDadoImportacao("Batidas importadas", "${resultado.pontosImportados}")
                LinhaDadoImportacao("Ausências importadas", "${resultado.ausenciasImportadas}")
                LinhaDadoImportacao("Eventos de banco", "${resultado.eventosBancoImportados}")
                LinhaDadoImportacao("Anotações", "${resultado.anotacoesImportadas}")
                LinhaDadoImportacao("Pendências resolvidas", "${resultado.pendenciasResolvidas}")
                LinhaDadoImportacao("Erros", "${resultado.erros.size}")
            }
        }
        if (resultado.diasRecalculados > 0) {
            item {
                CartaoFaseImportacao {
                    TituloCartaoImportacao("Recálculo de integridade", IconesApp.Reiniciar)
                    Text(
                        "As batidas importadas passaram pelo motor de tolerâncias do app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinhaDadoImportacao("Dias processados", "${resultado.diasRecalculados}")
                    LinhaDadoImportacao("Pontos validados", "${resultado.pontosRecalculados}")
                    LinhaDadoImportacao("Tolerâncias aplicadas", "${resultado.pontosComHoraConsideradaAtualizada}")
                }
            }
        }
        if (resultado.auditoria.isNotEmpty()) {
            item {
                Text(
                    "Auditoria",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(resultado.auditoria) { item ->
                CartaoFaseImportacao {
                    Text(
                        "${item.data.format(fmt)} • ${item.acao}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    item.valorOriginal?.let { Text("Original: $it", style = MaterialTheme.typography.bodySmall) }
                    item.valorAplicado?.let { Text("Aplicado: $it", style = MaterialTheme.typography.bodySmall) }
                    item.observacao?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoPrincipal(
                    texto = "Concluir importação",
                    onClick = onConcluir,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoSecundario(
                    texto = "Compartilhar relatório",
                    icone = IconesApp.Compartilhar,
                    onClick = {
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
                            android.content.Intent.createChooser(shareIntent, "Compartilhar relatório")
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                BotaoSecundario(
                    texto = "Importar outro arquivo",
                    icone = IconesApp.Reiniciar,
                    onClick = onNovaImportacao,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (logSalvo) {
                    Text(
                        "Relatório salvo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
