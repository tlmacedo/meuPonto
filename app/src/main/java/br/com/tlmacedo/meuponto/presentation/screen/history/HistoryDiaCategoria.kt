// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryDiaCategoria.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.R
import androidx.compose.material3.Text
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.presentation.components.ausenciaDaCategoria
import br.com.tlmacedo.meuponto.presentation.components.rotuloDoTipoDaCategoria
import android.content.res.Resources

/**
 * Texto da categoria no cartão da Lista, com mais espaço que a célula do calendário: "Feriado · Tiradentes (Nac.)"
 * (nome completo e sigla do tipo), "Férias · 3/20 dias", "Falta" ou "Falta justificada". Feriado sem o objeto
 * [InfoDiaHistorico.feriado] (só a ausência do tipo feriado) fica apenas "Feriado".
 */
internal fun textoDaCategoriaNaLista(res: Resources, info: InfoDiaHistorico, categoria: CategoriaDia): String {
    val rotulo = rotuloDoTipoDaCategoria(res, categoria)
    return when (categoria) {
        CategoriaDia.FERIADO -> info.feriado?.takeIf { it.nome.isNotBlank() }
            ?.let { "$rotulo · ${it.nome.trim()} (${siglaDoFeriado(res, it.tipo)})" } ?: rotulo
        CategoriaDia.FERIAS -> ausenciaDaCategoria(info, categoria)
            ?.let { descricaoDiasDeFerias(res, info.resumoDia.data, it.dataInicio, it.dataFim) }
            ?.let { "$rotulo · $it" } ?: rotulo
        CategoriaDia.FALTA ->
            if (ausenciaDaCategoria(info, categoria)?.tipo == TipoAusencia.Falta.Justificada) res.getString(R.string.historico_falta_justificada_sufixo, rotulo) else rotulo
    }
}

/**
 * Frase do leitor de tela para o cartão da Lista: categoria, nome do feriado, "dia X de Y de férias" e
 * "dentro do período do resumo". Vazia quando o dia não tem categoria nem período. Em férias a frase
 * "dia 3 de 20 de férias" já traz a palavra, então "Férias" não é repetido.
 */
internal fun descreverDiaDaLista(res: Resources, info: InfoDiaHistorico, categoria: CategoriaDia?, marcaPeriodo: MarcaPeriodo): String {
    val partes = buildList {
        when (categoria) {
            CategoriaDia.FERIADO -> {
                add(rotuloDoTipoDaCategoria(res, categoria))
                info.feriado?.nome?.takeIf { it.isNotBlank() }?.let { add(it.trim()) }
            }
            CategoriaDia.FERIAS -> add(
                ausenciaDaCategoria(info, categoria)
                    ?.let { falaDiasDeFerias(res, info.resumoDia.data, it.dataInicio, it.dataFim) }
                    ?: rotuloDoTipoDaCategoria(res, categoria)
            )
            CategoriaDia.FALTA -> add(textoDaCategoriaNaLista(res, info, categoria))
            null -> Unit
        }
        if (marcaPeriodo != MarcaPeriodo.NENHUMA) add(res.getString(R.string.historico_dentro_do_periodo))
    }
    return partes.joinToString(", ")
}

/**
 * `true` quando a descrição curta do dia só repetiria o que a linha da categoria já diz (nome do feriado,
 * tipo da ausência); declaração abonada e pendência continuam aparecendo.
 */
internal fun descricaoCurtaRepetePorCategoria(info: InfoDiaHistorico, categoria: CategoriaDia?): Boolean =
    categoria != null && (info.temFeriado || (info.ausenciaPrincipal != null && !info.temDeclaracaoAbonada))
