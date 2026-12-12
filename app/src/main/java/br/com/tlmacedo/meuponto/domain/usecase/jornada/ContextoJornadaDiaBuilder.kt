// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/jornada/ContextoJornadaDiaBuilder.kt
package br.com.tlmacedo.meuponto.domain.usecase.jornada

import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import java.time.LocalDate

/**
 * Monta o [ContextoJornadaDia] de um dia a partir de dados já carregados em memória
 * (sem I/O), para uso por consumidores que pré-carregam pontos/versões/horários em
 * lote antes de processar um período inteiro (ex.: HistoryViewModel, índice de busca
 * da Home). Extraída de HistoryViewModel para evitar duas cópias da mesma regra.
 */
internal fun construirContextoJornadaDia(
    empregoId: Long,
    emprego: Emprego,
    configuracao: ConfiguracaoEmprego,
    versaoJornada: VersaoJornada,
    horarioDia: HorarioDiaSemana?,
    data: LocalDate,
    diaSemana: DiaSemana
): ContextoJornadaDia {
    val cargaHorarioDia = if (horarioDia?.ativo == true) horarioDia.cargaHorariaMinutos else 0
    val jornadaDoDia = if (cargaHorarioDia > 0) {
        cargaHorarioDia + versaoJornada.acrescimoMinutosDiasPontes
    } else {
        0
    }
    return ContextoJornadaDia(
        empregoId = empregoId,
        data = data,
        diaSemana = diaSemana,
        emprego = emprego,
        configuracaoEmprego = configuracao,
        versaoJornada = versaoJornada,
        horarioDiaSemana = horarioDia,
        jornadaDoDiaMinutos = jornadaDoDia,
        acrescimoDiasPontesMinutos = versaoJornada.acrescimoMinutosDiasPontes,
        intervaloMinimoMinutos = versaoJornada.intervaloMinimoAlmocoMinutos,
        toleranciaVoltaIntervaloMinutos = versaoJornada.toleranciaRetornoIntervaloMinutos,
        turnoMaximoMinutos = versaoJornada.turnoMaximoMinutos,
        jornadaMaximaDiariaMinutos = versaoJornada.jornadaMaximaDiariaMinutos,
        intervaloMinimoInterjornadaMinutos = versaoJornada.intervaloMinimoInterjornadaMinutos,
        excedenteJornadaNaoContabilizaBanco = versaoJornada.excedenteJornadaNaoContabilizaBanco,
        toleranciaAplicadaPrimeiroIntervalo = versaoJornada.toleranciaAplicadaPrimeiroIntervalo,
        modoLimiteExcedente = versaoJornada.modoLimiteExcedente,
        noturnoInicioMin = versaoJornada.noturnoInicioMin,
        noturnoFimMin = versaoJornada.noturnoFimMin,
        horaNoturnaSegundos = versaoJornada.horaNoturnaSegundos,
        entradaIdeal = horarioDia?.entradaIdeal,
        saidaIntervaloIdeal = horarioDia?.saidaIntervaloIdeal,
        voltaIntervaloIdeal = horarioDia?.voltaIntervaloIdeal,
        saidaIdeal = horarioDia?.saidaIdeal
    )
}
