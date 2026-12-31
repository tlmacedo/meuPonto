// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloTipoCompleto
import br.com.tlmacedo.meuponto.presentation.util.formaPlural
import androidx.annotation.StringRes
import android.content.res.Resources
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.rotulos.rotuloRes
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.model.inconsistencia.StatusDiaResumo
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import java.time.LocalDate
import java.time.YearMonth

/** Meses anteriores ao mês atual na janela inicial do Histórico (o futuro cresce pela rolagem). */
const val MESES_ANTERIORES_INICIAIS: Long = 2

/** Até quantos anos à frente do mês atual a janela pode avançar. */
const val LIMITE_FUTURO_ANOS: Long = 1

/**
 * Dia que representa um mês de calendário na rolagem: hoje, se for o mês atual; senão o dia 15.
 * Usado para decidir o mês de RH exibido no cabeçalho quando o bloco de um mês está à vista.
 */
fun diaRepresentativo(mes: YearMonth, hoje: LocalDate): LocalDate =
    if (mes == YearMonth.from(hoje)) hoje else mes.atDay(15)

/**
 * Filtros disponíveis para a tela de histórico.
 *
 * @updated 7.8.0 - Adicionado filtro FUTUROS
 */
enum class FiltroHistorico(
    @StringRes val descricaoRes: Int,
    val emoji: String? = null,
    val isSecundario: Boolean = false
) {
    // Filtros principais (chips visíveis)
    TODOS(R.string.historico_filtro_todos),
    UTEIS(R.string.historico_filtro_uteis),
    COMPLETOS(R.string.historico_filtro_completos),
    INCOMPLETOS(R.string.historico_filtro_incompletos),
    COM_PROBLEMAS(R.string.historico_filtro_ajustes_pendentes),

    // Antigas camadas do Calendário: agora chips da mesma barra de filtros
    FERIADOS(R.string.historico_filtro_feriados, "🎉"),
    // Qualquer ausência, sem discriminar subtipo
    QUALQUER_AUSENCIA(R.string.historico_filtro_ausencias, "📋"),

    // Filtros secundários (acionados pelo resumo)
    FUTUROS(R.string.historico_filtro_futuros, "🔮", true),
    DESCANSO(R.string.historico_filtro_folga_semanal, "🛋️", true),
    FERIAS(R.string.historico_filtro_ferias, "🏖️", true),
    FOLGAS(R.string.historico_filtro_folgas, "😴", true),
    DAY_OFF(R.string.historico_filtro_day_off, "🎁", true),
    ATESTADOS(R.string.historico_filtro_atestados, "🏥", true),
    DECLARACOES(R.string.historico_filtro_declaracoes, "📄", true),
    FALTAS(R.string.historico_filtro_faltas, "❌", true),

    // Modos de visualização (mantidos para compatibilidade se usados como filtro)
    LISTA(R.string.historico_filtro_lista, "📝"),
    CALENDARIO(R.string.historico_filtro_calendario, "📅");

    companion object {
        /** Retorna apenas os filtros principais (para exibir nos chips) */
        val principais: List<FiltroHistorico>
            get() = entries.filter { !it.isSecundario && it != LISTA && it != CALENDARIO }
    }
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

    fun labelComAusenciaParcial(res: Resources): String = res.getString(
        when {
            abonos.isNotEmpty() && declaracoesMedicas.isEmpty() -> R.string.historico_com_abono
            declaracoesMedicas.isNotEmpty() && abonos.isEmpty() -> R.string.historico_com_declaracao
            else -> R.string.historico_com_declaracao_abono
        }
    )

    fun sufixoComposicaoAusenciaParcial(res: Resources): String = res.getString(
        when {
            abonos.isNotEmpty() && declaracoesMedicas.isEmpty() -> R.string.historico_sufixo_abono
            declaracoesMedicas.isNotEmpty() && abonos.isEmpty() -> R.string.historico_sufixo_declaracao
            else -> R.string.historico_sufixo_abono_declaracao
        }
    )

    fun descricaoJornadaComDeclaracao(res: Resources): String? {
        if (!temDeclaracaoAbonada) return null

        /*
         * Quando uma declaração/ausência abonada completa a jornada, o
         * Histórico deve mostrar a composição do dia em vez de marcar como
         * jornada incompleta. O tempo trabalhado continua separado do abono.
         */
        val turnos = if (quantidadeTurnos == 0) {
            res.getString(R.string.historico_sem_turno)
        } else {
            res.getQuantityString(R.plurals.historico_turnos, formaPlural(quantidadeTurnos), quantidadeTurnos)
        }

        return res.getString(
            R.string.historico_composicao_jornada,
            formatarMinutosHistorico(horasTrabalhadasMinutos), turnos,
            formatarMinutosHistorico(totalMinutosDeclaracoes), sufixoComposicaoAusenciaParcial(res)
        )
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

    fun descricaoCurta(res: Resources): String? = when {
            // `temFeriado` olha a lista do dia; se `feriado` vier nulo com a lista preenchida, o nome digitado
            // ainda vale antes da palavra genérica (apontamento do Codex no PR 31b do C-88).
            temFeriado -> feriado?.nome
                ?: resumoCompleto.feriadosDoDia.firstOrNull()?.nome
                ?: res.getString(R.string.historico_feriado)
            ausenciaPrincipal != null && !temDeclaracaoAbonada -> ausenciaPrincipal?.rotuloTipoCompleto(res)
            isFolgaSemanal -> res.getString(R.string.historico_filtro_folga_semanal)

            /*
             * Se declaração/ausência abonada completou a jornada, não é uma
             * jornada incompleta para o usuário. Mostramos a composição visual.
             */
            temDeclaracaoAbonada && jornadaCompletaComAbono -> descricaoJornadaComDeclaracao(res)

            temProblemas || pendenciaDia != null -> {
                pendenciaDia?.inconsistencias?.firstOrNull()?.inconsistencia?.let { res.getString(it.rotuloRes()) }
                    // As chaves de `listaInconsistencias` nunca foram "Jornada incompleta": vale a primeira (C-88).
                    ?: resumoDia.listaInconsistencias.firstOrNull()?.let { res.getString(it.rotuloRes()) }
                    ?: if (resumoCompleto.isFalta) res.getString(R.string.historico_falta_injustificada)
                    else if (!jornadaCompletaComAbono) res.getString(R.string.historico_jornada_incompleta)
                    else descricaoJornadaComDeclaracao(res)
            }

            else -> descricaoJornadaComDeclaracao(res)
        }
}

/**
 * Estado da interface da tela de Histórico.
 */
data class HistoryUiState(
    val nomeEmprego: String? = null,
    val apelidoEmprego: String? = null,
    val logoEmprego: String? = null,
    val diasHistorico: List<InfoDiaHistorico> = emptyList(),
    /** Janela contínua de meses carregados (rolagem contínua do Histórico). */
    val janelaPedida: JanelaMeses = janelaInicial(),
    /** Janela cujos dados já chegaram; difere da pedida acima enquanto a carga está em voo. */
    val janelaRecebida: JanelaMeses = janelaInicial(),
/** Mês mais antigo que a rolagem pode carregar (ver [mesMaisAntigoPermitido]); recalculado a cada emprego ativo. */
val mesMaisAntigoPermitido: YearMonth = mesMaisAntigoPermitido(null, LocalDate.now()),
/** Admissão do emprego ativo; só serve ao aviso de início do histórico. */
val dataAdmissao: LocalDate? = null,
    /** Dia que está à vista na rolagem; define o mês de RH do cabeçalho. */
    val diaVisivel: LocalDate = LocalDate.now(),
    val diaInicioFechamento: Int = 1,
    val filtroAtivo: FiltroHistorico = FiltroHistorico.TODOS,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val csvParaExportar: String? = null,
    val errorMessage: String? = null,
    /** Dia aberto no painel inferior (toque no calendário ou no cartão da lista); nulo = fechado. */
    val diaAberto: LocalDate? = null,
    val resumoPeriodoItensVisiveis: Set<ResumoPeriodoCardItem> = ResumoPeriodoCardItem.entries.toSet(),
    val resumoPeriodoOrdemItens: List<ResumoPeriodoCardItem> = ResumoPeriodoCardItem.entries.toList(),
    val visualizacaoCalendario: Boolean = true,
    /** Preferência lembrada: resumo do ciclo do banco (true) ou do mês de RH (false). */
    val resumoPorCiclo: Boolean = false,
    /** O emprego ativo tem banco de horas (sem ele o resumo é sempre do mês de RH). */
    val bancoHorasHabilitado: Boolean = false,
    /** Versão de jornada vigente do emprego ativo: de onde sai o ciclo do banco (ver [periodoResumoVisivel]). */
    val versaoCiclo: VersaoJornada? = null,
    val filtrosAtivos: Set<FiltroHistorico> = emptySet(),
    val saldosAcumuladosPorDia: Map<LocalDate, Int> = emptyMap(),
    val saldoInicialPeriodo: Int = 0,
    val janelaSemSaldoInicial: Boolean = false,
    val resumoSemSaldoInicial: Boolean = false,
    val resumoPeriodo: ResumoPeriodo = ResumoPeriodo(),
    val todasAusencias: List<Ausencia> = emptyList(),
    val todosFeriados: List<Feriado> = emptyList<Feriado>(),
    val showResumoDragTip: Boolean = false,
    val mostrarDialogoImportacao: Boolean = false,
    val importacaoEmAndamento: Boolean = false,
    /** Não há emprego ativo: a tela orienta a cadastrar/ativar um. */
    val semEmprego: Boolean = false,
    /** Falha ao carregar os dias (a tela mostra o estado de erro com "Tentar de novo" se não há dados). */
    val erroCarga: String? = null,
    /** Sobe a cada "Carregar mais" do rodapé do filtro: reinicia o limite de cargas sem novidade. */
    val geracaoCarregarMais: Int = 0,
    /** Período (mês de RH ou ciclo) a que [resumoPeriodo] se refere; difere de [periodoResumoVisivel] enquanto o novo resumo não chega. */
    val periodoDoResumo: PeriodoHistorico? = null,
    /** O resumo do mês de RH visível falhou ao carregar: o cabeçalho oferece "Tentar de novo" em vez de "Atualizando…". */
    val erroResumo: Boolean = false
) {
    val hasRegistros: Boolean get() = diasHistorico.isNotEmpty()

    val totalDiasComRegistro: Int
        get() = diasHistorico.count { it.pontos.isNotEmpty() }

    /** Aplica os filtros ativos à lista de dias (a janela de meses já delimita o que é carregado). */
    val registrosFiltrados: List<InfoDiaHistorico>
        get() {
            val base = diasHistorico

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
                        FiltroHistorico.FERIADOS -> dia.resumoCompleto.temFeriado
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

    /** Mês de RH que contém o [diaVisivel]; o resumo do cabeçalho e a exportação usam este intervalo. */
    val mesRhVisivel: PeriodoHistorico
        get() = mesRhDoDia(diaVisivel, diaInicioFechamento)

    /** Meses da janela, do mais antigo ao mais recente. */
    val mesesCarregados: List<YearMonth>
        get() = generateSequence(janelaPedida.maisAntigo) { it.plusMonths(1) }
            .takeWhile { it <= janelaPedida.maisRecente }
            .toList()

    /** Verdadeiro enquanto a janela pedida ainda não chegou: a rolagem não pede outro mês. */
    val carregandoJanela: Boolean
        get() = janelaRecebida != janelaPedida

    /** Só avança a janela até um ano à frente do mês atual. */
    fun podeAvancarMes(hoje: LocalDate): Boolean =
        janelaPedida.maisRecente < YearMonth.from(hoje).plusYears(LIMITE_FUTURO_ANOS)

    /** Simétrico a [podeAvancarMes]: a janela não volta além do limite da admissão. */
    val podeVoltarMes: Boolean
        get() = janelaPedida.maisAntigo > mesMaisAntigoPermitido

    val usaPeriodoRHCustomizado: Boolean get() = diaInicioFechamento != 1

    /** Saldo acumulado total (anterior + período) */
    val saldoAcumuladoTotal: Int
        get() = saldoInicialPeriodo + resumoPeriodo.saldoPeriodoMinutos

    /** O saldo inicial não pôde ser calculado (janela ou mês de RH); 0 não é um saldo. */
    val saldoInicialIndisponivel: Boolean get() = janelaSemSaldoInicial || resumoSemSaldoInicial

    /** Nulo quando o saldo inicial está indisponível: o acumulado partiria de um zero inventado. */
    fun saldoAcumuladoAte(data: LocalDate): Int? =
        if (saldoInicialIndisponivel) null else saldosAcumuladosPorDia[data] ?: saldoInicialPeriodo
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

