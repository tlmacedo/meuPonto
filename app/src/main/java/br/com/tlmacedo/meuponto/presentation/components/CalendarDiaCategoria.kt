// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDiaCategoria.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.screen.history.CategoriaDia
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.LinhaBanco
import br.com.tlmacedo.meuponto.presentation.screen.history.siglaDoFeriado
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import br.com.tlmacedo.meuponto.presentation.theme.saldoColor
import br.com.tlmacedo.meuponto.presentation.theme.tabular

/** Tamanho da linha do banco na célula (menor que o labelSmall para caber "(-12h05)"). */
private val TAMANHO_BANCO_CELULA = 8.sp

/** Opacidade do fundo tingido da célula de categoria no Histórico (própria; Ausências usa ALFA_REALCE_ESPECIAL). */
internal const val ALFA_TINT_CATEGORIA_HISTORICO = 0.45f

/** Espessura da borda (cor cheia da categoria) da célula de categoria. */
internal val ESPESSURA_BORDA_CATEGORIA = 2.dp

/** Tamanho mínimo (piso) do rótulo do tipo na célula: "Feriado", "Férias", "Falta". */
internal val TAMANHO_ROTULO_TIPO = 10.sp

/**
 * Largura útil mínima para tentar mostrar o nome do feriado abaixo da sigla. A célula do telefone a 360dp
 * tem ~38dp úteis, então o nome nunca aparece no telefone (fica bandeira + sigla); em telas largas só
 * aparece se o nome inteiro couber ("Nossa Senhora Aparecida" não cabe nem no tablet).
 */
private val LARGURA_MINIMA_NOME_FERIADO = 56.dp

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

/** Cor do TEXTO da categoria: a da categoria ajustada para contraste >= 4,5:1 sobre o fundo tingido. */
@Composable
internal fun corTextoDaCategoria(categoria: CategoriaDia): Color =
    corTextoLegivel(corDaCategoria(categoria), fundoTingidoDaCategoria(categoria), MaterialTheme.colorScheme.onSurface)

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

/** Texto do tipo da categoria na célula. */
internal fun rotuloDoTipoDaCategoria(categoria: CategoriaDia): String = when (categoria) {
    CategoriaDia.FERIADO -> "Feriado"
    CategoriaDia.FERIAS -> "Férias"
    CategoriaDia.FALTA -> "Falta"
}

/**
 * Rótulo do tipo ("Feriado", "Férias", "Falta") na linha de baixo da célula: 10sp, SemiBold, cor com contraste
 * >= 4,5:1. Escala de fonte travada em 1.0 (a célula é densa: 10sp a 1.15x já não cabe nos ~38dp úteis);
 * nunca quebra no meio da palavra e, se não couber, termina em reticências.
 */
@Composable
internal fun RotuloTipoCategoria(categoria: CategoriaDia) {
    val densidade = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidade.density, 1f)) {
        Text(
            text = rotuloDoTipoDaCategoria(categoria),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, fontSize = TAMANHO_ROTULO_TIPO),
            fontWeight = FontWeight.SemiBold,
            color = corTextoDaCategoria(categoria),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Feriado sem pontos: bandeira, "Feriado" e a sigla do tipo ("Nac.") e, só se couber inteiro, o nome
 * curto abaixo (o nome some antes da sigla; nunca é cortado).
 */
@Composable
private fun RotuloFeriado(infoDia: InfoDiaHistorico, permiteNome: Boolean) {
    val cor = corTextoDaCategoria(CategoriaDia.FERIADO)
    val feriado = infoDia.feriado
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconeFeriadoCelula()
        RotuloTipoCategoria(CategoriaDia.FERIADO)
        RotuloDoDia(texto = siglaDoFeriado(feriado?.tipo), cor = cor)
        val nome = feriado?.nome
        if (permiteNome && nome != null) {
            BoxWithConstraints {
                if (maxWidth >= LARGURA_MINIMA_NOME_FERIADO) NomeSeCouber(nome, cor, maxWidth)
            }
        }
    }
}

/** Mostra o nome em uma linha; fica invisível até medir e sai da composição se estourar a largura. */
@Composable
private fun NomeSeCouber(nome: String, cor: Color, larguraDisponivel: Dp) {
    // null = medindo (invisível); true = cabe; false = não cabe (não é mostrado).
    var cabe by remember(nome, larguraDisponivel) { mutableStateOf<Boolean?>(null) }
    if (cabe == false) return
    Text(
        text = nome,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
        color = cor,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { cabe = !it.hasVisualOverflow },
        modifier = Modifier.alpha(if (cabe == null) 0f else 1f)
    )
}

/** Ausência da categoria (férias ou falta) para o rótulo curto da célula. */
private fun ausenciaDaCategoria(infoDia: InfoDiaHistorico, categoria: CategoriaDia) =
    (listOfNotNull(infoDia.ausenciaPrincipal) + infoDia.ausencias).firstOrNull {
        when (categoria) {
            CategoriaDia.FERIAS -> it.tipo is TipoAusencia.Ferias
            CategoriaDia.FALTA -> it.tipo is TipoAusencia.Falta
            CategoriaDia.FERIADO -> false
        }
    }

/**
 * Conteúdo da célula do Histórico (não usado em Ausências): dia com pontos mostra horas, saldo do dia
 * (se não for zero) e banco; sem pontos, o rótulo da categoria (sigla do feriado, Férias, Falta) na sua cor.
 */
@Composable
internal fun ConteudoDoDiaHistorico(
    infoDia: InfoDiaHistorico,
    categoria: CategoriaDia?,
    linhaBanco: LinhaBanco,
    permiteNomeFeriado: Boolean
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
            // Dia com pontos e categoria: o tipo é a linha de baixo, depois de horas/saldo/banco.
            if (categoria != null) RotuloTipoCategoria(categoria)
        }

        categoria == CategoriaDia.FERIADO -> RotuloFeriado(infoDia, permiteNomeFeriado)

        categoria != null -> {
            val ausencia = ausenciaDaCategoria(infoDia, categoria)
            RotuloTipoCategoria(categoria)
            // Complemento curto (ex.: "just." da falta justificada) abaixo do tipo.
            val complemento = ausencia?.let { rotuloCurtoAusencia(it) }
                ?.removePrefix(rotuloDoTipoDaCategoria(categoria))?.trim().orEmpty()
            if (complemento.isNotEmpty()) RotuloDoDia(texto = complemento, cor = corTextoDaCategoria(categoria))
        }

        infoDia.ausenciaPrincipal != null -> RotuloDoDia(
            texto = rotuloCurtoAusencia(infoDia.ausenciaPrincipal!!),
            cor = corDaAusencia(infoDia.ausenciaPrincipal!!)
        )

        infoDia.isDescanso -> RotuloDoDia(texto = "Folga", cor = cores.onSurfaceVariant)
    }
}
