// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.presentation.components.swipe.SwipeablePontoRow
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.theme.EntradaBg
import br.com.tlmacedo.meuponto.presentation.theme.EntradaColor
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import br.com.tlmacedo.meuponto.presentation.theme.SaidaBg
import br.com.tlmacedo.meuponto.presentation.theme.SaidaColor
import br.com.tlmacedo.meuponto.presentation.theme.Warning
import br.com.tlmacedo.meuponto.presentation.theme.WarningLight
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun IntervaloCard(
    intervalo: IntervaloPonto,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    mostrarContadorTempoReal: Boolean = true,
    mostrarNsr: Boolean = false,
    horaPrevisaoSaida: LocalTime? = null,
    /**
     * Quando não-nulo, exibe um contador de tempo de intervalo abaixo do card,
     * indicando há quanto tempo o usuário está fora desde a última saída.
     * Só deve ser passado para o último IntervaloCard do dia e apenas quando
     * o saldo for negativo e o intervalo for < 4h.
     */
    dataHoraInicioIntervalo: LocalDateTime? = null,
    onEditar: (Ponto) -> Unit = {},
    onExcluir: (Ponto) -> Unit = {},
    onVerFoto: (Ponto) -> Unit = {},
    onVerLocalizacao: (Ponto) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveInfo.current
    DateTimeFormatter.ofPattern("HH:mm")

    Column(modifier = modifier.fillMaxWidth()) {
        if (intervalo.temPausaAntes) {
            PausaEntreTurnos(
                intervalo = intervalo
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        ThemedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            if (adaptive.isStackedLayout) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SwipeablePontoRow(
                        ponto = intervalo.entrada,
                        onEditar = onEditar,
                        onExcluir = onExcluir,
                        onVerFoto = onVerFoto,
                        onVerLocalizacao = onVerLocalizacao
                    ) {
                        PontoContent(
                            tipo = TipoRegistro.ENTRADA,
                            ponto = intervalo.entrada,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            horaReal = intervalo.formatarHoraEntradaReal(),
                            horaConsiderada = (if (
                                intervalo.toleranciaAplicada &&
                                intervalo.temHoraEntradaConsideradaDiferenteDaReal
                            ) {
                                intervalo.formatarHoraEntradaConsiderada()
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SwipeablePontoRow(
                                        ponto = intervalo.entrada,
                                        onEditar = onEditar,
                                        onExcluir = onExcluir,
                                        onVerFoto = onVerFoto,
                                        onVerLocalizacao = onVerLocalizacao
                                    ) {
                                        PontoContent(
                                            tipo = TipoRegistro.ENTRADA,
                                            ponto = intervalo.entrada,
                                            sharedTransitionScope = sharedTransitionScope,
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            horaReal = intervalo.formatarHoraEntradaReal(),
                                            horaConsiderada = if (
                                                intervalo.toleranciaAplicada &&
                                                intervalo.temHoraEntradaConsideradaDiferenteDaReal
                                            ) {
                                intervalo.formatarHoraEntradaConsiderada()
                            } else {
                                null
                            },
                            nsr = if (mostrarNsr) intervalo.entrada.nsr else null,
                            horizontal = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                                    DuracaoTurnoCentral(
                                        intervalo = intervalo,
                                        mostrarContadorTempoReal = mostrarContadorTempoReal
                                    )

                                    if (intervalo.saida != null) {
                                        SwipeablePontoRow(
                                            ponto = intervalo.saida,
                                            onEditar = onEditar,
                                            onExcluir = onExcluir,
                                            onVerFoto = onVerFoto,
                                            onVerLocalizacao = onVerLocalizacao
                                        ) {
                                            PontoContent(
                                                tipo = TipoRegistro.SAIDA,
                                                ponto = intervalo.saida,
                                                sharedTransitionScope = sharedTransitionScope,
                                                animatedVisibilityScope = animatedVisibilityScope,
                                                horaReal = intervalo.formatarHoraSaida() ?: "--:--",
                                                horaConsiderada = null,
                                                nsr = if (mostrarNsr) intervalo.saida.nsr else null,
                                                horizontal = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    } else {
                                        PontoAguardando(
                                            horaPrevisao = horaPrevisaoSaida,
                                            horizontal = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            })?.toString(),
                            nsr = if (mostrarNsr) intervalo.entrada.nsr else null,
                            horizontal = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    DuracaoTurnoInline(
                        intervalo = intervalo,
                        mostrarContadorTempoReal = mostrarContadorTempoReal
                    )

                    if (intervalo.saida != null) {
                        SwipeablePontoRow(
                            ponto = intervalo.saida,
                            onEditar = onEditar,
                            onExcluir = onExcluir,
                            onVerFoto = onVerFoto,
                            onVerLocalizacao = onVerLocalizacao
                        ) {
                            PontoContent(
                                tipo = TipoRegistro.SAIDA,
                                ponto = intervalo.saida,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                horaReal = intervalo.formatarHoraSaida() ?: "--:--",
                                horaConsiderada = null,
                                nsr = if (mostrarNsr) intervalo.saida.nsr else null,
                                horizontal = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        PontoAguardando(
                            horaPrevisao = horaPrevisaoSaida,
                            horizontal = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 0.dp, max = 220.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        SwipeablePontoRow(
                            ponto = intervalo.entrada,
                            onEditar = onEditar,
                            onExcluir = onExcluir,
                            onVerFoto = onVerFoto,
                            onVerLocalizacao = onVerLocalizacao
                        ) {
                            PontoContent(
                                tipo = TipoRegistro.ENTRADA,
                                ponto = intervalo.entrada,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                horaReal = intervalo.formatarHoraEntradaReal(),
                                horaConsiderada = if (
                                    intervalo.toleranciaAplicada &&
                                    intervalo.temHoraEntradaConsideradaDiferenteDaReal
                                ) {
                                    intervalo.formatarHoraEntradaConsiderada()
                                } else {
                                    null
                                },
                                nsr = if (mostrarNsr) intervalo.entrada.nsr else null,
                                modifier = Modifier
                                    .widthIn(min = 0.dp, max = 188.dp)
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    }

                    DuracaoTurnoCentral(
                        intervalo = intervalo,
                        mostrarContadorTempoReal = mostrarContadorTempoReal
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 0.dp, max = 220.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        if (intervalo.saida != null) {
                            SwipeablePontoRow(
                                ponto = intervalo.saida,
                                onEditar = onEditar,
                                onExcluir = onExcluir,
                                onVerFoto = onVerFoto,
                                onVerLocalizacao = onVerLocalizacao
                            ) {
                                PontoContent(
                                    tipo = TipoRegistro.SAIDA,
                                    ponto = intervalo.saida,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    horaReal = intervalo.formatarHoraSaida() ?: "--:--",
                                    horaConsiderada = null,
                                    nsr = if (mostrarNsr) intervalo.saida.nsr else null,
                                    modifier = Modifier
                                        .widthIn(min = 0.dp, max = 188.dp)
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        } else {
                            PontoAguardando(
                                horaPrevisao = horaPrevisaoSaida,
                                modifier = Modifier
                                    .widthIn(min = 0.dp, max = 188.dp)
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── Contador de intervalo em andamento ──────────────────────────────
        // Exibido abaixo do card do turno fechado quando o usuário está
        // em intervalo (saldo negativo, break < 4h).
        if (dataHoraInicioIntervalo != null) {
            Spacer(modifier = Modifier.height(6.dp))
            ContadorIntervaloEmAndamento(dataHoraInicio = dataHoraInicioIntervalo)
        }
    }
}

private enum class TipoRegistro {
    ENTRADA,
    SAIDA
}

/**
 * Faixa abaixo do IntervaloCard mostrando há quanto tempo o usuário
 * está em intervalo (desde a última saída).
 *
 * Só é exibida quando o saldo do dia é negativo e o intervalo é < 4h —
 * condição verificada em HomeUiState.dataHoraInicioIntervaloParaCard.
 */
@Composable
private fun ContadorIntervaloEmAndamento(
    dataHoraInicio: LocalDateTime,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(WarningLight.copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Restaurant,
            contentDescription = null,
            tint = Warning,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Em intervalo",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Warning
        )
        Spacer(modifier = Modifier.width(8.dp))
        LiveCounterCompact(
            dataHoraInicio = dataHoraInicio
        )
    }
}

@Composable
private fun DuracaoTurnoCentral(
    intervalo: IntervaloPonto,
    mostrarContadorTempoReal: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .weight(1f)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(
                    color = if (intervalo.aberto) {
                        WarningLight
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = if (intervalo.aberto) {
                        Warning
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.size(12.dp)
                )

                if (intervalo.aberto && mostrarContadorTempoReal) {
                    LiveCounterCompact(
                        dataHoraInicio = intervalo.entradaParaCalculo
                    )
                } else {
                    Text(
                        text = intervalo.formatarDuracaoCompacta(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (intervalo.aberto) {
                            Warning
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .width(2.dp)
                .weight(1f)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
    }
}

@Composable
private fun DuracaoTurnoInline(
    intervalo: IntervaloPonto,
    mostrarContadorTempoReal: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Surface(
            color = if (intervalo.aberto) WarningLight else MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = if (intervalo.aberto) Warning else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(14.dp)
                )
                if (intervalo.aberto && mostrarContadorTempoReal) {
                    LiveCounterCompact(dataHoraInicio = intervalo.entradaParaCalculo)
                } else {
                    Text(
                        text = intervalo.formatarDuracaoCompacta(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (intervalo.aberto) Warning else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun PontoContent(
    tipo: TipoRegistro,
    ponto: Ponto,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    horaReal: String,
    horaConsiderada: String?,
    nsr: String?,
    horizontal: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isEntrada = tipo == TipoRegistro.ENTRADA
    val corPrimaria = if (isEntrada) EntradaColor else SaidaColor
    val corFundo = if (isEntrada) EntradaBg else SaidaBg
    val icone = if (isEntrada) {
        Icons.AutoMirrored.Filled.Login
    } else {
        Icons.AutoMirrored.Filled.Logout
    }
    val label = if (isEntrada) "Entrada" else "Saída"

    val adaptive = LocalAdaptiveInfo.current
    val iconSize = if (adaptive.isLargeFont) 32.dp else 36.dp
    val content: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(iconSize)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(corFundo)
            ) {
                Icon(
                    imageVector = icone,
                    contentDescription = label,
                    tint = corPrimaria,
                    modifier = Modifier.size(if (adaptive.isLargeFont) 16.dp else 18.dp)
                )
            }

            if (ponto.temFotoComprovante) {
                val iconeFoto = when (ponto.fotoOrigem) {
                    FotoOrigem.CAMERA -> Icons.Default.CameraAlt
                    FotoOrigem.GALERIA -> Icons.Default.Image
                    FotoOrigem.EDITADA -> Icons.Default.AutoAwesome
                    else -> Icons.Default.Image
                }

                if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = 2.dp, y = 2.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(1.dp)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                .sharedElement(
                                    rememberSharedContentState(key = "foto_${ponto.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope
                                )
                        ) {
                            Icon(
                                imageVector = iconeFoto,
                                contentDescription = "Tem foto",
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(1.dp)
                            .background(MaterialTheme.colorScheme.secondary, CircleShape)
                    ) {
                        Icon(
                            imageVector = iconeFoto,
                            contentDescription = "Tem foto",
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally,
            modifier = Modifier
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = corPrimaria
            )

            if (horaConsiderada != null && horaConsiderada != horaReal) {
                Text(
                    text = horaReal,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.LineThrough
                )
                Text(
                    text = horaConsiderada,
                    style = if (adaptive.isLargeFont) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = corPrimaria
                )
            } else {
                Text(
                    text = horaReal,
                    style = if (adaptive.isLargeFont) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = if (ponto.temAjusteTolerancia) {
                        corPrimaria
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            if (ponto.horaAutoFilled) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Extraído do comprovante",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }

            if (!nsr.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "# $nsr",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    if (ponto.nsrAutoFilled) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Extraído do comprovante",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }

    if (horizontal) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = { content() }
        )
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = modifier,
            content = { content() }
        )
    }
}

@Composable
private fun PontoAguardando(
    horaPrevisao: LocalTime? = null,
    horizontal: Boolean = false,
    modifier: Modifier = Modifier
) {
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")
    val temPrevisao = horaPrevisao != null

    val adaptive = LocalAdaptiveInfo.current
    val content: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(if (adaptive.isLargeFont) 32.dp else 36.dp)
                .clip(CircleShape)
                .background(WarningLight)
        ) {
            Icon(
                imageVector = if (temPrevisao) Icons.Default.Schedule else Icons.Default.Schedule,
                contentDescription = if (temPrevisao) "Previsão de saída" else "Aguardando saída",
                tint = Warning,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally) {
            Text(
                text = "Saída",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (temPrevisao) Warning.copy(alpha = 0.6f) else Warning
            )
            Text(
                text = if (temPrevisao) horaPrevisao!!.format(formatadorHora) else "--:--",
                style = if (adaptive.isLargeFont) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (temPrevisao) Warning.copy(alpha = 0.5f) else Warning
            )
            Text(
                text = if (temPrevisao) "Previsão" else "Aguardando",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = Warning.copy(alpha = if (temPrevisao) 0.5f else 0.8f)
            )
        }
    }

    if (horizontal) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = { content() }
        )
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = modifier,
            content = { content() }
        )
    }
}

@Composable
private fun PausaEntreTurnos(
    intervalo: IntervaloPonto,
    modifier: Modifier = Modifier
) {
    val tipoPausa = intervalo.tipoPausa ?: TipoPausa.CAFE

    val icone: ImageVector = when (tipoPausa) {
        TipoPausa.CAFE -> Icons.Default.Coffee
        TipoPausa.SAIDA_RAPIDA -> Icons.AutoMirrored.Filled.DirectionsWalk
        TipoPausa.ALMOCO -> Icons.Default.Restaurant
    }

    val textoReal = intervalo.formatarPausaAntesCompacta().orEmpty()
    val textoConsiderado = intervalo.formatarPausaConsideradaCompacta().orEmpty()

    val deveMostrarAjuste =
        intervalo.temPausaConsideradaDiferenteDaReal &&
                textoReal.isNotBlank() &&
                textoConsiderado.isNotBlank() &&
                textoReal != textoConsiderado

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.70f),
            tonalElevation = 1.dp,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        )
                ) {
                    Icon(
                        imageVector = icone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Regra visual:
                    // - intervalo real = tempo bruto entre saída e retorno;
                    // - intervalo considerado = tempo ajustado após tolerância;
                    // - se houver ajuste, exibimos o real riscado e o considerado normal.
                    //
                    // Exemplo:
                    // ~~01h 16min~~ Almoço 01h 00min
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (deveMostrarAjuste) {
                            Text(
                                text = textoReal,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
                                textDecoration = TextDecoration.LineThrough,
                                textAlign = TextAlign.Center
                            )
                        }

                        Text(
                            text = tipoPausa.descricao,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = if (deveMostrarAjuste) textoConsiderado else textoReal,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Black,
                            color = if (deveMostrarAjuste) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }

                    if (deveMostrarAjuste) {
                        Text(
                            text = "tolerância aplicada no cálculo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    }
}
