// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCard.kt
package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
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
import java.util.Locale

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

/**
 * Estilo "Blocos": cada turno isolado em um card próprio, com Entrada à
 * esquerda, duração ao centro e Saída à direita, cabeçalho "Turno N" e status
 * (Concluído/Em andamento). Sem linha contínua conectando os cards.
 */
@Composable
private fun IntervaloCardBloco(
    intervalo: IntervaloPonto,
    numeroTurno: Int,
    modifier: Modifier = Modifier,
    mostrarContadorTempoReal: Boolean,
    mostrarNsr: Boolean,
    horaPrevisaoSaida: LocalTime?,
    dataHoraInicioIntervalo: LocalDateTime?,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (intervalo.temPausaAntes) {
            PausaBlocoCard(intervalo = intervalo)
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TurnoNumeroBadge(numero = numeroTurno)
                    Spacer(modifier = Modifier.weight(1f))
                    StatusTurnoBadge(concluido = intervalo.saida != null)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.Top
                ) {
                    RegistroBlocoColuna(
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
                        menuNoFinal = false,
                        onEditar = onEditar,
                        onExcluir = onExcluir,
                        onVerFoto = onVerFoto,
                        onVerLocalizacao = onVerLocalizacao,
                        modifier = Modifier.weight(1f)
                    )

                    DuracaoTurnoBlocoBox(
                        intervalo = intervalo,
                        mostrarContadorTempoReal = mostrarContadorTempoReal,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .align(Alignment.CenterVertically)
                    )

                    if (intervalo.saida != null) {
                        RegistroBlocoColuna(
                            ponto = intervalo.saida,
                            tipo = TipoRegistroTimeline.Saida,
                            horaReal = intervalo.formatarHoraSaida() ?: "--:--",
                            horaConsiderada = null,
                            nsr = if (mostrarNsr) intervalo.saida.nsr else null,
                            menuNoFinal = true,
                            onEditar = onEditar,
                            onExcluir = onExcluir,
                            onVerFoto = onVerFoto,
                            onVerLocalizacao = onVerLocalizacao,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SaidaAguardandoBlocoColuna(
                            horaPrevisao = horaPrevisaoSaida,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        dataHoraInicioIntervalo?.let { inicio ->
            IntervaloAbertoTimelineCard(inicio = inicio)
        }
    }
}

@Composable
private fun TurnoNumeroBadge(numero: Int) {
    RotuloBadge(texto = "Turno $numero", cor = MaterialTheme.colorScheme.primary)
}

@Composable
private fun StatusTurnoBadge(concluido: Boolean) {
    StatusBadge(
        texto = if (concluido) "Concluído" else "Em andamento",
        icone = if (concluido) Icons.Default.CheckCircle else Icons.Default.Timer,
        cor = if (concluido) EntradaColor else Warning
    )
}

/** Pílula de identificação do card ("Turno 1", "Almoço"): mesmo desenho para turnos e intervalos. */
@Composable
private fun RotuloBadge(texto: String, cor: Color, icone: ImageVector? = null) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = cor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.30f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (icone != null) {
                Icon(
                    imageVector = icone,
                    contentDescription = null,
                    tint = cor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Pílula de status do card ("Concluído", "Tolerância aplicada"). */
@Composable
private fun StatusBadge(texto: String, icone: ImageVector, cor: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = cor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.30f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icone,
                contentDescription = null,
                tint = cor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DuracaoTurnoBlocoBox(
    intervalo: IntervaloPonto,
    mostrarContadorTempoReal: Boolean,
    modifier: Modifier = Modifier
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

    val textoValor: String
    val textoRodape: String

    if (turnoEmAndamento) {
        val agora = remember(agoraMillis) { LocalDateTime.now() }
        val duracao = Duration.between(intervalo.entrada.dataHoraEfetiva, agora)
        textoValor = formatarDuracaoTimelineHHMMSS(duracao)
        textoRodape = "Em andamento"
    } else {
        textoValor = intervalo.formatarDuracaoCompacta()
        textoRodape = "Trabalhados"
    }

    val cor = if (turnoEmAndamento) Warning else MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Duração do turno",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cor.copy(alpha = 0.08f),
            border = BorderStroke(1.4.dp, cor.copy(alpha = 0.40f))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = textoValor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = cor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = textoRodape,
                    style = MaterialTheme.typography.labelSmall,
                    color = cor.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // Leitura intencional para manter recomposição a cada segundo no turno aberto.
    agoraMillis
}

@Composable
private fun RegistroBlocoColuna(
    ponto: Ponto,
    tipo: TipoRegistroTimeline,
    horaReal: String,
    horaConsiderada: String?,
    nsr: String?,
    menuNoFinal: Boolean,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAberto by remember { mutableStateOf(false) }
    var observacaoVisivel by remember { mutableStateOf(false) }

    /*
     * Cada tipo de informação (rótulo, hora, NSR, ícones) ocupa um "slot" de
     * altura mínima fixa, igual para Entrada e Saída, e todo o conteúdo é
     * centralizado dentro da coluna. Isso garante que as linhas fiquem
     * alinhadas entre as duas colunas mesmo quando um lado tem mais/menos
     * conteúdo que o outro (ex.: só um dos dois tem NSR, hora considerada ou
     * observação). O menu "⋮" fica ancorado no canto (Entrada à esquerda,
     * Saída à direita), sobreposto ao bloco centralizado.
     */
    Box(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Rótulo e menu ⋮ na mesma linha. Em fonte grande a coluna não comporta os dois:
            // o menu ganha uma linha própria acima, para o rótulo nunca ser cortado.
            val menu: @Composable () -> Unit = {
                MenuRegistroBlocoBotao(
                    expanded = menuAberto,
                    onExpandedChange = { menuAberto = it },
                    ponto = ponto,
                    onEditar = onEditar,
                    onExcluir = onExcluir,
                    onVerFoto = onVerFoto,
                    onVerLocalizacao = onVerLocalizacao
                )
            }
            if (LocalAdaptiveInfo.current.isLargeFont) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    contentAlignment = Alignment.Center
                ) { menu() }
                Text(
                    text = tipo.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tipo.color,
                    maxLines = 1
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 36.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Entrada: menu à esquerda do rótulo. Saída: menu à direita (lado externo de cada coluna).
                    if (!menuNoFinal) menu()
                    Text(
                        text = tipo.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tipo.color,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (menuNoFinal) menu()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 34.dp),
                contentAlignment = Alignment.Center
            ) {
                HoraRegistroLinha(
                    horaReal = horaReal,
                    horaConsiderada = horaConsiderada,
                    ocr = ponto.horaAutoFilled,
                    corDestaque = tipo.color
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!nsr.isNullOrBlank()) {
                    NsrLinha(nsr = nsr, ocr = ponto.nsrAutoFilled)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .defaultMinSize(minHeight = 30.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ponto.temFotoComprovante) {
                        IndicadorIconeBloco(
                            icon = Icons.Default.CameraAlt,
                            contentDescription = "Ver comprovante do ponto",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { onVerFoto(ponto) }
                        )
                    }

                    if (ponto.temLocalizacao) {
                        IndicadorIconeBloco(
                            icon = Icons.Default.LocationOn,
                            contentDescription = "Ver localização do ponto",
                            tint = MaterialTheme.colorScheme.tertiary,
                            onClick = { onVerLocalizacao(ponto) }
                        )
                    }

                    if (!ponto.observacao.isNullOrBlank()) {
                        IndicadorIconeBloco(
                            icon = Icons.Outlined.Info,
                            contentDescription = "Ver observação do registro",
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = { observacaoVisivel = true }
                        )
                    }
                }
            }
        }

    }

    if (observacaoVisivel) {
        ThemedAlertDialog(
            onDismissRequest = { observacaoVisivel = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
            },
            title = {
                Text(
                    text = "Observação — ${tipo.label}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = ponto.observacao.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { observacaoVisivel = false }) {
                    Text("Fechar")
                }
            }
        )
    }
}

@Composable
private fun MenuRegistroBlocoBotao(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    ponto: Ponto,
    onEditar: (Ponto) -> Unit,
    onExcluir: (Ponto) -> Unit,
    onVerFoto: (Ponto) -> Unit,
    onVerLocalizacao: (Ponto) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        IconButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Opções do ponto",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            DropdownMenuItem(
                text = { Text("Editar") },
                leadingIcon = { Icon(Icons.Default.Edit, null) },
                onClick = {
                    onExpandedChange(false)
                    onEditar(ponto)
                }
            )

            DropdownMenuItem(
                text = { Text("Excluir") },
                leadingIcon = { Icon(Icons.Default.Delete, null) },
                onClick = {
                    onExpandedChange(false)
                    onExcluir(ponto)
                }
            )

            if (ponto.temFotoComprovante) {
                DropdownMenuItem(
                    text = { Text("Ver comprovante") },
                    leadingIcon = { Icon(Icons.Default.Image, null) },
                    onClick = {
                        onExpandedChange(false)
                        onVerFoto(ponto)
                    }
                )
            }

            if (ponto.temLocalizacao) {
                DropdownMenuItem(
                    text = { Text("Ver localização") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                    onClick = {
                        onExpandedChange(false)
                        onVerLocalizacao(ponto)
                    }
                )
            }
        }
    }
}

@Composable
private fun IndicadorIconeBloco(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.24f)),
        modifier = Modifier
            .size(30.dp)
            .clickable(onClick = onClick, role = Role.Button)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SaidaAguardandoBlocoColuna(
    horaPrevisao: LocalTime?,
    modifier: Modifier = Modifier
) {
    val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")
    val temPrevisao = horaPrevisao != null
    val corPlaceholder = Warning

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Saída prevista",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = corPlaceholder.copy(alpha = 0.90f)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 46.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (temPrevisao) horaPrevisao!!.format(formatadorHora) else "--:--",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = corPlaceholder.copy(alpha = if (temPrevisao) 0.82f else 0.62f)
                )

                Text(
                    text = if (temPrevisao) "estimado" else "aguardando",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Card de pausa (Almoço/Café/etc.) usado no estilo "Blocos": ícone compacto,
 * colunas Real/Considerado sempre visíveis e badges de status à direita.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PausaBlocoCard(
    intervalo: IntervaloPonto
) {
    val tipoPausa = intervalo.tipoPausa ?: TipoPausa.ALMOCO
    val textoReal = intervalo.formatarPausaAntesCompacta() ?: return
    val textoConsiderado = intervalo.formatarPausaConsideradaCompacta() ?: textoReal

    val (tituloPausa, iconePausa, corPausa) = when (tipoPausa) {
        TipoPausa.ALMOCO -> Triple("Almoço", Icons.Default.Restaurant, MaterialTheme.colorScheme.tertiary)
        TipoPausa.CAFE -> Triple("Café", Icons.Default.Coffee, MaterialTheme.colorScheme.secondary)
        TipoPausa.SAIDA_RAPIDA -> Triple("Saída rápida", Icons.Default.DirectionsRun, MaterialTheme.colorScheme.primary)
        TipoPausa.SAIDA_COM_RETORNO -> Triple("Saída com retorno", Icons.Default.DirectionsWalk, MaterialTheme.colorScheme.primary)
        TipoPausa.LANCHE -> Triple("Lanche", Icons.Default.Fastfood, MaterialTheme.colorScheme.secondary)
        TipoPausa.JANTAR -> Triple("Jantar", Icons.Default.DinnerDining, MaterialTheme.colorScheme.tertiary)
    }
    val ajustado = textoConsiderado != textoReal

    // Mesma estrutura do card de turno: pílula de nome + status no cabeçalho, valores em colunas.
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                RotuloBadge(texto = "Intervalo", cor = corPausa)
                if (intervalo.toleranciaAplicada) {
                    StatusBadge(texto = "Tolerância aplicada", icone = Icons.Default.CheckCircle, cor = EntradaColor)
                }
            }

            val real: @Composable (Modifier) -> Unit = { m ->
                PausaValorBloco(
                    titulo = "Real",
                    valor = textoReal,
                    corTitulo = MaterialTheme.colorScheme.onSurfaceVariant,
                    corValor = if (ajustado) MaterialTheme.colorScheme.onSurfaceVariant else corPausa,
                    riscado = ajustado,
                    modifier = m
                )
            }
            val considerado: @Composable (Modifier) -> Unit = { m ->
                PausaValorBloco(
                    titulo = "Considerado",
                    valor = textoConsiderado,
                    corTitulo = corPausa,
                    corValor = corPausa,
                    riscado = false,
                    modifier = m
                )
            }
            val tipo: @Composable (Modifier) -> Unit = { m ->
                Column(
                    modifier = m,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PausaIconeSelo(icone = iconePausa, descricao = tituloPausa, cor = corPausa)
                    Text(
                        text = tituloPausa,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = corPausa,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (LocalAdaptiveInfo.current.isLargeFont) {
                // Fonte grande: o tipo vai para cima e Real/Considerado dividem a largura inteira.
                tipo(Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth()) {
                    real(Modifier.weight(1f))
                    considerado(Modifier.weight(1f))
                }
            } else {
                // Centro do card, como a "Duração do turno": ícone e nome do tipo de pausa.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    real(Modifier.weight(1f))
                    tipo(
                        Modifier
                            .padding(horizontal = 10.dp)
                            .align(Alignment.CenterVertically)
                    )
                    considerado(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Selo circular com o ícone do tipo de pausa (almoço, café, saída rápida…). */
@Composable
private fun PausaIconeSelo(icone: ImageVector, descricao: String, cor: Color) {
    Surface(
        shape = CircleShape,
        color = cor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.34f)),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icone,
                contentDescription = descricao,
                tint = cor,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun PausaValorBloco(
    titulo: String,
    valor: String,
    corTitulo: Color,
    corValor: Color,
    riscado: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = corTitulo,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = normalizarTempoHomeHHMM(valor),
            style = MaterialTheme.typography.titleLarge.tabular(),
            fontWeight = FontWeight.Black,
            color = corValor,
            textDecoration = if (riscado) TextDecoration.LineThrough else null,
            maxLines = 1
        )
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
private fun TimelineNodeColumn(
    icon: ImageVector,
    color: Color,
    backgroundColor: Color,
    hasComprovante: Boolean,
    mostrarLinhaSuperior: Boolean,
    mostrarLinhaInferior: Boolean
) {
    // A linha da timeline é desenhada uma única vez no container do IntervaloCard.
    // Estes parâmetros continuam na assinatura para preservar compatibilidade.
    hasComprovante
    mostrarLinhaSuperior
    mostrarLinhaInferior

    val nodeBackground = corFundoTimelineSolida(
        color = color,
        backgroundColor = backgroundColor
    )
    val iconColor = corIconeTimelineContraste(nodeBackground)

    Box(
        modifier = Modifier
            .width(68.dp)
            .height(96.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Halo externo discreto para separar o nó do fundo da tela.
        Surface(
            shape = CircleShape,
            color = color.copy(alpha = 0.18f),
            modifier = Modifier
                .padding(top = 15.dp)
                .size(66.dp)
        ) {}

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 21.dp)
                .size(54.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = nodeBackground,
                border = BorderStroke(2.dp, color.copy(alpha = 1f)),
                modifier = Modifier.size(54.dp),
                tonalElevation = 3.dp,
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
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
                    textDecoration = TextDecoration.LineThrough,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = horaConsiderada,
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    fontWeight = FontWeight.Black,
                    color = corDestaque,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = horaReal,
                style = MaterialTheme.typography.headlineSmall.tabular(),
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            text = "#\u00A0$nsr",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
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

@Composable
private fun IntervaloAbertoTimelineCard(
    inicio: LocalDateTime
) {
    var agoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(inicio) {
        while (true) {
            agoraMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val agora = remember(agoraMillis) { LocalDateTime.now() }
    val duracao = Duration.between(inicio, agora)
    val texto = "${formatarDuracaoTimelineHHMMSS(duracao)} - em intervalo"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 92.dp),
        verticalAlignment = Alignment.Top
    ) {
        TimelineNodeColumn(
            icon = Icons.Default.Timer,
            color = MaterialTheme.colorScheme.primary,
            backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 1f),
            hasComprovante = false,
            mostrarLinhaSuperior = true,
            mostrarLinhaInferior = false
        )

        Spacer(modifier = Modifier.width(14.dp))

        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(top = 8.dp, bottom = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Intervalo em andamento",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = texto,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    // Leitura intencional para manter recomposição a cada segundo no intervalo aberto.
    agoraMillis
}

private fun formatarDuracaoTimelineHHMMSS(duration: Duration): String {
    val totalSeconds = duration.seconds.coerceAtLeast(0)
    val horas = totalSeconds / 3600
    val minutos = (totalSeconds % 3600) / 60
    val segundos = totalSeconds % 60

    return String.format(
        Locale.getDefault(),
        "%02d:%02d:%02d",
        horas,
        minutos,
        segundos
    )
}

private fun normalizarTempoHomeHHMM(valor: String): String {
    val texto = valor.trim()

    Regex("""(\d{1,2})h\s*(\d{1,2})min""").find(texto)?.let { match ->
        val horas = match.groupValues[1].toIntOrNull() ?: 0
        val minutos = match.groupValues[2].toIntOrNull() ?: 0
        return String.format(Locale.getDefault(), "%02d:%02d", horas, minutos)
    }

    Regex("""(\d{1,2})min""").find(texto)?.let { match ->
        val minutos = match.groupValues[1].toIntOrNull() ?: 0
        return String.format(Locale.getDefault(), "00:%02d", minutos)
    }

    Regex("""(\d{1,2}):(\d{2})(?::\d{2})?""").find(texto)?.let { match ->
        val horas = match.groupValues[1].toIntOrNull() ?: 0
        val minutos = match.groupValues[2].toIntOrNull() ?: 0
        return String.format(Locale.getDefault(), "%02d:%02d", horas, minutos)
    }

    return texto
}

private fun corIconeTimelineContraste(
    backgroundColor: Color
): Color {
    val luminance = backgroundColor.copy(alpha = 1f).luminance()

    return if (luminance >= 0.50f) {
        Color.Black.copy(alpha = 0.92f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }
}

private fun corFundoTimelineSolida(
    color: Color,
    backgroundColor: Color
): Color {
    val bg = backgroundColor.copy(alpha = 1f)

    // Quando o fundo veio transparente ou pouco expressivo, usa a cor semântica do evento.
    return if (bg.alpha < 0.90f) {
        color.copy(alpha = 1f)
    } else {
        bg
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
