// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryResumoSeletor.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.compose.ui.res.stringResource
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** O seletor só existe para quem tem banco de horas habilitado; sem banco o resumo é sempre o do mês de RH. */
internal fun seletorResumoVisivel(bancoHorasHabilitado: Boolean): Boolean = bancoHorasHabilitado

/** O seletor do estado: desenhado só com banco habilitado. */
internal fun seletorResumoVisivel(estado: HistoryUiState): Boolean = seletorResumoVisivel(estado.bancoHorasHabilitado)

/** Textos do cartão do cabeçalho: título, intervalo (`dd/MM a dd/MM`; com ano no ciclo) e se o período é previsão. */
internal data class RotulosResumo(val nome: String, val intervalo: String, val previsao: Boolean)

/**
 * Rótulos do cartão para o modo efetivo. A previsão vale só quando o período ainda não começou: um
 * ciclo que começou no passado e termina no futuro é o ciclo em andamento, não previsão.
 */
internal fun HistoryUiState.rotulosDoResumo(res: Resources): RotulosResumo {
    val periodo = periodoResumoVisivel
    val nome = if (modoResumoEfetivo == ModoResumo.CICLO) res.getString(R.string.historico_ciclo_do_banco) else periodo.nomeDoMes()
    return RotulosResumo(nome = nome, intervalo = periodo.rotuloIntervalo(res), previsao = periodo.isFuturo)
}

/** Nome do período na frase da folha de filtros e no CSV: "mês de RH" ou "ciclo do banco". */
internal fun HistoryUiState.nomeDoPeriodoEmFrase(res: Resources): String = res.getString(
    if (modoResumoEfetivo == ModoResumo.CICLO) R.string.historico_ciclo_do_banco_na_frase
    else R.string.historico_mes_de_rh_na_frase
)

/** Linha sob o título da folha de detalhes: "Mês de RH · dd/MM a dd/MM" ou "Ciclo do banco · dd/MM/yy a dd/MM/yy". */
internal fun HistoryUiState.rotuloFolhaDetalhes(res: Resources): String {
    val tipo = res.getString(
        if (modoResumoEfetivo == ModoResumo.CICLO) R.string.historico_ciclo_do_banco else R.string.historico_mes_de_rh
    )
    return "$tipo · ${periodoResumoVisivel.rotuloIntervalo(res)}"
}

/** Cores do seletor discreto: selecionado em superfície elevada com borda e texto forte; sem preenchimento de acento. */
@Composable
private fun coresSeletorDiscreto(): SegmentedButtonColors = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    activeContentColor = MaterialTheme.colorScheme.onSurface,
    activeBorderColor = MaterialTheme.colorScheme.outline,
    inactiveContainerColor = Color.Transparent,
    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
)

/**
 * Seletor "Mês de RH | Ciclo do banco" acima do cartão do cabeçalho: dois botões lado a lado com
 * o escolhido em destaque. Não desenha nada quando [visivel] é falso (emprego sem banco de horas).
 * Os rótulos quebram só entre palavras; o botão cresce em altura com a fonte grande.
 */
@Composable
internal fun HistoryResumoSeletor(
    modoCiclo: Boolean,
    visivel: Boolean,
    onSelecionar: (ciclo: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    // Período fora dos dois atalhos (ex.: datas De/Até editadas): nenhum botão fica marcado e ambos reagem ao toque.
    semSelecao: Boolean = false,
    // Emprego sem ciclo do banco: só o atalho "Mês de RH" (útil para sair do período personalizado).
    mostrarCiclo: Boolean = true
) {
    if (!visivel) return
    val opcoes = listOf(
        stringResource(R.string.historico_mes_de_rh) to false,
        stringResource(R.string.historico_ciclo_do_banco) to true
    ).filter { mostrarCiclo || !it.second }
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 8.dp)
    ) {
        opcoes.forEachIndexed { indice, (rotulo, ciclo) ->
            val selecionado = !semSelecao && modoCiclo == ciclo
            SegmentedButton(
                selected = selecionado,
                onClick = { if (!selecionado) onSelecionar(ciclo) },
                shape = SegmentedButtonDefaults.itemShape(index = indice, count = opcoes.size),
                colors = coresSeletorDiscreto(),
                // Sem o check: o selecionado se distingue pela superfície elevada, borda e texto forte.
                icon = {},
                modifier = Modifier.fillMaxHeight()
            ) {
                Text(
                    text = rotulo,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}
