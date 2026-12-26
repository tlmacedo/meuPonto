// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ResumoCardComum.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.acentoSecundario
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.util.formatarDuracao
import br.com.tlmacedo.meuponto.domain.util.formatarSaldoComSinal
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Barra de progresso única com múltiplos segmentos para mostrar tempo trabalhado,
 * saldo positivo (extra) e tempo faltante em cores distintas.
 */
@Composable
internal fun ResumoProgressBar(
    minutosComputados: Int,
    jornadaMinutos: Int,
    corProgresso: Color,
    mostrarEscala: Boolean = false
) {
    val adaptive = LocalAdaptiveInfo.current
    val totalMinutosBarra = maxOf(minutosComputados, jornadaMinutos)
    if (totalMinutosBarra <= 0) return

    val minutosTrabalhadosNormal = minOf(minutosComputados, jornadaMinutos)
    val minutosExtra = maxOf(0, minutosComputados - jornadaMinutos)
    val minutosFaltantes = maxOf(0, jornadaMinutos - minutosComputados)

    val corSaldoPositivo = MaterialTheme.appColors.positive
    val corFaltante = acentoSecundario().copy(alpha = 0.15f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Barra de progresso multi-segmento
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            // Track (fundo)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            )

            // Segmentos reais (Usando Row com weights para precisão)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            ) {
                if (minutosTrabalhadosNormal > 0) {
                    Box(
                        modifier = Modifier
                            .weight(minutosTrabalhadosNormal.toFloat())
                            .fillMaxHeight()
                            .background(corProgresso)
                    )
                }

                if (minutosExtra > 0) {
                    Box(
                        modifier = Modifier
                            .weight(minutosExtra.toFloat())
                            .fillMaxHeight()
                            .background(corSaldoPositivo)
                    )
                }

                if (minutosFaltantes > 0) {
                    Box(
                        modifier = Modifier
                            .weight(minutosFaltantes.toFloat())
                            .fillMaxHeight()
                            .background(corFaltante)
                    )
                }
            }

            // Marcadores de hora (linhas verticais)
            val totalHoras = totalMinutosBarra / 60
            (1..totalHoras).forEach { hora ->
                val posicao = (hora * 60).toFloat() / totalMinutosBarra.toFloat()
                if (posicao < 0.99f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(posicao)
                            .align(Alignment.CenterStart)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(1.dp)
                                .height(8.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }

        // Escala de horas abaixo da barra
        val horasParaMostrar = totalMinutosBarra / 60
        if (mostrarEscala && horasParaMostrar >= 2 && !adaptive.isVeryLargeFont) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.comp_0h),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )

                // Marcadores intermediários (a cada hora ou 2h se for muito longo)
                val passo = if (horasParaMostrar > 10) 2 else 1
                (passo until horasParaMostrar step passo).forEach { hora ->
                    Text(
                        text = stringResource(R.string.comp_h, hora),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = if (totalMinutosBarra % 60 == 0) stringResource(R.string.comp_h, horasParaMostrar) else formatarMinutosSimplificado(
                        totalMinutosBarra
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
            }
        }
    }
}

private fun formatarMinutosSimplificado(totalMinutos: Int): String {
    val h = totalMinutos / 60
    val m = totalMinutos % 60
    return if (m == 0) "${h}h" else "${h}h${m}m"
}

/** Cor da barra conforme o tipo do dia: ausência, dia com problema ou normal. */
@Composable
internal fun corDoDia(resumoDia: ResumoDia): Color = when {
    !resumoDia.isNormal -> MaterialTheme.colorScheme.secondary
    resumoDia.temProblemas -> MaterialTheme.appColors.warning
    else -> acentoSecundario()
}

// Delegam ao domínio: o texto compartilhado do dia usa a mesma formatação do card (CHM-20261110-DED31C20).
internal fun formatarSaldo(minutos: Int): String = formatarSaldoComSinal(minutos)

internal fun formatarMinutos(totalMinutos: Int): String = formatarDuracao(totalMinutos)
