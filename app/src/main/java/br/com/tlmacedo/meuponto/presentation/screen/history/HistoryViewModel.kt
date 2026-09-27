// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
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
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val montarDiasHistoricoUseCase: MontarDiasHistoricoUseCase,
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
                    montarDiasHistoricoUseCase(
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
