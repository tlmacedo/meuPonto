package br.com.tlmacedo.meuponto.presentation.screen.history.captura

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.feriado.RecorrenciaFeriado
import br.com.tlmacedo.meuponto.domain.model.feriado.TipoFeriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.screen.history.FiltroHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.HistoryUiState
import br.com.tlmacedo.meuponto.presentation.screen.history.JanelaMeses
import br.com.tlmacedo.meuponto.presentation.screen.history.PeriodoHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import br.com.tlmacedo.meuponto.presentation.screen.history.ResumoPeriodo
import br.com.tlmacedo.meuponto.presentation.screen.home.captura.HomeFixtures
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.presentation.screen.history.DIA_FECHAMENTO_CICLO
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * Estados fixos do Histórico para as capturas. Reutiliza a data do relógio congelado da Home
 * ([HomeFixtures.DATA], segunda 12/10/2026): outubro/2026 com dias completos, incompleto,
 * ausência, feriado (hoje) e dias futuros.
 */
object HistoricoFixtures {
    private val HOJE: LocalDate = HomeFixtures.DATA
    private val CRIADO_EM: LocalDateTime = HOJE.atStartOfDay()

    private fun ponto(id: Long, data: LocalDate, hora: LocalTime) = Ponto(
        id = id,
        empregoId = 1L,
        dataHora = data.atTime(hora),
        horaConsiderada = hora,
        criadoEm = CRIADO_EM,
        atualizadoEm = CRIADO_EM,
        updatedAt = 0L,
    )

    /**
     * Horário de dia útil (8h), como o MontarDiasHistorico preenche no app. Sem ele todo dia vira
     * "Folga semanal" (carga 0) e a descrição nunca é nula, o que escondeu a regressão do painel
     * ("Sem registros neste dia" em dia útil com pontos; Task 11b, fix round 3).
     */
    private fun horarioUtil(data: LocalDate) = HorarioDiaSemana(
        empregoId = 1L, diaSemana = DiaSemana.fromDayOfWeek(data.dayOfWeek), cargaHorariaMinutos = 480,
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
            resumoCompleto = ResumoDiaCompleto(
                data = data,
                resumoDia = resumo,
                pontos = horas.mapIndexed { i, h -> ponto(dia * 10L + i, data, h) },
                horarioDiaSemana = horarioUtil(data),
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
            resumoCompleto = ResumoDiaCompleto(
                data = data,
                resumoDia = resumo,
                pontos = horas.mapIndexed { i, h -> ponto(dia * 10L + i, data, h) },
                horarioDiaSemana = horarioUtil(data),
            ),
        )
    }

    /**
     * Dia completo (saldo zero) com divergência de integridade (comprovante ausente): acende a marca
     * de pendência na grade, mas não entra nas "Pendências" do cabeçalho (Task 11b, fix round 2).
     */
    private fun diaComDivergencia(dia: Int): InfoDiaHistorico {
        val completo = diaCompleto(dia)
        return completo.copy(
            pendenciaDia = PendenciaDia(
                data = completo.data,
                inconsistencias = listOf(InconsistenciaDetectada(Inconsistencia.COMPROVANTE_AUSENTE)),
                quantidadePontos = 4,
            )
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

    /** Feriado (Tiradentes) COM pontos (dia 16): mostra horas/saldo/banco e a cor de feriado juntos. */
    private fun diaFeriadoComPontos(dia: Int): InfoDiaHistorico {
        // Incompleto (saldo diferente de zero): pior caso de 4 linhas (horas, saldo, banco e tipo).
        val base = diaIncompleto(dia).resumoCompleto
        val data = base.data
        val feriado = Feriado(
            id = 3L, nome = "Tiradentes", tipo = TipoFeriado.NACIONAL,
            recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = data, anoReferencia = data.year,
            criadoEm = CRIADO_EM, atualizadoEm = CRIADO_EM,
        )
        // feriadosDoDia é calculado na construção: o copy precisa refazê-lo, senão temFeriado fica falso.
        return InfoDiaHistorico(resumoCompleto = base.copy(feriado = feriado, feriadosDoDia = listOf(feriado)))
    }

    /** Dia COM pontos e ausência da categoria (férias ou falta): mostra horas/banco e o tipo embaixo. */
    private fun diaComAusenciaEPontos(dia: Int, tipo: TipoAusencia): InfoDiaHistorico {
        val base = diaCompleto(dia).resumoCompleto
        val data = base.data
        val periodo = if (tipo == TipoAusencia.Ferias) FERIAS_INICIO to FERIAS_FIM else data to data
        val ausencia = Ausencia(
            id = 70L + dia, empregoId = 1L, tipo = tipo, dataInicio = periodo.first, dataFim = periodo.second,
            criadoEm = CRIADO_EM, atualizadoEm = CRIADO_EM,
        )
        return InfoDiaHistorico(resumoCompleto = base.copy(ausencias = listOf(ausencia)))
    }

    /** Período de férias de 20 dias (18/10 a 06/11): o dia 20 é o 3º ("3/20 dias"). */
    private val FERIAS_INICIO: LocalDate = LocalDate.of(2026, 10, 18)
    private val FERIAS_FIM: LocalDate = LocalDate.of(2026, 11, 6)

    /** Feriado "Dia de Finados" sem pontos (dia 24). */
    private fun diaFinados(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        val feriado = Feriado(
            id = 4L, nome = "Dia de Finados", tipo = TipoFeriado.NACIONAL,
            recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = data, anoReferencia = data.year,
            criadoEm = CRIADO_EM, atualizadoEm = CRIADO_EM,
        )
        return InfoDiaHistorico(resumoDia = ResumoDia(data = data), feriado = feriado)
    }

    /** Dia de férias (sem pontos). */
    private fun diaFerias(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        val ausencia = Ausencia(
            id = 30L + dia, empregoId = 1L, tipo = TipoAusencia.Ferias,
            dataInicio = FERIAS_INICIO, dataFim = FERIAS_FIM,
            criadoEm = CRIADO_EM, atualizadoEm = CRIADO_EM,
        )
        return InfoDiaHistorico(
            resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480, tipoAusencia = ausencia.tipo),
            ausencias = listOf(ausencia),
        )
    }

    /** Falta injustificada (sem pontos): âmbar no Histórico. */
    private fun diaFaltaInjustificada(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        val ausencia = Ausencia(
            id = 60L, empregoId = 1L, tipo = TipoAusencia.Falta.Injustificada,
            dataInicio = data, dataFim = data, criadoEm = CRIADO_EM, atualizadoEm = CRIADO_EM,
        )
        return InfoDiaHistorico(
            resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480, tipoAusencia = ausencia.tipo),
            ausencias = listOf(ausencia),
        )
    }

    private fun diaFuturo(dia: Int): InfoDiaHistorico {
        val data = LocalDate.of(2026, 10, dia)
        return InfoDiaHistorico(
            resumoCompleto = ResumoDiaCompleto(
                data = data,
                resumoDia = ResumoDia(data = data, jornadaPrevistaMinutos = 480),
                horarioDiaSemana = horarioUtil(data),
                jornadaConsideradaMinutosCalculada = 480,
                saldoDiaMinutosCalculado = -480,
            ),
        )
    }

    private fun mes(): List<InfoDiaHistorico> = listOf(
        diaCompleto(1), diaCompleto(2), diaIncompleto(5), diaAusencia(6), diaCompleto(7),
        diaCompleto(8), diaComDivergencia(9), diaIncompleto(10), diaFeriado(12),
        diaFuturo(13), diaFuturo(14), diaFuturo(15),
    )

    private fun base() = HistoryUiState(
        // Resumo já carregado para o mês de RH de HOJE (outubro/2026, início no dia 1).
        periodoDoResumo = PeriodoHistorico(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), 1),
        nomeEmprego = "SIDIA",
        apelidoEmprego = "SIDIA",
        diasHistorico = mes(),
        // Janela com um só mês (outubro/2026), como o período único de antes.
        janelaPedida = JanelaMeses(YearMonth.of(2026, 10), YearMonth.of(2026, 10)),
        diaVisivel = HOJE,
        isLoading = false,
        // Resumo recolhido por padrão: expandido ele ocupa a tela inteira e esconde calendário e lista.
        saldoInicialPeriodo = 90,
        saldosAcumuladosPorDia = SALDOS_ACUMULADOS,
        resumoPeriodo = RESUMO,
    )

    // Saldos acumulados do banco de horas (minutos) por dia com registro.
    private val SALDOS_ACUMULADOS: Map<LocalDate, Int> = mapOf(
        LocalDate.of(2026, 10, 1) to 90,
        LocalDate.of(2026, 10, 2) to 90,
        LocalDate.of(2026, 10, 5) to -90,
        LocalDate.of(2026, 10, 6) to -90,
        LocalDate.of(2026, 10, 7) to -90,
        LocalDate.of(2026, 10, 8) to -90,
        LocalDate.of(2026, 10, 9) to -90,
        LocalDate.of(2026, 10, 10) to -330,
    )

    private val RESUMO = ResumoPeriodo(
        totalMinutosTrabalhados = 3120,
        saldoPeriodoMinutos = -420,
        diasCompletos = 5,
        diasIncompletos = 2,
        // Dias 5 e 10 (incompletos, saldo negativo): os mesmos que a célula marca com o ponto de pendência.
        diasComProblemas = 2,
        diasUteis = 22,
        totalHorasUteisMinutos = 22 * 480,
        diasTrabalhados = 7,
        diasAusenciaTotal = 1,
        diasFaltaJustificada = 1,
        diasFaltas = 1,
        quantidadeFeriados = 1,
        diasFeriado = 1,
        nomesFeriados = listOf("Nossa Senhora Aparecida"),
        totalMinutosTolerancia = 12,
        totalDiasPeriodo = 31,
    )

    /**
     * Calendário com banco habilitado e dias que provam a célula do PR (c): feriado com pontos (16),
     * férias (20 e 21), falta injustificada (22). Só aqui: a lista e as demais capturas não mudam.
     */
    fun calendario() = base().copy(
        visualizacaoCalendario = true,
        bancoHorasHabilitado = true,
        diasHistorico = mes() + listOf(
            diaFeriadoComPontos(16), diaFerias(20), diaFerias(21), diaFaltaInjustificada(22), diaCompleto(23), diaCompleto(26), diaFinados(24),
            diaComAusenciaEPontos(17, TipoAusencia.Falta.Injustificada),
            diaComAusenciaEPontos(19, TipoAusencia.Ferias),
        ),
        saldosAcumuladosPorDia = SALDOS_ACUMULADOS + mapOf(
            LocalDate.of(2026, 10, 16) to -330,
            // Pior caso de largura da 3ª linha: "(-12h05)" e "(+12h05)".
            LocalDate.of(2026, 10, 23) to -725,
            LocalDate.of(2026, 10, 26) to 725,
        ),
    )

    /** Calendário no modo "Mês de RH" com fechamento no dia 11 (C-22): fim do período anterior em 10/10 e início em 11/10. */
    fun calendarioRh11() = calendario().copy(
        diaInicioFechamento = 11,
        periodoDoResumo = PeriodoHistorico(LocalDate.of(2026, 10, 11), LocalDate.of(2026, 11, 10), 11),
    )

    /**
     * Calendário no modo "Ciclo do banco" (C-22): ciclo de 3 semanas de 05/10 a 25/10, com início e fim dentro
     * do mês da captura, para provar a moldura (colchete) na cor do ciclo. Só aqui: `calendario()` não muda.
     */
    fun calendarioCiclo() = calendario().copy(
        resumoPorCiclo = true,
        versaoCiclo = VersaoJornada(
            id = 1L,
            empregoId = 1L,
            dataInicio = LocalDate.of(2026, 1, 1),
            bancoHorasHabilitado = true,
            periodoBancoSemanas = 3,
            dataInicioCicloBancoAtual = LocalDate.of(2026, 10, 5),
        ),
        periodoDoResumo = PeriodoHistorico(LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 25), DIA_FECHAMENTO_CICLO),
    )

    fun lista() = base().copy(visualizacaoCalendario = false)

    /**
     * Lista com os casos do PR (d): feriado com pontos (16), férias (20 e 21), falta injustificada (22),
     * Finados (24) e o feriado sem pontos (12), com o período do resumo de 11/10 a 10/11 para ter dias
     * dentro (barra lateral) e fora (9 e 10) dele. Só aqui: `lista()` e as demais capturas não mudam.
     */
    fun listaComCategorias() = lista().copy(
        // Poucos dias, em ordem: 9 e 10 (fora do período), 12 (feriado sem pontos), 16 (feriado com pontos),
        // 20 e 21 (férias), 22 (falta) e 24 (Finados): tudo cabe na primeira tela da captura.
        diasHistorico = listOf(
            diaCompleto(9), diaIncompleto(10), diaFeriado(12), diaFeriadoComPontos(16),
            diaFerias(20), diaFerias(21), diaFaltaInjustificada(22), diaFinados(24),
        ),
        diaInicioFechamento = 11,
        periodoDoResumo = PeriodoHistorico(LocalDate.of(2026, 10, 11), LocalDate.of(2026, 11, 10), 11),
    )

    /**
     * Calendário com janela de setembro a novembro, mês de RH a partir do dia 11 e o dia à vista em
     * 15/11 (rolado para baixo): o cabeçalho fixo deve descrever 11/11 a 10/12, não setembro.
     */
    fun janelaRolada() = calendario().copy(
        janelaPedida = JanelaMeses(YearMonth.of(2026, 9), YearMonth.of(2026, 11)),
        janelaRecebida = JanelaMeses(YearMonth.of(2026, 9), YearMonth.of(2026, 11)),
        diaInicioFechamento = 11,
        diaVisivel = LocalDate.of(2026, 11, 15),
        // Resumo do mês de RH à vista (11/11 a 10/12, ainda não começado): só a meta prevista.
        periodoDoResumo = PeriodoHistorico(LocalDate.of(2026, 11, 11), LocalDate.of(2026, 12, 10), 11),
        resumoPeriodo = ResumoPeriodo(diasUteis = 21, totalHorasUteisMinutos = 21 * 480, totalDiasPeriodo = 30),
    )

    /** Lista só com o feriado do dia 12 (controle de ativar/desativar) e um feriado inativo no fim. */
    fun listaComFeriados(): HistoryUiState {
        val inativo = Feriado(
            id = 2L, nome = "Dia de Finados (desativado)", tipo = TipoFeriado.NACIONAL,
            recorrencia = RecorrenciaFeriado.UNICO, dataEspecifica = LocalDate.of(2026, 10, 20),
            anoReferencia = 2026, ativo = false
        )
        return lista().copy(
            diasHistorico = listOf(diaFeriado(12)),
            todosFeriados = listOf(inativo),
            resumoPeriodo = RESUMO.copy(quantidadeFeriados = 1)
        )
    }

    fun vazio() = base().copy(diasHistorico = emptyList())

    /**
     * Painel do dia com várias ações (Task 11b): dia 12 com pontos, feriado e ausência, para mostrar
     * "Corrigir ponto" em destaque e as edições como botões secundários.
     */
    fun painelComVariasAcoes(): HistoryUiState {
        val base = diaCompleto(12).resumoCompleto
        val dia = InfoDiaHistorico(
            resumoCompleto = base.copy(feriado = diaFeriado(12).feriado, ausencias = diaAusencia(6).ausencias)
        )
        return calendario().copy(
            diasHistorico = mes().map { if (it.data == dia.data) dia else it },
            diaAberto = dia.data,
        )
    }

    /** Dia sem pontos com feriado ativo e ausência: editar feriado/ausência e, por último, registrar ponto. */
    fun painelSemPontosComFeriadoEAusencia(): HistoryUiState {
        val base = diaAusencia(6).resumoCompleto
        val dia = InfoDiaHistorico(resumoCompleto = base.copy(feriado = diaFeriado(12).feriado))
        return calendario().copy(
            diasHistorico = mes().map { if (it.data == dia.data) dia else it },
            diaAberto = dia.data,
        )
    }

    /** Sem emprego ativo (Task 11b): estado de orientação, sem cabeçalho nem FAB. */
    fun semEmprego() = base().copy(
        nomeEmprego = null,
        apelidoEmprego = null,
        diasHistorico = emptyList(),
        resumoPeriodo = ResumoPeriodo(),
        semEmprego = true,
    )

    /** Falha de carga sem dados na tela (Task 11b): estado de erro com "Tentar de novo". */
    fun erro() = base().copy(
        diasHistorico = emptyList(),
        erroCarga = "Não foi possível carregar o histórico. Tente novamente; se continuar, reinicie o app.",
    )

    /** Falha ao ampliar a janela com dias já na tela (review do PR #100): faixa de erro com "Tentar de novo". */
    fun erroComRegistros() = calendario().copy(
        erroCarga = "Não foi possível carregar o histórico. Tente novamente; se continuar, reinicie o app.",
    )

    /** Resumo do mês de RH visível falhou (review do PR #100, item B): o resumo ainda é de setembro. */
    fun erroNoResumo() = calendario().copy(
        periodoDoResumo = PeriodoHistorico(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), 1),
        erroResumo = true,
    )

    /** Lista filtrada por Feriados (1 dia) cuja rolagem bateu o limite: rodapé "Carregar mais" (Task 11b). */
    /** Chegou ao limite da admissão (05/10/2026): o mês anterior é o último carregável e mostra o aviso de início. */
    private fun noInicioDoHistorico(estado: HistoryUiState) = estado.copy(
        janelaPedida = estado.janelaPedida.copy(maisAntigo = YearMonth.of(2026, 9)),
        janelaRecebida = estado.janelaRecebida.copy(maisAntigo = YearMonth.of(2026, 9)),
        mesMaisAntigoPermitido = YearMonth.of(2026, 9),
        dataAdmissao = LocalDate.of(2026, 10, 5)
    )

    fun calendarioInicioHistorico() = noInicioDoHistorico(calendario())

    /** Poucos dias, para o aviso (no fim da lista) caber na tela da captura. */
    fun listaInicioHistorico() = noInicioDoHistorico(lista()).let { it.copy(diasHistorico = it.diasHistorico.take(3)) }

    /** Fonte grande cai na lista; poucos dias para o aviso do fim aparecer. */
    fun calendarioInicioHistoricoFonteGrande() = listaInicioHistorico().copy(visualizacaoCalendario = true)

    fun listaFiltroEsgotado() = lista().copy(filtrosAtivos = setOf(FiltroHistorico.FERIADOS))

    /** Lista com filtro de Feriados que não casa nenhum dia da janela (sem o feriado do dia 12); há meses anteriores a carregar. */
    fun listaFiltroSemResultado() = lista().copy(
        filtrosAtivos = setOf(FiltroHistorico.FERIADOS),
        diasHistorico = mes().filter { it.data.dayOfMonth != 12 },
        mesMaisAntigoPermitido = YearMonth.of(2025, 1),
        // Janela assentada (sem carga em voo): só o mês de outubro foi recebido.
        janelaRecebida = JanelaMeses(YearMonth.of(2026, 10), YearMonth.of(2026, 10)),
    )

    /** Filtro sem nenhum dia na janela e falha de carga ao mesmo tempo: só o banner de erro, sem "Nenhum resultado". */
    fun listaFiltroSemResultadoComErro() = listaFiltroSemResultado().copy(
        erroCarga = "Não foi possível carregar o histórico. Tente novamente; se continuar, reinicie o app.",
    )

    fun carregando() = base().copy(diasHistorico = emptyList(), isLoading = true)
}
