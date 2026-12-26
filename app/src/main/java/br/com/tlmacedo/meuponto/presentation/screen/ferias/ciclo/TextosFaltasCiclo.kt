package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.FaltaDoCiclo
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/** Textos puros da folha "Faltas do período aquisitivo" (testáveis sem Compose). */
object TextosFaltasCiclo {
    private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
    private val DATA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)
    private val DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", PT_BR)

    fun subtitulo(res: Resources, ciclo: CicloFerias): String = res.getString(
        R.string.ferias_faltas_subtitulo,
        ciclo.inicioAquisitivo.format(DATA_COMPLETA),
        ciclo.fimAquisitivo.format(DATA_COMPLETA)
    )

    /** "21/04/2026 · terça-feira" (um dia) ou "21/04 a 23/04 · 3 dias" (vários). */
    fun rotulo(res: Resources, falta: FaltaDoCiclo): String =
        if (falta.dias == 1 && falta.primeiroDia == falta.ultimoDia) {
            "${falta.primeiroDia.format(DATA_COMPLETA)} · ${falta.primeiroDia.dayOfWeek.getDisplayName(TextStyle.FULL, PT_BR)}"
        } else {
            res.getString(
                R.string.ferias_faltas_intervalo,
                falta.primeiroDia.format(DATA_CURTA),
                falta.ultimoDia.format(DATA_CURTA),
                falta.dias
            )
        }

    fun descricaoAbrir(res: Resources, falta: FaltaDoCiclo): String =
        res.getString(R.string.ferias_faltas_descricao_abrir, falta.primeiroDia.format(DATA_COMPLETA))

    fun total(res: Resources, dias: Int): String =
        res.getQuantityString(R.plurals.ferias_faltas_total, formaPlural(dias), dias)

    fun avisoAjuste(res: Resources, faltasAjuste: Int?): String? =
        faltasAjuste?.let { res.getString(R.string.ferias_faltas_aviso_ajuste, it) }
}
