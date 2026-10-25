package br.com.tlmacedo.meuponto.presentation.screen.history.captura

import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryUiState
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.PeriodoHistorico
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeFixtures
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Estados fixos do Histórico para as capturas. Reutiliza a data do relógio congelado da Home
 * ([HomeFixtures.DATA], segunda 12/10/2026): outubro/2026 com dias completos, incompleto,
 * ausência, feriado (hoje) e dias futuros.
 */
object HistoricoFixtures {
    private val HOJE: LocalDate = HomeFixtures.DATA
    private val CRIADO_EM: LocalDateTime = HOJE.atStartOfDay()
    private val PERIODO = PeriodoHistorico.fromMesCalendario(HOJE)

    private fun ponto(id: Long, data: LocalDate, hora: LocalTime) = Ponto(
        id = id,
        empregoId = 1L,
        dataHora = data.atTime(hora),
        horaConsiderada = hora,
        criadoEm = CRIADO_EM,
        atualizadoEm = CRIADO_EM,
        updatedAt = 0L,
    )

    /** Dia com os quatro registros (entrada, saída/volta do almoço e saída): jornada completa. */
    private fun diaCompleto(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        val horas = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(13, 0), LocalTime.of(17, 0))
        val resumo = ResumoDia(
            data = data, entrada = horas[0], saidaAlmoco = horas[1], voltaAlmoco = horas[2], saida = horas[3],
            jornadaPrevistaMinutos = 480,
        )
        return InfoDiaHistorico(
            resumoCompleto = br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto(
                data = data,
                resumoDia = resumo,
                pontos = horas.mapIndexed { i, h -> ponto(dia * 10L + i, data, h) },
            ),
        )
    }

    /** Dia com apenas entrada e saída do almoço: jornada incompleta. */
    private fun diaIncompleto(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        val horas = listOf(LocalTime.of(8, 5), LocalTime.of(12, 0))
        val resumo = ResumoDia(
            data = data, entrada = horas[0], saidaAlmoco = horas[1], jornadaPrevistaMinutos = 480,
        )
        return InfoDiaHistorico(
            resumoCompleto = br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto(
                data = data,
                resumoDia = resumo,
                pontos = horas.mapIndexed { i, h -> ponto(dia * 10L + i, data, h) },
            ),
        )
    }

    private fun diaAusencia(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        val ausencia = Ausencia(
            id = 20L, empregoId = 1L, tipo = TipoAusencia.Falta.Justificada,
            dataInicio = data, dataFim = data, descricao = "Consulta médica",
            criadoEm = CRIADO_EM, atualizadoEm = CRIADO_EM,
        )
        return InfoDiaHistorico(
            resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480, tipoAusencia = ausencia.tipo),
            ausencias = listOf(ausencia),
        )
    }

    private fun diaFeriado(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        val feriado = Feriado(
            id = 1L, nome = "Nossa Senhora Aparecida", tipo = TipoFeriado.NACIONAL,
            recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = data, anoReferencia = data.year,
            criadoEm = CRIADO_EM, atualizadoEm = CRIADO_EM,
        )
        return InfoDiaHistorico(resumoDia = ResumoDia(data = data), feriado = feriado)
    }

    private fun diaFuturo(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        return InfoDiaHistorico(resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480))
    }

    private fun mes(): List<InfoDiaHistorico> = listOf(
        diaCompleto(1), diaCompleto(2), diaIncompleto(5), diaAusencia(6), diaCompleto(7),
        diaCompleto(8), diaCompleto(9), diaIncompleto(10), diaFeriado(12),
        diaFuturo(13), diaFuturo(14), diaFuturo(15),
    )

    private fun base() = HistoryUiState(
        nomeEmprego = "SIDIA",
        apelidoEmprego = "SIDIA",
        diasHistorico = mes(),
        periodoSelecionado = PERIODO,
        periodosSelecionados = listOf(PERIODO),
        periodosDisponiveis = listOf(PERIODO.periodoAnterior(), PERIODO),
        isLoading = false,
    )

    fun calendario() = base().copy(visualizacaoCalendario = true)

    fun lista() = base().copy(visualizacaoCalendario = false)

    fun vazio() = base().copy(diasHistorico = emptyList())

    fun carregando() = base().copy(diasHistorico = emptyList(), isLoading = true)
}
