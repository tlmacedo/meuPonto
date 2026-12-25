// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/PrevisaoIntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.PrevisaoShift
import java.time.Duration
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource


private val formatadorHoraPrevisao = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Card de um turno previsto (próximos pontos), com o mesmo estilo visual
 * ([EstiloVisualizacaoTurno]) escolhido pelo usuário para os turnos reais
 * ([IntervaloCard]) — evita a divergência de layout entre a seção de
 * registros já feitos e a seção de previsão.
 *
 * Somente visual:
 * - não representa ponto real;
 * - não é interativo;
 * - não altera cálculo, mapper, use case ou persistência.
 */
@Composable
fun PrevisaoIntervaloCard(
    previsaoShift: PrevisaoShift,
    modifier: Modifier = Modifier,
    isPrimeiroDaTimeline: Boolean = false,
    isUltimoDaTimeline: Boolean = false,
    estilo: EstiloVisualizacaoTurno = EstiloVisualizacaoTurno.TIMELINE,
    numeroTurno: Int = 1
) {
    when (estilo) {
        EstiloVisualizacaoTurno.TIMELINE -> PrevisaoIntervaloCardTimeline(
            previsaoShift = previsaoShift,
            modifier = modifier,
            isPrimeiroDaTimeline = isPrimeiroDaTimeline,
            isUltimoDaTimeline = isUltimoDaTimeline
        )

        EstiloVisualizacaoTurno.BLOCOS -> PrevisaoIntervaloCardBloco(
            previsaoShift = previsaoShift,
            numeroTurno = numeroTurno,
            modifier = modifier
        )
    }
}

/**
 * Estilo "Linha do tempo" da previsão: as mesmas linhas da lista real, com marcador tracejado.
 * Entrada prevista, duração prevista do turno e Saída prevista.
 */
@Composable
private fun PrevisaoIntervaloCardTimeline(
    previsaoShift: PrevisaoShift,
    modifier: Modifier = Modifier,
    isPrimeiroDaTimeline: Boolean = false,
    isUltimoDaTimeline: Boolean = false
) {
    val minutos = Duration.between(previsaoShift.horaEntrada, previsaoShift.horaSaida)
        .toMinutes().toInt().coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        LinhaDaBatidaPrevista(
            titulo = stringResource(R.string.comp_entrada_prevista),
            hora = previsaoShift.horaEntrada.format(formatadorHoraPrevisao),
            temAnterior = !isPrimeiroDaTimeline,
            temProximo = true
        )
        LinhaDeLigacao {
            Text(
                text = stringResource(R.string.comp_previstos, IntervaloPonto.formatarMinutosPadrao(minutos)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinhaDaBatidaPrevista(
            titulo = stringResource(R.string.comp_saida_prevista),
            hora = previsaoShift.horaSaida.format(formatadorHoraPrevisao),
            temAnterior = true,
            temProximo = !isUltimoDaTimeline
        )
    }
}

/**
 * Estilo "Blocos" da previsão: o mesmo cartão de [IntervaloCardBloco], porém apagado e sem
 * menu nem indicadores, já que [PrevisaoShift] não representa um [Ponto] real.
 * A duração prevista vai no cabeçalho, no lugar do cronômetro.
 */
@Composable
private fun PrevisaoIntervaloCardBloco(
    previsaoShift: PrevisaoShift,
    numeroTurno: Int,
    modifier: Modifier = Modifier
) {
    val minutos = Duration.between(previsaoShift.horaEntrada, previsaoShift.horaSaida)
        .toMinutes().toInt().coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        CartaoDoTurno(
            numeroTurno = numeroTurno,
            emAndamento = false,
            duracao = {
                Text(
                    text = stringResource(R.string.comp_previstos, IntervaloPonto.formatarMinutosPadrao(minutos)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
            }
        ) { empilhar ->
            ParesDoBloco(
                empilhar = empilhar,
                entrada = { m ->
                    ParPrevistoDoBloco(stringResource(R.string.comp_entrada_prevista), previsaoShift.horaEntrada.format(formatadorHoraPrevisao), m)
                },
                saida = { m ->
                    ParPrevistoDoBloco(stringResource(R.string.comp_saida_prevista), previsaoShift.horaSaida.format(formatadorHoraPrevisao), m)
                }
            )
        }
    }
}
