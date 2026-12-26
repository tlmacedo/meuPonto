// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/relogio/CartaoHorarioPonto.kt
package br.com.tlmacedo.meuponto.presentation.components.relogio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.presentation.screen.home.AjusteHora
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Cartão "Horário do ponto" do registro: dígitos grandes (toque para digitar) e ajuste direto.
 * Com fonte muito grande, − e + descem para baixo do horário e "Agora" ocupa uma linha.
 */
@Composable
internal fun CartaoHorarioPonto(
    hora: String,
    agoraDisponivel: Boolean,
    enabled: Boolean,
    horaAutoFilled: Boolean,
    ocrSucesso: Boolean,
    confianca: Float,
    onDigitar: () -> Unit,
    onAjustar: (AjusteHora) -> Unit,
    modifier: Modifier = Modifier
) {
    val fonteMuitoGrande = LocalAdaptiveInfo.current.isVeryLargeFont
    // O ajuste não troca o dia: nas pontas o botão que passaria da meia-noite desliga.
    val podeDiminuir = enabled && hora != "00:00"
    val podeAumentar = enabled && hora != "23:59"
    val menosUm: @Composable () -> Unit = {
        BotaoMinuto(IconesApp.Remover, stringResource(R.string.comp_diminuir_1_minuto), podeDiminuir) { onAjustar(AjusteHora.Minutos(-1)) }
    }
    val maisUm: @Composable () -> Unit = {
        BotaoMinuto(IconesApp.Adicionar, stringResource(R.string.comp_aumentar_1_minuto), podeAumentar) { onAjustar(AjusteHora.Minutos(1)) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.comp_horario_do_ponto),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            val estiloDigitos = if (fonteMuitoGrande) {
                MaterialTheme.typography.displayMedium
            } else {
                MaterialTheme.typography.displayLarge
            }
            val medidor = rememberTextMeasurer()
            val densidade = LocalDensity.current
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                // Mede os dígitos: entre 1,3× e 1,6× (escala linear) eles espremiam o "+" para menos de 48dp.
                val larguraDigitos = with(densidade) {
                    medidor.measure(
                        text = hora,
                        style = estiloDigitos.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        softWrap = false,
                        maxLines = 1
                    ).size.width.toDp()
                }
                val empilhar = fonteMuitoGrande || larguraDigitos + 48.dp * 2 + 12.dp * 2 > maxWidth
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!empilhar) menosUm()
                        RelogioDigitos(hora = hora, style = estiloDigitos, enabled = enabled, onClick = onDigitar)
                        if (!empilhar) maisUm()
                    }
                    if (empilhar) {
                        Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                            menosUm()
                            maisUm()
                        }
                    }
                }
            }

            if (horaAutoFilled) MarcaDoComprovante(ocrSucesso, confianca)

            BotoesDeAjuste(
                podeDiminuir = podeDiminuir,
                podeAumentar = podeAumentar,
                podeAgora = enabled && agoraDisponivel,
                fonteMuitoGrande = fonteMuitoGrande,
                onAjustar = onAjustar
            )

            val limite = when {
                !agoraDisponivel -> stringResource(R.string.comp_agora_e_de_outro_dia_depois)
                hora == "00:00" || hora == "23:59" -> stringResource(R.string.comp_para_passar_da_meia_noite_use)
                else -> null
            }
            if (limite != null) {
                Text(
                    text = limite,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = stringResource(R.string.comp_toque_no_horario_para_digitar),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BotaoMinuto(
    icone: ImageVector,
    descricao: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Icon(icone, contentDescription = descricao)
    }
}

@Composable
private fun BotoesDeAjuste(
    podeDiminuir: Boolean,
    podeAumentar: Boolean,
    podeAgora: Boolean,
    fonteMuitoGrande: Boolean,
    onAjustar: (AjusteHora) -> Unit
) {
    val botao: @Composable (String, AjusteHora, Modifier) -> Unit = { rotulo, ajuste, modifier ->
        val enabled = when (ajuste) {
            AjusteHora.Agora -> podeAgora
            is AjusteHora.Minutos -> if (ajuste.delta < 0) podeDiminuir else podeAumentar
        }
        OutlinedButton(
            onClick = { onAjustar(ajuste) },
            enabled = enabled,
            modifier = modifier.heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            Text(rotulo, textAlign = TextAlign.Center)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        botao(stringResource(R.string.comp_5_min), AjusteHora.Minutos(-5), Modifier.weight(1f))
        if (!fonteMuitoGrande) botao(stringResource(R.string.comp_agora), AjusteHora.Agora, Modifier.weight(1f))
        botao(stringResource(R.string.comp_5_min_2), AjusteHora.Minutos(5), Modifier.weight(1f))
    }
    if (fonteMuitoGrande) botao(stringResource(R.string.comp_agora), AjusteHora.Agora, Modifier.fillMaxWidth())
}

/** Marca de hora lida por OCR, com a confiança quando houver. Some quando a hora é ajustada à mão. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarcaDoComprovante(ocrSucesso: Boolean, confianca: Float) {
    val cor = when {
        !ocrSucesso -> MaterialTheme.colorScheme.primary
        confianca > 0.8f -> MaterialTheme.appColors.positive
        confianca > 0.5f -> MaterialTheme.appColors.amber
        else -> MaterialTheme.appColors.negative
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            IconesApp.Sugestao,
            contentDescription = null,
            tint = cor,
            modifier = Modifier.size(16.dp).align(Alignment.CenterVertically)
        )
        Text(stringResource(R.string.comp_lido_do_comprovante), style = MaterialTheme.typography.labelMedium, color = cor)
        if (ocrSucesso) {
            LinearProgressIndicator(
                progress = { confianca },
                modifier = Modifier.width(72.dp).align(Alignment.CenterVertically),
                color = cor,
                trackColor = cor.copy(alpha = 0.18f)
            )
            Text("${(confianca * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = cor)
        }
    }
}
