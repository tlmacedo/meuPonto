// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ProximoPontoCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource

/**
 * Card que exibe o próximo ponto a ser registrado e a hora atual, e funciona
 * como a ação principal de bater ponto.
 *
 * @param proximo Informações do próximo ponto (tipo, descrição, índice)
 * @param horaAtual Hora atual para exibição no relógio
 * @param onClick Ação ao clicar no card
 * @param habilitado Se o card está ativo para clique
 * @param modifier Modificador de layout
 */
@Composable
fun ProximoPontoCard(
    proximo: ProximoPonto,
    horaAtual: () -> LocalTime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    // Dia passado: "no dia 09/10" no lugar do relógio, que não vale para registro manual.
    noDia: String? = null
) {
    val hora = horaAtual()
    val isEntrada = proximo.isEntrada
    val corPrincipal = if (isEntrada) EntradaColor else SaidaColor
    val theme = LocalAppThemeController.current
    val adaptive = LocalAdaptiveInfo.current
    val premium = LocalPremiumTokens.current
    val shape = RoundedCornerShape(MeuPontoTokens.Raio.Card)
    val icone = if (isEntrada) IconesApp.Entrada else IconesApp.Saida
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm:ss")

    val interactionSource = remember { MutableInteractionSource() }
    val desligado = rememberAnimacoesDesligadas()

    // Ação principal em cor sólida: verde para entrada, vermelho para saída (texto branco, contraste ≥ 4:1).
    // A troca Entrada↔Saída passa suave pela cor (spring rápido), sem celebração.
    val fundoBotao by animateColorAsState(
        targetValue = when {
            !habilitado -> MaterialTheme.colorScheme.surfaceVariant
            isEntrada -> if (temaEscuro1()) MaterialTheme.colorScheme.primary else BotaoEntradaFundo
            else -> BotaoSaidaFundo
        },
        animationSpec = MotionSpecs.respeitando(desligado, MotionSpecs.rapido()),
        label = "fundoProximoPonto"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .toquePressionado(interactionSource)
            .clip(shape)
            // Sem sombra: destaque por borda tonal de 1dp (14% de onSurface); desabilitado mantém outlineVariant
            .border(
                width = 1.dp,
                color = if (!habilitado) MaterialTheme.colorScheme.outlineVariant
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                shape = shape
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                enabled = habilitado,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(fundoBotao)
                .padding(
                    horizontal = if (adaptive.isLargeFont) 14.dp else 16.dp,
                    vertical = if (adaptive.isShortHeight) 9.dp else 12.dp
                )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(conteudoBotaoRegistro(habilitado, isEntrada).copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = icone,
                            contentDescription = null,
                            tint = conteudoBotaoRegistro(habilitado, isEntrada),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    RotuloProximoPonto(stringResource(proximo.tipo.rotuloRes()), desligado) { descricao ->
                        Text(
                            text = stringResource(R.string.comp_registrar, descricao),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = conteudoBotaoRegistro(habilitado, isEntrada),
                            maxLines = if (adaptive.isLargeFont) 2 else 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (adaptive.isShortHeight) 2.dp else 4.dp))

                Text(
                    text = noDia ?: hora.format(formatadorHora),
                    style = if (adaptive.isLargeFont) {
                        MaterialTheme.typography.titleLarge.tabular()
                    } else {
                        MaterialTheme.typography.headlineSmall.tabular()
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = conteudoBotaoRegistro(habilitado, isEntrada),
                    letterSpacing = 0.5.sp
                )

                if (!habilitado) {
                    Text(
                        text = stringResource(R.string.comp_indisponivel),
                        style = MaterialTheme.typography.labelSmall,
                        color = conteudoBotaoRegistro(habilitado, isEntrada).copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Rótulo "Registrar Entrada/Saída" com crossfade rápido na troca; instantâneo com
 * "Remover animações". Só transição de estado: sem pulso, brilho ou confete.
 */
@Composable
private fun RotuloProximoPonto(
    descricao: String,
    desligado: Boolean,
    conteudo: @Composable (String) -> Unit
) {
    AnimatedContent(
        targetState = descricao,
        transitionSpec = { crossfadeRapido(desligado) },
        label = "rotuloProximoPonto"
    ) { atual ->
        conteudo(atual)
    }
}
