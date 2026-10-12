// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/ProximoPontoCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.presentation.components.painel.SplitFlapRow
import br.com.tlmacedo.meuponto.presentation.theme.AppVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.BotaoEntradaFundo
import br.com.tlmacedo.meuponto.presentation.theme.BotaoSaidaFundo
import br.com.tlmacedo.meuponto.presentation.theme.EntradaColor
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.LocalAppThemeController
import br.com.tlmacedo.meuponto.presentation.theme.LocalPremiumTokens
import br.com.tlmacedo.meuponto.presentation.theme.LocalVisualStyle
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixa
import br.com.tlmacedo.meuponto.presentation.theme.PainelCaixaClara
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfim
import br.com.tlmacedo.meuponto.presentation.theme.PainelMarfimApagado
import br.com.tlmacedo.meuponto.presentation.theme.PainelVerde
import br.com.tlmacedo.meuponto.presentation.theme.PainelVermelho
import br.com.tlmacedo.meuponto.presentation.theme.SaidaColor
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Card que exibe o próximo ponto a ser registrado e a hora atual, e funciona
 * como a ação principal de bater ponto. O visual muda com [LocalVisualStyle]:
 * Material 3 Moderno por padrão, ou Painel de Embarque quando selecionado em
 * Aparência.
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
    habilitado: Boolean = true
) {
    val hora = horaAtual()
    when (LocalVisualStyle.current) {
        AppVisualStyle.PAINEL_AEROPORTO -> ProximoPontoCardPainel(
            proximo, hora, onClick, modifier, habilitado
        )

        AppVisualStyle.EXTRATO_BANCARIO -> ProximoPontoCardExtrato(
            proximo, hora, onClick, modifier, habilitado
        )

        AppVisualStyle.CARTEIRA_TRABALHO -> ProximoPontoCardCtps(
            proximo, hora, onClick, modifier, habilitado
        )

        AppVisualStyle.MATERIAL3 -> ProximoPontoCardMaterial3(
            proximo, hora, onClick, modifier, habilitado
        )
    }
}

@Composable
private fun ProximoPontoCardMaterial3(
    proximo: ProximoPonto,
    horaAtual: LocalTime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    val isEntrada = proximo.isEntrada
    val corPrincipal = if (isEntrada) EntradaColor else SaidaColor
    val theme = LocalAppThemeController.current
    val adaptive = LocalAdaptiveInfo.current
    val premium = LocalPremiumTokens.current
    val shape = RoundedCornerShape(MeuPontoTokens.Raio.Card)
    val icone = if (isEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm:ss")

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && habilitado) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    // Ação principal em cor sólida: verde para entrada, vermelho para saída (texto branco, contraste ≥ 4:1).
    val fundoBotao = when {
        !habilitado -> MaterialTheme.colorScheme.surfaceVariant
        isEntrada -> BotaoEntradaFundo
        else -> BotaoSaidaFundo
    }
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(
                elevation = if (!habilitado || darkSurface) 0.dp else 2.dp,
                shape = shape
            )
            .clip(shape)
            .border(
                width = if (!habilitado) 1.dp else 0.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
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
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = icone,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Registrar ${proximo.descricao}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = if (adaptive.isLargeFont) 2 else 1
                    )
                }

                Spacer(modifier = Modifier.height(if (adaptive.isShortHeight) 2.dp else 4.dp))

                Text(
                    text = horaAtual.format(formatadorHora),
                    style = if (adaptive.isLargeFont) {
                        MaterialTheme.typography.titleLarge.tabular()
                    } else {
                        MaterialTheme.typography.headlineSmall.tabular()
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )

                if (!habilitado) {
                    Text(
                        text = "Indisponível",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProximoPontoCardPainel(
    proximo: ProximoPonto,
    horaAtual: LocalTime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    val isEntrada = proximo.isEntrada
    val corSinal = if (isEntrada) PainelVerde else PainelVermelho
    val adaptive = LocalAdaptiveInfo.current
    val shape = RoundedCornerShape(MeuPontoTokens.Raio.Pequeno)
    val icone = if (isEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm:ss")

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && habilitado) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    // Elevação por tonalidade Material (painel ativo = superfície mais clara),
    // sem sombra solta — o mundo visual do painel não usa blur decorativo.
    val painelFundo = if (habilitado) PainelCaixaClara else PainelCaixa
    val corConteudo = if (habilitado) corSinal else PainelMarfimApagado

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .background(painelFundo)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                enabled = habilitado,
                onClick = onClick
            )
    ) {
        val esquerda: @Composable (Modifier) -> Unit = { mEsq ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = mEsq
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(corConteudo.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = icone,
                        contentDescription = null,
                        tint = corConteudo,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column {
                    Text(
                        text = "PRÓXIMA BATIDA",
                        style = MaterialTheme.typography.labelSmall,
                        color = PainelMarfimApagado,
                        letterSpacing = 1.2.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Registrar ${proximo.descricao}".uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (habilitado) PainelMarfim else PainelMarfimApagado,
                        maxLines = if (adaptive.isLargeFont) 2 else 1
                    )
                    if (!habilitado) {
                        Text(
                            text = "Indisponível",
                            style = MaterialTheme.typography.labelSmall,
                            color = PainelMarfimApagado,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
        val relogio: @Composable () -> Unit = {
            SplitFlapRow(
                text = horaAtual.format(formatadorHora),
                charWidth = 14.dp,
                charHeight = 24.dp,
                gap = 1.5.dp,
                textColor = if (habilitado) PainelMarfim else PainelMarfimApagado,
                background = PainelCaixa
            )
        }
        val paddingCard = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = if (adaptive.isShortHeight) 12.dp else 16.dp
            )
        if (adaptive.isLargeFont) {
            // Fonte grande: rótulo em cima, relógio embaixo — nada disputa a mesma linha.
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = paddingCard
            ) {
                esquerda(Modifier.fillMaxWidth())
                relogio()
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = paddingCard
            ) {
                esquerda(Modifier.weight(1f))
                relogio()
            }
        }
    }
}

/** Extrato Bancário: a ação de bater ponto como um novo lançamento no extrato. */
@Composable
private fun ProximoPontoCardExtrato(
    proximo: ProximoPonto,
    horaAtual: LocalTime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    val isEntrada = proximo.isEntrada
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val papel = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoPapelClaro
    val tinta = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoTintaApagadaClaro
    val linha = if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoLinhaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoLinhaClaro
    val corSinal = if (isEntrada) {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoVerdeCedulaEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoVerdeCedula
    } else {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.ExtratoVermelhoEscuro else br.com.tlmacedo.meuponto.presentation.theme.ExtratoVermelho
    }
    val adaptive = LocalAdaptiveInfo.current
    val icone = if (isEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm:ss")
    val corConteudo = if (habilitado) tinta else tintaApagada

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            .background(papel)
            .clickable(enabled = habilitado, onClick = onClick, role = Role.Button)
            .padding(horizontal = 16.dp, vertical = if (adaptive.isShortHeight) 12.dp else 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = icone,
                    contentDescription = null,
                    tint = corSinal,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "PRÓXIMO LANÇAMENTO",
                        style = MaterialTheme.typography.labelSmall,
                        color = tintaApagada,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Registrar ${proximo.descricao}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = corConteudo
                    )
                }
            }
            Text(
                text = horaAtual.format(formatadorHora),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = corSinal,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        br.com.tlmacedo.meuponto.presentation.components.painel.LinhaPontilhada(color = linha)
    }
}

/** Carteira de Trabalho: a ação de bater ponto como carimbar uma página da CTPS. */
@Composable
private fun ProximoPontoCardCtps(
    proximo: ProximoPonto,
    horaAtual: LocalTime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    val isEntrada = proximo.isEntrada
    val dark = br.com.tlmacedo.meuponto.presentation.theme.isDarkSurface
    val kraft = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsKraftClaro
    val tintaCaneta = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaCanetaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaCanetaClaro
    val tintaApagada = if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsTintaApagadaClaro
    val carimbo = if (isEntrada) {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVerdeEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVerde
    } else {
        if (dark) br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVermelhoEscuro else br.com.tlmacedo.meuponto.presentation.theme.CtpsCarimboVermelho
    }
    val adaptive = LocalAdaptiveInfo.current
    val icone = if (isEntrada) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm:ss")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            .background(kraft)
            .border(1.dp, tintaApagada.copy(alpha = 0.4f), RoundedCornerShape(MeuPontoTokens.Raio.Grande))
            .clickable(enabled = habilitado, onClick = onClick, role = Role.Button)
            .padding(horizontal = 16.dp, vertical = if (adaptive.isShortHeight) 12.dp else 16.dp)
    ) {
        Text(
            text = "CAMPO: PRÓXIMA BATIDA",
            style = MaterialTheme.typography.labelSmall,
            color = tintaApagada,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, carimbo.copy(alpha = if (habilitado) 0.8f else 0.3f), CircleShape)
                ) {
                    Icon(
                        imageVector = icone,
                        contentDescription = null,
                        tint = if (habilitado) carimbo else tintaApagada,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = "Registrar ${proximo.descricao}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (habilitado) tintaCaneta else tintaApagada
                )
            }
            Text(
                text = horaAtual.format(formatadorHora),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (habilitado) tintaCaneta else tintaApagada,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
