package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.util.formatarTamanho
import br.com.tlmacedo.meuponto.util.pluralizar

/** Seção "Dados no aparelho": as estatísticas do banco local em linhas rótulo/valor. */
@Composable
internal fun DadosNoAparelhoConteudo(uiState: BackupUiState) {
    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(32.dp))
        }
        return
    }
    val linhas = listOf(
        "Empregos" to uiState.totalEmpregos.toString(),
        "Registros" to uiState.totalPontos.toString(),
        "Feriados" to uiState.totalFeriados.toString(),
        "Banco de dados" to uiState.tamanhoBanco,
        "Imagens" to uiState.tamanhoImagens,
        "Total" to uiState.tamanhoEstimado,
    )
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        linhas.forEach { (rotulo, valor) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = rotulo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(text = valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun BackupStatsReaisSection(
    detalhes: BackupArquivoDetalhes
) {
    ThemedOutlinedSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Conteúdo real do pacote",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            BackupMetricRow(
                metrics = listOf(
                    "Empregos" to detalhes.empregos.toString(),
                    "Registros" to detalhes.registros.toString(),
                    "Feriados" to detalhes.feriados.toString()
                )
            )

            BackupMetricRow(
                metrics = listOf(
                    "Ausências" to detalhes.ausencias.toString(),
                    "Fotos" to detalhes.fotosComprovantes.toString(),
                    "Marcadores" to detalhes.marcadores.toString()
                )
            )

            BackupMetricRow(
                metrics = listOf(
                    "Banco DB" to detalhes.tamanhoBanco.formatarTamanho(),
                    "Comprovantes" to detalhes.tamanhoComprovantes.formatarTamanho(),
                    "Logos" to detalhes.tamanhoLogos.formatarTamanho()
                )
            )

            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            BackupDetalheItem(
                titulo = "Manifesto",
                valor = if (detalhes.manifestoOk) "Encontrado" else "Ausente"
            )
            BackupDetalheItem(
                titulo = "Banco SQLite",
                valor = if (detalhes.bancoOk) "Encontrado e legível" else "Não validado"
            )
            BackupDetalheItem(
                titulo = "Entradas no ZIP",
                valor = detalhes.entradasZip.toString()
            )
            BackupDetalheItem(
                titulo = "Comprovantes no pacote",
                valor = "${pluralizar(detalhes.quantidadeComprovantes, "arquivo", "arquivos")} • ${detalhes.tamanhoComprovantes.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = "Logos no pacote",
                valor = "${pluralizar(detalhes.quantidadeLogos, "arquivo", "arquivos")} • ${detalhes.tamanhoLogos.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = "Chamados no pacote",
                valor = "${pluralizar(detalhes.quantidadeChamados, "arquivo", "arquivos")} • ${detalhes.tamanhoChamados.formatarTamanho()}"
            )
            BackupDetalheItem(
                titulo = "Preferências/DataStore",
                valor = pluralizar(detalhes.quantidadeDatastore, "arquivo", "arquivos")
            )
            BackupDetalheItem(
                titulo = "Tabelas lidas",
                valor = detalhes.tabelasLidas.toString()
            )
        }
    }
}

@Composable
internal fun BackupMetricRow(
    metrics: List<Pair<String, String>>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        metrics.forEach { (label, value) ->
            ThemedOutlinedSurface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun BackupDetalheItem(
    titulo: String,
    valor: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
