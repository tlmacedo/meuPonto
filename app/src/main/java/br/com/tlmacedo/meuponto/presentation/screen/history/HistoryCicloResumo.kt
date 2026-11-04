// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCicloResumo.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.usecase.banco.PeriodoCicloBanco
import br.com.tlmacedo.meuponto.domain.usecase.banco.periodoDoCicloBanco
import java.time.LocalDate

/** Período a que o resumo do cabeçalho do Histórico se refere. */
enum class ModoResumo { MES_RH, CICLO }

/**
 * Marca de [PeriodoHistorico.diaInicioFechamento] para um ciclo do banco: nunca é um dia de fechamento
 * de RH válido (1..28), então o rótulo sai sempre como intervalo `dd/MM a dd/MM` e um ciclo nunca é
 * confundido com o mês de RH de mesmas datas.
 *
 * Atenção: NÃO chame [PeriodoHistorico.periodoAnterior] nem [PeriodoHistorico.proximoPeriodo] num
 * período de ciclo. Eles calculam por mês de RH/civil (com esta marca, viram o mês civil) e não
 * navegam entre ciclos; para outro ciclo, use [periodoDoCicloBanco] com um dia dentro dele.
 */
const val DIA_FECHAMENTO_CICLO: Int = 0

/**
 * Ciclo do banco que contém o [HistoryUiState.diaVisivel], ou null quando o resumo deve seguir o mês
 * de RH: preferência "Mês de RH" (a escolha lembrada nunca é apagada), emprego sem banco ou sem ciclo
 * resolvido para o dia.
 */
private fun HistoryUiState.cicloVisivel(): PeriodoHistorico? {
    if (!resumoPorCiclo || !bancoHorasHabilitado) return null
    return versaoCiclo?.let { memoCicloVisivel.obter(diaVisivel, it) }
}

/**
 * Guarda o último ciclo calculado: [periodoDoCicloBanco] anda ciclo a ciclo desde o início do banco
 * (milhares de passos em ciclos de dias ou semanas antigos) e o período é lido a cada recomposição.
 * Vale enquanto a versão for igual e o dia cair dentro do ciclo guardado, então rolar o calendário
 * dentro do mesmo ciclo não recalcula e devolve sempre o mesmo objeto. Resultado nulo não é guardado
 * (os casos sem ciclo saem logo no início do cálculo).
 */
internal class MemoCicloVisivel(
    private val calcular: (LocalDate, VersaoJornada) -> PeriodoCicloBanco? = ::periodoDoCicloBanco
) {
    private class Entrada(val versao: VersaoJornada, val periodo: PeriodoHistorico)

    @Volatile
    private var ultima: Entrada? = null

    fun obter(dia: LocalDate, versao: VersaoJornada): PeriodoHistorico? {
        val guardada = ultima
        if (guardada != null && guardada.versao == versao &&
            !dia.isBefore(guardada.periodo.dataInicio) && !dia.isAfter(guardada.periodo.dataFim)
        ) {
            return guardada.periodo
        }
        val ciclo = calcular(dia, versao) ?: return null
        val periodo = PeriodoHistorico(ciclo.dataInicio, ciclo.dataFim, DIA_FECHAMENTO_CICLO)
        ultima = Entrada(versao, periodo)
        return periodo
    }
}

private val memoCicloVisivel = MemoCicloVisivel()

/** Modo realmente em uso: "Ciclo" só vale com a preferência ligada e um ciclo resolvido; senão, "Mês de RH". */
val HistoryUiState.modoResumoEfetivo: ModoResumo
    get() = if (cicloVisivel() != null) ModoResumo.CICLO else ModoResumo.MES_RH

/** Período do resumo do cabeçalho e da exportação: o ciclo do banco ou o mês de RH que contém o dia visível. */
val HistoryUiState.periodoResumoVisivel: PeriodoHistorico
    get() = cicloVisivel() ?: mesRhVisivel

/** Verdadeiro quando [HistoryUiState.resumoPeriodo] já é o do período à vista (o cabeçalho pode mostrar os números). */
val HistoryUiState.resumoEmDia: Boolean
    get() = periodoDoResumo == periodoResumoVisivel
