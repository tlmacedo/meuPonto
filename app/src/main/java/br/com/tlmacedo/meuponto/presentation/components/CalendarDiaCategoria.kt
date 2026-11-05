// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDiaCategoria.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.LinhaBanco
import java.time.LocalDate
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular

/** Tamanho da linha do banco na célula (menor que o labelSmall para caber "(-12h05)"). */
private val TAMANHO_BANCO_CELULA = 8.sp

/** Opacidade do fundo tingido da célula de categoria no Histórico (própria, bem suave; Ausências usa ALFA_REALCE_ESPECIAL). */
internal const val ALFA_TINT_CATEGORIA_HISTORICO = 0.2f

/** Espessura da borda (cor cheia da categoria) da célula de categoria. */
internal val ESPESSURA_BORDA_CATEGORIA = 2.dp

/** Cor da categoria do dia: feriado roxo, férias turquesa, falta âmbar (nunca verde/vermelho). */
@Composable
internal fun corDaCategoria(categoria: CategoriaDia): Color = when (categoria) {
    CategoriaDia.FERIADO -> MaterialTheme.appColors.purple
    CategoriaDia.FERIAS -> MaterialTheme.appColors.teal
    CategoriaDia.FALTA -> MaterialTheme.appColors.warning
}

/** Fundo tingido da célula de categoria no Histórico (o mesmo que CalendarDay desenha). */
@Composable
internal fun fundoTingidoDaCategoria(categoria: CategoriaDia): Color =
    corDaCategoria(categoria).copy(alpha = ALFA_TINT_CATEGORIA_HISTORICO).compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)

/** Cor do TEXTO da categoria: a da categoria levada até [CONTRASTE_ALVO_ROTULO] (7:1) sobre o fundo tingido. */
@Composable
internal fun corTextoDaCategoria(categoria: CategoriaDia): Color =
    corTextoLegivel(
        corDaCategoria(categoria), fundoTingidoDaCategoria(categoria), MaterialTheme.colorScheme.onSurface, CONTRASTE_ALVO_ROTULO
    )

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
internal fun LinhaBancoDaCelula(linha: LinhaBanco) {
    val (texto, cor) = when (linha) {
        LinhaBanco.Oculta -> return
        LinhaBanco.Indisponivel -> "—" to MaterialTheme.colorScheme.onSurfaceVariant
        is LinhaBanco.Valor -> textoBancoDaCelula(linha.minutos) to saldoColor(linha.minutos)
    }
    // Piso de escala 1.0 só nesta linha: com fonte reduzida pelo usuário, 8sp x 0,8 ficaria ilegível.
    val densidade = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidade.density, densidade.fontScale.coerceAtLeast(1f))) {
        Text(
            text = texto,
            // Sem espaçamento entre letras e em tamanho menor: o pior caso "(-12h05)" precisa caber nos ~38dp
            // úteis da célula a 360dp com a escala interna já limitada (a visibilidade é decidida só pela fonte).
            style = MaterialTheme.typography.labelSmall.tabular().copy(letterSpacing = 0.sp, fontSize = TAMANHO_BANCO_CELULA),
            color = cor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Ícone de bandeira do feriado, na cor da categoria. */
@Composable
internal fun IconeFeriadoCelula(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Default.Flag,
        contentDescription = null,
        tint = corDaCategoria(CategoriaDia.FERIADO),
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
    linhaBanco: LinhaBanco
) {
    val cores = MaterialTheme.colorScheme
    when {
        infoDia.pontos.isNotEmpty() -> {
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
            LinhaBancoDaCelula(linhaBanco)
            if (categoria != null) TipoEDescricaoDaCategoria(data, infoDia, categoria)
        }

        categoria != null -> {
            if (categoria == CategoriaDia.FERIADO) IconeFeriadoCelula()
            TipoEDescricaoDaCategoria(data, infoDia, categoria)
        }

        infoDia.ausenciaPrincipal != null -> RotuloDoDia(
            texto = rotuloCurtoAusencia(infoDia.ausenciaPrincipal!!),
            cor = corDaAusencia(infoDia.ausenciaPrincipal!!)
        )

        infoDia.isDescanso -> RotuloDoDia(texto = "Folga", cor = cores.onSurfaceVariant)
    }
}
