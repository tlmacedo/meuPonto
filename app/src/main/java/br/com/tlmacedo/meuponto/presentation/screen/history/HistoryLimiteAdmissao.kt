// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryLimiteAdmissao.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** Sem data de admissão, a rolagem para trás vai até este número de anos antes do mês atual. */
const val LIMITE_PASSADO_SEM_ADMISSAO_ANOS: Long = 5

/** Folga, em dias, antes do 1º dia do mês de admissão (cobre o saldo de abertura e ajustes iniciais). */
private const val FOLGA_ANTES_DA_ADMISSAO_DIAS: Long = 30

private val MES_ANO_ADMISSAO: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/yyyy")

/**
 * Mês mais antigo que a rolagem do Histórico pode carregar: o mês que contém
 * (1º dia do mês de [admissao]) - 30 dias. Sem [admissao], 5 anos antes do mês de [hoje].
 * Nunca passa do mês de [hoje] (admissão futura).
 */
fun mesMaisAntigoPermitido(admissao: LocalDate?, hoje: LocalDate): YearMonth {
    val mesAtual = YearMonth.from(hoje)
    if (admissao == null) return mesAtual.minusYears(LIMITE_PASSADO_SEM_ADMISSAO_ANOS)
    val limite = YearMonth.from(admissao.withDayOfMonth(1).minusDays(FOLGA_ANTES_DA_ADMISSAO_DIAS))
    return minOf(limite, mesAtual)
}

/** Texto do aviso de início do histórico; cita o mês de admissão quando ele é conhecido. */
fun rotuloInicioHistorico(res: Resources, admissao: LocalDate?): String =
    if (admissao == null) res.getString(R.string.historico_inicio)
    else res.getString(R.string.historico_inicio_com_admissao, admissao.format(MES_ANO_ADMISSAO))
