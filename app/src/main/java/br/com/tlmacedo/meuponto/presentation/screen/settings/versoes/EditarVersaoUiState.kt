package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.LimitesSimulacao
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Estado da tela de edição de versão de jornada.
 */
data class EditarVersaoUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isNovaVersao: Boolean = true,
    val empregoId: Long = 0L,
    val empregoApelido: String? = null,
    val empregoLogo: String? = null,
    val versaoId: Long? = null,
    val descricao: String = "",
    val dataInicio: LocalDate = LocalDate.now(),
    val dataFim: LocalDate? = null,
    val numeroVersao: Int = 1,
    val vigente: Boolean = false,
    val jornadaMaximaDiariaMinutos: Int = 600,
    val excedenteJornadaNaoContabilizaBanco: Boolean = false,
    val intervaloMinimoInterjornadaMinutos: Int = 660,
    val intervaloMinimoAlmocoMinutos: Int = 60,
    val intervaloMinimoDescansoMinutos: Int = 15,
    val toleranciaRetornoIntervaloMinutos: Int = 5,
    val toleranciaAplicadaPrimeiroIntervalo: Boolean = true,
    val turnoMaximoMinutos: Int = 360,

    // Carga horária
    val cargaHorariaDiariaMinutos: Int = 480,
    val acrescimoMinutosDiasPontes: Int = 12,
    val cargaHorariaSemanalMinutos: Int = 2460,

    // Período/Saldo
    val primeiroDiaSemana: DiaSemana = DiaSemana.SEGUNDA,
    val diaInicioFechamentoRH: Int = 1,
    val zerarSaldoSemanal: Boolean = false,
    val zerarSaldoPeriodoRH: Boolean = false,
    val ocultarSaldoTotal: Boolean = false,

    // Banco de Horas
    val bancoHorasHabilitado: Boolean = false,
    val periodoBancoDias: Int = 0,
    val periodoBancoSemanas: Int = 0,
    val periodoBancoMeses: Int = 0,
    val periodoBancoAnos: Int = 0,
    val dataInicioCicloBancoAtual: LocalDate? = null,
    val diasUteisLembreteFechamento: Int = 3,
    val habilitarSugestaoAjuste: Boolean = false,
    val zerarBancoAntesPeriodo: Boolean = false,

    // Saldo Inicial de Banco de Horas
    val saldoInicialHoras: Int = 0,
    val saldoInicialMinutos: Int = 0,
    val saldoInicialIsCredito: Boolean = true,

    // Validação
    val exigeJustificativaInconsistencia: Boolean = false,

    // Horas extras e noturno (CHM-20261130-3F748AF8)
    val modoLimiteExcedente: ModoLimiteExcedente = ModoLimiteExcedente.GLOBAL,
    val noturnoInicioMin: Int = 1320,
    val noturnoFimMin: Int = 300,
    val horaNoturnaSegundos: Int = 3150,
    // Texto digitado; o valor numérico é derivado (nulo quando não numérico)
    val divisorHoraMensalTexto: String = LimitesSimulacao.DIVISOR_PADRAO.toString(),
    val adicionalHoraExtraTexto: String = LimitesSimulacao.ADICIONAL_HORA_EXTRA_PADRAO.toString(),
    val adicionalNoturnoTexto: String = LimitesSimulacao.ADICIONAL_NOTURNO_PADRAO.toString(),

    val horarios: List<HorarioDiaSemana> = emptyList(),
    val showDataInicioPicker: Boolean = false,
    val showDataFimPicker: Boolean = false,
    val showDataInicioCicloBancoPicker: Boolean = false,
    val secaoExpandida: SecaoVersao? = SecaoVersao.VIGENCIA_IDENTIFICACAO,
    val errorMessage: String? = null,

    // DADOS ORIGINAIS PARA COMPARACAO
    val originalDescricao: String = "",
    val originalDataInicio: LocalDate = LocalDate.now(),
    val originalDataFim: LocalDate? = null,
    val originalJornadaMaximaDiariaMinutos: Int = 600,
    val originalExcedenteJornadaNaoContabilizaBanco: Boolean = false,
    val originalIntervaloMinimoInterjornadaMinutos: Int = 660,
    val originalIntervaloMinimoAlmocoMinutos: Int = 60,
    val originalIntervaloMinimoDescansoMinutos: Int = 15,
    val originalToleranciaRetornoIntervaloMinutos: Int = 5,
    val originalToleranciaAplicadaPrimeiroIntervalo: Boolean = true,
    val originalTurnoMaximoMinutos: Int = 360,
    val originalCargaHorariaDiariaMinutos: Int = 480,
    val originalAcrescimoMinutosDiasPontes: Int = 12,
    val originalCargaHorariaSemanalMinutos: Int = 2460,
    val originalPrimeiroDiaSemana: DiaSemana = DiaSemana.SEGUNDA,
    val originalDiaInicioFechamentoRH: Int = 1,
    val originalZerarSaldoSemanal: Boolean = false,
    val originalZerarSaldoPeriodoRH: Boolean = false,
    val originalOcultarSaldoTotal: Boolean = false,
    val originalBancoHorasHabilitado: Boolean = false,
    val originalPeriodoBancoDias: Int = 0,
    val originalPeriodoBancoSemanas: Int = 0,
    val originalPeriodoBancoMeses: Int = 0,
    val originalPeriodoBancoAnos: Int = 0,
    val originalDataInicioCicloBancoAtual: LocalDate? = null,
    val originalDiasUteisLembreteFechamento: Int = 3,
    val originalHabilitarSugestaoAjuste: Boolean = false,
    val originalZerarBancoAntesPeriodo: Boolean = false,
    val originalSaldoInicialHoras: Int = 0,
    val originalSaldoInicialMinutos: Int = 0,
    val originalSaldoInicialIsCredito: Boolean = true,
    val originalExigeJustificativaInconsistencia: Boolean = false,
    val originalModoLimiteExcedente: ModoLimiteExcedente = ModoLimiteExcedente.GLOBAL,
    val originalNoturnoInicioMin: Int = 1320,
    val originalNoturnoFimMin: Int = 300,
    val originalHoraNoturnaSegundos: Int = 3150,
    val originalDivisorHoraMensal: Int = LimitesSimulacao.DIVISOR_PADRAO,
    val originalAdicionalHoraExtraPercentual: Int = LimitesSimulacao.ADICIONAL_HORA_EXTRA_PADRAO,
    val originalAdicionalNoturnoPercentual: Int = LimitesSimulacao.ADICIONAL_NOTURNO_PADRAO
) {
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    val dataInicioFormatada: String
        get() = dataInicio.format(dateFormatter)

    val dataFimFormatada: String?
        get() = dataFim?.format(dateFormatter)

    val cargaHorariaDiariaFormatada: String
        get() = formatarMinutosEmHoras(cargaHorariaDiariaMinutos)

    val acrescimoMinutosDiasPontesFormatado: String
        get() = formatarMinutosEmHoras(acrescimoMinutosDiasPontes, usarFormatoReduzido = true)

    val turnoMaximoFormatado: String
        get() = formatarMinutosEmHoras(turnoMaximoMinutos)

    val jornadaMaximaFormatada: String
        get() = formatarMinutosEmHoras(jornadaMaximaDiariaMinutos)

    val intervaloInterjornadaFormatado: String
        get() = formatarMinutosEmHoras(intervaloMinimoInterjornadaMinutos)

    val intervaloAlmocoFormatado: String
        get() = formatarMinutosEmHoras(intervaloMinimoAlmocoMinutos, usarFormatoReduzido = true)

    val intervaloDescansoFormatado: String
        get() = formatarMinutosEmHoras(intervaloMinimoDescansoMinutos, usarFormatoReduzido = true)

    val toleranciaRetornoIntervaloFormatada: String
        get() = formatarMinutosEmHoras(
            toleranciaRetornoIntervaloMinutos,
            usarFormatoReduzido = true
        )

    val podeSalvar: Boolean
        get() = !isSaving && empregoId > 0L

    val titulo: String
        get() = if (descricao.isNotBlank()) descricao else "Versão $numeroVersao"

    // MUDANCAS GRANULARES
    val temMudancasVigencia: Boolean = !isNovaVersao && (
            descricao != originalDescricao ||
                    dataInicio != originalDataInicio ||
                    dataFim != originalDataFim
            )

    val temMudancasJornada: Boolean = !isNovaVersao && (
            cargaHorariaDiariaMinutos != originalCargaHorariaDiariaMinutos ||
                    acrescimoMinutosDiasPontes != originalAcrescimoMinutosDiasPontes ||
                    jornadaMaximaDiariaMinutos != originalJornadaMaximaDiariaMinutos ||
                    excedenteJornadaNaoContabilizaBanco != originalExcedenteJornadaNaoContabilizaBanco ||
                    intervaloMinimoAlmocoMinutos != originalIntervaloMinimoAlmocoMinutos ||
                    intervaloMinimoDescansoMinutos != originalIntervaloMinimoDescansoMinutos ||
                    toleranciaRetornoIntervaloMinutos != originalToleranciaRetornoIntervaloMinutos ||
                    toleranciaAplicadaPrimeiroIntervalo != originalToleranciaAplicadaPrimeiroIntervalo ||
                    intervaloMinimoInterjornadaMinutos != originalIntervaloMinimoInterjornadaMinutos ||
                    turnoMaximoMinutos != originalTurnoMaximoMinutos
            )

    val temMudancasFechamento: Boolean = !isNovaVersao && (
            diaInicioFechamentoRH != originalDiaInicioFechamentoRH ||
                    primeiroDiaSemana != originalPrimeiroDiaSemana ||
                    zerarSaldoPeriodoRH != originalZerarSaldoPeriodoRH ||
                    ocultarSaldoTotal != originalOcultarSaldoTotal
            )

    val temMudancasBancoHoras: Boolean = !isNovaVersao && (
            bancoHorasHabilitado != originalBancoHorasHabilitado ||
                    periodoBancoDias != originalPeriodoBancoDias ||
                    periodoBancoSemanas != originalPeriodoBancoSemanas ||
                    periodoBancoMeses != originalPeriodoBancoMeses ||
                    periodoBancoAnos != originalPeriodoBancoAnos ||
                    dataInicioCicloBancoAtual != originalDataInicioCicloBancoAtual ||
                    habilitarSugestaoAjuste != originalHabilitarSugestaoAjuste ||
                    saldoInicialHoras != originalSaldoInicialHoras ||
                    saldoInicialMinutos != originalSaldoInicialMinutos ||
                    saldoInicialIsCredito != originalSaldoInicialIsCredito
            )

    val temMudancasValidacao: Boolean = !isNovaVersao && (
            exigeJustificativaInconsistencia != originalExigeJustificativaInconsistencia
            )

    val temMudancasExtras: Boolean = !isNovaVersao && (
            modoLimiteExcedente != originalModoLimiteExcedente ||
                    noturnoInicioMin != originalNoturnoInicioMin ||
                    noturnoFimMin != originalNoturnoFimMin ||
                    horaNoturnaSegundos != originalHoraNoturnaSegundos ||
                    divisorHoraMensal != originalDivisorHoraMensal ||
                    adicionalHoraExtraPercentual != originalAdicionalHoraExtraPercentual ||
                    adicionalNoturnoPercentual != originalAdicionalNoturnoPercentual
            )

    // HORAS EXTRAS E NOTURNO - VALIDAÇÃO (CHM-20261130-3F748AF8)

    /** Erro do início do período noturno (faixa 00:00 a 23:59), ou nulo se válido. */
    val erroNoturnoInicio: String?
        get() = if (noturnoInicioMin in 0..1439) null else "Informe um horário entre 00:00 e 23:59."

    /** Erro do fim do período noturno (faixa válida e diferente do início), ou nulo. */
    val erroNoturnoFim: String?
        get() = when {
            noturnoFimMin !in 0..1439 -> "Informe um horário entre 00:00 e 23:59."
            noturnoFimMin == noturnoInicioMin -> "O fim deve ser diferente do início."
            else -> null
        }

    /** Erro da duração da hora noturna (1 segundo a 60 minutos), ou nulo se válida. */
    val erroHoraNoturna: String?
        get() = if (horaNoturnaSegundos in 1..3600) null else "A duração deve ficar entre 1 s e 60 min."

    /** Divisor da hora mensal digitado, ou nulo se vazio/não numérico. */
    val divisorHoraMensal: Int? get() = divisorHoraMensalTexto.toIntOrNull()

    /** Adicional de hora extra digitado (%), ou nulo se vazio/não numérico. */
    val adicionalHoraExtraPercentual: Int? get() = adicionalHoraExtraTexto.toIntOrNull()

    /** Adicional noturno digitado (%), ou nulo se vazio/não numérico. */
    val adicionalNoturnoPercentual: Int? get() = adicionalNoturnoTexto.toIntOrNull()

    val erroDivisorHoraMensal: String?
        get() = if (divisorHoraMensal in LimitesSimulacao.FAIXA_DIVISOR) null
        else "Informe um divisor entre ${LimitesSimulacao.DIVISOR_MIN} e ${LimitesSimulacao.DIVISOR_MAX}."

    val erroAdicionalHoraExtra: String?
        get() = if (adicionalHoraExtraPercentual in LimitesSimulacao.FAIXA_PERCENTUAL) null
        else "Informe um percentual entre ${LimitesSimulacao.PERCENTUAL_MIN} e ${LimitesSimulacao.PERCENTUAL_MAX}."

    val erroAdicionalNoturno: String?
        get() = if (adicionalNoturnoPercentual in LimitesSimulacao.FAIXA_PERCENTUAL) null
        else "Informe um percentual entre ${LimitesSimulacao.PERCENTUAL_MIN} e ${LimitesSimulacao.PERCENTUAL_MAX}."

    val extrasValidos: Boolean
        get() = erroNoturnoInicio == null && erroNoturnoFim == null && erroHoraNoturna == null &&
            erroDivisorHoraMensal == null && erroAdicionalHoraExtra == null && erroAdicionalNoturno == null

    // SALDO INICIAL - COMPUTADOS

    /** Total de minutos do saldo inicial (positivo = crédito, negativo = débito). */
    val saldoInicialMinutosTotal: Int
        get() = (saldoInicialHoras * 60 + saldoInicialMinutos)
            .let { if (saldoInicialIsCredito) it else -it }

    /** Verdadeiro se um saldo inicial foi informado (diferente de zero). */
    val temSaldoInicial: Boolean
        get() = saldoInicialHoras > 0 || saldoInicialMinutos > 0

    // BANCO DE HORAS - COMPUTADOS
    val temBancoHoras: Boolean
        get() = bancoHorasHabilitado && (periodoBancoDias > 0 || periodoBancoSemanas > 0 || periodoBancoMeses > 0 || periodoBancoAnos > 0)

    val labelCicloBanco: String
        get() {
            return when {
                periodoBancoAnos > 0 -> if (periodoBancoAnos == 1) "1 Ano" else "$periodoBancoAnos Anos"
                periodoBancoMeses > 0 -> if (periodoBancoMeses == 1) "1 Mês" else "$periodoBancoMeses Meses"
                periodoBancoSemanas > 0 -> if (periodoBancoSemanas == 1) "1 Semana" else "$periodoBancoSemanas Semanas"
                periodoBancoDias > 0 -> if (periodoBancoDias == 1) "1 Dia" else "$periodoBancoDias Dias"
                else -> "Não definido"
            }
        }

    val progressoCicloBanco: Float
        get() {
            return when {
                periodoBancoAnos > 0 -> 20f
                periodoBancoMeses > 0 -> 8f + periodoBancoMeses
                periodoBancoSemanas > 0 -> 5f + periodoBancoSemanas
                periodoBancoDias > 0 -> (periodoBancoDias - 1).toFloat()
                else -> 0f
            }
        }

    val dataFimCicloCalculada: String
        get() {
            if (!temBancoHoras || dataInicioCicloBancoAtual == null) return "—"
            val dataFim = when {
                periodoBancoDias > 0 -> dataInicioCicloBancoAtual.plusDays(periodoBancoDias.toLong())
                    .minusDays(1)

                periodoBancoSemanas > 0 -> dataInicioCicloBancoAtual.plusWeeks(periodoBancoSemanas.toLong())
                    .minusDays(1)

                periodoBancoMeses > 0 -> dataInicioCicloBancoAtual.plusMonths(periodoBancoMeses.toLong())
                    .minusDays(1)

                periodoBancoAnos > 0 -> dataInicioCicloBancoAtual.plusYears(periodoBancoAnos.toLong())
                    .minusDays(1)

                else -> return "—"
            }
            return dataFim.format(dateFormatter)
        }

    val cicloDescricao: String
        get() {
            if (!temBancoHoras || dataInicioCicloBancoAtual == null) return "Não configurado"
            return "${dataInicioCicloBancoAtual.format(dateFormatter)} ~ $dataFimCicloCalculada"
        }

    private fun formatarMinutosEmHoras(minutos: Int, usarFormatoReduzido: Boolean = false): String {
        if (usarFormatoReduzido && minutos < 60) {
            return "${minutos}min"
        }
        val horas = minutos / 60
        val mins = minutos % 60
        return String.format("%02d:%02d", horas, mins)
    }
}
