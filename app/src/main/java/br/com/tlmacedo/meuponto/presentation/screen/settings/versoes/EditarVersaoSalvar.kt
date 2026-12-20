package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.AtualizarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.CriarVersaoJornadaUseCase

/*
 * Montagem dos parâmetros de gravação da versão a partir do estado atual da tela (todas as seções de uma vez),
 * fora do ViewModel para não inflar o arquivo. Só é chamada com o estado válido (`podeSalvar`).
 */

/** Parâmetros de CRIAÇÃO: o estado atual completo mais os horários padrão. */
internal fun EditarVersaoUiState.paramsParaCriar(): CriarVersaoJornadaUseCase.Params =
    CriarVersaoJornadaUseCase.Params(
        dataInicio = dataInicio,
        dataFim = dataFim,
        descricao = descricao.ifBlank { null },
        vigente = vigente,
        jornadaMaximaDiariaMinutos = jornadaMaximaDiariaMinutos,
        excedenteJornadaNaoContabilizaBanco = excedenteJornadaNaoContabilizaBanco,
        intervaloMinimoInterjornadaMinutos = intervaloMinimoInterjornadaMinutos,
        intervaloMinimoAlmocoMinutos = intervaloMinimoAlmocoMinutos,
        intervaloMinimoDescansoMinutos = intervaloMinimoDescansoMinutos,
        toleranciaRetornoIntervaloMinutos = toleranciaRetornoIntervaloMinutos,
        toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo,
        turnoMaximoMinutos = turnoMaximoMinutos,
        cargaHorariaDiariaMinutos = cargaHorariaDiariaMinutos,
        acrescimoMinutosDiasPontes = acrescimoMinutosDiasPontes,
        cargaHorariaSemanalMinutos = cargaHorariaSemanalMinutos,
        primeiroDiaSemana = primeiroDiaSemana,
        diaInicioFechamentoRH = diaInicioFechamentoRH,
        zerarSaldoSemanal = zerarSaldoSemanal,
        zerarSaldoPeriodoRH = zerarSaldoPeriodoRH,
        ocultarSaldoTotal = ocultarSaldoTotal,
        bancoHorasHabilitado = bancoHorasHabilitado,
        periodoBancoDias = periodoBancoDias,
        periodoBancoSemanas = periodoBancoSemanas,
        periodoBancoMeses = periodoBancoMeses,
        periodoBancoAnos = periodoBancoAnos,
        dataInicioCicloBancoAtual = dataInicioCicloBancoAtual,
        diasUteisLembreteFechamento = diasUteisLembreteFechamento,
        habilitarSugestaoAjuste = habilitarSugestaoAjuste,
        zerarBancoAntesPeriodo = zerarBancoAntesPeriodo,
        exigeJustificativaInconsistencia = exigeJustificativaInconsistencia,
        criarHorariosPadrao = true
    ).comExtras(this)

/**
 * Parâmetros de EDIÇÃO: o estado atual COMPLETO de todas as seções. Uma única chamada de atualização grava tudo,
 * por isso salvar não depende de salvar seção por seção.
 */
internal fun EditarVersaoUiState.paramsParaAtualizar(): AtualizarVersaoJornadaUseCase.Params =
    AtualizarVersaoJornadaUseCase.Params(
        versaoId = versaoId!!,
        dataInicio = dataInicio,
        dataFim = dataFim,
        descricao = descricao.ifBlank { null },
        vigente = vigente,
        jornadaMaximaDiariaMinutos = jornadaMaximaDiariaMinutos,
        excedenteJornadaNaoContabilizaBanco = excedenteJornadaNaoContabilizaBanco,
        intervaloMinimoInterjornadaMinutos = intervaloMinimoInterjornadaMinutos,
        intervaloMinimoAlmocoMinutos = intervaloMinimoAlmocoMinutos,
        intervaloMinimoDescansoMinutos = intervaloMinimoDescansoMinutos,
        toleranciaRetornoIntervaloMinutos = toleranciaRetornoIntervaloMinutos,
        toleranciaAplicadaPrimeiroIntervalo = toleranciaAplicadaPrimeiroIntervalo,
        turnoMaximoMinutos = turnoMaximoMinutos,
        cargaHorariaDiariaMinutos = cargaHorariaDiariaMinutos,
        acrescimoMinutosDiasPontes = acrescimoMinutosDiasPontes,
        cargaHorariaSemanalMinutos = cargaHorariaSemanalMinutos,
        primeiroDiaSemana = primeiroDiaSemana,
        diaInicioFechamentoRH = diaInicioFechamentoRH,
        zerarSaldoSemanal = zerarSaldoSemanal,
        zerarSaldoPeriodoRH = zerarSaldoPeriodoRH,
        ocultarSaldoTotal = ocultarSaldoTotal,
        bancoHorasHabilitado = bancoHorasHabilitado,
        periodoBancoDias = periodoBancoDias,
        periodoBancoSemanas = periodoBancoSemanas,
        periodoBancoMeses = periodoBancoMeses,
        periodoBancoAnos = periodoBancoAnos,
        dataInicioCicloBancoAtual = dataInicioCicloBancoAtual,
        diasUteisLembreteFechamento = diasUteisLembreteFechamento,
        habilitarSugestaoAjuste = habilitarSugestaoAjuste,
        zerarBancoAntesPeriodo = zerarBancoAntesPeriodo,
        exigeJustificativaInconsistencia = exigeJustificativaInconsistencia
    ).comExtras(this)
