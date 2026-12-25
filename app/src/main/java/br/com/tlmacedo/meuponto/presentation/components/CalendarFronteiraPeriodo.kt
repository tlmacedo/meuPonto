// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarFronteiraPeriodo.kt
package br.com.tlmacedo.meuponto.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import br.com.tlmacedo.meuponto.presentation.screen.history.MarcaPeriodo
import br.com.tlmacedo.meuponto.presentation.theme.appColors
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R

/**
 * Quais linhas da moldura do período (mês de RH ou ciclo do banco) uma célula desenha (C-22): linha de topo
 * em todo dia do período destacado; no primeiro dia a lateral esquerda e a base, no último a lateral direita e a base
 * (período de um dia: as duas laterais), formando um colchete que marca o início e o fim.
 */
internal data class GeometriaFaixa(val topo: Boolean, val esquerda: Boolean, val direita: Boolean, val base: Boolean)

internal fun geometriaDaFaixa(marca: MarcaPeriodo, destacado: Boolean = true): GeometriaFaixa {
    val primeiro = marca == MarcaPeriodo.PRIMEIRO || marca == MarcaPeriodo.PRIMEIRO_E_ULTIMO
    val ultimo = marca == MarcaPeriodo.ULTIMO || marca == MarcaPeriodo.PRIMEIRO_E_ULTIMO
    return GeometriaFaixa(
        // A linha de topo só vale para o período destacado (o do cabeçalho); o colchete de início e fim vale para todos.
        topo = destacado && marca != MarcaPeriodo.NENHUMA,
        esquerda = primeiro,
        direita = ultimo,
        base = primeiro || ultimo
    )
}

/** Frases das fronteiras para o leitor de tela: "início do mês de RH", "fim do ciclo do banco" etc. */
internal fun frasesDasFronteiras(res: Resources, marca: MarcaPeriodo, periodoEhCiclo: Boolean): List<String> {
    val geometria = geometriaDaFaixa(marca, destacado = false)
    val nome = if (periodoEhCiclo) res.getString(R.string.comp_ciclo_do_banco_2) else res.getString(R.string.comp_mes_de_rh)
    return buildList {
        if (geometria.esquerda) add(res.getString(R.string.comp_inicio_do, nome))
        if (geometria.direita) add(res.getString(R.string.comp_fim_do, nome))
    }
}

/** Nome do período destacado, usado na legenda: "Mês de RH" ou "Ciclo do banco". */
internal fun nomeDoPeriodo(res: Resources, periodoEhCiclo: Boolean): String =
    if (periodoEhCiclo) res.getString(R.string.comp_ciclo_do_banco_3) else res.getString(R.string.comp_mes_de_rh_2)

/**
 * Cor da moldura do período: mês de RH = `info` (azul, distinto do `primary` do contorno de hoje); ciclo do
 * banco = `rose`. Nenhuma repete as cores de categoria (feriado roxo, férias turquesa, falta âmbar).
 */
@Composable
internal fun corDoPeriodo(periodoEhCiclo: Boolean = false): Color =
    if (periodoEhCiclo) MaterialTheme.appColors.rose else MaterialTheme.appColors.info
