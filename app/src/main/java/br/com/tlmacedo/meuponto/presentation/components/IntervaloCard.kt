// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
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
    isPrimeiroDaTimeline: Boolean = false,
    isUltimoDaTimeline: Boolean = false,
    estilo: EstiloVisualizacaoTurno = EstiloVisualizacaoTurno.TIMELINE,
    numeroTurno: Int = 1,
    onEditar: (Ponto) -> Unit = {},
    onExcluir: (Ponto) -> Unit = {},
    onVerFoto: (Ponto) -> Unit = {},
    onVerLocalizacao: (Ponto) -> Unit = {}
) {
    when (estilo) {
        EstiloVisualizacaoTurno.TIMELINE -> IntervaloCardTimeline(
            intervalo = intervalo,
            modifier = modifier,
            mostrarContadorTempoReal = mostrarContadorTempoReal,
            mostrarNsr = mostrarNsr,
            horaPrevisaoSaida = horaPrevisaoSaida,
            dataHoraInicioIntervalo = dataHoraInicioIntervalo,
            isPrimeiroDaTimeline = isPrimeiroDaTimeline,
            isUltimoDaTimeline = isUltimoDaTimeline,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        )

        EstiloVisualizacaoTurno.BLOCOS -> IntervaloCardBloco(
            intervalo = intervalo,
            numeroTurno = numeroTurno,
            modifier = modifier,
            mostrarContadorTempoReal = mostrarContadorTempoReal,
            mostrarNsr = mostrarNsr,
            horaPrevisaoSaida = horaPrevisaoSaida,
            dataHoraInicioIntervalo = dataHoraInicioIntervalo,
            onEditar = onEditar,
            onExcluir = onExcluir,
            onVerFoto = onVerFoto,
            onVerLocalizacao = onVerLocalizacao
        )
    }

    // Mantidos na assinatura pública para não quebrar chamadas existentes.
    sharedTransitionScope?.let { }
    animatedVisibilityScope?.let { }
}

/**
 * Estilo "Linha do tempo": comportamento original, com a linha contínua
 * conectando os registros de todos os turnos do dia.
 */
@Composable
private fun IntervaloCardTimeline(
    intervalo: IntervaloPonto,
    modifier: Modifier = Modifier,
    mostrarContadorTempoReal: Boolean,
    mostrarNsr: Boolean,
    horaPrevisaoSaida: LocalTime?,
    dataHoraInicioIntervalo: LocalDateTime?,
    isPrimeiroDaTimeline: Boolean,
    isUltimoDaTimeline: Boolean,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit
) {
    val timelineLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.46f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val eixoX = 34.dp.toPx()

                // Sobreposição visual para a linha encostar entre saída, intervalo
                // e próximo registro, mesmo quando há padding/spacing entre blocos.
                val centroNoPx = 48.dp.toPx()
                val overlapPx = 14.dp.toPx()

                val inicioY = if (isPrimeiroDaTimeline) {
                    centroNoPx
                } else {
                    -overlapPx
                }

                val fimY = if (isUltimoDaTimeline) {
                    (size.height - centroNoPx).coerceAtLeast(inicioY)
                } else {
                    size.height + overlapPx
                }

                drawLine(
                    color = timelineLineColor,
                    start = Offset(eixoX, inicioY),
                    end = Offset(eixoX, fimY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (intervalo.temPausaAntes) {
                PausaTimelineCard(intervalo = intervalo)
            }

            TurnoTimelineContent(
                intervalo = intervalo,
                mostrarContadorTempoReal = mostrarContadorTempoReal,
                mostrarNsr = mostrarNsr,
                horaPrevisaoSaida = horaPrevisaoSaida,
                onEditar = onEditar,
                onExcluir = onExcluir,
                onVerFoto = onVerFoto,
                onVerLocalizacao = onVerLocalizacao,
                modifier = Modifier.padding(horizontal = 0.dp, vertical = 2.dp)
            )

            dataHoraInicioIntervalo?.let { inicio ->
                IntervaloAbertoTimelineCard(inicio = inicio)
            }
        }
    }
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
            mostrarLinhaSuperior = intervalo.temPausaAntes,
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
    mostrarLinhaInferior: Boolean,
    modifier: Modifier = Modifier
) {
    var menuAberto by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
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

                    RegistroIndicadores(
                        ponto = ponto,
                        onVerFoto = { onVerFoto(ponto) },
                        onVerLocalizacao = { onVerLocalizacao(ponto) }
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuAberto = true }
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
    val corPlaceholder = Warning

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 96.dp),
        verticalAlignment = Alignment.Top
    ) {
        TimelineNodeColumn(
            icon = Icons.Default.Schedule,
            color = corPlaceholder.copy(alpha = 0.82f),
            backgroundColor = WarningLight,
            hasComprovante = false,
            mostrarLinhaSuperior = mostrarLinhaSuperior,
            mostrarLinhaInferior = mostrarLinhaInferior
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 18.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saída prevista",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = corPlaceholder.copy(alpha = 0.90f),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = corPlaceholder.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, corPlaceholder.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = "previsto",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = corPlaceholder,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = if (temPrevisao) horaPrevisao!!.format(formatadorHora) else "--:--:--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = corPlaceholder.copy(alpha = if (temPrevisao) 0.82f else 0.62f)
            )

            Text(
                text = if (temPrevisao) {
                    "Próximo registro estimado"
                } else {
                    "Aguardando previsão"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)
            )
        }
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
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.46f)
            )
        }
    }
}

@Composable
private fun DuracaoTurnoTimelineChip(
    intervalo: IntervaloPonto,
    mostrarContadorTempoReal: Boolean
) {
    val turnoEmAndamento = intervalo.aberto && mostrarContadorTempoReal
    var agoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(turnoEmAndamento, intervalo.entrada.dataHoraEfetiva) {
        if (turnoEmAndamento) {
            while (true) {
                agoraMillis = System.currentTimeMillis()
                delay(1_000)
            }
        }
    }

    val textoDuracao = if (turnoEmAndamento) {
        val agora = remember(agoraMillis) { LocalDateTime.now() }
        val duracao = Duration.between(intervalo.entrada.dataHoraEfetiva, agora)
        "${formatarDuracaoTimelineHHMMSS(duracao)} - em andamento"
    } else {
        "${normalizarTempoHomeHHMM(intervalo.formatarDuracaoCompacta())} - trabalhados"
    }

    val corMarcador = if (turnoEmAndamento) Warning else MaterialTheme.colorScheme.primary
    val corFundoMarcador = if (turnoEmAndamento) {
        WarningLight.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    }
    val corBordaMarcador = if (turnoEmAndamento) {
        Warning.copy(alpha = 0.52f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(52.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(34.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(corMarcador.copy(alpha = 0.70f))
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = corFundoMarcador,
            border = BorderStroke(1.4.dp, corBordaMarcador)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccessTime,
                    contentDescription = null,
                    tint = corMarcador,
                    modifier = Modifier.size(18.dp)
                )

                Text(
                    text = textoDuracao,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = corMarcador
                )
            }
        }
    }

    // Leitura intencional para manter recomposição a cada segundo no turno aberto.
    agoraMillis
}

@Composable
private fun PausaTimelineCard(
    intervalo: IntervaloPonto
) {
    val tipoPausa = intervalo.tipoPausa ?: TipoPausa.ALMOCO
    val textoReal = intervalo.formatarPausaAntesCompacta() ?: return
    val textoConsiderado = intervalo.formatarPausaConsideradaCompacta() ?: textoReal
    val deveMostrarAjuste = intervalo.temPausaConsideradaDiferenteDaReal

    val (tituloPausa, iconePausa, corPausa) = when (tipoPausa) {
        TipoPausa.ALMOCO -> Triple(
            "Almoço",
            Icons.Default.Restaurant,
            MaterialTheme.colorScheme.tertiary
        )
        TipoPausa.CAFE -> Triple(
            "Café",
            Icons.Default.Coffee,
            MaterialTheme.colorScheme.secondary
        )
        TipoPausa.SAIDA_RAPIDA -> Triple(
            "Saída rápida",
            Icons.Default.DirectionsWalk,
            MaterialTheme.colorScheme.primary
        )
        /*
         * Documentação técnica: estes rótulos são a representação visual da
         * pausa classificada no domínio. A tela não recalcula tolerância; ela
         * apenas traduz o TipoPausa já definido pela regra de negócio.
         */
        TipoPausa.SAIDA_COM_RETORNO -> Triple(
            "Saída com retorno",
            Icons.Default.DirectionsWalk,
            MaterialTheme.colorScheme.primary
        )

        TipoPausa.LANCHE -> Triple(
            "Lanche",
            Icons.Default.Coffee,
            MaterialTheme.colorScheme.secondary
        )

        TipoPausa.JANTAR -> Triple(
            "Jantar",
            Icons.Default.Restaurant,
            MaterialTheme.colorScheme.tertiary
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 104.dp),
        verticalAlignment = Alignment.Top
    ) {
        TimelineNodeColumn(
            icon = iconePausa,
            color = corPausa,
            backgroundColor = corPausa.copy(alpha = 1f),
            hasComprovante = false,
            mostrarLinhaSuperior = true,
            mostrarLinhaInferior = true
        )

        Spacer(modifier = Modifier.width(14.dp))

        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(top = 8.dp, bottom = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, corPausa.copy(alpha = 0.26f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = iconePausa,
                            contentDescription = tituloPausa,
                            tint = corPausa,
                            modifier = Modifier.size(19.dp)
                        )

                        Text(
                            text = tituloPausa,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = corPausa
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = corPausa.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, corPausa.copy(alpha = 0.18f))
                    ) {
                        Text(
                            text = "intervalo",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = corPausa,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                if (deveMostrarAjuste) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Em telas estreitas, os valores cedem espaço antes do chip
                        // de tolerância, para que o chip nunca fique espremido.
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PausaValorColuna(
                                titulo = "Real",
                                valor = textoReal,
                                color = corPausa.copy(alpha = 0.82f),
                                riscado = true
                            )

                            VerticalDivider(
                                modifier = Modifier.height(34.dp),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                            )

                            PausaValorColuna(
                                titulo = "Considerado",
                                valor = textoConsiderado,
                                color = corPausa,
                                riscado = false
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = corPausa.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, corPausa.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = "tolerância aplicada",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = corPausa,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = normalizarTempoHomeHHMM(textoReal),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = corPausa
                        )

                        Text(
                            text = "de intervalo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = normalizarTempoHomeHHMM(valor),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = color,
            textDecoration = if (riscado) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RegistroIndicadores(
    ponto: Ponto,
    onVerFoto: () -> Unit,
    onVerLocalizacao: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ponto.temFotoComprovante) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                modifier = Modifier
                    .size(30.dp)
                    .clickable(onClick = onVerFoto, role = Role.Button)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Ver comprovante do ponto",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (ponto.temLocalizacao) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.24f)),
                modifier = Modifier
                    .size(30.dp)
                    .clickable(onClick = onVerLocalizacao, role = Role.Button)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Ver localização do ponto",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (ponto.isEditadoManualmente) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
                ),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Registro editado manualmente",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
