// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/IntervaloCardBlocos.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import br.com.tlmacedo.meuponto.presentation.theme.MeuPontoTokens
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import br.com.tlmacedo.meuponto.presentation.theme.LocalAdaptiveInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.TipoPausa
import br.com.tlmacedo.meuponto.presentation.components.theme.ThemedAlertDialog
import br.com.tlmacedo.meuponto.presentation.theme.EntradaColor
import br.com.tlmacedo.meuponto.presentation.theme.Warning
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Estilo "Blocos": cada turno isolado em um card próprio, com Entrada à
 * esquerda, duração ao centro e Saída à direita, cabeçalho "Turno N" e status
 * (Concluído/Em andamento). Sem linha contínua conectando os cards.
 */
@Composable
internal fun IntervaloCardBloco(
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
    val desligado = rememberAnimacoesDesligadas()
    Column(
        // Saída registrada / intervalo aberto mudam a altura do turno: cresce com spring padrão
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                MotionSpecs.respeitando(desligado, MotionSpecs.padrao(IntSize.VisibilityThreshold))
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (intervalo.temPausaAntes) {
            PausaBlocoCard(intervalo = intervalo)
        }

        Surface(
            shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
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
internal fun DuracaoTurnoBlocoBox(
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
            shape = RoundedCornerShape(MeuPontoTokens.Raio.Grande),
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
internal fun RegistroBlocoColuna(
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
internal fun MenuRegistroBlocoBotao(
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
internal fun IndicadorIconeBloco(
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
internal fun SaidaAguardandoBlocoColuna(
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
internal fun PausaBlocoCard(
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
        shape = RoundedCornerShape(MeuPontoTokens.Raio.Card),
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
internal fun PausaIconeSelo(icone: ImageVector, descricao: String, cor: Color) {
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
internal fun PausaValorBloco(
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
