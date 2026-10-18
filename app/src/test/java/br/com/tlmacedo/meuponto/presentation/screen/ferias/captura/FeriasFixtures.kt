package br.com.tlmacedo.meuponto.presentation.screen.ferias.captura

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.DescansoDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.TipoDiaDescanso
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CalcularDescansoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.EstadoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.FaltaDoCiclo
import br.com.tlmacedo.meuponto.domain.model.ferias.SaldoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ajustes.AjustesFeriasUiState
import br.com.tlmacedo.meuponto.presentation.screen.ferias.ciclo.CicloFeriasUiState
import br.com.tlmacedo.meuponto.presentation.screen.ferias.hub.FeriasHubUiState
import java.time.LocalDate

/** Estados de UI montados à mão (sem Hilt nem banco) para as capturas de férias. Data fixa: 12/10/2026. */
object FeriasFixtures {
    val ADMISSAO: LocalDate = LocalDate.of(2021, 11, 10)
    private const val EMPREGO = 1L

    /** Ciclo [numero] derivado da admissão de 10/11/2021 (aquisitivo de 12 meses, concessivo de mais 12). */
    fun ciclo(
        numero: Int,
        ignorado: Boolean = false,
        ignoradoPorCorte: Boolean = false,
        motivo: String? = null,
        diasVendidos: Int = 0,
        vendaSolicitadaEm: LocalDate? = null,
    ): CicloFerias {
        val inicio = ADMISSAO.plusYears((numero - 1).toLong())
        return CicloFerias(
            id = numero.toLong(),
            empregoId = EMPREGO,
            numero = numero,
            inicioAquisitivo = inicio,
            fimAquisitivo = inicio.plusYears(1).minusDays(1),
            fimConcessivo = inicio.plusYears(2).minusDays(1),
            ignorado = ignorado,
            ignoradoPorCorte = ignoradoPorCorte,
            motivoIgnorado = motivo,
            diasVendidos = diasVendidos,
            vendaSolicitadaEm = vendaSolicitadaEm,
        )
    }

    fun ferias(id: Long, inicio: LocalDate, dias: Int, cicloId: Long?): Ausencia = Ausencia(
        id = id,
        empregoId = EMPREGO,
        tipo = TipoAusencia.Ferias,
        dataInicio = inicio,
        dataFim = inicio.plusDays(dias - 1L),
        periodoAquisitivoId = cicloId,
    )

    fun comSaldo(
        ciclo: CicloFerias,
        estado: EstadoCiclo,
        direito: Int = 30,
        gozados: Int = 0,
        marcados: Int = 0,
        faltas: Int = 0,
        ferias: List<Ausencia> = emptyList(),
        faltasAutomaticas: List<FaltaDoCiclo> = emptyList(),
        descanso: DescansoDoCiclo? = null,
    ) = CicloComSaldo(
        ciclo = ciclo,
        saldo = SaldoCiclo(direito, faltas, gozados, marcados, ciclo.diasVendidos),
        estado = estado,
        ferias = ferias,
        faltasAutomaticas = faltasAutomaticas,
        descanso = descanso,
    )

    // --- Hub ---

    fun hubSemAdmissao() = FeriasHubUiState(carregando = false, empregoId = EMPREGO, admissao = null)

    /**
     * Um ciclo por estado (a admissão real dá o EM_AQUISICAO; os demais são ilustrativos). Ordem do
     * ViewModel: mais recente primeiro. O vencido tem um período, para não acionar a dica do ponto de corte.
     */
    fun hubCiclosVariados() = FeriasHubUiState(
        carregando = false, empregoId = EMPREGO, admissao = ADMISSAO,
        ciclosAtivos = listOf(
            comSaldo(ciclo(6), EstadoCiclo.EM_AQUISICAO),
            comSaldo(ciclo(5), EstadoCiclo.DISPONIVEL),
            comSaldo(ciclo(4), EstadoCiclo.PARCIAL, gozados = 14,
                ferias = listOf(ferias(10, LocalDate.of(2026, 3, 2), 14, 4))),
            comSaldo(ciclo(3, diasVendidos = 10, vendaSolicitadaEm = LocalDate.of(2024, 9, 1)),
                EstadoCiclo.QUITADO, gozados = 20),
            comSaldo(ciclo(2), EstadoCiclo.SEM_DIREITO, direito = 0, faltas = 33),
            comSaldo(ciclo(1), EstadoCiclo.VENCIDO, gozados = 10,
                ferias = listOf(ferias(12, LocalDate.of(2023, 7, 3), 10, 1))),
        ),
    )

    /**
     * Dados reais do usuário: ciclos 1 a 3 vencidos sem períodos (falso alarme: o hub sugere o ponto
     * de corte), 4 quitado, 5 em aquisição. Ordem do ViewModel: mais recente primeiro.
     */
    fun hubDadosReais() = FeriasHubUiState(
        carregando = false, empregoId = EMPREGO, admissao = ADMISSAO,
        ciclosAtivos = ciclosReais(),
    )

    private fun ciclosReais() = listOf(
        comSaldo(ciclo(5), EstadoCiclo.EM_AQUISICAO),
        comSaldo(ciclo(4), EstadoCiclo.QUITADO, gozados = 30,
            ferias = listOf(ferias(11, LocalDate.of(2025, 12, 1), 30, 4))),
        comSaldo(ciclo(3), EstadoCiclo.VENCIDO),
        comSaldo(ciclo(2), EstadoCiclo.VENCIDO),
        comSaldo(ciclo(1), EstadoCiclo.VENCIDO),
    )

    /** Ciclos 4 e 5 (os que sobram com o ponto de corte no ciclo 4). */
    private fun ciclosReaisAtivosAposCorte() = ciclosReais().take(2)

    private fun ciclosReaisIgnorados() = (3 downTo 1).map {
        comSaldo(ciclo(it, ignoradoPorCorte = true), EstadoCiclo.IGNORADO)
    }

    fun hubIgnoradosRecolhido() = FeriasHubUiState(
        carregando = false, empregoId = EMPREGO, admissao = ADMISSAO,
        ciclosAtivos = ciclosReaisAtivosAposCorte(),
        ciclosIgnorados = ciclosReaisIgnorados(),
        mostrarIgnorados = false,
    )

    fun hubIgnoradosExpandido() = hubIgnoradosRecolhido().copy(mostrarIgnorados = true)

    fun hubFeriasSemCiclo() = FeriasHubUiState(
        carregando = false, empregoId = EMPREGO, admissao = ADMISSAO,
        ciclosAtivos = ciclosReaisAtivosAposCorte(),
        feriasSemCiclo = listOf(
            ferias(20, LocalDate.of(2022, 1, 10), 15, null),
            ferias(21, LocalDate.of(2023, 7, 3), 10, null),
        ),
    )

    // --- Detalhe do ciclo ---

    fun detalheVenda10Gozo20Quitado() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(
            ciclo(4, diasVendidos = 10, vendaSolicitadaEm = LocalDate.of(2025, 9, 15)),
            EstadoCiclo.QUITADO, gozados = 20,
            ferias = listOf(ferias(30, LocalDate.of(2025, 12, 1), 20, 4)),
        ),
    )

    fun detalheFracionado14_5Restam6() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(
            ciclo(4), EstadoCiclo.PARCIAL, gozados = 19,
            ferias = listOf(
                ferias(31, LocalDate.of(2025, 12, 1), 14, 4),
                ferias(32, LocalDate.of(2026, 3, 9), 5, 4),
            ),
        ),
    )

    fun detalheVencido() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(ciclo(1), EstadoCiclo.VENCIDO),
    )

    private fun faltaUmDia() = FaltaDoCiclo(
        ausenciaId = 50, primeiroDia = LocalDate.of(2026, 4, 21), ultimoDia = LocalDate.of(2026, 4, 21), dias = 1,
        motivo = "Falta abater e usar banco de horas",
    )

    /** Dados reais: ciclo em aquisição com uma falta injustificada (21/04/2026); o resumo ganha "ver quais ›". */
    fun detalheFaltasUmDia(mostrarFaltas: Boolean = false) = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(ciclo(5), EstadoCiclo.EM_AQUISICAO, faltas = 1, faltasAutomaticas = listOf(faltaUmDia())),
        mostrarFaltas = mostrarFaltas,
    )

    /** Falta de 3 dias (uma linha só), uma de 1 dia sem motivo e ajuste manual para 5: a folha avisa que o 5 vale. */
    fun detalheFaltasMultiDiaComAjuste() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(
            ciclo(5).copy(faltasAjuste = 5), EstadoCiclo.EM_AQUISICAO, faltas = 5,
            faltasAutomaticas = listOf(
                FaltaDoCiclo(51, LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 10), 1, null),
                FaltaDoCiclo(52, LocalDate.of(2026, 4, 21), LocalDate.of(2026, 4, 23), 3, "Sem aviso prévio ao gestor"),
            ),
        ),
        mostrarFaltas = true,
    )

    /**
     * Direito reduzido por faltas abaixo do que já foi gozado e vendido: 6 faltas dão 24 dias (art. 130),
     * limite de venda 8; com 20 gozados o ajuste leva a venda a 4.
     */
    fun detalheVendaInconsistente() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(
            ciclo(4, diasVendidos = 10), EstadoCiclo.PARCIAL,
            direito = 24, faltas = 6, gozados = 20,
            ferias = listOf(ferias(33, LocalDate.of(2025, 12, 1), 20, 4)),
        ),
    )

    // --- Descanso das férias (dados reais do ciclo 4, jornada seg-sex) ---

    private fun d(m: Int, dia: Int, ano: Int = 2026) = LocalDate.of(ano, m, dia)

    /** Classificação do usuário: banco 06/02 e 06-07/07, feriados/pontes, falta justificada 30/04; 21/04 (injustificada) é trabalho. */
    private val diaSemTrabalhoReal: (LocalDate) -> TipoDiaDescanso? = { data ->
        when (data) {
            d(2, 6), d(7, 6), d(7, 7) -> TipoDiaDescanso.BANCO_DE_HORAS
            d(2, 16), d(2, 17), d(2, 18), d(4, 20), d(5, 1) -> TipoDiaDescanso.FERIADO
            d(4, 30) -> TipoDiaDescanso.FALTA_JUSTIFICADA
            else -> if (data.dayOfWeek.value >= 6) TipoDiaDescanso.FIM_DE_SEMANA else null
        }
    }

    private fun feriasComDescanso(id: Long, inicio: LocalDate, fim: LocalDate, previsto: Boolean = false) =
        CalcularDescansoFerias.calcular(inicio, fim, diaSemTrabalhoReal).copy(ausenciaId = id, previsto = previsto)

    private val feriasReaisCiclo4 = listOf(
        ferias(40, d(2, 9), 5, 4), ferias(41, d(4, 22), 8, 4), ferias(42, d(7, 8), 17, 4),
    )

    private fun descansoReal() = DescansoDoCiclo(
        listOf(
            feriasComDescanso(40, d(2, 9), d(2, 13)),
            feriasComDescanso(41, d(4, 22), d(4, 29)),
            feriasComDescanso(42, d(7, 8), d(7, 24)),
        )
    )

    /** Ciclo 4 real: 3 períodos (30 dias), ganho 18 e total 48. */
    fun detalheDescansoCiclo4Real() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(ciclo(4), EstadoCiclo.QUITADO, gozados = 30, ferias = feriasReaisCiclo4, descanso = descansoReal()),
    )

    /** Dois períodos já gozados e um previsto (futuro, ainda dentro do concessivo). */
    fun detalheDescansoComPrevisto() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(
            ciclo(4), EstadoCiclo.PARCIAL, gozados = 13, marcados = 5,
            ferias = listOf(ferias(40, d(2, 9), 5, 4), ferias(41, d(4, 22), 8, 4), ferias(43, d(10, 26), 5, 4)),
            descanso = DescansoDoCiclo(
                listOf(
                    feriasComDescanso(40, d(2, 9), d(2, 13)),
                    feriasComDescanso(41, d(4, 22), d(4, 29)),
                    feriasComDescanso(43, d(10, 26), d(10, 30), previsto = true),
                )
            ),
        ),
    )

    /** Há férias, mas o descanso não pôde ser calculado. */
    fun detalheDescansoIndisponivel() = CicloFeriasUiState(
        carregando = false,
        ciclo = comSaldo(ciclo(4), EstadoCiclo.PARCIAL, gozados = 5, ferias = listOf(ferias(40, d(2, 9), 5, 4))),
    )

    /** Admissão futura: ainda não há ciclos; o hub diz quando o primeiro começa. */
    fun hubAdmissaoFutura() = FeriasHubUiState(
        carregando = false, empregoId = EMPREGO, admissao = LocalDate.of(2026, 11, 3),
    )

    // --- Ajustes ---

    /** Corte no ciclo 3: ciclos 1 e 2 ignorados pelo corte, 3 ignorado manualmente com motivo. */
    fun ajustesCorteCiclo3() = AjustesFeriasUiState(
        carregando = false,
        controlarAPartirDe = ciclo(3).inicioAquisitivo,
        ciclos = listOf(
            comSaldo(ciclo(1, ignoradoPorCorte = true), EstadoCiclo.IGNORADO),
            comSaldo(ciclo(2, ignoradoPorCorte = true), EstadoCiclo.IGNORADO),
            comSaldo(ciclo(3, ignorado = true, motivo = "Férias pagas em dobro na rescisão anterior"), EstadoCiclo.IGNORADO),
            comSaldo(ciclo(4), EstadoCiclo.QUITADO, gozados = 30),
            comSaldo(ciclo(5), EstadoCiclo.EM_AQUISICAO),
        ),
    )
}
