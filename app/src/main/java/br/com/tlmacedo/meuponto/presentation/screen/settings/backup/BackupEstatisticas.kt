package br.com.tlmacedo.meuponto.presentation.screen.settings.backup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedOutlinedSurface
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.util.formatarTamanho
import br.com.tlmacedo.meuponto.util.pluralizar

@Composable
internal fun EstatisticasCard(
    totalEmpregos: Int, totalPontos: Int, totalFeriados: Int,
    tamanhoEstimado: String, tamanhoBanco: String, tamanhoImagens: String,
    isLoading: Boolean, modifier: Modifier = Modifier
) {
    ThemedOutlinedSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentColor = MaterialTheme.colorScheme.primary
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IconesApp.Dados,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Estatísticas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Resumo do banco local e dos dados armazenados no app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
            )

            if (isLoading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
            } else {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EstatisticaItem(
                            totalEmpregos.toString(),
                            "Empregos",
                            IconesApp.Documento,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            totalPontos.toString(),
                            "Registros",
                            IconesApp.Historico,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            totalFeriados.toString(),
                            "Feriados",
                            IconesApp.UsarItem,
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EstatisticaItem(
                            tamanhoBanco,
                            "Banco DB",
                            IconesApp.Dados,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            tamanhoImagens,
                            "Imagens",
                            IconesApp.ImportarArquivo,
                            Modifier.weight(1f)
                        )
                        EstatisticaItem(
                            tamanhoEstimado,
                            "Total",
                            IconesApp.UsarItem,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EstatisticaItem(
    valor: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Box(
                    modifier = Modifier.padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = valor,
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
                overflow = TextOverflow.Ellipsis
            )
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
