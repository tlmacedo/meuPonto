// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDia.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.falaDiasDeFerias
import br.com.tlmacedo.meuponto.presentation.screen.history.LinhaBanco
import br.com.tlmacedo.meuponto.presentation.screen.history.categoriaDoDia
import br.com.tlmacedo.meuponto.presentation.screen.history.linhaBancoDoDia
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.screen.history.MarcaPeriodo
import br.com.tlmacedo.meuponto.presentation.screen.history.temMarcaDePendencia
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext

/**
 * Teto da escala de fonte dentro da célula da grade (1.15f): a fonte maior que isso não cresce na célula.
 * A queda do Histórico para a Lista ocorre antes, a partir de FONT_SCALE_MUITO_GRANDE (1.6f), via deveForcarLista.
 */
private const val ESCALA_FONTE_MAXIMA_CELULA = 1.15f

/**
 * Célula de um dia do calendário (direção A). O slot inteiro é o alvo de toque (a grade não tem
 * espaço entre slots; o respiro visual é o recuo de 2dp da superfície), para chegar a 48dp de
 * largura a 360dp. Mostra horas trabalhadas, saldo do dia (verde/vermelho) e a marca de pendência
 * (ponto em cor de aviso, regra única [temMarcaDePendencia]: saldo negativo, falta ou divergência de
 * integridade); feriado e ausência viram
 * superfície destacada com rótulo curto (no Histórico, fundo bem suave e borda de 2dp na cor cheia da categoria: ver
 * CalendarDiaCategoria.kt). Com [highlightOnlySpecials] (tela de Ausências) a superfície
 * ganha a cor do tipo (feriado, férias, atestado/falta justificada, falta) e o feriado mostra o nome.
 * O leitor de tela lê uma frase única do dia, sem os elementos soltos; [rotuloAcao] diz o que o toque faz.
 */
@Composable
internal fun CalendarDay(
    date: LocalDate,
    infoDia: InfoDiaHistorico?,
    isMuted: Boolean,
    isCurrentMonth: Boolean,
    highlightOnlySpecials: Boolean,
    isSpecial: Boolean,
    marcaPeriodo: MarcaPeriodo = MarcaPeriodo.NENHUMA,
    /** O dia está no período destacado (o do cabeçalho): só ele recebe a linha de topo; a fronteira vale para todos. */
    periodoDestacadoNoDia: Boolean = marcaPeriodo != MarcaPeriodo.NENHUMA,
    periodoEhCiclo: Boolean = false,
    rotuloAcao: String = stringResource(R.string.comp_abrir_dia),
    /** Banco de horas habilitado no emprego; só vale no Histórico (3ª linha da célula). */
    bancoHabilitado: Boolean = false,
    /** Saldo acumulado do banco ao fim do dia, em minutos; `null` = indisponível. */
    bancoAcumuladoMinutos: Int? = null,
    onClick: () -> Unit
) {
    val cores = MaterialTheme.colorScheme
    val isToday = date == LocalDate.now()
    val esmaecido = isCurrentMonth && !highlightOnlySpecials && isMuted
    val mostrarConteudo = isCurrentMonth && infoDia != null && (!highlightOnlySpecials || isSpecial)
    val especial = infoDia != null && (infoDia.temFeriado || infoDia.ausenciaPrincipal != null)
    val fimDeSemana = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    val hoje = isToday && isCurrentMonth && !esmaecido && !highlightOnlySpecials
    val pendente = mostrarConteudo && !highlightOnlySpecials && infoDia?.temMarcaDePendencia() == true

    val historico = mostrarConteudo && !highlightOnlySpecials && infoDia != null
    val categoria = if (historico) categoriaDoDia(infoDia) else null
    // Fundo tingido da categoria só quando a célula não está esmaecida pelo filtro.
    val categoriaSobreFundo = categoria?.takeIf { !esmaecido }
    val sobreFundoDaCategoria = categoriaSobreFundo != null
    // A escala real do sistema é lida aqui, antes do limite de 1.15 aplicado dentro da célula.
    val fontScaleReal = LocalDensity.current.fontScale
    val linhaBanco = if (historico) {
        linhaBancoDoDia(infoDia, bancoHabilitado, bancoAcumuladoMinutos, fontScaleReal)
    } else LinhaBanco.Oculta

    // Degraus tonais (sem sombra e sem cor de marca): o dia é uma superfície mais clara que o fundo;
    // fim de semana fica rebaixado; feriado/ausência ganham o degrau mais alto.
    val fundo = when {
        !isCurrentMonth -> Color.Transparent
        esmaecido -> cores.surfaceContainerLow
        mostrarConteudo && especial && highlightOnlySpecials ->
            corDoEspecial(infoDia!!).copy(alpha = ALFA_REALCE_ESPECIAL).compositeOver(cores.surfaceContainerHigh)
        categoriaSobreFundo != null -> fundoTingidoDaCategoria(categoriaSobreFundo)
        mostrarConteudo && especial -> cores.surfaceContainerHighest
        fimDeSemana -> cores.surfaceContainerLow
        else -> cores.surfaceContainerHigh
    }
    val borda = when {
        hoje -> cores.primary
        // C-21: dia especial sem contorno; só o fundo tingido o distingue (hoje, acima, mantém a borda).
        categoriaSobreFundo != null -> Color.Transparent
        isCurrentMonth -> cores.outlineVariant
        else -> Color.Transparent
    }
    // Só hoje tem borda de 2dp; dia de categoria (sem esmaecer) não tem borda; as demais, 1dp.
    val espessuraBorda = espessuraBordaDaCelula(hoje, sobreFundoDaCategoria)
    val forma = MaterialTheme.shapes.extraSmall
    val descricao = if (isCurrentMonth) descreverDia(
        LocalContext.current.resources, date, infoDia, hoje, pendente, mostrarConteudo, marcaPeriodo,
        periodoEhCiclo = periodoEhCiclo,
        periodoDestacadoNoDia = periodoDestacadoNoDia,
        bancoAcumuladoMinutos = bancoAcumuladoMinutos,
        bancoHabilitado = bancoHabilitado && !highlightOnlySpecials,
        descreverTipoFeriado = !highlightOnlySpecials
    ) else ""

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isCurrentMonth) {
                    Modifier
                        .clickable(onClick = onClick, role = Role.Button, onClickLabel = rotuloAcao)
                        .clearAndSetSemantics {
                            contentDescription = descricao
                            role = Role.Button
                            onClick(label = rotuloAcao) { onClick(); true }
                        }
                } else {
                    Modifier.clearAndSetSemantics { }
                }
            )
            // O colchete/faixa azul do período foi retirado do visual (padrão neutro do Histórico); o período
            // continua descrito ao leitor de tela (descreverDia) e no cartão de resumo do cabeçalho.
            .padding(2.dp)
    ) {
        // Grade densa: limita a escala de fonte para o conteúdo nunca vazar da célula.
        val densidade = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(
                densidade.density,
                densidade.fontScale.coerceAtMost(ESCALA_FONTE_MAXIMA_CELULA)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(forma)
                    .background(fundo)
                    .border(espessuraBorda, borda, forma)
                    .padding(horizontal = 3.dp, vertical = if (categoria != null) 2.dp else 3.dp)
                    .alpha(if (!isCurrentMonth) 0.3f else if (esmaecido) 0.38f else 1f),
                verticalArrangement = Arrangement.spacedBy(if (categoria != null) 0.dp else 1.dp)
            ) {
                // Faixa do topo: número do dia e, à direita, a marca de pendência.
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (hoje) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            categoriaSobreFundo != null -> corNumeroDoDiaNaCategoria(categoriaSobreFundo, hoje)
                            hoje -> cores.primary
                            isCurrentMonth -> cores.onSurface
                            else -> cores.onSurfaceVariant
                        },
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    if (categoria == CategoriaDia.FERIADO && infoDia?.pontos?.isNotEmpty() == true) {
                        IconeFeriadoCelula(Modifier.padding(end = 2.dp), sobreFundoDaCategoria)
                    }
                    if (pendente) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (categoriaSobreFundo != null) corTextoDaCategoria(categoriaSobreFundo) else corDePendencia())
                        )
                    }
                }

                if (mostrarConteudo && infoDia != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (highlightOnlySpecials) {
                            ConteudoDoDia(infoDia, true)
                        } else {
                            ConteudoDoDiaHistorico(date, infoDia, categoria, linhaBanco, sobreFundoDaCategoria)
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ConteudoDoDia(infoDia: InfoDiaHistorico, highlightOnlySpecials: Boolean) {
    val cores = MaterialTheme.colorScheme
    when {
        infoDia.pontos.isNotEmpty() && !highlightOnlySpecials -> {
            Text(
                text = infoDia.horasTrabalhadasFormatadas,
                style = MaterialTheme.typography.labelMedium.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = cores.onSurface,
                maxLines = 1,
                softWrap = false
            )
            if (infoDia.saldoDiaMinutos != 0) {
                Text(
                    text = infoDia.saldoDiaFormatado,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = saldoColor(infoDia.saldoDiaMinutos),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Em Ausências a cor do tipo já está no fundo: o rótulo fica em onSurface para ter contraste.
        infoDia.ausenciaPrincipal != null -> RotuloDoDia(
            texto = rotuloCurtoAusencia(LocalContext.current.resources, infoDia.ausenciaPrincipal!!),
            cor = if (highlightOnlySpecials) cores.onSurface else corDaAusencia(infoDia.ausenciaPrincipal!!)
        )

        // Em Ausências o nome do feriado importa (é a tela de gerenciá-los); no Histórico basta "Feriado".
        infoDia.temFeriado -> RotuloDoDia(
            texto = if (highlightOnlySpecials) infoDia.feriado?.nome ?: stringResource(R.string.comp_feriado) else stringResource(R.string.comp_feriado),
            cor = if (highlightOnlySpecials) cores.onSurface else cores.onSurfaceVariant
        )

        infoDia.isDescanso && !highlightOnlySpecials -> RotuloDoDia(texto = stringResource(R.string.comp_folga), cor = cores.onSurfaceVariant)
    }
}

@Composable
internal fun RotuloDoDia(texto: String, cor: Color) {
    // Sem espaçamento extra entre letras; em célula estreita o rótulo desce um degrau para a palavra
    // ("Feriado") não quebrar no meio.
    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val base = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp)
        val estilo = when {
            maxWidth < LARGURA_ROTULO_APERTADA -> base.copy(fontSize = base.fontSize * 0.8f)
            maxWidth < LARGURA_ROTULO_CONFORTAVEL -> base.copy(fontSize = base.fontSize * 0.85f)
            else -> base
        }
        Text(
            text = texto,
            style = estilo,
            textAlign = TextAlign.Center,
            color = cor,
            // Palavra única nunca quebra no meio: se não couber, termina em reticências.
            softWrap = ' ' in texto,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Espessura da linha de topo da faixa do período (contínua entre as células do período). */
private val ESPESSURA_TOPO_PERIODO = 3.dp

/** Espessura da linha lateral que marca o primeiro e o último dia do período (C-22: reforçada de 4 para 6 dp). */
private val ESPESSURA_LATERAL_PERIODO = 6.dp

/** Espessura da linha de base que fecha o colchete no primeiro e no último dia do período (C-22). */
private val ESPESSURA_BASE_PERIODO = 3.dp

/**
 * Desenha a faixa do período no fundo do slot: linha de topo na largura inteira para qualquer dia do
 * período; no primeiro e no último dia, linha lateral reforçada (esquerda/direita) e linha de base
 * (C-22: o colchete marca o início e o fim do mês de RH ou do ciclo do banco).
 */
internal fun Modifier.faixaPeriodo(marca: MarcaPeriodo, cor: Color, destacado: Boolean = true): Modifier =
    if (marca == MarcaPeriodo.NENHUMA) this else drawBehind {
        val geometria = geometriaDaFaixa(marca, destacado)
        val topo = ESPESSURA_TOPO_PERIODO.toPx()
        val lateral = ESPESSURA_LATERAL_PERIODO.toPx()
        val base = ESPESSURA_BASE_PERIODO.toPx()
        if (geometria.topo) drawRect(cor, size = Size(size.width, topo))
        if (geometria.esquerda) drawRect(cor, size = Size(lateral, size.height))
        if (geometria.direita) {
            drawRect(cor, topLeft = Offset(size.width - lateral, 0f), size = Size(lateral, size.height))
        }
        if (geometria.base) {
            drawRect(cor, topLeft = Offset(0f, size.height - base), size = Size(size.width, base))
        }
    }

/** Largura útil a partir da qual o rótulo da célula usa o labelSmall inteiro. */
private val LARGURA_ROTULO_CONFORTAVEL = 40.dp

/** Abaixo desta largura útil o rótulo desce mais um degrau ("Atestado" inteiro na grade de Ausências). */
private val LARGURA_ROTULO_APERTADA = 38.dp

/**
 * Cor das marcas de pendência e aviso do Histórico. O `warningColor()` do tema claro padrão resolve
 * para um cinza (tertiary), sem sinal de aviso; o `warningAccent` tem contraste nos dois temas.
 */
@Composable
internal fun corDePendencia(): Color = MaterialTheme.appColors.warningAccent


/** Maior palavra (em caracteres) que cabe numa célula de ~44dp sem quebrar no meio ("Atestado"). */
internal const val MAX_CHARS_PALAVRA_ROTULO = 8

/** Rótulo curto da ausência para caber na célula; o texto completo fica no painel e no leitor de tela. */
internal fun rotuloCurtoAusencia(res: Resources, ausencia: Ausencia): String = when (ausencia.tipo) {
    TipoAusencia.Ferias -> res.getString(R.string.comp_ferias)
    TipoAusencia.Feriado.Oficial,
    TipoAusencia.Feriado.DiaPonte,
    TipoAusencia.Feriado.Facultativo -> res.getString(R.string.comp_feriado)
    TipoAusencia.Atestado -> res.getString(R.string.comp_atestado)
    TipoAusencia.Falta.Justificada -> res.getString(R.string.comp_falta_just)
    TipoAusencia.Falta.Injustificada -> res.getString(R.string.comp_falta)
    TipoAusencia.DayOff -> if (ausencia.tipoFolga == TipoFolga.DAY_OFF) res.getString(R.string.comp_day_off) else res.getString(R.string.comp_folga)
    TipoAusencia.Declaracao -> res.getString(R.string.comp_declar)
    TipoAusencia.Abono -> res.getString(R.string.comp_abono)
    TipoAusencia.CompensacaoBanco -> res.getString(R.string.comp_comp)
    TipoAusencia.Treinamento -> res.getString(R.string.comp_treino)
    TipoAusencia.Folga -> res.getString(R.string.comp_folga)
}

/** Cor do rótulo da ausência: falta injustificada em erro, as que pedem atenção em aviso; o resto neutro. */
@Composable
internal fun corDaAusencia(ausencia: Ausencia): Color = when (ausencia.tipo) {
    TipoAusencia.Falta.Injustificada -> MaterialTheme.colorScheme.error
    TipoAusencia.Falta.Justificada,
    TipoAusencia.Atestado -> corDePendencia()
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Opacidade do realce por tipo na tela de Ausências (sobre a superfície do dia). */
internal const val ALFA_REALCE_ESPECIAL = 0.28f

/** Cor do tipo do dia especial na tela de Ausências; todas vêm dos tokens do tema (claro/escuro). */
@Composable
internal fun corDoEspecial(infoDia: InfoDiaHistorico): Color {
    val ausencia = infoDia.ausenciaPrincipal
    return when {
        ausencia != null -> corDoTipoDeAusencia(ausencia.tipo)
        infoDia.temFeriado -> MaterialTheme.appColors.purple
        else -> MaterialTheme.colorScheme.outline
    }
}

@Composable
internal fun corDoTipoDeAusencia(tipo: TipoAusencia): Color = when (tipo) {
    TipoAusencia.Ferias -> MaterialTheme.appColors.info
    TipoAusencia.Feriado.Oficial,
    TipoAusencia.Feriado.DiaPonte,
    TipoAusencia.Feriado.Facultativo -> MaterialTheme.appColors.purple
    TipoAusencia.Atestado,
    TipoAusencia.Falta.Justificada,
    TipoAusencia.DayOff -> MaterialTheme.appColors.warning
    TipoAusencia.Falta.Injustificada -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.outline
}

private val FORMATO_DIA_FALADO = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))

/** Frase lida pelo leitor de tela para a célula (ex.: "segunda-feira, 5 de outubro, 3h55 trabalhadas…"). */
internal fun descreverDia(
    res: Resources,
    date: LocalDate,
    infoDia: InfoDiaHistorico?,
    hoje: Boolean,
    pendente: Boolean,
    mostrarConteudo: Boolean,
    marcaPeriodo: MarcaPeriodo = MarcaPeriodo.NENHUMA,
    bancoAcumuladoMinutos: Int? = null,
    bancoHabilitado: Boolean = false,
    descreverTipoFeriado: Boolean = false,
    periodoEhCiclo: Boolean = false,
    periodoDestacadoNoDia: Boolean = marcaPeriodo != MarcaPeriodo.NENHUMA
): String = buildList {
    add(date.format(FORMATO_DIA_FALADO))
    if (hoje) add(res.getString(R.string.comp_hoje_falado))
    if (mostrarConteudo && infoDia != null) {
        if (infoDia.pontos.isNotEmpty()) {
            add(res.getString(R.string.comp_trabalhadas, infoDia.horasTrabalhadasFormatadas))
            if (infoDia.saldoDiaMinutos != 0) add(res.getString(R.string.comp_saldo_2, infoDia.saldoDiaFormatado))
            if (bancoHabilitado) {
                add(
                    bancoAcumuladoMinutos?.let { res.getString(R.string.comp_banco_acumulado, formatarBancoMinutos(it)) }
                        ?: res.getString(R.string.comp_banco_indisponivel)
                )
            }
        }
        infoDia.feriado?.let {
            add(if (descreverTipoFeriado) res.getString(R.string.comp_feriado_2, it.nome, res.getString(it.tipo.rotuloRes())) else res.getString(R.string.comp_feriado_3, it.nome))
        }
        // Férias: "dia 3 de 20 de férias" já diz o tipo (não repete "Férias"); mesma busca da célula (principal + lista).
        val falaFerias = if (descreverTipoFeriado) {
            ausenciaDaCategoria(infoDia, CategoriaDia.FERIAS)?.let { falaDiasDeFerias(res, date, it.dataInicio, it.dataFim) }
        } else null
        infoDia.ausenciaPrincipal?.let {
            if (!(falaFerias != null && it.tipo is TipoAusencia.Ferias)) add(res.getString(it.tipo.rotuloRes()))
        }
        falaFerias?.let(::add)
    }
    if (marcaPeriodo != MarcaPeriodo.NENHUMA) {
        if (periodoDestacadoNoDia) add(res.getString(R.string.comp_dentro_do_periodo_do_resumo))
        // C-22: a fronteira diz de qual período é ("início do mês de RH", "fim do ciclo do banco").
        frasesDasFronteiras(res, marcaPeriodo, periodoEhCiclo).forEach(::add)
    }
    if (pendente) add(res.getString(R.string.comp_com_pendencia))
}.joinToString(", ")
