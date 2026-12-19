package br.com.tlmacedo.meuponto.presentation.components.campos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** Largura da coluna `Wxx`: cresce com a fonte grande para a etiqueta não cortar. */
@Composable
private fun larguraColunaSemana(): Dp = if (LocalDensity.current.fontScale > 1.3f) 44.dp else 32.dp

/**
 * Estilo do `Wxx` (legenda, 80% do labelSmall): o tamanho para de crescer em 1,3× da fonte do sistema. É uma etiqueta auxiliar, menor que os dias
 * por decisão do dono, e assim cabe na coluna mesmo com fonte 2.0×.
 */
@Composable
private fun estiloRotuloSemana(): TextStyle {
    val padrao = MaterialTheme.typography.labelSmall
    // Legenda: 80% do labelSmall (decisão do dono, 2026-12-19), bem menor que os números dos dias.
    val base = padrao.copy(fontSize = padrao.fontSize * TAMANHO_LEGENDA_SEMANA)
    val escala = LocalDensity.current.fontScale
    if (escala <= LIMITE_ESCALA_SEMANA) return base
    val fator = LIMITE_ESCALA_SEMANA / escala
    // Espaçamento sem unidade definida não aceita multiplicação: só reduz quando estiver em sp.
    val espacamento = if (base.letterSpacing.isSp) base.letterSpacing * fator else base.letterSpacing
    return base.copy(fontSize = base.fontSize * fator, letterSpacing = espacamento)
}

private const val LIMITE_ESCALA_SEMANA = 1.3f
private const val TAMANHO_LEGENDA_SEMANA = 0.8f

/** Cabeçalho com a inicial de cada dia da semana, na ordem do idioma, com a coluna `Wxx` vazia à esquerda. */
@Composable
internal fun CabecalhoDiasDaSemana(locale: Locale) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.width(larguraColunaSemana()))
        FormatoCampos.diasDaSemana(locale).forEach { dia ->
            Text(
                text = FormatoCampos.inicialDoDia(dia, locale),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(bottom = 4.dp),
            )
        }
    }
}

/**
 * Grade do mês: uma linha por semana, com `Wxx` à esquerda (menor e mais apagado que os dias).
 * No modo período, a faixa entre início e fim usa `primaryContainer`; início e fim usam `primary`.
 */
@Composable
internal fun GradeDoMes(
    mes: YearMonth,
    selecao: SelecaoPeriodo,
    modoPeriodo: Boolean,
    hoje: LocalDate,
    minimo: LocalDate?,
    maximo: LocalDate?,
    feriados: Set<LocalDate>,
    locale: Locale,
    onDia: (LocalDate) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        gradeDoMes(mes, locale).forEach { semana ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = semana.rotulo,
                    style = estiloRotuloSemana(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    // Uma linha só: com fonte 2.0× o "W10" quebrava em "W1" e "0" (visto no aparelho).
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(larguraColunaSemana()),
                )
                semana.dias.forEach { dia ->
                    val habilitado = (minimo == null || !dia.data.isBefore(minimo)) &&
                        (maximo == null || !dia.data.isAfter(maximo))
                    CelulaDoDia(
                        dia = dia,
                        selecao = selecao,
                        modoPeriodo = modoPeriodo,
                        ehHoje = dia.data == hoje,
                        feriado = dia.data in feriados,
                        habilitado = habilitado,
                        onClick = { onDia(dia.data) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CelulaDoDia(
    dia: DiaGrade,
    selecao: SelecaoPeriodo,
    modoPeriodo: Boolean,
    ehHoje: Boolean,
    feriado: Boolean,
    habilitado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val data = dia.data
    val extremo = data == selecao.inicio || (modoPeriodo && data == selecao.fim)
    val naFaixa = modoPeriodo && selecao.contem(data)
    val corFaixa = MaterialTheme.colorScheme.primaryContainer
    val corTexto = when {
        extremo -> MaterialTheme.colorScheme.onPrimary
        naFaixa -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    // A faixa ocupa a célula inteira; no início e no fim só a metade voltada para o outro extremo.
    val faixaEsquerda = naFaixa && data != selecao.inicio
    val faixaDireita = naFaixa && data != selecao.fim

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 40.dp)
            .alpha(if (habilitado) 1f else 0.3f)
            .drawBehind {
                if (faixaEsquerda) drawRect(corFaixa, Offset.Zero, Size(size.width / 2f, size.height))
                if (faixaDireita) drawRect(corFaixa, Offset(size.width / 2f, 0f), Size(size.width / 2f, size.height))
            }
            .padding(vertical = 2.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = 36.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .then(if (extremo) Modifier.background(MaterialTheme.colorScheme.primary) else Modifier)
                .then(
                    if (ehHoje && !extremo) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    else Modifier
                )
                .clickable(enabled = habilitado, role = Role.Button, onClick = onClick),
        ) {
            Text(
                text = data.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (extremo) FontWeight.Bold else FontWeight.Normal,
                color = if (dia.doMes || extremo) corTexto else corTexto.copy(alpha = 0.45f),
                textDecoration = if (feriado) TextDecoration.Underline else null,
                textAlign = TextAlign.Center,
            )
        }
    }
}
