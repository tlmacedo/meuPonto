// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDiaCategoria.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.LinhaBanco
import java.time.LocalDate
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular
import br.com.tlmacedo.meuponto.presentation.theme.icones.IconesApp
import br.com.tlmacedo.meuponto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext

/** Tamanho da linha do banco na célula (menor que o labelSmall para caber "(-12h05)"). */
private val TAMANHO_BANCO_CELULA = 8.sp

/** Opacidade da cor da categoria no fundo da célula do Histórico (translúcida sobre a superfície; Ausências usa ALFA_REALCE_ESPECIAL). */
internal const val ALFA_TINT_CATEGORIA_HISTORICO = 0.24f

/** Espessura da borda cheia do dia ATUAL ("hoje"). */
internal val ESPESSURA_BORDA_HOJE = 2.dp

/**
 * Espessura do contorno da célula (C-21): só HOJE tem borda cheia; o dia especial (categoria) fica apenas
 * com o fundo tingido, sem contorno (a borda de 2 dp na cor da categoria foi removida a pedido do dono);
 * os demais dias mantêm o contorno neutro de 1 dp. Hoje vence a categoria quando coincidem.
 */
internal fun espessuraBordaDaCelula(hoje: Boolean, sobreFundoDaCategoria: Boolean): Dp = when {
    hoje -> ESPESSURA_BORDA_HOJE
    sobreFundoDaCategoria -> 0.dp
    else -> 1.dp
}

/** Cor da categoria do dia: feriado e falta em tom de aviso (âmbar), férias turquesa (nunca verde/vermelho/roxo). */
@Composable
internal fun corDaCategoria(categoria: CategoriaDia): Color = when (categoria) {
    CategoriaDia.FERIADO -> MaterialTheme.appColors.warning
    CategoriaDia.FERIAS -> MaterialTheme.appColors.teal
    CategoriaDia.FALTA -> MaterialTheme.appColors.warning
}

/** Fundo da célula de categoria: a própria cor da categoria, translúcida, sobre a superfície da célula (nunca branco). */
@Composable
internal fun fundoTingidoDaCategoria(categoria: CategoriaDia): Color =
    corDaCategoria(categoria).copy(alpha = ALFA_TINT_CATEGORIA_HISTORICO).compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)

/**
 * Cor do TEXTO da categoria: a cor da categoria levada rumo ao onSurface do tema (escuro no claro, claro no escuro)
 * até 7:1 sobre o fundo composto. Com a célula esmaecida pelo filtro, o fundo é surfaceContainerLow e o alvo é 4,5:1.
 */
@Composable
internal fun corTextoDaCategoria(categoria: CategoriaDia, sobreFundoTingido: Boolean = true): Color =
    if (sobreFundoTingido) {
        corTextoLegivel(corDaCategoria(categoria), fundoTingidoDaCategoria(categoria), MaterialTheme.colorScheme.onSurface, CONTRASTE_ALVO_ROTULO)
    } else {
        corTextoLegivel(corDaCategoria(categoria), MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.onSurface)
    }

/** Cor de um texto de apoio (saldo, banco) sobre o fundo tingido: a original levada rumo ao onSurface até 4,5:1. */
@Composable
internal fun corSobreFundoDaCategoria(cor: Color, categoria: CategoriaDia?, sobreFundoTingido: Boolean): Color =
    if (sobreFundoTingido && categoria != null) {
        corTextoLegivel(cor, fundoTingidoDaCategoria(categoria), MaterialTheme.colorScheme.onSurface)
    } else cor

/** Texto do banco: parênteses até 99h59; acima disso sem parênteses (7 caracteres), para nunca cortar. */
internal fun textoBancoDaCelula(minutos: Int): String {
    val formatado = formatarBancoMinutos(minutos)
    return if (kotlin.math.abs(minutos) / 60 > 99) formatado else "($formatado)"
}

/** Valor do banco no formato do saldo do dia ("+3h50", "-0h45"), sem parênteses. */
internal fun formatarBancoMinutos(minutos: Int): String =
    (if (minutos >= 0) "+" else "-") + "${kotlin.math.abs(minutos) / 60}h" +
        (kotlin.math.abs(minutos) % 60).toString().padStart(2, '0')

/** Terceira linha da célula: banco acumulado entre parênteses, ou "—" neutro quando indisponível. */
@Composable
internal fun LinhaBancoDaCelula(linha: LinhaBanco, categoria: CategoriaDia? = null, sobreFundoDaCategoria: Boolean = false) {
    val (texto, cor) = when (linha) {
        LinhaBanco.Oculta -> return
        LinhaBanco.Indisponivel -> "—" to MaterialTheme.colorScheme.onSurfaceVariant
        is LinhaBanco.Valor -> textoBancoDaCelula(linha.minutos) to saldoColor(linha.minutos)
    }
    val corFinal = corSobreFundoDaCategoria(cor, categoria, sobreFundoDaCategoria)
    // Piso de escala 1.0 só nesta linha: com fonte reduzida pelo usuário, 8sp x 0,8 ficaria ilegível.
    val densidade = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidade.density, densidade.fontScale.coerceAtLeast(1f))) {
        Text(
            text = texto,
            // Sem espaçamento entre letras e em tamanho menor: o pior caso "(-12h05)" precisa caber nos ~38dp
            // úteis da célula a 360dp com a escala interna já limitada (a visibilidade é decidida só pela fonte).
            style = MaterialTheme.typography.labelSmall.tabular().copy(letterSpacing = 0.sp, fontSize = TAMANHO_BANCO_CELULA),
            color = corFinal,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Ícone de bandeira do feriado, na cor do texto da categoria (legível sobre o pastel). */
@Composable
internal fun IconeFeriadoCelula(modifier: Modifier = Modifier, sobreFundoDaCategoria: Boolean = true) {
    Icon(
        imageVector = IconesApp.Feriado,
        contentDescription = null,
        tint = corTextoDaCategoria(CategoriaDia.FERIADO, sobreFundoDaCategoria),
        modifier = modifier.size(10.dp)
    )
}

/**
 * Conteúdo da célula do Histórico (não usado em Ausências). Dia com pontos: horas, saldo do dia (se não for
 * zero) e banco; com categoria, o tipo e a descrição curta entram como linhas de baixo. Sem pontos: bandeira (feriado),
 * tipo ("Feriado"/"Férias"/"Falta") e descrição (nome do feriado, "3/20 dias", "just.").
 */
@Composable
internal fun ConteudoDoDiaHistorico(
    data: LocalDate,
    infoDia: InfoDiaHistorico,
    categoria: CategoriaDia?,
    linhaBanco: LinhaBanco,
    sobreFundoDaCategoria: Boolean = true
) {
    val cores = MaterialTheme.colorScheme
    when {
        infoDia.pontos.isNotEmpty() -> {
            Text(
                text = infoDia.horasTrabalhadasFormatadas,
                style = MaterialTheme.typography.labelMedium.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = if (sobreFundoDaCategoria && categoria != null) corTextoDaCategoria(categoria) else cores.onSurface,
                maxLines = 1,
                softWrap = false
            )
            if (infoDia.saldoDiaMinutos != 0) {
                Text(
                    text = infoDia.saldoDiaFormatado,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = corSobreFundoDaCategoria(saldoColor(infoDia.saldoDiaMinutos), categoria, sobreFundoDaCategoria),
                    maxLines = 1,
                    softWrap = false
                )
            }
            LinhaBancoDaCelula(linhaBanco, categoria, sobreFundoDaCategoria)
            // Com pontos a altura da célula só comporta o tipo (a descrição fica para as células sem pontos).
            if (categoria != null) TipoEDescricaoDaCategoria(data, infoDia, categoria, sobreFundoDaCategoria, comDescricao = false)
        }

        categoria != null -> {
            if (categoria == CategoriaDia.FERIADO) IconeFeriadoCelula(sobreFundoDaCategoria = sobreFundoDaCategoria)
            TipoEDescricaoDaCategoria(data, infoDia, categoria, sobreFundoDaCategoria)
        }

        infoDia.ausenciaPrincipal != null -> RotuloDoDia(
            texto = rotuloCurtoAusencia(LocalContext.current.resources, infoDia.ausenciaPrincipal!!),
            cor = corDaAusencia(infoDia.ausenciaPrincipal!!)
        )

        infoDia.isDescanso -> RotuloDoDia(texto = stringResource(R.string.comp_folga), cor = cores.onSurfaceVariant)
    }
}

/**
 * Cor do número do dia numa célula de categoria: o texto da categoria (7:1) ou, em "hoje", o primary do tema
 * se ele tiver >= 4,5:1 sobre o fundo composto (o contorno de hoje continua primary de qualquer forma).
 */
@Composable
internal fun corNumeroDoDiaNaCategoria(categoria: CategoriaDia, hoje: Boolean): Color {
    val texto = corTextoDaCategoria(categoria)
    val primary = MaterialTheme.colorScheme.primary
    return if (hoje && razaoContraste(primary, fundoTingidoDaCategoria(categoria)) >= CONTRASTE_MINIMO_TEXTO) primary else texto
}
