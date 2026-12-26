package br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo

import android.content.res.Resources
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import br.com.tlmacedo.meuponto.presentation.util.formaPlural

/** Textos puros do descanso das férias no detalhe do ciclo (testáveis sem Compose). */
object TextosDescansoCiclo {
    private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
    private val DATA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)
    private val DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd", PT_BR)
    private val DATA_CURTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", PT_BR)

    /** "08/07 a 24/07/2026"; se virar o ano, o ano aparece nas duas datas. */
    fun periodo(res: Resources, inicio: LocalDate, fim: LocalDate): String {
        val inicial = inicio.format(if (inicio.year == fim.year) DATA_CURTA else DATA_COMPLETA)
        return intervalo(res, inicial, fim.format(DATA_COMPLETA))
    }

    private fun intervalo(res: Resources, inicio: String, fim: String): String =
        res.getString(R.string.ferias_intervalo_datas, inicio, fim)

    /** "08/07 a 24/07/2026 · 17 de férias · ganho 6 · descanso 23" (+ " · previsto" para férias futuras). */
    fun linhaFerias(res: Resources, d: DescansoFerias): String =
        res.getString(R.string.ferias_descanso_linha, periodo(res, d.inicio, d.fim), d.diasFerias, d.ganho, d.total) +
            if (d.previsto) res.getString(R.string.ferias_descanso_previsto) else ""

    fun antesDepois(res: Resources, d: DescansoFerias): String =
        res.getString(R.string.ferias_descanso_antes_depois, d.antes, d.depois)

    fun resumoCiclo(res: Resources, c: DescansoDoCiclo): String =
        res.getString(R.string.ferias_descanso_resumo, c.ganho, c.total)

    /** Resumo da linha para leitor de tela: as cores da faixa não são a única fonte da informação. */
    fun descricaoLinha(res: Resources, d: DescansoFerias): String {
        val previstas = if (d.previsto) res.getString(R.string.ferias_descanso_previstas) else ""
        return res.getString(
            R.string.ferias_descanso_descricao,
            periodo(res, d.inicio, d.fim),
            previstas,
            dias(res, d.diasFerias),
            dias(res, d.ganho),
            dias(res, d.total),
            dias(res, d.antes),
            d.depois,
            diasPorTipo(res, d)
        )
    }

    /**
     * "Fim de semana: 07, 08, 14 e 15 de fevereiro. Feriado: 16, 17 e 18 de fevereiro. " (com espaço no fim).
     * Diz QUAIS dias são de cada tipo, já que a cor não é a única pista (nem a única acessível). Dias das
     * próprias férias não entram; férias coladas de outro período aparecem como "Outras férias".
     */
    private fun diasPorTipo(res: Resources, d: DescansoFerias): String {
        val porTipo = d.dias
            .filter { it.tipo != TipoDiaDescanso.FERIAS || it.data < d.inicio || it.data > d.fim }
            .groupBy({ it.tipo }, { it.data })
        return TipoDiaDescanso.entries.mapNotNull { tipo ->
            porTipo[tipo]?.let { datas ->
                res.getString(
                    R.string.ferias_descanso_dias_do_tipo,
                    res.getString(nomeNaDescricao(tipo)),
                    listarDias(res, datas.sorted())
                )
            }
        }.joinToString("")
    }

    @StringRes
    private fun nomeNaDescricao(tipo: TipoDiaDescanso): Int = when (tipo) {
        TipoDiaDescanso.FERIAS -> R.string.ferias_tipo_outras_ferias
        TipoDiaDescanso.FIM_DE_SEMANA -> R.string.ferias_tipo_fim_de_semana
        TipoDiaDescanso.FERIADO -> R.string.ferias_tipo_feriado
        TipoDiaDescanso.BANCO_DE_HORAS -> R.string.ferias_tipo_banco_de_horas
        TipoDiaDescanso.FOLGA -> R.string.ferias_tipo_folga
        TipoDiaDescanso.FALTA_JUSTIFICADA -> R.string.ferias_tipo_falta_ou_atestado
    }

    /** "07, 08 e 14 de fevereiro"; se passar por mais de um mês, "30/01 e 02/02". */
    private fun listarDias(res: Resources, datas: List<LocalDate>): String {
        val mesmoMes = datas.map { it.year to it.month }.toSet().size == 1
        val itens = datas.map { if (mesmoMes) it.format(DIA) else it.format(DATA_CURTA) }
        val lista = if (itens.size == 1) {
            itens.first()
        } else {
            res.getString(R.string.ferias_lista_e, itens.dropLast(1).joinToString(", "), itens.last())
        }
        if (!mesmoMes) return lista
        val mes = datas.first().month.getDisplayName(TextStyle.FULL, PT_BR)
        return res.getString(R.string.ferias_lista_de_mes, lista, mes)
    }

    private fun dias(res: Resources, n: Int): String =
        res.getQuantityString(R.plurals.ferias_dias, formaPlural(n), n)

    @StringRes
    fun rotulo(tipo: TipoDiaDescanso): Int = when (tipo) {
        TipoDiaDescanso.FERIAS -> R.string.ferias_titulo
        TipoDiaDescanso.FIM_DE_SEMANA -> R.string.ferias_legenda_fim_de_semana
        TipoDiaDescanso.FERIADO -> R.string.ferias_legenda_feriado
        TipoDiaDescanso.BANCO_DE_HORAS -> R.string.ferias_tipo_banco_de_horas
        TipoDiaDescanso.FOLGA -> R.string.ferias_legenda_folga
        TipoDiaDescanso.FALTA_JUSTIFICADA -> R.string.ferias_legenda_falta
    }

    /**
     * Código de duas letras mostrado em cada quadrado e na legenda: o tipo do dia não depende da cor
     * (que varia por tema e some em alguns). FÉ férias, FS fim de semana, FR feriado, BH banco de horas,
     * FO folga, FJ falta justificada.
     */
    @StringRes
    fun codigo(tipo: TipoDiaDescanso): Int = when (tipo) {
        TipoDiaDescanso.FERIAS -> R.string.ferias_codigo_ferias
        TipoDiaDescanso.FIM_DE_SEMANA -> R.string.ferias_codigo_fim_de_semana
        TipoDiaDescanso.FERIADO -> R.string.ferias_codigo_feriado
        TipoDiaDescanso.BANCO_DE_HORAS -> R.string.ferias_codigo_banco_de_horas
        TipoDiaDescanso.FOLGA -> R.string.ferias_codigo_folga
        TipoDiaDescanso.FALTA_JUSTIFICADA -> R.string.ferias_codigo_falta
    }

    fun aquisitivo(res: Resources, c: CicloFerias): String =
        intervalo(res, c.inicioAquisitivo.format(DATA_COMPLETA), c.fimAquisitivo.format(DATA_COMPLETA))

    /** O concessivo começa no dia seguinte ao fim do aquisitivo. */
    fun concessivo(res: Resources, c: CicloFerias): String =
        intervalo(res, c.fimAquisitivo.plusDays(1).format(DATA_COMPLETA), c.fimConcessivo.format(DATA_COMPLETA))
}
