// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCategoria.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.ausenciaDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.corDoPeriodo
import br.com.tlmacedo.meuponto.presentation.components.corTextoDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.rotuloDoTipoDaCategoria

/** Tag da barra lateral do período no cartão da Lista (usada nos testes). */
internal const val TAG_BARRA_PERIODO_DIA = "barra_periodo_dia"

/** Largura da barra lateral que marca os dias dentro do período do resumo. */
private val LARGURA_BARRA_PERIODO = 4.dp

/**
 * Texto da categoria no cartão da Lista, com mais espaço que a célula do calendário: "Feriado · Tiradentes (Nac.)"
 * (nome completo e sigla do tipo), "Férias · 3/20 dias", "Falta" ou "Falta justificada". Feriado sem o objeto
 * [InfoDiaHistorico.feriado] (só a ausência do tipo feriado) fica apenas "Feriado".
 */
internal fun textoDaCategoriaNaLista(info: InfoDiaHistorico, categoria: CategoriaDia): String {
    val rotulo = rotuloDoTipoDaCategoria(categoria)
    return when (categoria) {
        CategoriaDia.FERIADO -> info.feriado?.takeIf { it.nome.isNotBlank() }
            ?.let { "$rotulo · ${it.nome.trim()} (${siglaDoFeriado(it.tipo)})" } ?: rotulo
        CategoriaDia.FERIAS -> ausenciaDaCategoria(info, categoria)
            ?.let { descricaoDiasDeFerias(info.resumoDia.data, it.dataInicio, it.dataFim) }
            ?.let { "$rotulo · $it" } ?: rotulo
        CategoriaDia.FALTA ->
            if (ausenciaDaCategoria(info, categoria)?.tipo == TipoAusencia.Falta.Justificada) "$rotulo justificada" else rotulo
    }
}

/**
 * Frase do leitor de tela para o cartão da Lista: categoria, nome do feriado, "dia X de Y de férias" e
 * "dentro do período do resumo". Vazia quando o dia não tem categoria nem período. Em férias a frase
 * "dia 3 de 20 de férias" já traz a palavra, então "Férias" não é repetido.
 */
internal fun descreverDiaDaLista(info: InfoDiaHistorico, categoria: CategoriaDia?, marcaPeriodo: MarcaPeriodo): String {
    val partes = buildList {
        when (categoria) {
            CategoriaDia.FERIADO -> {
                add(rotuloDoTipoDaCategoria(categoria))
                info.feriado?.nome?.takeIf { it.isNotBlank() }?.let { add(it.trim()) }
            }
            CategoriaDia.FERIAS -> add(
                ausenciaDaCategoria(info, categoria)
                    ?.let { falaDiasDeFerias(info.resumoDia.data, it.dataInicio, it.dataFim) }
                    ?: rotuloDoTipoDaCategoria(categoria)
            )
            CategoriaDia.FALTA -> add(textoDaCategoriaNaLista(info, categoria))
            null -> Unit
        }
        if (marcaPeriodo != MarcaPeriodo.NENHUMA) add("dentro do período do resumo")
    }
    return partes.joinToString(", ")
}

/**
 * `true` quando a descrição curta do dia só repetiria o que a linha da categoria já diz (nome do feriado,
 * tipo da ausência); declaração abonada e pendência continuam aparecendo.
 */
internal fun descricaoCurtaRepetePorCategoria(info: InfoDiaHistorico, categoria: CategoriaDia?): Boolean =
    categoria != null && (info.temFeriado || (info.ausenciaPrincipal != null && !info.temDeclaracaoAbonada))

/**
 * Linha da categoria no cartão: bandeira (feriado) e texto na cor de contraste da categoria. Sem limite de
 * linhas: na fonte grande o texto quebra, nunca é cortado.
 */
@Composable
internal fun LinhaCategoriaDoDia(info: InfoDiaHistorico, categoria: CategoriaDia, modifier: Modifier = Modifier) {
    val cor = corTextoDaCategoria(categoria)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (categoria == CategoriaDia.FERIADO) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = null,
                tint = cor,
                modifier = Modifier.padding(top = 2.dp).size(14.dp)
            )
        }
        Text(
            text = textoDaCategoriaNaLista(info, categoria),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = cor
        )
    }
}

/** Barra lateral de 4 dp, na cor do período do calendário, para os dias dentro do período do resumo. */
@Composable
internal fun BarraPeriodoDoDia(periodoEhCiclo: Boolean = false) {
    Box(
        Modifier
            .width(LARGURA_BARRA_PERIODO)
            .fillMaxHeight()
            .background(corDoPeriodo(periodoEhCiclo))
            .testTag(TAG_BARRA_PERIODO_DIA)
    )
}
