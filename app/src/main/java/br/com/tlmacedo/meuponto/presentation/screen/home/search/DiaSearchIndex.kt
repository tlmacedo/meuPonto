package br.com.tlmacedo.meuponto.presentation.screen.home.search

import br.com.tlmacedo.meuponto.core.texto.rotulos.descricaoRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloTipoCompleto
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.texto.Textos
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import br.com.tlmacedo.meuponto.R
import android.content.res.Resources
import androidx.annotation.StringRes

/** Categorias visíveis da pesquisa de registros por dia. */
internal enum class DiaSearchCategory(
    @StringRes val label: Int,
    val order: Int
) {
    DIA(R.string.home_busca_dia, 0),
    PONTO(R.string.home_busca_ponto, 1),
    COMENTARIO(R.string.home_busca_comentario, 2),
    INCONSISTENCIA(R.string.home_busca_inconsistencia, 3),
    FERIADO(R.string.home_busca_feriado, 4),
    AUSENCIA(R.string.home_busca_ausencia, 5),
    AJUSTE_SALDO(R.string.home_busca_ajuste_de_saldo, 6)
}

/** Documento completo mantido somente em memória para a pesquisa local. */
internal data class DiaSearchDocument(
    val id: String,
    val data: LocalDate,
    val category: DiaSearchCategory,
    val value: String,
    val searchableText: String = value,
    /** Id do ponto associado, quando a categoria for PONTO ou COMENTARIO. */
    val pontoId: Long? = null,
    /**
     * Key exata do item na LazyColumn da Home a ser destacado ao navegar até o
     * resultado, quando determinável no momento da indexação (FERIADO, AUSENCIA,
     * AJUSTE_SALDO, INCONSISTENCIA). Para PONTO/COMENTARIO fica null — o alvo
     * (turno/intervalo) só é resolvido depois, no ViewModel, via [pontoId].
     */
    val targetItemKey: String? = null,
    /**
     * Rótulo de onde vem o comentário/anotação (ex.: "Ponto"), exibido junto da
     * categoria COMENTARIO para não deixá-la genérica demais na lista de resultados.
     */
    val origem: String? = null
)

/** Resultado enxuto apresentado ao usuário. */
internal data class DiaSearchResult(
    val id: String,
    val data: LocalDate,
    val category: DiaSearchCategory,
    val value: String,
    val pontoId: Long? = null,
    val targetItemKey: String? = null,
    val origem: String? = null
)

internal data class DiaSearchPeriod(
    val start: LocalDate,
    val end: LocalDate
)

private val localeBr = Locale.forLanguageTag("pt-BR")
private val dateBrFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localeBr)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", localeBr)

/**
 * Delimita o índice ao vínculo do emprego, mas preserva ocorrências futuras
 * explicitamente cadastradas. Isso impede que feriados anuais criem um futuro infinito.
 */
internal fun determineDiaSearchPeriod(
    emprego: Emprego,
    pontos: List<Ponto>,
    ausencias: List<Ausencia>,
    feriados: List<Feriado>,
    ajustesSaldo: List<AjusteSaldo>,
    today: LocalDate
): DiaSearchPeriod {
    val explicitDates = buildList {
        pontos.forEach { add(it.data) }
        ausencias.forEach {
            add(it.dataInicio)
            add(it.dataFim)
        }
        feriados.mapNotNullTo(this) { it.dataEspecifica }
        ajustesSaldo.forEach { add(it.data) }
    }

    val firstStoredDate = explicitDates.minOrNull() ?: today
    val start = emprego.dataInicioTrabalho ?: firstStoredDate
    val employmentEnd = emprego.dataTerminoTrabalho ?: today
    val lastExplicitDate = explicitDates.maxOrNull() ?: employmentEnd
    val end = maxOf(employmentEnd, lastExplicitDate)

    return if (start <= end) {
        DiaSearchPeriod(start, end)
    } else {
        DiaSearchPeriod(end, end)
    }
}

/**
 * Constrói uma linha independente para cada campo pesquisável. A função é pura para
 * manter ordenação, recorrência e deduplicação cobertas por testes unitários.
 */
internal fun buildDiaSearchDocuments(
    res: Resources,
    textos: Textos,
    emprego: Emprego,
    pontos: List<Ponto>,
    ausencias: List<Ausencia>,
    feriados: List<Feriado>,
    pendencias: List<PendenciaDia>,
    ajustesSaldo: List<AjusteSaldo> = emptyList(),
    today: LocalDate = LocalDate.now()
): List<DiaSearchDocument> {
    val period = determineDiaSearchPeriod(emprego, pontos, ausencias, feriados, ajustesSaldo, today)
    val documents = mutableListOf<DiaSearchDocument>()

    var date = period.start
    while (!date.isAfter(period.end)) {
        val dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, localeBr)
        val monthName = date.month.getDisplayName(TextStyle.FULL, localeBr)
        val display = date.format(dateBrFormatter)
        documents += DiaSearchDocument(
            id = "day-$date",
            data = date,
            category = DiaSearchCategory.DIA,
            value = "$display • $dayName",
            searchableText = "$display $date $dayName $monthName ${date.year}"
        )
        date = date.plusDays(1)
    }

    pontos
        .filterNot { it.isDeleted }
        .groupBy { it.data }
        .toSortedMap()
        .forEach { (pointDate, dayPoints) ->
            dayPoints.sortedBy { it.dataHora }.forEachIndexed { index, ponto ->
                val type = if (index % 2 == 0) res.getString(R.string.home_entrada) else res.getString(R.string.home_saida)
                val actualTime = ponto.hora.format(timeFormatter)
                val consideredTime = ponto.horaConsiderada.format(timeFormatter)
                val value = buildString {
                    append("$type • $actualTime")
                    if (ponto.hora != ponto.horaConsiderada) {
                        append(res.getString(R.string.home_considerado, consideredTime))
                    }
                    ponto.nsr?.takeIf { it.isNotBlank() }?.let { append(res.getString(R.string.home_nsr_2, it)) }
                }
                documents += DiaSearchDocument(
                    id = "point-${ponto.id}",
                    data = pointDate,
                    category = DiaSearchCategory.PONTO,
                    value = value,
                    searchableText = listOfNotNull(
                        type,
                        actualTime,
                        consideredTime,
                        ponto.nsr,
                        res.getString(R.string.home_ponto_registro_horario_hora_nsr)
                    ).joinToString(" "),
                    pontoId = ponto.id
                )

                ponto.observacao?.takeIf { it.isNotBlank() }?.let { comment ->
                    documents += DiaSearchDocument(
                        id = "point-comment-${ponto.id}",
                        data = pointDate,
                        category = DiaSearchCategory.COMENTARIO,
                        value = comment,
                        searchableText = res.getString(R.string.home_comentario_observacao, comment),
                        pontoId = ponto.id,
                        origem = res.getString(R.string.home_ponto)
                    )
                }
                ponto.justificativaInconsistencia?.takeIf { it.isNotBlank() }?.let { reason ->
                    documents += DiaSearchDocument(
                        id = "point-reason-${ponto.id}",
                        data = pointDate,
                        category = DiaSearchCategory.COMENTARIO,
                        value = res.getString(R.string.home_justificativa_2, reason),
                        searchableText = res.getString(R.string.home_comentario_justificativa, reason),
                        pontoId = ponto.id,
                        origem = res.getString(R.string.home_ponto)
                    )
                }
            }
        }

    pendencias.forEach { pendingDay ->
        pendingDay.inconsistencias.forEachIndexed { index, detected ->
            val description = res.getString(detected.inconsistencia.rotuloRes())
            val detail = detected.detalhes?.let(textos::de)?.takeIf { it.isNotBlank() }
            val justification = pendingDay.justificativa?.takeIf { it.isNotBlank() }
            documents += DiaSearchDocument(
                id = "issue-${pendingDay.data}-${detected.inconsistencia.name}-$index",
                data = pendingDay.data,
                category = DiaSearchCategory.INCONSISTENCIA,
                value = listOfNotNull(
                    description,
                    detail,
                    justification?.let { res.getString(R.string.home_justificativa_2, it) })
                    .joinToString(" • "),
                searchableText = listOfNotNull(
                    res.getString(R.string.home_inconsistencia_pendencia),
                    description,
                    detected.inconsistencia.name,
                    detail,
                    justification
                ).joinToString(" "),
                targetItemKey = "${pendingDay.data}_${detected.inconsistencia.name}"
            )
        }
    }

    feriados.filter { it.ativo }.forEach { holiday ->
        var year = period.start.year
        while (year <= period.end.year) {
            holiday.getDataParaAno(year)
                ?.takeIf { it in period.start..period.end }
                ?.let { holidayDate ->
                    val note = holiday.observacao?.takeIf { it.isNotBlank() }
                    documents += DiaSearchDocument(
                        id = "holiday-${holiday.id}-$holidayDate",
                        data = holidayDate,
                        category = DiaSearchCategory.FERIADO,
                        value = listOfNotNull(
                            holiday.nome,
                            res.getString(holiday.tipo.rotuloRes()),
                            note
                        ).joinToString(" • "),
                        searchableText = listOfNotNull(
                            res.getString(R.string.home_busca_palavra_feriado),
                            holiday.nome,
                            res.getString(holiday.tipo.rotuloRes()),
                            res.getString(holiday.recorrencia.descricaoRes()),
                            note
                        ).joinToString(" "),
                        targetItemKey = "feriados"
                    )
                }
            year++
        }
    }

    ausencias.filter { it.ativo }.forEach { absence ->
        var absenceDate = maxOf(absence.dataInicio, period.start)
        val absenceEnd = minOf(absence.dataFim, period.end)
        while (!absenceDate.isAfter(absenceEnd)) {
            // Compara com a descrição padrão GRAVADA (português fixo), nunca com o rótulo de tela.
            val description = absence.descricao
                ?.takeIf { it.isNotBlank() && it != absence.tipoDescricaoCompleta }
            val tipoNaTela = absence.rotuloTipoCompleto(res)
            val note = absence.observacao?.takeIf { it.isNotBlank() }
            val declarationTime = absence.horaInicio?.format(timeFormatter)
            documents += DiaSearchDocument(
                id = "absence-${absence.id}-$absenceDate",
                data = absenceDate,
                category = DiaSearchCategory.AUSENCIA,
                value = listOfNotNull(
                    tipoNaTela,
                    description,
                    note
                ).joinToString(" • "),
                searchableText = listOfNotNull(
                    res.getString(R.string.home_ausencia),
                    tipoNaTela,
                    description,
                    note,
                    absence.formatarPeriodo(),
                    declarationTime,
                    absence.periodoAquisitivo
                ).joinToString(" "),
                targetItemKey = "ausencia-${absence.id}"
            )
            absenceDate = absenceDate.plusDays(1)
        }
    }

    ajustesSaldo.forEach { ajuste ->
        documents += DiaSearchDocument(
            id = "adjustment-${ajuste.id}",
            data = ajuste.data,
            category = DiaSearchCategory.AJUSTE_SALDO,
            value = "${ajuste.tipo.emoji} ${res.getString(ajuste.tipo.rotuloRes())} • ${ajuste.minutosFormatadosExtenso} • ${ajuste.justificativa}",
            searchableText = listOfNotNull(
                res.getString(R.string.home_ajuste_saldo_banco_horas),
                res.getString(ajuste.tipo.rotuloRes()),
                ajuste.minutosFormatadosExtenso,
                ajuste.minutosFormatados,
                ajuste.justificativa
            ).joinToString(" "),
            targetItemKey = "eventos_saldo_dia"
        )
    }

    return documents
        .distinctBy { it.deduplicationKey() }
        .sortedWith(diaSearchDocumentComparator)
}

internal fun searchDiaDocuments(
    documents: List<DiaSearchDocument>,
    query: String
): List<DiaSearchResult> {
    val normalizedQuery = query.normalizeDiaSearch()
    if (normalizedQuery.isBlank()) return emptyList()
    val terms = normalizedQuery.split(' ').filter { it.isNotBlank() }.distinct()

    return documents.asSequence()
        .filter { document ->
            val normalizedDocument = document.searchableText.normalizeDiaSearch()
            terms.all(normalizedDocument::contains)
        }
        .distinctBy { it.deduplicationKey() }
        .sortedWith(diaSearchDocumentComparator)
        .map { document ->
            DiaSearchResult(
                id = document.id,
                data = document.data,
                category = document.category,
                value = document.value,
                pontoId = document.pontoId,
                targetItemKey = document.targetItemKey,
                origem = document.origem
            )
        }
        .toList()
}

private val diaSearchDocumentComparator =
    compareByDescending<DiaSearchDocument> { it.data }
        .thenBy { it.category.order }
        .thenBy { it.id }

private fun DiaSearchDocument.deduplicationKey(): String =
    "$data|${category.name}|${value.normalizeDiaSearch()}"

internal fun String.normalizeDiaSearch(): String = Normalizer
    .normalize(this, Normalizer.Form.NFD)
    .replace("\\p{Mn}+".toRegex(), "")
    .lowercase(localeBr)
    .trim()
