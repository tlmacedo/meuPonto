// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosCartao.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GraficoPrincipalCard(
    state: GraficosUiState,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    onPontoAnterior: () -> Unit = {},
    onProximoPonto: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val serie = state.serie
    val ponto = state.pontoSelecionado ?: serie?.pontos?.lastOrNull()

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Header com Navegação de Data ─────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPontoAnterior) {
                    Icon(
                        imageVector = IconesApp.Anterior,
                        contentDescription = "Ponto anterior"
                    )
                }

                Text(
                    text = ponto?.data?.format(
                        DateTimeFormatter.ofPattern(
                            "EEE, dd MMM yyyy",
                            Locale.forLanguageTag("pt-BR")
                        )
                    ) ?: "--",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )

                IconButton(onClick = onProximoPonto) {
                    Icon(
                        imageVector = IconesApp.Avancar,
                        contentDescription = "Próximo ponto"
                    )
                }
            }

            // ── Resumo do Dia (Trab, Saldo, Banco) ───────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResumoDiaItem(
                    label = "Trab. no dia",
                    valor = ponto?.trabalhadoMinutos?.let { minutosParaDuracao(it) } ?: "--",
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                ResumoDiaItem(
                    label = "Saldo do dia",
                    valor = ponto?.saldoMinutos?.let { minutosParaSaldo(it) } ?: "--",
                    color = if ((ponto?.saldoMinutos ?: 0) >= 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                ResumoDiaItem(
                    label = "Banco de horas",
                    valor = ponto?.bancoMinutos?.let { minutosParaSaldo(it) } ?: "--",
                    color = if ((ponto?.bancoMinutos ?: 0) >= 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = state.tipoGrafico.titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = state.tipoGrafico.descricao,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!state.dadosReais) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Não foi possível carregar dados reais. Verifique os registros e tente novamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (serie == null || serie.pontos.isEmpty()) {
                EmptyGrafico()
            } else {
                ChartAxisLegend(serie = serie)

                MeuPontoLineChart(
                    serie = serie,
                    pontoSelecionado = state.pontoSelecionado,
                    onSelecionarPonto = onSelecionarPonto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                GraficoRodape(
                    serie = serie,
                    pontoSelecionado = state.pontoSelecionado
                )
            }
        }
    }
}

@Composable
private fun ResumoDiaItem(
    label: String,
    valor: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = color
        )
    }
}

@Composable
private fun EmptyGrafico() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Sem dados para este período",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun ChartAxisLegend(
    serie: SerieGraficoUi
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Eixo X: dias do período selecionado",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Eixo Y: ${eixoYDescricao(serie.tipo)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        serie.referenciaPadraoMinutos?.let {
            Text(
                text = "Linha de referência: ${formatarValorGrafico(serie.tipo, it)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun GraficoRodape(
    serie: SerieGraficoUi,
    pontoSelecionado: PontoGraficoUi?
) {
    val minimo = serie.minimo
    val maximo = serie.maximo

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        pontoSelecionado?.let {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${it.data.formatarDataCurta()} • ${
                            formatarValorGrafico(
                                serie.tipo,
                                it.valorMinutos
                            )
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InfoMinMax(
                label = "Mín.",
                ponto = minimo,
                tipo = serie.tipo
            )
            InfoMinMax(
                label = "Máx.",
                ponto = maximo,
                tipo = serie.tipo
            )
        }
    }
}

@Composable
private fun InfoMinMax(
    label: String,
    ponto: PontoGraficoUi?,
    tipo: TipoGraficoUi
) {
    Column(
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = ponto?.data?.formatarDataCurta() ?: "--",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = ponto?.let { formatarValorGrafico(tipo, it.valorMinutos) } ?: "--",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}
