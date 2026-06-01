// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedCard
import br.com.tlmacedo.meuponto.presentation.theme.EntradaBg
import br.com.tlmacedo.meuponto.presentation.theme.EntradaColor
import br.com.tlmacedo.meuponto.presentation.theme.SaidaBg
import br.com.tlmacedo.meuponto.presentation.theme.SaidaColor
import br.com.tlmacedo.meuponto.presentation.theme.Warning
import br.com.tlmacedo.meuponto.presentation.theme.WarningLight
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Timeline visual de um turno.
 *
 * Este componente não altera regra de negócio:
 * - usa os valores já calculados em IntervaloPonto;
 * - preserva hora real, hora considerada, duração do turno e pausa;
 * - apenas reorganiza a apresentação para formato de linha do tempo.
 */
@Composable
fun IntervaloCard(
    intervalo: IntervaloPonto,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    mostrarContadorTempoReal: Boolean = true,
    mostrarNsr: Boolean = false,
    horaPrevisaoSaida: LocalTime? = null,
    dataHoraInicioIntervalo: LocalDateTime? = null,
    onEditar: (Ponto) -> Unit = {},
    onExcluir: (Ponto) -> Unit = {},
    onVerFoto: (Ponto) -> Unit = {},
    onVerLocalizacao: (Ponto) -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (intervalo.temPausaAntes) {
            PausaTimelineCard(intervalo = intervalo)
        }

        ThemedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            TurnoTimelineContent(
                intervalo = intervalo,
                mostrarContadorTempoReal = mostrarContadorTempoReal,
                mostrarNsr = mostrarNsr,
                horaPrevisaoSaida = horaPrevisaoSaida,
                onEditar = onEditar,
                onExcluir = onExcluir,
                onVerFoto = onVerFoto,
                onVerLocalizacao = onVerLocalizacao,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
            )
        }

        dataHoraInicioIntervalo?.let { inicio ->
            IntervaloAbertoTimelineChip(inicio = inicio)
        }
    }

    // Mantidos na assinatura pública para não quebrar chamadas existentes.
    sharedTransitionScope?.let { }
    animatedVisibilityScope?.let { }
}

@Composable
private fun TurnoTimelineContent(
    intervalo: IntervaloPonto,
    mostrarContadorTempoReal: Boolean,
    mostrarNsr: Boolean,
    horaPrevisaoSaida: LocalTime?,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        TimelineRegistroComMenu(
            ponto = intervalo.entrada,
            tipo = TipoRegistroTimeline.Entrada,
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
            observacao = intervalo.entrada.observacao,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao,
            mostrarLinhaSuperior = false,
            mostrarLinhaInferior = true
        )

        DuracaoTurnoTimelineChip(
            intervalo = intervalo,
            mostrarContadorTempoReal = mostrarContadorTempoReal
        )

        if (intervalo.saida != null) {
            TimelineRegistroComMenu(
                ponto = intervalo.saida,
                tipo = TipoRegistroTimeline.Saida,
                horaReal = intervalo.formatarHoraSaida() ?: "--:--",
                horaConsiderada = null,
                nsr = if (mostrarNsr) intervalo.saida.nsr else null,
                observacao = intervalo.saida.observacao,
                onEditar = onEditar,
                onExcluir = onExcluir,
                onVerFoto = onVerFoto,
                onVerLocalizacao = onVerLocalizacao,
                mostrarLinhaSuperior = true,
                mostrarLinhaInferior = false
            )
        } else {
            TimelineRegistroAguardandoSaida(
                horaPrevisao = horaPrevisaoSaida,
                mostrarLinhaSuperior = true,
                mostrarLinhaInferior = false
            )
        }
    }
}

@Composable
private fun TimelineRegistroComMenu(
    ponto: Ponto,
    tipo: TipoRegistroTimeline,
    horaReal: String,
    horaConsiderada: String?,
    nsr: String?,
    observacao: String?,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    mostrarLinhaSuperior: Boolean,
    mostrarLinhaInferior: Boolean
) {
    var menuAberto by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 88.dp),
        verticalAlignment = Alignment.Top
    ) {
        TimelineNodeColumn(
            icon = tipo.icon,
            color = tipo.color,
            backgroundColor = tipo.backgroundColor,
            hasComprovante = ponto.temFotoComprovante,
            mostrarLinhaSuperior = mostrarLinhaSuperior,
            mostrarLinhaInferior = mostrarLinhaInferior
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = tipo.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tipo.color
                    )

                    HoraRegistroLinha(
                        horaReal = horaReal,
                        horaConsiderada = horaConsiderada,
                        ocr = ponto.horaAutoFilled,
                        corDestaque = tipo.color
                    )

                    if (!nsr.isNullOrBlank()) {
                        NsrLinha(
                            nsr = nsr,
                            ocr = ponto.nsrAutoFilled
                        )
                    }

                    if (!observacao.isNullOrBlank()) {
                        Text(
                            text = observacao,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }

                    RegistroBadges(ponto = ponto)
                }

                Box {
                    IconButton(
                        onClick = { menuAberto = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Opções do ponto",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuAberto,
                        onDismissRequest = { menuAberto = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Default.Edit, null) },
                            onClick = {
                                menuAberto = false
                                onEditar(ponto)
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Excluir") },
                            leadingIcon = { Icon(Icons.Default.Delete, null) },
                            onClick = {
                                menuAberto = false
                                onExcluir(ponto)
                            }
                        )

                        if (ponto.temFotoComprovante) {
                            DropdownMenuItem(
                                text = { Text("Ver comprovante") },
                                leadingIcon = { Icon(Icons.Default.Image, null) },
                                onClick = {
                                    menuAberto = false
                                    onVerFoto(ponto)
                                }
                            )
                        }

                        if (ponto.temLocalizacao) {
                            DropdownMenuItem(
                                text = { Text("Ver localização") },
                                leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                                onClick = {
                                    menuAberto = false
                                    onVerLocalizacao(ponto)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRegistroAguardandoSaida(
    horaPrevisao: LocalTime?,
    mostrarLinhaSuperior: Boolean,
    mostrarLinhaInferior: Boolean
) {
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")
    val temPrevisao = horaPrevisao != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 82.dp),
        verticalAlignment = Alignment.Top
    ) {
        TimelineNodeColumn(
            icon = Icons.Default.Schedule,
            color = Warning,
            backgroundColor = WarningLight,
            hasComprovante = false,
            mostrarLinhaSuperior = mostrarLinhaSuperior,
            mostrarLinhaInferior = mostrarLinhaInferior
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Saída",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Warning
            )

            Text(
                text = if (temPrevisao) horaPrevisao!!.format(formatadorHora) else "--:--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = Warning.copy(alpha = if (temPrevisao) 0.70f else 1f)
            )

            Text(
                text = if (temPrevisao) "Previsão de saída" else "Turno em andamento",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimelineNodeColumn(
    icon: ImageVector,
    color: Color,
    backgroundColor: Color,
    hasComprovante: Boolean,
    mostrarLinhaSuperior: Boolean,
    mostrarLinhaInferior: Boolean
) {
    Column(
        modifier = Modifier
            .width(68.dp)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TimelineConnector(
            visible = mostrarLinhaSuperior,
            modifier = Modifier.height(12.dp)
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(58.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = backgroundColor.copy(alpha = 0.22f),
                border = BorderStroke(1.5.dp, color.copy(alpha = 0.95f)),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            if (hasComprovante) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, color),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Foto anexada",
                            tint = color,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        TimelineConnector(
            visible = mostrarLinhaInferior,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TimelineConnector(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.width(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (visible) {
            VerticalDivider(
                modifier = Modifier.fillMaxHeight(),
                thickness = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            )
        }
    }
}

@Composable
private fun DuracaoTurnoTimelineChip(
    intervalo: IntervaloPonto,
    mostrarContadorTempoReal: Boolean
) {
    val textoDuracao = intervalo.formatarDuracaoCompacta()
    val label = if (intervalo.aberto && mostrarContadorTempoReal) {
        "em andamento"
    } else {
        "trabalhados"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(68.dp),
            contentAlignment = Alignment.Center
        ) {
            VerticalDivider(
                modifier = Modifier.fillMaxHeight(),
                thickness = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            ) {}
        }

        Spacer(modifier = Modifier.width(14.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )

                Text(
                    text = textoDuracao,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PausaTimelineCard(
    intervalo: IntervaloPonto
) {
    val tipoPausa = intervalo.tipoPausa ?: TipoPausa.ALMOCO
    val textoReal = intervalo.formatarPausaAntesCompacta() ?: return
    val textoConsiderado = intervalo.formatarPausaConsideradaCompacta() ?: textoReal
    val deveMostrarAjuste = intervalo.temPausaConsideradaDiferenteDaReal
    val cor = when (tipoPausa) {
        TipoPausa.ALMOCO -> MaterialTheme.colorScheme.tertiary
        TipoPausa.CAFE -> MaterialTheme.colorScheme.secondary
        TipoPausa.SAIDA_RAPIDA -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = cor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, cor.copy(alpha = 0.60f)),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Restaurant,
                        contentDescription = tipoPausa.descricao,
                        tint = cor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = tipoPausa.descricao,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = cor,
                modifier = Modifier.weight(1f)
            )

            if (deveMostrarAjuste) {
                PausaValorColuna(
                    titulo = "Real",
                    valor = textoReal,
                    color = cor.copy(alpha = 0.80f),
                    riscado = true
                )

                VerticalDivider(
                    modifier = Modifier.height(36.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )

                PausaValorColuna(
                    titulo = "Considerado",
                    valor = textoConsiderado,
                    color = cor,
                    riscado = false
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, cor.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = "tolerância aplicada\nno cálculo",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = cor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            } else {
                Text(
                    text = textoReal,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = cor
                )
            }
        }
    }
}

@Composable
private fun PausaValorColuna(
    titulo: String,
    valor: String,
    color: Color,
    riscado: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = valor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = color,
            textDecoration = if (riscado) TextDecoration.LineThrough else null
        )
    }
}

@Composable
private fun HoraRegistroLinha(
    horaReal: String,
    horaConsiderada: String?,
    ocr: Boolean,
    corDestaque: Color
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (horaConsiderada != null && horaConsiderada != horaReal) {
            Column {
                Text(
                    text = horaReal,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                    textDecoration = TextDecoration.LineThrough
                )

                Text(
                    text = horaConsiderada,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = corDestaque
                )
            }
        } else {
            Text(
                text = horaReal,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (ocr) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Hora preenchida por OCR",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun NsrLinha(
    nsr: String,
    ocr: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "# $nsr",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (ocr) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "NSR preenchido por OCR",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun RegistroBadges(
    ponto: Ponto
) {
    val badges = buildList {
        if (ponto.temFotoComprovante) add("Foto anexada")
        if (ponto.temLocalizacao) add("Localização")
        if (ponto.isEditadoManualmente) add("Editado")
    }

    if (badges.isEmpty()) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        badges.take(3).forEach { label ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun IntervaloAbertoTimelineChip(
    inicio: LocalDateTime
) {
    var agoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(inicio) {
        while (true) {
            agoraMillis = System.currentTimeMillis()
            delay(30_000)
        }
    }

    val agora = remember(agoraMillis) { LocalDateTime.now() }
    val minutos = Duration.between(inicio, agora)
        .toMinutes()
        .toInt()
        .coerceAtLeast(0)
    val texto = IntervaloPonto.formatarMinutosPadrao(minutos)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "$texto fora desde a última saída",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private enum class TipoRegistroTimeline(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val backgroundColor: Color
) {
    Entrada(
        label = "Entrada",
        icon = Icons.AutoMirrored.Filled.Login,
        color = EntradaColor,
        backgroundColor = EntradaBg
    ),
    Saida(
        label = "Saída",
        icon = Icons.AutoMirrored.Filled.Logout,
        color = SaidaColor,
        backgroundColor = SaidaBg
    )
}
