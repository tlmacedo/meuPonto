package br.com.tlmacedo.meuponto.domain.model.ferias

import java.time.LocalDate

/**
 * Natureza de um dia na faixa de descanso de uma férias. A ordem é a da legenda na tela.
 * Só [FERIAS] vem das próprias férias; os demais são "dias sem trabalho" ao redor delas.
 */
enum class TipoDiaDescanso {
    FERIAS,
    /** Dia da semana inativo na jornada vigente na data (fim de semana, para quem trabalha de segunda a sexta). */
    FIM_DE_SEMANA,
    /** Feriado ativo (nacional, facultativo ou ponte) aplicável ao emprego. */
    FERIADO,
    /** Compensação de banco de horas ("Diminuir banco de horas"). */
    BANCO_DE_HORAS,
    /** Folga semanal ou day off. */
    FOLGA,
    /** Falta justificada ou atestado de dia inteiro. */
    FALTA_JUSTIFICADA
}

/** Um dia da faixa de descanso. */
data class DiaDescanso(val data: LocalDate, val tipo: TipoDiaDescanso)

/**
 * Descanso produzido por uma férias: os dias sem trabalho colados antes e depois dela.
 *
 * @property inicio primeiro dia das férias (não da faixa)
 * @property fim último dia das férias (não da faixa)
 * @property diasFerias dias corridos da férias (inclusive)
 * @property antes dias sem trabalho contados imediatamente antes do início
 * @property depois dias sem trabalho contados imediatamente depois do fim
 * @property dias faixa completa, em ordem cronológica, do primeiro dia de descanso ao último
 * @property previsto férias que ainda não começaram
 */
data class DescansoFerias(
    val ausenciaId: Long = 0,
    val inicio: LocalDate,
    val fim: LocalDate,
    val diasFerias: Int,
    val antes: Int,
    val depois: Int,
    val dias: List<DiaDescanso>,
    val previsto: Boolean = false
) {
    /** Dias de descanso corrido: férias mais o que veio colado. */
    val total: Int get() = antes + diasFerias + depois

    /** Dias de descanso ganhos além das próprias férias. */
    val ganho: Int get() = antes + depois
}

/**
 * Descanso de todas as férias vinculadas a um ciclo. Cada dia do calendário conta uma vez só:
 * duas férias que dividem um fim de semana não o somam duas vezes.
 */
data class DescansoDoCiclo(val ferias: List<DescansoFerias>) {
    /**
     * Dias de férias distintos. Conta pela união das datas: se houver períodos sobrepostos (dado
     * inconsistente), um dia não é somado duas vezes e o [ganho] não fica negativo.
     */
    val diasFerias: Int
        get() = ferias.flatMapTo(HashSet()) { f ->
            generateSequence(f.inicio) { it.plusDays(1) }.takeWhile { !it.isAfter(f.fim) }.toList()
        }.size

    /** Tamanho da união de todos os dias (férias + descanso) das férias do ciclo. */
    val total: Int get() = ferias.flatMap { f -> f.dias.map { it.data } }.toSet().size

    val ganho: Int get() = (total - diasFerias).coerceAtLeast(0)

    /** Tipos que aparecem em alguma faixa, na ordem da legenda. */
    val tiposPresentes: List<TipoDiaDescanso>
        get() {
            val usados = ferias.flatMap { f -> f.dias.map { it.tipo } }.toSet()
            return TipoDiaDescanso.entries.filter { it in usados }
        }

    val vazio: Boolean get() = ferias.isEmpty()
}
