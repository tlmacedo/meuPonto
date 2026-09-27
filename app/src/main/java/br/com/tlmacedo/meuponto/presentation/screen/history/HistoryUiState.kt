// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Filtros disponíveis para a tela de histórico.
 *
 * @updated 7.8.0 - Adicionado filtro FUTUROS
 */
enum class FiltroHistorico(
    val descricao: String,
    val emoji: String? = null,
    val isSecundario: Boolean = false
) {
    // Filtros principais (chips visíveis)
    TODOS("Todos"),
    UTEIS("Úteis"),
    COMPLETOS("Completos"),
    INCOMPLETOS("Incompletos"),
    COM_PROBLEMAS("Ajustes pendentes"),

    // Filtros secundários (acionados pelo resumo)
    FUTUROS("Futuros", "🔮", true),
    DESCANSO("Folga semanal", "🛋️", true),
    FERIADOS("Feriados", "🎉", true),
    FERIAS("Férias", "🏖️", true),
    FOLGAS("Folgas", "😴", true),
    DAY_OFF("Day-off", "🎁", true),
    ATESTADOS("Atestados", "🏥", true),
    DECLARACOES("Declarações", "📄", true),
    FALTAS("Faltas", "❌", true),

    // Qualquer ausência, sem discriminar subtipo (usado pelo chip "Ausências" do Calendário)
    QUALQUER_AUSENCIA("Ausências", "📋", true),

    // Modos de visualização (mantidos para compatibilidade se usados como filtro)
    LISTA("Lista", "📝"),
    CALENDARIO("Calendário", "📅");

    companion object {
        /** Retorna apenas os filtros principais (para exibir nos chips) */
        val principais: List<FiltroHistorico>
            get() = entries.filter { !it.isSecundario && it != LISTA && it != CALENDARIO }
    }
}

enum class ResumoPeriodoCardItem(val titulo: String) {
    DIAS_UTEIS("Dias úteis"),
    TRABALHADO("Trabalhado"),
    META("Meta"),
    SALDO("Saldo"),
    AUSENCIAS("Ausências"),
    DESCANSO("Descanso"),
    TOLERANCIAS("Tolerâncias"),
    SALDO_INICIAL("Saldo inicial"),
    BANCO_HORAS("Banco de horas")
}

enum class ResumoPeriodoPreset(val titulo: String, val itens: Set<ResumoPeriodoCardItem>) {
    ESSENCIAL(
        "Essencial",
        setOf(
            ResumoPeriodoCardItem.TRABALHADO,
            ResumoPeriodoCardItem.SALDO,
            ResumoPeriodoCardItem.BANCO_HORAS
        )
    ),
    COMPLETO("Completo", ResumoPeriodoCardItem.entries.toSet()),
    FINANCEIRO(
        "Financeiro",
        setOf(
            ResumoPeriodoCardItem.SALDO,
            ResumoPeriodoCardItem.TOLERANCIAS,
            ResumoPeriodoCardItem.SALDO_INICIAL,
            ResumoPeriodoCardItem.BANCO_HORAS
        )
    )
}

/**
 * Representa um período de exibição no histórico.
 */
data class PeriodoHistorico(
    val dataInicio: LocalDate,
    val dataFim: LocalDate,
    val diaInicioFechamento: Int = 1
) {
    val descricaoFormatada: String
        get() = if (diaInicioFechamento == 1) {
            dataInicio.format(DateFormatters.MES_ANO).replaceFirstChar { it.uppercase() }
        } else {
            "${dataInicio.format(DateFormatters.DATA)} a ${dataFim.format(DateFormatters.DATA)}"
        }

    val descricaoCurta: String
        get() {
            val locale = Locale.forLanguageTag("pt-BR")
            return if (diaInicioFechamento == 1) {
                val formatter = DateTimeFormatter.ofPattern("MMM/yyyy", locale)
                dataInicio.format(formatter).replaceFirstChar { it.uppercase() }
            } else {
                "${dataInicio.format(DateFormatters.DATA_CURTA)}-${dataFim.format(DateFormatters.DATA_CURTA)}"
            }
        }

    /** Total de dias no período completo (incluindo futuros) */
    val totalDias: Int
        get() = (dataFim.toEpochDay() - dataInicio.toEpochDay() + 1).toInt()

    /**
     * Total de dias até hoje (excluindo dias futuros).
     * Para períodos passados, retorna o total de dias.
     * Para períodos futuros, retorna 0.
     * Para o período atual, retorna apenas os dias até hoje.
     */
    val totalDiasAteHoje: Int
        get() {
            val hoje = LocalDate.now()
            return when {
                dataInicio.isAfter(hoje) -> 0
                dataFim.isBefore(hoje) || dataFim == hoje -> totalDias
                else -> (hoje.toEpochDay() - dataInicio.toEpochDay() + 1).toInt()
            }
        }

    val contemHoje: Boolean
        get() {
            val hoje = LocalDate.now()
            return !hoje.isBefore(dataInicio) && !hoje.isAfter(dataFim)
        }

    val isFuturo: Boolean get() = dataInicio.isAfter(LocalDate.now())
    val isPassado: Boolean get() = dataFim.isBefore(LocalDate.now())

    companion object {
        fun fromMesCalendario(dataReferencia: LocalDate): PeriodoHistorico {
            return PeriodoHistorico(
                dataInicio = dataReferencia.withDayOfMonth(1),
                dataFim = dataReferencia.withDayOfMonth(dataReferencia.lengthOfMonth()),
                diaInicioFechamento = 1
            )
        }

        fun fromPeriodoRH(dataReferencia: LocalDate, diaInicioFechamento: Int): PeriodoHistorico {
            val diaFechamento = diaInicioFechamento.coerceIn(1, 28)
            if (diaFechamento == 1) return fromMesCalendario(dataReferencia)

            val dataInicio = if (dataReferencia.dayOfMonth >= diaFechamento) {
                dataReferencia.withDayOfMonth(diaFechamento)
            } else {
                dataReferencia.minusMonths(1).withDayOfMonth(diaFechamento)
            }
            val dataFim = dataInicio.plusMonths(1).minusDays(1)

            return PeriodoHistorico(dataInicio, dataFim, diaFechamento)
        }

        fun periodoAtual(diaInicioFechamento: Int = 1) =
            fromPeriodoRH(LocalDate.now(), diaInicioFechamento)
    }

    fun periodoAnterior() = fromPeriodoRH(dataInicio.minusDays(1), diaInicioFechamento)
    fun proximoPeriodo() = fromPeriodoRH(dataFim.plusDays(1), diaInicioFechamento)
}

/**
 * Informações extras de um dia para exibição no histórico.
 */
data class InfoDiaHistorico(
    val resumoCompleto: ResumoDiaCompleto,
    val pendenciaDia: PendenciaDia? = null
) {
    /** Constructor secundário para compatibilidade e criação simplificada */
    constructor(
        resumoDia: ResumoDia,
        ausencias: List<Ausencia> = emptyList(),
        feriado: Feriado? = null
    ) : this(
        resumoCompleto = ResumoDiaCompleto(
            data = resumoDia.data,
            resumoDia = resumoDia,
            ausencias = ausencias,
            feriado = feriado
        )
    )

    // =========================================================================
    // Delegações básicas
    // =========================================================================

    val data: LocalDate
        get() = resumoCompleto.data

    val resumoDia: ResumoDia
        get() = resumoCompleto.resumoDia

    val pontos: List<Ponto>
        get() = resumoCompleto.pontos

    val jornadaCompleta: Boolean
        get() = resumoCompleto.jornadaCompleta

    val horasTrabalhadasMinutos: Int
        get() = resumoCompleto.horasTrabalhadasMinutos

    val saldoDiaMinutos: Int
        get() = resumoCompleto.saldoDiaMinutos

    val tipoAusencia: TipoAusencia?
        get() = resumoCompleto.tipoAusencia

    /**
     * Status do dia. O [ResumoDia] legado só enxerga 4 marcações fixas (entrada, saída almoço,
     * volta, saída) e zera as horas de dias com 2 ou 3 pontos; por isso os status baseados em
     * saldo (positivo, negativo, neutro) são recalculados a partir do [ResumoDiaCompleto], a mesma
     * fonte usada pela lista. Os demais (folga, ausência, sem registro…) continuam vindo do legado.
     */
    val statusDia: StatusDiaResumo
        get() {
            val legado = resumoCompleto.resumoDia.statusDia
            return when (legado) {
                StatusDiaResumo.POSITIVO,
                StatusDiaResumo.NEGATIVO,
                StatusDiaResumo.NEUTRO -> when {
                    saldoDiaMinutos > 0 -> StatusDiaResumo.POSITIVO
                    saldoDiaMinutos < 0 -> StatusDiaResumo.NEGATIVO
                    else -> StatusDiaResumo.NEUTRO
                }

                else -> legado
            }
        }

    /** Horas trabalhadas do dia no formato curto do calendário ("5h19"), da mesma fonte da lista. */
    val horasTrabalhadasFormatadas: String
        get() = formatarHoraCurta(horasTrabalhadasMinutos)

    /** Saldo do dia com sinal ("+0h07", "-2h53"), da mesma fonte da lista. */
    val saldoDiaFormatado: String
        get() = (if (saldoDiaMinutos >= 0) "+" else "-") + formatarHoraCurta(kotlin.math.abs(saldoDiaMinutos))

    private fun formatarHoraCurta(minutos: Int): String =
        "${minutos / 60}h${(minutos % 60).toString().padStart(2, '0')}"

    val temProblemas: Boolean
        get() = resumoCompleto.temProblemas

    val intervalos: List<IntervaloPonto>
        get() = resumoCompleto.intervalos

    val temIntervalo: Boolean
        get() = resumoCompleto.temIntervalo

    // =========================================================================
    // Propriedades calculadas (Delegadas para ResumoDiaCompleto)
    // =========================================================================

    val temFeriado: Boolean
        get() = resumoCompleto.temFeriado

    val feriado: Feriado?
        get() = resumoCompleto.feriado

    val ausencias: List<Ausencia>
        get() = resumoCompleto.ausencias

    val temAusencia: Boolean
        get() = ausencias.isNotEmpty()

    val isFalta: Boolean
        get() = resumoCompleto.isFalta

    val isFerias: Boolean
        get() = resumoCompleto.isFerias

    val isDescanso: Boolean
        get() = resumoCompleto.isDescanso

    val isFolgaSemanal: Boolean
        get() = resumoCompleto.isFolgaSemanal

    val isDiaUtil: Boolean
        get() = resumoCompleto.isDiaUtil

    val isCompleto: Boolean
        get() = resumoCompleto.isCompleto

    val isIncompleto: Boolean
        get() = resumoCompleto.isIncompleto

    val isAutoFilled: Boolean
        get() = resumoCompleto.isAutoFilled

    val declaracoes: List<Ausencia>
        get() = resumoCompleto.declaracoes

    val declaracoesMedicas: List<Ausencia>
        get() = declaracoes.filter { it.tipo == TipoAusencia.Declaracao }

    val abonos: List<Ausencia>
        get() = declaracoes.filter { it.tipo == TipoAusencia.Abono }

    val atestados: List<Ausencia>
        get() = ausencias.filter { it.tipo == TipoAusencia.Atestado }

    val ausenciaPrincipal: Ausencia?
        get() = resumoCompleto.ausenciaPrincipal

    val totalMinutosDeclaracoes: Int
        get() = resumoCompleto.totalMinutosDeclaracoes

    val temDeclaracaoAbonada: Boolean
        get() = totalMinutosDeclaracoes > 0

    val totalComputadoHistoricoMinutos: Int
        get() = horasTrabalhadasMinutos + totalMinutosDeclaracoes

    val jornadaCompletaComAbono: Boolean
        get() = resumoCompleto.cargaHorariaEfetivaMinutos > 0 &&
                totalComputadoHistoricoMinutos >= resumoCompleto.cargaHorariaEfetivaMinutos

    val quantidadeTurnos: Int
        get() = intervalos.size

    val labelComAusenciaParcial: String
        get() = when {
            abonos.isNotEmpty() && declaracoesMedicas.isEmpty() -> "com abono"
            declaracoesMedicas.isNotEmpty() && abonos.isEmpty() -> "com declaração"
            else -> "com declaração/abono"
        }

    val sufixoComposicaoAusenciaParcial: String
        get() = when {
            abonos.isNotEmpty() && declaracoesMedicas.isEmpty() -> "Abono"
            declaracoesMedicas.isNotEmpty() && abonos.isEmpty() -> "Decla"
            else -> "Abono/Decla"
        }

    val descricaoJornadaComDeclaracao: String?
        get() {
            if (!temDeclaracaoAbonada) return null

            /*
             * Quando uma declaração/ausência abonada completa a jornada, o
             * Histórico deve mostrar a composição do dia em vez de marcar como
             * jornada incompleta. O tempo trabalhado continua separado do abono.
             */
            val turnos = when (quantidadeTurnos) {
                0 -> "sem turno"
                1 -> "1 turno"
                else -> "$quantidadeTurnos turnos"
            }

            return "${formatarMinutosHistorico(horasTrabalhadasMinutos)} ($turnos) + " +
                    "${formatarMinutosHistorico(totalMinutosDeclaracoes)} ($sufixoComposicaoAusenciaParcial)"
        }

    val isSemJornada: Boolean
        get() = isFolgaSemanal

    /**
     * Emoji do dia baseado na prioridade visual.
     */
    val emoji: String
        get() = when {
            temFeriado && pontos.isNotEmpty() -> "⭐"
            temFeriado -> "🎉"
            ausenciaPrincipal != null -> getEmojiAusencia(ausenciaPrincipal!!)
            isFolgaSemanal -> "🛋️"
            resumoCompleto.isFuturo -> "🔮"
            jornadaCompleta -> "✅"
            pontos.isNotEmpty() && !jornadaCompleta -> {
                if (resumoCompleto.isHoje) "🔄" else "⚠️"
            }

            pontos.isEmpty() && !isFolgaSemanal -> "⬜"
            else -> "📅"
        }

    private fun getEmojiAusencia(ausencia: Ausencia): String {
        return when (ausencia.tipo) {
            TipoAusencia.Folga -> "😴"
            TipoAusencia.Ferias -> "🏖️"

            TipoAusencia.Feriado.Oficial -> "🎉"
            TipoAusencia.Feriado.DiaPonte -> "🌉"
            TipoAusencia.Feriado.Facultativo -> "📌"

            TipoAusencia.Atestado -> "🏥"
            TipoAusencia.Declaracao,
            TipoAusencia.Abono -> "📄"

            TipoAusencia.DayOff -> {
                if (ausencia.tipoFolga == TipoFolga.DAY_OFF) "🎁" else "😴"
            }

            TipoAusencia.CompensacaoBanco -> "⏳"
            TipoAusencia.Treinamento -> "🎓"
            TipoAusencia.Falta.Justificada -> "📝"
            TipoAusencia.Falta.Injustificada -> "❌"
        }
    }

    val descricaoCurta: String?
        get() = when {
            temFeriado -> feriado?.nome ?: resumoCompleto.descricaoDiaEspecial ?: "Feriado"
            ausenciaPrincipal != null && !temDeclaracaoAbonada -> ausenciaPrincipal?.tipoDescricaoCompleta
            isFolgaSemanal -> "Folga semanal"

            /*
             * Se declaração/ausência abonada completou a jornada, não é uma
             * jornada incompleta para o usuário. Mostramos a composição visual.
             */
            temDeclaracaoAbonada && jornadaCompletaComAbono -> descricaoJornadaComDeclaracao

            temProblemas || pendenciaDia != null -> {
                pendenciaDia?.inconsistencias?.firstOrNull()?.inconsistencia?.descricao
                    ?: resumoDia.listaInconsistencias
                        .firstOrNull { it != "Jornada incompleta" || !jornadaCompletaComAbono }
                    ?: if (resumoCompleto.isFalta) "Falta injustificada"
                    else if (!jornadaCompletaComAbono) "Jornada incompleta" else descricaoJornadaComDeclaracao
            }

            else -> descricaoJornadaComDeclaracao
        }
}

/**
 * Resumo consolidado do período para exibição.
 *
 * @updated 7.8.0 - Adicionado diasFuturos e cálculo de dias úteis
 */
data class ResumoPeriodo(
    val totalMinutosTrabalhados: Int = 0,
    val saldoPeriodoMinutos: Int = 0,
    val diasCompletos: Int = 0,
    val diasIncompletos: Int = 0,
    val diasComProblemas: Int = 0,
    val diasUteis: Int = 0,
    val totalHorasUteisMinutos: Int = 0,
    val diasTrabalhados: Int = 0,
    val diasAusenciaTotal: Int = 0,
    val quantidadeFaltas: Int = 0,
    val totalMinutosAusenciaAbonada: Int = 0,
    val totalMinutosAusenciaNaoAbonada: Int = 0,
    val totalMinutosAtestado: Int = 0,
    val totalMinutosFaltaJustificada: Int = 0,
    val totalMinutosDayOff: Int = 0,
    val diasDescansoTotal: Int = 0,
    val quantidadeFerias: Int = 0,
    val quantidadeFeriados: Int = 0,
    val diasFolgasSemanaisTotal: Int = 0,
    val diasDescanso: Int = 0,
    val diasFeriado: Int = 0,
    val diasFerias: Int = 0,
    val diasFolga: Int = 0,
    val diasFolgaDayOff: Int = 0,
    val diasFolgaCompensacao: Int = 0,
    val diasAtestado: Int = 0,
    val diasFaltaJustificada: Int = 0,
    val diasFaltaInjustificada: Int = 0,
    val diasFaltas: Int = 0,
    val diasFeriasFeriadosDescanso: Int = 0,
    val totalMinutosAbonados: Int = 0,
    val totalMinutosTolerancia: Int = 0,
    val totalMinutosDeclaracoesAtestadosFaltas: Int = 0,
    val totalDiasPeriodo: Int = 0,
    val totalAjustesMinutos: Int = 0,
    val quantidadeDeclaracoes: Int = 0,
    val totalMinutosDeclaracoes: Int = 0,
    val quantidadeAtestados: Int = 0,
    val nomesFeriados: List<String> = emptyList(),

    /**
     * Eventos que alteram diretamente o saldo do banco de horas no período.
     *
     * Ex: SALDO_INICIAL, ZERAR_BANCO, MANUAL, CORRECAO, MIGRACAO.
     */
    val eventosSaldo: List<AjusteSaldo> = emptyList(),

    // Previsão de dias futuros
    val diasDescansoFuturo: Int = 0,
    val diasFeriadoFuturo: Int = 0,
    val diasFeriasFuturo: Int = 0,
    val diasFolgaFuturo: Int = 0,
    val diasFuturos: Int = 0
) {
    val totalDiasAusencia: Int
        get() = diasFerias + diasFolga + diasAtestado + diasFaltaJustificada + diasFaltaInjustificada

    val totalMinutosAusenciasTotal: Int
        get() = totalMinutosDeclaracoes + totalMinutosAtestado + totalMinutosFaltaJustificada + totalMinutosDayOff

    val totalDiasDescanso: Int
        get() = diasFerias + diasFeriado + diasDescanso

    val temAusencias: Boolean get() = diasAusenciaTotal > 0
    val temTempoAbonado: Boolean get() = totalMinutosAbonados > 0
    val temToleranciaAplicada: Boolean get() = totalMinutosTolerancia > 0
    val temDeclaracoes: Boolean get() = quantidadeDeclaracoes > 0
    val temAtestados: Boolean get() = quantidadeAtestados > 0
    val temDiasFuturos: Boolean get() = diasFuturos > 0

    /** Total de faltas e atestados formatado */
    val ausenciasDescricao: String
        get() = buildString {
            val parts = mutableListOf<String>()
            if (quantidadeFaltas > 0) parts.add("$quantidadeFaltas Faltas")
            if (quantidadeAtestados > 0) parts.add("$quantidadeAtestados Atestados")
            append(parts.joinToString("/ "))
        }

    /** Descanso (Férias + Feriados) formatado */
    val descansoDescricao: String
        get() = buildString {
            val parts = mutableListOf<String>()
            if (quantidadeFerias > 0) parts.add("$quantidadeFerias Férias")
            if (quantidadeFeriados > 0) parts.add("$quantidadeFeriados Feriado")
            append(parts.joinToString("/ "))
        }

    /** Progresso da meta do período em porcentagem */
    val progressoMeta: Float
        get() = if (totalHorasUteisMinutos > 0) {
            val numerador =
                totalMinutosTrabalhados + (totalMinutosAusenciaAbonada - totalMinutosAusenciaNaoAbonada)
            (numerador.toFloat() / totalHorasUteisMinutos.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val porcentagemMeta: String
        get() = String.format(Locale.forLanguageTag("pt-BR"), "%.2f%%", progressoMeta * 100)

    /** Total de dias de faltas (justificadas + injustificadas) */
    val totalDiasFaltas: Int get() = diasFaltaJustificada + diasFaltaInjustificada

    /** Total de descansos (passado + futuro) */
    val totalDescanso: Int get() = diasDescanso + diasDescansoFuturo

    /** Total de feriados (passado + futuro) */
    val totalFeriados: Int get() = diasFeriado + diasFeriadoFuturo

    /** Total de férias (passado + futuro) */
    val totalFerias: Int get() = diasFerias + diasFeriasFuturo

    /** Total de folgas (passado + futuro, exceto day-off) */
    val totalFolgas: Int get() = diasFolgaCompensacao + diasFolgaFuturo

    /** Indica se há previsão de dias futuros */
    val temPrevisaoFutura: Boolean
        get() = diasDescansoFuturo > 0 || diasFeriadoFuturo > 0 ||
                diasFeriasFuturo > 0 || diasFolgaFuturo > 0
}

/**
 * Estado da interface da tela de Histórico.
 */
data class HistoryUiState(
    val nomeEmprego: String? = null,
    val apelidoEmprego: String? = null,
    val logoEmprego: String? = null,
    val diasHistorico: List<InfoDiaHistorico> = emptyList(),
    val periodoSelecionado: PeriodoHistorico = PeriodoHistorico.periodoAtual(),
    val periodosSelecionados: List<PeriodoHistorico> = listOf(periodoSelecionado),
    val periodosDisponiveis: List<PeriodoHistorico> = emptyList(),
    val showPeriodoSelector: Boolean = false,
    val diaInicioFechamento: Int = 1,
    val filtroAtivo: FiltroHistorico = FiltroHistorico.TODOS,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val csvParaExportar: String? = null,
    val errorMessage: String? = null,
    val diasExpandidos: List<LocalDate> = emptyList(),
    val resumoExpandido: Boolean = true,
    val resumoPeriodoItensVisiveis: Set<ResumoPeriodoCardItem> = ResumoPeriodoCardItem.entries.toSet(),
    val resumoPeriodoOrdemItens: List<ResumoPeriodoCardItem> = ResumoPeriodoCardItem.entries.toList(),
    val visualizacaoCalendario: Boolean = true,
    val filtrosAtivos: Set<FiltroHistorico> = emptySet(),
    val saldosAcumuladosPorDia: Map<LocalDate, Int> = emptyMap(),
    val saldoInicialPeriodo: Int = 0,
    val resumoPeriodo: ResumoPeriodo = ResumoPeriodo(),
    val todasAusencias: List<Ausencia> = emptyList(),
    val todosFeriados: List<Feriado> = emptyList<Feriado>(),
    val showResumoDragTip: Boolean = false
) {
    val hasRegistros: Boolean get() = diasHistorico.isNotEmpty()

    val totalDiasComRegistro: Int
        get() = diasHistorico.count { it.pontos.isNotEmpty() }

    /** Aplica o filtro ativo e restrição de período à lista de dias */
    val registrosFiltrados: List<InfoDiaHistorico>
        get() {
            // Se não for calendário, filtra estritamente pelo período selecionado
            val base = if (visualizacaoCalendario) {
                diasHistorico
            } else {
                diasHistorico.filter { dia ->
                    periodosSelecionados.any { p -> dia.data in p.dataInicio..p.dataFim }
                }
            }

            return base.filter { dia ->
                if (filtrosAtivos.isEmpty()) return@filter true
                filtrosAtivos.any { filtro ->
                    when (filtro) {
                        FiltroHistorico.TODOS -> true
                        FiltroHistorico.UTEIS -> dia.resumoCompleto.isDiaUtil
                        FiltroHistorico.COMPLETOS -> dia.resumoCompleto.isCompleto
                        FiltroHistorico.INCOMPLETOS -> dia.resumoCompleto.isIncompleto
                        FiltroHistorico.COM_PROBLEMAS -> dia.resumoCompleto.temProblemas
                        FiltroHistorico.FUTUROS -> dia.resumoCompleto.isFuturo
                        FiltroHistorico.DESCANSO -> dia.resumoCompleto.isFolgaSemanal
                        FiltroHistorico.FERIADOS -> dia.resumoCompleto.temFeriado && !dia.resumoCompleto.isFerias
                        FiltroHistorico.FERIAS -> dia.resumoCompleto.isFerias
                        FiltroHistorico.FOLGAS -> dia.resumoCompleto.isFolga
                        FiltroHistorico.DAY_OFF -> dia.resumoCompleto.isDayOff
                        FiltroHistorico.ATESTADOS -> dia.resumoCompleto.isAtestado
                        FiltroHistorico.DECLARACOES -> dia.resumoCompleto.temDeclaracao
                        FiltroHistorico.FALTAS -> dia.resumoCompleto.isFalta
                        FiltroHistorico.QUALQUER_AUSENCIA -> dia.temAusencia
                        FiltroHistorico.LISTA,
                        FiltroHistorico.CALENDARIO -> true
                    }
                }
            }
        }

    // Delegações para ResumoPeriodo
    val totalMinutosTrabalhados: Int get() = resumoPeriodo.totalMinutosTrabalhados
    val saldoTotalMinutos: Int get() = resumoPeriodo.saldoPeriodoMinutos
    val diasComProblemas: Int get() = resumoPeriodo.diasComProblemas
    val diasCompletos: Int get() = resumoPeriodo.diasCompletos

    /** Só permite avançar se o período selecionado não for o atual ou futuro */
    val podeIrProximoPeriodo: Boolean get() = !isPeriodoAtual && !periodosSelecionados.any { it.isFuturo }

    val isPeriodoAtual: Boolean get() = periodosSelecionados.any { it.contemHoje }
    val usaPeriodoRHCustomizado: Boolean get() = diaInicioFechamento != 1

    val periodoDescricao: String
        get() = when {
            periodosSelecionados.isEmpty() -> "Nenhum período"
            periodosSelecionados.size == 1 -> periodosSelecionados.first().descricaoFormatada
            else -> {
                val minData = periodosSelecionados.minOf { it.dataInicio }
                val maxData = periodosSelecionados.maxOf { it.dataFim }
                "${minData.format(DateFormatters.DATA)} a ${maxData.format(DateFormatters.DATA)}"
            }
        }

    val periodoSubtitulo: String?
        get() = if (usaPeriodoRHCustomizado) "Período RH: dia $diaInicioFechamento" else null

    /** Saldo acumulado total (anterior + período) */
    val saldoAcumuladoTotal: Int
        get() = saldoInicialPeriodo + resumoPeriodo.saldoPeriodoMinutos

    val dataMaisAntiga: LocalDate? get() = periodosSelecionados.minOfOrNull { it.dataInicio }
    val dataMaisRecente: LocalDate? get() = periodosSelecionados.maxOfOrNull { it.dataFim }

    /** Saldo acumulado do dia mais antigo selecionado */
    val saldoDiaMaisAntigo: Int
        get() = dataMaisAntiga?.let { saldosAcumuladosPorDia[it] } ?: saldoInicialPeriodo

    /** Saldo acumulado do dia mais recente selecionado */
    val saldoDiaMaisRecente: Int
        get() = dataMaisRecente?.let { saldosAcumuladosPorDia[it] } ?: saldoAcumuladoTotal

    fun saldoAcumuladoAte(data: LocalDate): Int =
        saldosAcumuladosPorDia[data] ?: saldoInicialPeriodo
}


private fun formatarMinutosHistorico(totalMinutos: Int): String {
    /*
     * Formatador local do UiState para evitar dependência de extensões de UI.
     * Mantém o padrão visual compacto usado no Histórico: 04h 35min.
     */
    val sinal = if (totalMinutos < 0) "-" else ""
    val absoluto = kotlin.math.abs(totalMinutos)
    val horas = absoluto / 60
    val minutos = absoluto % 60
    return "%s%02dh %02dmin".format(sinal, horas, minutos)
}

