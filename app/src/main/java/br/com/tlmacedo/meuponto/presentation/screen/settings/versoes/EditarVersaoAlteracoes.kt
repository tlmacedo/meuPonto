package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import androidx.annotation.PluralsRes
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import android.content.res.Resources
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import br.com.tlmacedo.meuponto.presentation.components.campos.FormatoCampos
import java.time.LocalTime
import java.util.Locale
import br.com.tlmacedo.meuponto.R

/*
 * Alterações não salvas da edição de versão (padrão de salvar, C-92): quais campos mudaram em relação ao que está
 * salvo (os `original*` do estado), quantas alterações há (total e por seção) e o valor anterior de cada campo, já
 * formatado para a marca "antes X". Também o "descartar", que volta tudo ao original. Fora do UiState e do
 * ViewModel para não inflar os arquivos.
 */

/**
 * Campos que o usuário vê e edita na tela, cada um contando UMA alteração (o ciclo do banco são quatro
 * propriedades mas um campo; horas e minutos do saldo inicial são um campo só). Propriedades sem campo na tela
 * (zerar saldo semanal, lembrete de fechamento, zerar banco antes do período, carga semanal) não entram na conta.
 */
enum class CampoVersao(val secao: SecaoVersao) {
    DESCRICAO(SecaoVersao.VIGENCIA_IDENTIFICACAO),
    DATA_INICIO(SecaoVersao.VIGENCIA_IDENTIFICACAO),
    DATA_FIM(SecaoVersao.VIGENCIA_IDENTIFICACAO),

    CARGA_DIARIA(SecaoVersao.JORNADA_CARGA),
    ACRESCIMO_DIAS_PONTE(SecaoVersao.JORNADA_CARGA),
    INTERVALO_ALMOCO(SecaoVersao.JORNADA_CARGA),
    INTERVALO_DESCANSO(SecaoVersao.JORNADA_CARGA),
    TOLERANCIA_RETORNO(SecaoVersao.JORNADA_CARGA),
    TOLERANCIA_SO_PRIMEIRO(SecaoVersao.JORNADA_CARGA),
    JORNADA_MAXIMA(SecaoVersao.JORNADA_CARGA),
    EXCEDENTE_PAGO(SecaoVersao.JORNADA_CARGA),
    INTERJORNADA(SecaoVersao.JORNADA_CARGA),
    TURNO_MAXIMO(SecaoVersao.JORNADA_CARGA),

    DIA_INICIO_RH(SecaoVersao.FECHAMENTO_SALDO),
    PRIMEIRO_DIA_SEMANA(SecaoVersao.FECHAMENTO_SALDO),
    ZERAR_SALDO_RH(SecaoVersao.FECHAMENTO_SALDO),
    OCULTAR_SALDO(SecaoVersao.FECHAMENTO_SALDO),

    BANCO_HABILITADO(SecaoVersao.BANCO_HORAS),
    CICLO_BANCO(SecaoVersao.BANCO_HORAS),
    INICIO_CICLO(SecaoVersao.BANCO_HORAS),
    SUGESTAO_AJUSTE(SecaoVersao.BANCO_HORAS),
    SALDO_INICIAL_TIPO(SecaoVersao.BANCO_HORAS),
    SALDO_INICIAL_DURACAO(SecaoVersao.BANCO_HORAS),

    EXIGE_JUSTIFICATIVA(SecaoVersao.VALIDACAO),

    MODO_LIMITE(SecaoVersao.HORAS_EXTRAS_NOTURNO),
    NOTURNO_INICIO(SecaoVersao.HORAS_EXTRAS_NOTURNO),
    NOTURNO_FIM(SecaoVersao.HORAS_EXTRAS_NOTURNO),
    HORA_NOTURNA(SecaoVersao.HORAS_EXTRAS_NOTURNO),
    DIVISOR_HORA_MENSAL(SecaoVersao.HORAS_EXTRAS_NOTURNO),
    ADICIONAL_HORA_EXTRA(SecaoVersao.HORAS_EXTRAS_NOTURNO),
    ADICIONAL_NOTURNO(SecaoVersao.HORAS_EXTRAS_NOTURNO),
}

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Rótulo do ciclo do banco ("1 Ano", "3 Meses"…) a partir das quatro propriedades de período. */
internal fun rotuloDoCiclo(resources: Resources, dias: Int, semanas: Int, meses: Int, anos: Int): String {
    fun plural(@PluralsRes id: Int, n: Int) = resources.getQuantityString(id, formaPlural(n), n)
    return when {
        anos > 0 -> plural(R.plurals.config_anos, anos)
        meses > 0 -> plural(R.plurals.config_meses, meses)
        semanas > 0 -> plural(R.plurals.config_semanas, semanas)
        dias > 0 -> plural(R.plurals.config_quantidade_dias, dias)
        else -> resources.getString(R.string.config_nao_definido_2)
    }
}

/** Verdadeiro se o [campo] difere do valor salvo. Em criação nada é "alteração" (não há o que comparar). */
fun EditarVersaoUiState.alterado(campo: CampoVersao): Boolean {
    if (isNovaVersao) return false
    return when (campo) {
        CampoVersao.DESCRICAO -> descricao != originalDescricao
        CampoVersao.DATA_INICIO -> dataInicio != originalDataInicio
        CampoVersao.DATA_FIM -> dataFim != originalDataFim
        CampoVersao.CARGA_DIARIA -> cargaHorariaDiariaMinutos != originalCargaHorariaDiariaMinutos
        CampoVersao.ACRESCIMO_DIAS_PONTE -> acrescimoMinutosDiasPontes != originalAcrescimoMinutosDiasPontes
        CampoVersao.INTERVALO_ALMOCO -> intervaloMinimoAlmocoMinutos != originalIntervaloMinimoAlmocoMinutos
        CampoVersao.INTERVALO_DESCANSO -> intervaloMinimoDescansoMinutos != originalIntervaloMinimoDescansoMinutos
        CampoVersao.TOLERANCIA_RETORNO -> toleranciaRetornoIntervaloMinutos != originalToleranciaRetornoIntervaloMinutos
        CampoVersao.TOLERANCIA_SO_PRIMEIRO -> toleranciaAplicadaPrimeiroIntervalo != originalToleranciaAplicadaPrimeiroIntervalo
        CampoVersao.JORNADA_MAXIMA -> jornadaMaximaDiariaMinutos != originalJornadaMaximaDiariaMinutos
        CampoVersao.EXCEDENTE_PAGO -> excedenteJornadaNaoContabilizaBanco != originalExcedenteJornadaNaoContabilizaBanco
        CampoVersao.INTERJORNADA -> intervaloMinimoInterjornadaMinutos != originalIntervaloMinimoInterjornadaMinutos
        CampoVersao.TURNO_MAXIMO -> turnoMaximoMinutos != originalTurnoMaximoMinutos
        // Pelo texto digitado: vazio ou fora de 1 a 28 também é alteração (e bloqueia o salvar com erro no campo).
        CampoVersao.DIA_INICIO_RH -> diaInicioFechamentoTexto.toIntOrNull() != originalDiaInicioFechamentoRH
        CampoVersao.PRIMEIRO_DIA_SEMANA -> primeiroDiaSemana != originalPrimeiroDiaSemana
        CampoVersao.ZERAR_SALDO_RH -> zerarSaldoPeriodoRH != originalZerarSaldoPeriodoRH
        CampoVersao.OCULTAR_SALDO -> ocultarSaldoTotal != originalOcultarSaldoTotal
        CampoVersao.BANCO_HABILITADO -> bancoHorasHabilitado != originalBancoHorasHabilitado
        CampoVersao.CICLO_BANCO ->
            periodoBancoDias != originalPeriodoBancoDias || periodoBancoSemanas != originalPeriodoBancoSemanas ||
                periodoBancoMeses != originalPeriodoBancoMeses || periodoBancoAnos != originalPeriodoBancoAnos
        CampoVersao.INICIO_CICLO -> dataInicioCicloBancoAtual != originalDataInicioCicloBancoAtual
        CampoVersao.SUGESTAO_AJUSTE -> habilitarSugestaoAjuste != originalHabilitarSugestaoAjuste
        CampoVersao.SALDO_INICIAL_TIPO -> saldoInicialIsCredito != originalSaldoInicialIsCredito
        CampoVersao.SALDO_INICIAL_DURACAO ->
            saldoInicialHoras * 60 + saldoInicialMinutos != originalSaldoInicialHoras * 60 + originalSaldoInicialMinutos
        CampoVersao.EXIGE_JUSTIFICATIVA -> exigeJustificativaInconsistencia != originalExigeJustificativaInconsistencia
        CampoVersao.MODO_LIMITE -> modoLimiteExcedente != originalModoLimiteExcedente
        CampoVersao.NOTURNO_INICIO -> noturnoInicioMin != originalNoturnoInicioMin
        CampoVersao.NOTURNO_FIM -> noturnoFimMin != originalNoturnoFimMin
        CampoVersao.HORA_NOTURNA -> horaNoturnaSegundos != originalHoraNoturnaSegundos
        CampoVersao.DIVISOR_HORA_MENSAL -> divisorHoraMensal != originalDivisorHoraMensal
        CampoVersao.ADICIONAL_HORA_EXTRA -> adicionalHoraExtraPercentual != originalAdicionalHoraExtraPercentual
        CampoVersao.ADICIONAL_NOTURNO -> adicionalNoturnoPercentual != originalAdicionalNoturnoPercentual
    }
}

/** Total de alterações não salvas da tela (um campo = uma alteração). */
val EditarVersaoUiState.totalAlteracoes: Int
    get() = CampoVersao.entries.count { alterado(it) }

/** Alterações não salvas de uma seção (o contador do cabeçalho da seção). */
fun EditarVersaoUiState.alteracoesDaSecao(secao: SecaoVersao): Int =
    CampoVersao.entries.count { it.secao == secao && alterado(it) }

/** Há alguma alteração não salva (mostra a barra de salvar e dispara o aviso ao sair). */
val EditarVersaoUiState.temAlteracoes: Boolean get() = totalAlteracoes > 0

/**
 * Valor SALVO do [campo], formatado como o próprio campo o exibe, para a marca "antes X"; nulo quando o campo não
 * foi alterado (sem marca). [locale] segue o idioma dos campos (datas e horas).
 */
fun EditarVersaoUiState.valorAnterior(resources: Resources, campo: CampoVersao, locale: Locale = PT_BR): String? {
    if (!alterado(campo)) return null
    fun minutos(m: Int) = FormatoCampos.formatarDuracao(m.toLong())
    fun ligado(b: Boolean) = resources.getString(if (b) R.string.config_ligado_minusculo else R.string.config_desligado_minusculo)
    return when (campo) {
        CampoVersao.DESCRICAO -> originalDescricao.ifBlank { resources.getString(R.string.config_vazio) }
        CampoVersao.DATA_INICIO -> FormatoCampos.formatarData(originalDataInicio, locale)
        CampoVersao.DATA_FIM -> originalDataFim?.let { FormatoCampos.formatarData(it, locale) } ?: resources.getString(R.string.config_indefinida)
        CampoVersao.CARGA_DIARIA -> minutos(originalCargaHorariaDiariaMinutos)
        CampoVersao.ACRESCIMO_DIAS_PONTE -> minutos(originalAcrescimoMinutosDiasPontes)
        CampoVersao.INTERVALO_ALMOCO -> minutos(originalIntervaloMinimoAlmocoMinutos)
        CampoVersao.INTERVALO_DESCANSO -> minutos(originalIntervaloMinimoDescansoMinutos)
        CampoVersao.TOLERANCIA_RETORNO -> minutos(originalToleranciaRetornoIntervaloMinutos)
        CampoVersao.TOLERANCIA_SO_PRIMEIRO -> ligado(originalToleranciaAplicadaPrimeiroIntervalo)
        CampoVersao.JORNADA_MAXIMA -> minutos(originalJornadaMaximaDiariaMinutos)
        CampoVersao.EXCEDENTE_PAGO -> ligado(originalExcedenteJornadaNaoContabilizaBanco)
        CampoVersao.INTERJORNADA -> minutos(originalIntervaloMinimoInterjornadaMinutos)
        CampoVersao.TURNO_MAXIMO -> minutos(originalTurnoMaximoMinutos)
        CampoVersao.DIA_INICIO_RH -> originalDiaInicioFechamentoRH.toString()
        CampoVersao.PRIMEIRO_DIA_SEMANA -> resources.getString(originalPrimeiroDiaSemana.rotuloRes())
        CampoVersao.ZERAR_SALDO_RH -> ligado(originalZerarSaldoPeriodoRH)
        CampoVersao.OCULTAR_SALDO -> ligado(originalOcultarSaldoTotal)
        CampoVersao.BANCO_HABILITADO -> ligado(originalBancoHorasHabilitado)
        CampoVersao.CICLO_BANCO -> rotuloDoCiclo(
            resources, originalPeriodoBancoDias, originalPeriodoBancoSemanas, originalPeriodoBancoMeses, originalPeriodoBancoAnos
        )
        CampoVersao.INICIO_CICLO -> originalDataInicioCicloBancoAtual?.let { FormatoCampos.formatarData(it, locale) } ?: resources.getString(R.string.config_nao_definido)
        CampoVersao.SUGESTAO_AJUSTE -> ligado(originalHabilitarSugestaoAjuste)
        CampoVersao.SALDO_INICIAL_TIPO -> if (originalSaldoInicialIsCredito) resources.getString(R.string.config_credito_2) else resources.getString(R.string.config_debito_2)
        CampoVersao.SALDO_INICIAL_DURACAO -> FormatoCampos.formatarDuracao(
            (originalSaldoInicialHoras * 60 + originalSaldoInicialMinutos).toLong()
        )
        CampoVersao.EXIGE_JUSTIFICATIVA -> ligado(originalExigeJustificativaInconsistencia)
        CampoVersao.MODO_LIMITE ->
            if (originalModoLimiteExcedente == ModoLimiteExcedente.GLOBAL) resources.getString(R.string.config_unico_por_dia) else resources.getString(R.string.config_por_categoria)
        CampoVersao.NOTURNO_INICIO -> FormatoCampos.formatarHora(horaDoDia(originalNoturnoInicioMin), locale)
        CampoVersao.NOTURNO_FIM -> FormatoCampos.formatarHora(horaDoDia(originalNoturnoFimMin), locale)
        CampoVersao.HORA_NOTURNA -> FormatoCampos.formatarMinutosSegundos(originalHoraNoturnaSegundos)
        CampoVersao.DIVISOR_HORA_MENSAL -> originalDivisorHoraMensal.toString()
        CampoVersao.ADICIONAL_HORA_EXTRA -> originalAdicionalHoraExtraPercentual.toString()
        CampoVersao.ADICIONAL_NOTURNO -> originalAdicionalNoturnoPercentual.toString()
    }
}

/** Minutos do dia (0..1439) como hora; valores fora da faixa são ajustados. */
internal fun horaDoDia(minutosDoDia: Int): LocalTime =
    LocalTime.of((minutosDoDia / 60).coerceIn(0, 23), (minutosDoDia % 60).coerceIn(0, 59))

/**
 * Descartar: devolve todos os campos editáveis ao valor salvo (os `original*`), inclusive os textos digitados.
 * Não toca em identificação, seção aberta nem nos originais; o estado volta a ter zero alterações.
 */
fun EditarVersaoUiState.descartado(): EditarVersaoUiState = copy(
    descricao = originalDescricao,
    dataInicio = originalDataInicio,
    dataFim = originalDataFim,
    jornadaMaximaDiariaMinutos = originalJornadaMaximaDiariaMinutos,
    excedenteJornadaNaoContabilizaBanco = originalExcedenteJornadaNaoContabilizaBanco,
    intervaloMinimoInterjornadaMinutos = originalIntervaloMinimoInterjornadaMinutos,
    intervaloMinimoAlmocoMinutos = originalIntervaloMinimoAlmocoMinutos,
    intervaloMinimoDescansoMinutos = originalIntervaloMinimoDescansoMinutos,
    toleranciaRetornoIntervaloMinutos = originalToleranciaRetornoIntervaloMinutos,
    toleranciaAplicadaPrimeiroIntervalo = originalToleranciaAplicadaPrimeiroIntervalo,
    turnoMaximoMinutos = originalTurnoMaximoMinutos,
    cargaHorariaDiariaMinutos = originalCargaHorariaDiariaMinutos,
    acrescimoMinutosDiasPontes = originalAcrescimoMinutosDiasPontes,
    cargaHorariaSemanalMinutos = originalCargaHorariaSemanalMinutos,
    primeiroDiaSemana = originalPrimeiroDiaSemana,
    diaInicioFechamentoRH = originalDiaInicioFechamentoRH,
    diaInicioFechamentoTexto = originalDiaInicioFechamentoRH.toString(),
    zerarSaldoSemanal = originalZerarSaldoSemanal,
    zerarSaldoPeriodoRH = originalZerarSaldoPeriodoRH,
    ocultarSaldoTotal = originalOcultarSaldoTotal,
    bancoHorasHabilitado = originalBancoHorasHabilitado,
    periodoBancoDias = originalPeriodoBancoDias,
    periodoBancoSemanas = originalPeriodoBancoSemanas,
    periodoBancoMeses = originalPeriodoBancoMeses,
    periodoBancoAnos = originalPeriodoBancoAnos,
    dataInicioCicloBancoAtual = originalDataInicioCicloBancoAtual,
    diasUteisLembreteFechamento = originalDiasUteisLembreteFechamento,
    habilitarSugestaoAjuste = originalHabilitarSugestaoAjuste,
    zerarBancoAntesPeriodo = originalZerarBancoAntesPeriodo,
    saldoInicialHoras = originalSaldoInicialHoras,
    saldoInicialMinutos = originalSaldoInicialMinutos,
    saldoInicialIsCredito = originalSaldoInicialIsCredito,
    exigeJustificativaInconsistencia = originalExigeJustificativaInconsistencia,
    modoLimiteExcedente = originalModoLimiteExcedente,
    noturnoInicioMin = originalNoturnoInicioMin,
    noturnoFimMin = originalNoturnoFimMin,
    horaNoturnaSegundos = originalHoraNoturnaSegundos,
    divisorHoraMensalTexto = originalDivisorHoraMensal.toString(),
    adicionalHoraExtraTexto = originalAdicionalHoraExtraPercentual.toString(),
    adicionalNoturnoTexto = originalAdicionalNoturnoPercentual.toString(),
)

/** [valorAnterior] no idioma dos campos da tela (datas e horas); para uso dentro das seções. */
@androidx.compose.runtime.Composable
internal fun EditarVersaoUiState.anterior(campo: CampoVersao): String? =
    valorAnterior(androidx.compose.ui.platform.LocalContext.current.resources, campo, br.com.tlmacedo.meuponto.presentation.components.campos.localeDosCampos())
