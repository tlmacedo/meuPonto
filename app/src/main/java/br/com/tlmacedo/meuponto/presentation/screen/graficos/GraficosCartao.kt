// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/graficos/GraficosCartao.kt
package br.com.tlmacedo.meuponto.presentation.screen.graficos

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.components.AlertaInlineCard
import br.com.tlmacedo.meuponto.presentation.components.TipoAlertaInline
import br.com.tlmacedo.meuponto.presentation.screen.history.SetaDePeriodo
import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.res.stringResource
import br.com.tlmacedo.meuponto.R

/** Cartão neutro do gráfico (sem sombra de 28dp): resumo do dia, título do tipo, aviso, gráfico e rodapé. */
@Composable
internal fun GraficoPrincipalCard(
    state: GraficosUiState,
    onSelecionarPonto: (PontoGraficoUi?) -> Unit,
    onPontoAnterior: () -> Unit = {},
    onProximoPonto: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val serie = state.serie
    val ponto = state.pontoSelecionado ?: serie?.pontos?.lastOrNull()
    // A 2.0× o resumo de 3 colunas empilha em linhas rótulo/valor, para nenhum texto quebrar letra a letra.
    val empilhar = LocalDensity.current.fontScale > 1.3f

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Header com navegação de data ─────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SetaDePeriodo(IconesApp.Anterior, stringResource(R.string.graf_ponto_anterior), onPontoAnterior)

                Text(
                    text = ponto?.data?.format(
                        DateTimeFormatter.ofPattern(
                            "EEE, dd MMM yyyy",
                            Locale.forLanguageTag("pt-BR")
                        )
                    ) ?: "--",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )

                SetaDePeriodo(IconesApp.Avancar, stringResource(R.string.graf_proximo_ponto), onProximoPonto)
            }

            // ── Resumo do dia (Trab., Saldo, Banco) ──────────────────────────
            val itensResumo = listOf(
                Triple(
                    stringResource(R.string.graf_trab_no_dia),
                    ponto?.trabalhadoMinutos?.let { minutosParaDuracao(it) } ?: "--",
                    MaterialTheme.colorScheme.onSurface
                ),
                Triple(
                    stringResource(R.string.graf_saldo_do_dia),
                    ponto?.saldoMinutos?.let { minutosParaSaldo(it) } ?: "--",
                    saldoColor(ponto?.saldoMinutos ?: 0)
                ),
                Triple(
                    stringResource(R.string.graf_banco_horas),
                    ponto?.bancoMinutos?.let { minutosParaSaldo(it) } ?: "--",
                    saldoColor(ponto?.bancoMinutos ?: 0)
                )
            )
            if (empilhar) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itensResumo.forEach { (rotulo, valor, cor) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rotulo,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = valor,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cor
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itensResumo.forEachIndexed { indice, (rotulo, valor, cor) ->
                        if (indice > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }
                        ResumoDiaItem(label = rotulo, valor = valor, color = cor)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Título em texto principal: o acento fica nos ícones e destaques, não no título.
                Text(
                    text = stringResource(state.tipoGrafico.tituloRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(state.tipoGrafico.descricaoRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!state.dadosReais) {
                AlertaInlineCard(
                    tipo = TipoAlertaInline.ATENCAO,
                    titulo = stringResource(R.string.graf_dados_indisponiveis),
                    mensagem = stringResource(R.string.graf_dados_indisponiveis_msg)
                )
            }

            // Carga inicial (sem série) ou troca de tipo mostram o spinner; ao navegar o período
            // com uma série já na tela, o gráfico anterior é mantido para não piscar.
            if (state.carregandoTipo || (state.carregando && (serie == null || serie.pontos.isEmpty()))) {
                CarregandoGrafico(tipo = state.tipoGrafico)
            } else if (serie == null || serie.pontos.isEmpty()) {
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                GraficoRodape(
                    serie = serie,
                    pontoSelecionado = state.pontoSelecionado
                )
            }
        }
    }
}

/** Spinner neutro no lugar do gráfico enquanto o tipo (ou o período) carrega. */
@Composable
private fun CarregandoGrafico(tipo: TipoGraficoUi) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = stringResource(R.string.graf_carregando, stringResource(tipo.tituloRes).lowercase()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ResumoDiaItem(
    label: String,
    valor: String,
    color: Color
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
            fontWeight = FontWeight.Bold,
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
                shape = MaterialTheme.shapes.medium
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.graf_sem_dados),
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
            text = stringResource(R.string.graf_eixo_x),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.graf_eixo_y, stringResource(eixoYDescricao(serie.tipo))),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        serie.referenciaPadraoMinutos?.let {
            Text(
                text = stringResource(R.string.graf_linha_referencia, formatarValorGrafico(serie.tipo, it)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
            // Pílula neutra do ponto selecionado: contorno fino, marcador no acento secundário.
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(acentoSecundario(), CircleShape)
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InfoMinMax(
                label = stringResource(R.string.graf_minimo),
                ponto = minimo,
                tipo = serie.tipo
            )
            InfoMinMax(
                label = stringResource(R.string.graf_maximo),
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
            color = acentoSecundario()
        )
        Text(
            text = ponto?.let { formatarValorGrafico(tipo, it.valorMinutos) } ?: "--",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}
