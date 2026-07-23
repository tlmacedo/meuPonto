// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.ContextoJornadaDia
import br.com.tlmacedo.meuponto.domain.model.DiaSemana
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel da tela de Histórico.
 */
@HiltViewModel
/**
 * Observação:
 * esta tela deve consumir o banco histórico na data,
 * respeitando eventos de zeramento sem apagar o histórico anterior.
 */
class HistoryViewModel @Inject constructor(
    private val pontoRepository: PontoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val feriadoRepository: FeriadoRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val validarIntegridadeDiaUseCase: ValidarIntegridadeDiaUseCase,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val preferenciasRepository: PreferenciasRepository,
    private val gerarResumoPeriodoUseCase: GerarResumoPeriodoUseCase,
    private val exportarRelatorioCsvUseCase: ExportarRelatorioCsvUseCase,
    private val resolverFotoPontoUseCase: ResolverFotoPontoUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private var carregarJob: Job? = null
    private var empregoIdAtual: Long? = null
    private var empregoAtual: Emprego? = null
    private var configuracaoAtual: ConfiguracaoEmprego? = null
    private var visualizacaoDefinidaPorArgumento: Boolean = false

    private data class VersaoCache(
        val versao: VersaoJornada,
        val horariosPorDia: Map<DiaSemana, HorarioDiaSemana>
    )

    init {
        observarPreferenciaVisualizacaoHistorico()

        // Aplica filtro inicial se fornecido via navegação
        savedStateHandle.get<String>(MeuPontoDestinations.ARG_FILTRO)?.let { filtroStr ->
            // Ignora se for o placeholder literal (pode ocorrer em navegação incorreta)
            if (filtroStr == "{${MeuPontoDestinations.ARG_FILTRO}}") return@let

            try {
                val filtro = FiltroHistorico.valueOf(filtroStr)
                when (filtro) {
                    FiltroHistorico.CALENDARIO -> {
                        visualizacaoDefinidaPorArgumento = true
                        _uiState.update {
                            it.copy(
                                visualizacaoCalendario = true,
                                filtrosAtivos = emptySet()
                            )
                        }
                        viewModelScope.launch {
                            preferenciasRepository.definirHistoricoVisualizacaoCalendario(true)
                        }
                    }

                    FiltroHistorico.LISTA -> {
                        visualizacaoDefinidaPorArgumento = true
                        _uiState.update {
                            it.copy(
                                visualizacaoCalendario = false,
                                filtrosAtivos = emptySet()
                            )
                        }
                        viewModelScope.launch {
                            preferenciasRepository.definirHistoricoVisualizacaoCalendario(false)
                        }
                    }

                    else -> {
                        _uiState.update { it.copy(filtrosAtivos = setOf(filtro)) }
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Filtro inválido recebido: $filtroStr")
            }
        }
        carregarConfiguracaoEHistorico()
        observarPreferenciasResumoPeriodo()
    }

    private fun observarPreferenciaVisualizacaoHistorico() {
        viewModelScope.launch {
            preferenciasRepository.observarHistoricoVisualizacaoCalendario().collect { calendario ->
                if (!visualizacaoDefinidaPorArgumento) {
                    _uiState.update { state ->
                        state.copy(visualizacaoCalendario = calendario)
                    }
                }
            }
        }
    }

    private fun observarPreferenciasResumoPeriodo() {
        viewModelScope.launch {
            combine(
                preferenciasRepository.observarResumoPeriodoItensVisiveis(),
                preferenciasRepository.observarResumoPeriodoOrdemItens(),
                preferenciasRepository.observarDicaArrastarResumoVista()
            ) { visibles, order, dicaVista ->
                Triple(visibles, order, dicaVista)
            }.collect { (keys, orderKeys, dicaVista) ->
                val itensVisiveis = keys.mapNotNull { key ->
                    ResumoPeriodoCardItem.entries.firstOrNull { it.name == key }
                }.toSet().ifEmpty { ResumoPeriodoCardItem.entries.toSet() }

                val ordemValida = orderKeys.mapNotNull { key ->
                    ResumoPeriodoCardItem.entries.firstOrNull { it.name == key }
                }.distinct().toMutableList().apply {
                    ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
                }.toList()

                _uiState.update {
                    it.copy(
                        resumoPeriodoItensVisiveis = itensVisiveis,
                        resumoPeriodoOrdemItens = ordemValida,
                        showResumoDragTip = !dicaVista
                    )
                }
            }
        }
    }

    fun dispensarDicaArrastarResumo() {
        viewModelScope.launch {
            preferenciasRepository.marcarDicaArrastarResumoVista()
        }
    }

    fun toggleVisualizacao() {
        val novaVisualizacaoCalendario = !_uiState.value.visualizacaoCalendario

        _uiState.update {
            it.copy(
                visualizacaoCalendario = novaVisualizacaoCalendario,
                diasExpandidos = emptyList()
            )
        }

        viewModelScope.launch {
            preferenciasRepository.definirHistoricoVisualizacaoCalendario(
                novaVisualizacaoCalendario
            )
        }
    }

    fun alterarFiltro(filtro: FiltroHistorico) {
        _uiState.update { state ->
            val novosFiltros = if (state.filtrosAtivos.contains(filtro)) {
                state.filtrosAtivos - filtro
            } else {
                state.filtrosAtivos + filtro
            }
            state.copy(filtrosAtivos = novosFiltros, diasExpandidos = emptyList())
        }
    }

    fun limparFiltros() =
        _uiState.update { it.copy(filtrosAtivos = emptySet(), diasExpandidos = emptyList()) }

    private fun carregarConfiguracaoEHistorico() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                obterEmpregoAtivoUseCase.observar().collect { emprego ->
                    val empregoId = emprego?.id

                    if (empregoId == null) {
                        _uiState.update { it.copy(isLoading = false) }
                        return@collect
                    }

                    empregoIdAtual = empregoId
                    empregoAtual = emprego
                    configuracaoAtual = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
                    val versaoVigente = versaoJornadaRepository.buscarVigente(empregoId)

                    val diaInicio = versaoVigente?.diaInicioFechamentoRH ?: 1

                    val periodosDisponiveis = gerarPeriodosDisponiveis(diaInicio)

                    val periodoIncial = if (_uiState.value.nomeEmprego == null) {
                        PeriodoHistorico.periodoAtual(diaInicio)
                    } else {
                        _uiState.value.periodoSelecionado.copy(diaInicioFechamento = diaInicio)
                    }

                    _uiState.update { state ->
                        state.copy(
                            nomeEmprego = emprego.nome,
                            apelidoEmprego = emprego.apelido,
                            logoEmprego = emprego.logo,
                            periodoSelecionado = periodoIncial,
                            periodosSelecionados = listOf(periodoIncial),
                            periodosDisponiveis = periodosDisponiveis,
                            diaInicioFechamento = diaInicio
                        )
                    }

                    carregarHistorico()
                }

            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar configuração e histórico")
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
            }
        }
    }

    private fun gerarPeriodosDisponiveis(diaInicio: Int): List<PeriodoHistorico> {
        val hoje = LocalDate.now()
        val periodos = mutableListOf<PeriodoHistorico>()

        var ref = hoje.plusMonths(1)
        repeat(14) {
            periodos.add(PeriodoHistorico.fromPeriodoRH(ref, diaInicio))
            ref = ref.minusMonths(1)
        }
        return periodos.sortedByDescending { it.dataInicio }
    }

    fun carregarHistorico() {
        carregarJob?.cancel()
        carregarJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                val empregoId = empregoIdAtual ?: return@launch
                val periodos = _uiState.value.periodosSelecionados
                if (periodos.isEmpty()) {
                    _uiState.update { it.copy(isLoading = false) }
                    return@launch
                }

                // Boundaries para exibição no calendário (mês inteiro)
                val dataInicioCalendario = periodos.minOf { it.dataInicio }.withDayOfMonth(1)
                val dataFimCalendario =
                    periodos.maxOf { it.dataFim }.let { it.withDayOfMonth(it.lengthOfMonth()) }

                // Boundaries reais para o cálculo do resumo (exatamente o que foi selecionado)
                val dataInicioReal = periodos.minOf { it.dataInicio }
                periodos.maxOf { it.dataFim }

                val hoje = LocalDate.now()

                // Banco exibido como "Saldo Inicial" no Resumo do Período:
                // acumulado até a véspera do primeiro dia do período RH selecionado.
                val saldoInicialPeriodo = if (dataInicioReal.isAfter(hoje)) {
                    if (periodos.any { !it.isFuturo }) {
                        val ref = periodos.filter { !it.isFuturo }.minOf { it.dataInicio }
                        calcularSaldoInicialDoPeriodo(empregoId, ref)
                    } else {
                        calcularSaldoInicialDoPeriodo(empregoId, hoje.plusDays(1))
                    }
                } else {
                    calcularSaldoInicialDoPeriodo(empregoId, dataInicioReal)
                }

                // Banco usado como base do loop de acumulação diária:
                // acumulado até a véspera do primeiro dia do CALENDÁRIO (início do mês),
                // não do período RH — evita double-counting dos dias anteriores ao período.
                val saldoInicialCalendario =
                    calcularSaldoInicialDoPeriodo(empregoId, dataInicioCalendario)

                val empregoSnapshot = empregoAtual ?: return@launch
                val configuracaoSnapshot = configuracaoAtual

                combine(
                    pontoRepository.observarPorEmpregoEPeriodo(
                        empregoId,
                        dataInicioCalendario,
                        dataFimCalendario
                    ),
                    ausenciaRepository.observarAtivasPorEmprego(empregoId),
                    feriadoRepository.observarTodosAtivos(),
                    ajusteSaldoRepository.observarPorEmprego(empregoId)
                ) { pontos, ausencias, feriados, ajustes ->
                    // Resolver foto paths ausentes do banco via filesystem (idempotente)
                    val pontosResolvidos = pontos.map { ponto ->
                        if (ponto.temFotoComprovante) return@map ponto
                        val path = resolverFotoPontoUseCase(ponto) ?: return@map ponto
                        ponto.copy(fotoComprovantePath = path)
                    }
                    processarDadosPeriodos(
                        empregoId = empregoId,
                        emprego = empregoSnapshot,
                        configuracaoEmprego = configuracaoSnapshot,
                        dataInicio = dataInicioCalendario,
                        dataFim = dataFimCalendario,
                        periodosSelecionados = periodos,
                        pontos = pontosResolvidos,
                        ausencias = ausencias,
                        feriados = feriados,
                        ajustes = ajustes,
                        saldoInicialPeriodo = saldoInicialPeriodo,
                        saldoInicialCalendario = saldoInicialCalendario
                    )
                }.collect { resultado ->
                    _uiState.update { state ->
                        state.copy(
                            diasHistorico = resultado.diasHistorico,
                            saldosAcumuladosPorDia = resultado.saldosAcumulados,
                            saldoInicialPeriodo = saldoInicialPeriodo,
                            resumoPeriodo = resultado.resumoPeriodo,
                            todasAusencias = resultado.todasAusencias,
                            todosFeriados = resultado.todosFeriados,
                            isLoading = false
                        )
                    }
                }

            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar histórico")
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
            }
        }
    }

    private suspend fun processarDadosPeriodos(
        empregoId: Long,
        emprego: Emprego,
        configuracaoEmprego: ConfiguracaoEmprego?,
        dataInicio: LocalDate,
        dataFim: LocalDate,
        periodosSelecionados: List<PeriodoHistorico>,
        pontos: List<Ponto>,
        ausencias: List<Ausencia>,
        feriados: List<Feriado>,
        ajustes: List<AjusteSaldo>,
        saldoInicialPeriodo: Int,
        saldoInicialCalendario: Int = saldoInicialPeriodo
    ): ResultadoProcessamento {
        val hoje = LocalDate.now()
        val pontosPorDia = pontos.groupBy { it.data }

        val feriadosPorData = mutableMapOf<LocalDate, Feriado>()
        val anosNoPeriodo = (dataInicio.year..dataFim.year).toList()
        for (feriado in feriados.filter { it.ativo }) {
            for (ano in anosNoPeriodo) {
                feriado.getDataParaAno(ano)?.let { data ->
                    if (data in dataInicio..dataFim) {
                        feriadosPorData[data] = feriado
                    }
                }
            }
        }

        val ausenciasPorData = mutableMapOf<LocalDate, MutableList<Ausencia>>()
        for (ausencia in ausencias.filter { it.ativo && it.dataInicio <= dataFim && it.dataFim >= dataInicio }) {
            var data = maxOf(ausencia.dataInicio, dataInicio)
            while (data <= minOf(ausencia.dataFim, dataFim)) {
                ausenciasPorData.getOrPut(data) { mutableListOf() }.add(ausencia)
                data = data.plusDays(1)
            }
        }

        val ajustesPorData = ajustes.filter { it.data in dataInicio..minOf(dataFim, hoje) }
            .groupBy { it.data }
            .mapValues { (_, list) -> list.sumOf { it.minutos } }

        // Pre-carrega todas as versões e seus horários antes do loop,
        // eliminando a query por-dia em buscarPorEmpregoEData.
        val todasVersoesJornada = versaoJornadaRepository.buscarPorEmprego(empregoId)
            .sortedByDescending { it.dataInicio }
        val versaoCache = todasVersoesJornada.associate { versao ->
            versao.id to VersaoCache(
                versao,
                horarioDiaSemanaRepository.buscarPorVersaoJornada(versao.id)
                    .associateBy { it.diaSemana }
            )
        }.toMutableMap()

        val resumosDiaCompletoParaAgregacao =
            mutableListOf<br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto>()
        val diasHistorico = mutableListOf<InfoDiaHistorico>()
        val saldosAcumulados = mutableMapOf<LocalDate, Int>()
        // Inicia com o banco até a véspera do calendário (não do período RH),
        // para que cada dia acumule exatamente um saldo e sem double-counting.
        var saldoAcumulado = saldoInicialCalendario

        var dataAtual = dataInicio
        while (dataAtual <= dataFim) {
            val isFuturo = dataAtual.isAfter(hoje)
            val isInAnySelectedPeriod =
                periodosSelecionados.any { dataAtual >= it.dataInicio && dataAtual <= it.dataFim }

            val pontosNoDia =
                if (isFuturo) emptyList() else (pontosPorDia[dataAtual] ?: emptyList())
            val ausenciasDoDia = ausenciasPorData[dataAtual] ?: emptyList()
            val feriadosDoDia = feriadosPorData[dataAtual]?.let { listOf(it) } ?: emptyList()

            val diaSemana = DiaSemana.fromJavaDayOfWeek(dataAtual.dayOfWeek)
            val versaoJornada = todasVersoesJornada.firstOrNull { it.dataInicio <= dataAtual }

            val horarioDia = if (versaoJornada != null) {
                versaoCache[versaoJornada.id]?.horariosPorDia?.get(diaSemana)
            } else {
                null
            }

            // Otimização: usa dados já carregados no combine flow, evitando
            // consultas individuais ao banco por dia (pontos, ausências, feriados e contexto).
            val resumoCompleto = if (versaoJornada != null && configuracaoEmprego != null) {
                val contexto = buildContextoJornadaDia(
                    empregoId = empregoId,
                    emprego = emprego,
                    configuracao = configuracaoEmprego,
                    versaoJornada = versaoJornada,
                    horarioDia = horarioDia,
                    data = dataAtual,
                    diaSemana = diaSemana
                )
                obterResumoDiaCompletoUseCase.invokeComPrecarregados(
                    data = dataAtual,
                    pontos = pontosNoDia,
                    ausencias = ausenciasDoDia,
                    feriados = feriadosDoDia,
                    contextoJornadaDia = contexto
                )
            } else {
                val cargaBasePadrao = versaoJornada?.cargaHorariaDiariaMinutos ?: 480
                val acrescimoPontes = versaoJornada?.acrescimoMinutosDiasPontes ?: 0
                val toleranciaGlobal = versaoJornada?.toleranciaRetornoIntervaloMinutos ?: 0
                obterResumoDiaCompletoUseCase.invokeComDados(
                    data = dataAtual,
                    pontos = pontosNoDia,
                    ausencias = ausenciasDoDia,
                    feriados = feriadosDoDia,
                    horarioDia = horarioDia,
                    cargaHorariaBasePadrao = cargaBasePadrao,
                    acrescimoPontes = acrescimoPontes,
                    toleranciaIntervaloGlobal = toleranciaGlobal
                )
            }

            val pontosAnteriores = if (resumoCompleto.pontos.isNotEmpty()) {
                pontosPorDia[dataAtual.minusDays(1)] ?: emptyList()
            } else emptyList()
            val pendenciaDia = validarIntegridadeDiaUseCase(
                resumo = resumoCompleto,
                configuracaoEmprego = configuracaoEmprego,
                pontosAnteriores = pontosAnteriores
            )
            val infoDia = InfoDiaHistorico(
                resumoCompleto = resumoCompleto,
                pendenciaDia = pendenciaDia
            )
            diasHistorico.add(infoDia)

            if (isInAnySelectedPeriod) {
                resumosDiaCompletoParaAgregacao.add(resumoCompleto)
            }

            if (!isFuturo) {
                // Performance:
                // O saldo inicial do período já vem do CalcularBancoHorasUseCase,
                // que é a fonte confiável até a véspera/início do período.
                // A partir dele, acumulamos os ResumoDiaCompleto do próprio período
                // em uma passada, evitando calcularAteData(...) para cada dia.
                saldoAcumulado += resumoCompleto.saldoDiaMinutos
                saldoAcumulado += ajustesPorData[dataAtual] ?: 0
            }

            saldosAcumulados[dataAtual] = saldoAcumulado
            dataAtual = dataAtual.plusDays(1)
        }

        // Utiliza o cálculo centralizado no UseCase para garantir paridade
        val domainResumo = GerarResumoPeriodoUseCase.calcular(
            dataInicio = dataInicio,
            dataFim = dataFim,
            resumos = resumosDiaCompletoParaAgregacao,
            ajustes = ajustesPorData
        )

        val resumoPeriodo = ResumoPeriodo(
            totalMinutosTrabalhados = domainResumo.totalTrabalhadoMinutos,
            saldoPeriodoMinutos = domainResumo.saldoPeriodoMinutos,
            diasCompletos = domainResumo.diasCompletos,
            diasIncompletos = domainResumo.diasIncompletos,
            diasComProblemas = domainResumo.diasComProblemas,
            diasUteis = domainResumo.diasUteis,
            totalHorasUteisMinutos = domainResumo.totalHorasUteisMinutos,
            diasTrabalhados = domainResumo.diasTrabalhados,
            diasAusenciaTotal = domainResumo.diasAusenciaTotal,
            quantidadeFaltas = domainResumo.quantidadeFaltas,
            totalMinutosAusenciaAbonada = domainResumo.totalMinutosAusenciaAbonada,
            totalMinutosAusenciaNaoAbonada = domainResumo.totalMinutosAusenciaNaoAbonada,
            totalMinutosAtestado = domainResumo.totalMinutosAtestado,
            totalMinutosFaltaJustificada = domainResumo.totalMinutosFaltaJustificada,
            totalMinutosDayOff = domainResumo.totalMinutosDayOff,
            diasDescansoTotal = domainResumo.diasDescansoTotal,
            quantidadeFerias = domainResumo.quantidadeFerias,
            quantidadeFeriados = domainResumo.quantidadeFeriados,
            diasFolgasSemanaisTotal = domainResumo.diasFolgasSemanaisTotal,
            diasDescanso = domainResumo.diasDescanso,
            diasFeriado = domainResumo.diasFeriado,
            diasFerias = domainResumo.diasFerias,
            diasFolga = domainResumo.diasFolga,
            diasFolgaDayOff = domainResumo.diasFolgaDayOff,
            diasFolgaCompensacao = domainResumo.diasFolgaCompensacao,
            diasAtestado = domainResumo.diasAtestado,
            diasFaltaJustificada = domainResumo.diasFaltaJustificada,
            diasFaltaInjustificada = domainResumo.diasFaltaInjustificada,
            diasFaltas = domainResumo.diasFaltas,
            diasFeriasFeriadosDescanso = domainResumo.diasFeriasFeriadosDescanso,
            totalMinutosAbonados = domainResumo.totalAbonadoMinutos,
            totalMinutosTolerancia = domainResumo.totalMinutosTolerancia,
            totalMinutosDeclaracoesAtestadosFaltas = domainResumo.totalMinutosAusenciaAbonada + domainResumo.totalMinutosDeclaracoes,
            totalDiasPeriodo = domainResumo.totalDiasCorridos,
            totalAjustesMinutos = domainResumo.totalAjustesMinutos,
            quantidadeDeclaracoes = domainResumo.quantidadeDeclaracoes,
            totalMinutosDeclaracoes = domainResumo.totalMinutosDeclaracoes,
            quantidadeAtestados = domainResumo.quantidadeAtestados,
            nomesFeriados = domainResumo.nomesFeriados,
            eventosSaldo = ajustes
                .filter { ajuste ->
                    !ajuste.data.isAfter(hoje) &&
                            periodosSelecionados.any { periodo ->
                                ajuste.data in periodo.dataInicio..periodo.dataFim
                            }
                }
                .sortedWith(compareBy<AjusteSaldo> { it.data }.thenBy { it.criadoEm }),
            diasDescansoFuturo = domainResumo.diasDescansoFuturo,
            diasFeriadoFuturo = domainResumo.diasFeriadoFuturo,
            diasFeriasFuturo = domainResumo.diasFeriasFuturo,
            diasFolgaFuturo = domainResumo.diasFolgaFuturo,
            diasFuturos = domainResumo.diasFuturos
        )

        return ResultadoProcessamento(
            diasHistorico = diasHistorico.sortedByDescending { it.data },
            saldosAcumulados = saldosAcumulados,
            resumoPeriodo = resumoPeriodo,
            todasAusencias = ausencias,
            todosFeriados = feriados
        )
    }


    private fun buildContextoJornadaDia(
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
            entradaIdeal = horarioDia?.entradaIdeal,
            saidaIntervaloIdeal = horarioDia?.saidaIntervaloIdeal,
            voltaIntervaloIdeal = horarioDia?.voltaIntervaloIdeal,
            saidaIdeal = horarioDia?.saidaIdeal
        )
    }

    /**
     * Fonte única para o saldo acumulado do banco de horas no Histórico.
     *
     * Usa [CalcularBancoHorasUseCase.calcularBancoHistoricoAteData] para garantir paridade
     * com o valor exibido na Home: acumulado desde o início do ciclo sem resets mensais.
     */
    private suspend fun calcularSaldoBancoRealAteData(
        empregoId: Long,
        data: LocalDate
    ): Int {
        return try {
            calcularBancoHorasUseCase.calcularBancoHistoricoAteData(empregoId, data)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao calcular banco real até $data")
            0
        }
    }

    private suspend fun calcularSaldoInicialDoPeriodo(
        empregoId: Long,
        dataInicioPeriodo: LocalDate
    ): Int {
        val hoje = LocalDate.now()
        val dataReferencia =
            if (dataInicioPeriodo.isAfter(hoje)) hoje else dataInicioPeriodo.minusDays(1)

        if (dataReferencia.isBefore(LocalDate.of(2020, 1, 1))) return 0

        return calcularSaldoBancoRealAteData(
            empregoId = empregoId,
            data = dataReferencia
        )
    }

    fun togglePeriodoSelection(periodo: PeriodoHistorico) {
        _uiState.update { state ->
            val novosPeriodos = if (state.periodosSelecionados.contains(periodo)) {
                if (state.periodosSelecionados.size > 1) state.periodosSelecionados - periodo
                else state.periodosSelecionados
            } else {
                (state.periodosSelecionados + periodo).sortedBy { it.dataInicio }
            }
            state.copy(
                periodosSelecionados = novosPeriodos,
                periodoSelecionado = novosPeriodos.last(),
                diasExpandidos = emptyList()
            )
        }
        carregarHistorico()
    }

    fun setShowPeriodoSelector(show: Boolean) =
        _uiState.update { it.copy(showPeriodoSelector = show) }

    fun selecionarPeriodoUnico(periodo: PeriodoHistorico) {
        _uiState.update {
            it.copy(
                periodosSelecionados = listOf(periodo),
                periodoSelecionado = periodo,
                showPeriodoSelector = false,
                diasExpandidos = emptyList()
            )
        }
        carregarHistorico()
    }

    fun periodoAnterior() {
        val atual = _uiState.value.periodoSelecionado
        val novo = atual.periodoAnterior()
        selecionarPeriodoUnico(novo)
    }

    fun proximoPeriodo() {
        val atual = _uiState.value.periodoSelecionado
        val novo = atual.proximoPeriodo()
        selecionarPeriodoUnico(novo)
    }

    fun irParaPeriodoAtual() {
        val novo = PeriodoHistorico.periodoAtual(_uiState.value.diaInicioFechamento)
        selecionarPeriodoUnico(novo)
    }

    fun toggleDiaExpandido(data: LocalDate) {
        _uiState.update { state ->
            val novosExpandidos = if (state.diasExpandidos.contains(data)) {
                state.diasExpandidos - data
            } else {
                val list = state.diasExpandidos + data
                if (list.size > 4) list.drop(1) else list
            }
            state.copy(diasExpandidos = novosExpandidos)
        }
    }

    fun toggleResumoExpandido() =
        _uiState.update { it.copy(resumoExpandido = !it.resumoExpandido) }

    fun salvarResumoPeriodoConfiguracao(
        itens: Set<ResumoPeriodoCardItem>,
        ordem: List<ResumoPeriodoCardItem>
    ) {
        if (itens.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Mantenha ao menos um indicador visível.") }
            return
        }
        val ordemNormalizada = ordem.distinct().toMutableList().apply {
            ResumoPeriodoCardItem.entries.forEach { if (!contains(it)) add(it) }
        }.toList()
        _uiState.update {
            it.copy(
                resumoPeriodoItensVisiveis = itens,
                resumoPeriodoOrdemItens = ordemNormalizada
            )
        }
        viewModelScope.launch {
            preferenciasRepository.definirResumoPeriodoItensVisiveis(itens.map { item -> item.name }.toSet())
            preferenciasRepository.definirResumoPeriodoOrdemItens(ordemNormalizada.map { item -> item.name })
        }
    }

    fun limparErro() = _uiState.update { it.copy(errorMessage = null) }

    fun exportarParaCsv() {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val periodos = _uiState.value.periodosSelecionados
                if (periodos.isEmpty()) return@launch

                val dataInicio = periodos.minOf { it.dataInicio }
                val dataFim = periodos.maxOf { it.dataFim }

                val stateAtual = _uiState.value
                val ajustesPorData = emptyMap<LocalDate, Int>()

                val resumosDoPeriodo = stateAtual.diasHistorico
                    .asSequence()
                    .filter { info ->
                        info.data >= dataInicio && info.data <= dataFim
                    }
                    .map { it.resumoCompleto }
                    .sortedBy { it.data }
                    .toList()

                val resumoPeriodo = if (resumosDoPeriodo.isNotEmpty()) {
                    GerarResumoPeriodoUseCase.calcular(
                        dataInicio = dataInicio,
                        dataFim = dataFim,
                        resumos = resumosDoPeriodo,
                        ajustes = ajustesPorData
                    )
                } else {
                    val empregoId = empregoIdAtual ?: return@launch
                    gerarResumoPeriodoUseCase(
                        empregoId,
                        dataInicio,
                        dataFim
                    )
                }

                val csv = exportarRelatorioCsvUseCase(resumoPeriodo)
                _uiState.update { it.copy(csvParaExportar = csv, isExporting = false) }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao exportar CSV")
                _uiState.update {
                    it.copy(
                        errorMessage = "Erro ao gerar CSV: ${e.message}",
                        isExporting = false
                    )
                }
            }
        }
    }

    fun limparCsvExportado() = _uiState.update { it.copy(csvParaExportar = null) }

    fun recarregar() = carregarConfiguracaoEHistorico()
}

private data class ResultadoProcessamento(
    val diasHistorico: List<InfoDiaHistorico>,
    val saldosAcumulados: Map<LocalDate, Int>,
    val resumoPeriodo: ResumoPeriodo,
    val todasAusencias: List<Ausencia>,
    val todosFeriados: List<Feriado>
)
