// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.FeriadoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.feriado.ImportarFeriadosNacionaisUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularBancoHorasUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.ExportarRelatorioCsvUseCase
import br.com.tlmacedo.meuponto.domain.usecase.relatorio.GerarResumoPeriodoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.YearMonth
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
    montarDiasHistoricoUseCase: MontarDiasHistoricoUseCase,
    calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val ajusteSaldoRepository: AjusteSaldoRepository,
    private val preferenciasRepository: PreferenciasRepository,
    gerarResumoPeriodoUseCase: GerarResumoPeriodoUseCase,
    exportarRelatorioCsvUseCase: ExportarRelatorioCsvUseCase,
    private val resolverFotoPontoUseCase: ResolverFotoPontoUseCase,
    importarFeriadosNacionaisUseCase: ImportarFeriadosNacionaisUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val saldoCalculador = HistorySaldoCalculador(calcularBancoHorasUseCase)
    private val exportador = HistoryExportador(gerarResumoPeriodoUseCase, exportarRelatorioCsvUseCase)
    private val gestorFeriados = HistoryFeriadosGestor(feriadoRepository, importarFeriadosNacionaisUseCase)
    private val carga = HistoryCarga(
        pontoRepository, ausenciaRepository, feriadoRepository, ajusteSaldoRepository,
        resolverFotoPontoUseCase, montarDiasHistoricoUseCase, saldoCalculador,
        versaoJornadaRepository, configuracaoEmpregoRepository
    )

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<HistoryUiEvent>(Channel.BUFFERED)
    val uiEvent: Flow<HistoryUiEvent> = _uiEvent.receiveAsFlow()

    private var carregarJob: Job? = null
    private var resumoJob: Job? = null
    private var diasDoMesRh: List<InfoDiaHistorico> = emptyList()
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
            it.copy(visualizacaoCalendario = novaVisualizacaoCalendario)
        }

        viewModelScope.launch {
            preferenciasRepository.definirHistoricoVisualizacaoCalendario(
                novaVisualizacaoCalendario
            )
        }
    }

    fun alterarFiltro(filtro: FiltroHistorico) {
        _uiState.update { state ->
            // "Todos" é o conjunto vazio; selecionar qualquer chip o desmarca e, ao desmarcar o
            // único chip ativo, o conjunto esvazia e volta a ser "Todos".
            val novosFiltros = if (filtro == FiltroHistorico.TODOS) {
                emptySet()
            } else if (state.filtrosAtivos.contains(filtro)) {
                state.filtrosAtivos - filtro
            } else {
                state.filtrosAtivos + filtro
            }
            state.copy(filtrosAtivos = novosFiltros)
        }
    }

    fun limparFiltros() =
        _uiState.update { it.copy(filtrosAtivos = emptySet()) }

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

                    // Qualquer emissão do emprego ativo pode mudar o saldo (jornada, banco de horas).
                    carga.invalidarSaldos()
                    empregoIdAtual = empregoId
                    empregoAtual = emprego
                    configuracaoAtual = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
                    val versaoVigente = versaoJornadaRepository.buscarVigente(empregoId)

                    val diaInicio = versaoVigente?.diaInicioFechamentoRH ?: 1

                    _uiState.update { state ->
                        state.copy(
                            nomeEmprego = emprego.nome,
                            apelidoEmprego = emprego.apelido,
                            logoEmprego = emprego.logo,
                            diaInicioFechamento = diaInicio
                        )
                    }

                    carregarHistorico()
                }

            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar configuração e histórico")
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
                e.message?.let { _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(it)) }
            }
        }
    }

    /** Lê a janela de meses carregada e o mês de RH visível (resumo do cabeçalho). */
    fun carregarHistorico() {
        carregarJanela()
        carregarResumoMesRh()
    }

    /** Carga contínua: do 1º dia do mês mais antigo ao fim do mais recente. */
    private fun carregarJanela() {
        carregarJob?.cancel()
        val empregoId = empregoIdAtual ?: return
        val emprego = empregoAtual ?: return
        val estado = _uiState.value
        carregarJob = viewModelScope.launch {
            // O indicador de carregando só aparece na primeira carga: ao ampliar a janela a lista
            // continua na tela e a posição de rolagem é preservada.
            _uiState.update { it.copy(isLoading = it.diasHistorico.isEmpty(), errorMessage = null) }
            try {
                carga.observarPorMes(
                    empregoId, emprego, configuracaoAtual,
                    estado.mesMaisAntigoCarregado.atDay(1),
                    estado.mesMaisRecenteCarregado.atEndOfMonth()
                ).collect { dados ->
                    _uiState.update { state ->
                        state.copy(
                            diasHistorico = dados.resultado.diasHistorico,
                            saldosAcumuladosPorDia = dados.resultado.saldosAcumulados,
                            todasAusencias = dados.resultado.todasAusencias,
                            todosFeriados = dados.resultado.todosFeriados,
                            janelaRecebidaAntigo = estado.mesMaisAntigoCarregado,
                            janelaRecebidaRecente = estado.mesMaisRecenteCarregado,
                            isLoading = false
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar histórico")
                // Falha encerra a carga em voo: sem isso a rolagem ficaria esperando para sempre.
                _uiState.update {
                    it.copy(
                        errorMessage = e.message,
                        isLoading = false,
                        janelaRecebidaAntigo = estado.mesMaisAntigoCarregado,
                        janelaRecebidaRecente = estado.mesMaisRecenteCarregado
                    )
                }
                e.message?.let { _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(it)) }
            }
        }
    }

    /**
     * Resumo do cabeçalho: calculado sobre o mês de RH visível, com o mesmo caso de uso de antes.
     * Roda à parte da janela porque o mês de RH pode ultrapassar o fim do mês carregado.
     */
    private fun carregarResumoMesRh() {
        resumoJob?.cancel()
        val empregoId = empregoIdAtual ?: return
        val emprego = empregoAtual ?: return
        val mesRh = _uiState.value.mesRhVisivel
        resumoJob = viewModelScope.launch {
            try {
                carga.observar(empregoId, emprego, configuracaoAtual, mesRh.dataInicio, mesRh.dataFim)
                    .collect { dados ->
                        diasDoMesRh = dados.resultado.diasHistorico
                        _uiState.update {
                            it.copy(
                                saldoInicialPeriodo = dados.saldoInicial,
                                resumoPeriodo = dados.resultado.resumoPeriodo
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao calcular o resumo do mês de RH")
                _uiState.update { it.copy(errorMessage = e.message) }
                e.message?.let { _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(it)) }
            }
        }
    }

    fun carregarMesAnterior() {
        _uiState.update { it.copy(mesMaisAntigoCarregado = it.mesMaisAntigoCarregado.minusMonths(1)) }
        carregarJanela()
    }

    fun carregarProximoMes() {
        if (!_uiState.value.podeAvancarMes) return
        _uiState.update { it.copy(mesMaisRecenteCarregado = it.mesMaisRecenteCarregado.plusMonths(1)) }
        carregarJanela()
    }

    /** Informa o dia à vista na rolagem; só relê o resumo quando o mês de RH muda. */
    fun definirDiaVisivel(data: LocalDate) {
        val antes = _uiState.value.mesRhVisivel
        _uiState.update { it.copy(diaVisivel = data) }
        if (_uiState.value.mesRhVisivel != antes) carregarResumoMesRh()
    }

    fun irParaHoje() = irParaDia(LocalDate.now())

    fun irParaMes(ano: Int, mes: Int) {
        val alvo = YearMonth.of(ano, mes)
        val ultimo = YearMonth.now().plusYears(LIMITE_FUTURO_ANOS)
        irParaDia(diaRepresentativo(minOf(alvo, ultimo)))
    }

    /** Garante o mês de [dia] na janela, torna-o o dia visível e pede à tela para rolar até ele. */
    private fun irParaDia(dia: LocalDate) {
        val antes = _uiState.value
        val janela = JanelaMeses(antes.mesMaisAntigoCarregado, antes.mesMaisRecenteCarregado)
            .incluindo(YearMonth.from(dia), YearMonth.now().plusYears(LIMITE_FUTURO_ANOS))
        _uiState.update {
            it.copy(
                mesMaisAntigoCarregado = janela.maisAntigo,
                mesMaisRecenteCarregado = janela.maisRecente,
                diaVisivel = dia
            )
        }
        val depois = _uiState.value
        if (depois.mesMaisAntigoCarregado != antes.mesMaisAntigoCarregado ||
            depois.mesMaisRecenteCarregado != antes.mesMaisRecenteCarregado
        ) carregarJanela()
        if (depois.mesRhVisivel != antes.mesRhVisivel) carregarResumoMesRh()
        _uiEvent.trySend(HistoryUiEvent.RolarParaData(dia))
    }

    fun abrirDia(data: LocalDate) = _uiState.update { it.copy(diaAberto = data) }

    fun fecharDia() = _uiState.update { it.copy(diaAberto = null) }

    fun toggleResumoExpandido() =
        _uiState.update { it.copy(resumoExpandido = !it.resumoExpandido) }

    fun salvarResumoPeriodoConfiguracao(
        itens: Set<ResumoPeriodoCardItem>,
        ordem: List<ResumoPeriodoCardItem>
    ) {
        if (itens.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Mantenha ao menos um indicador visível.") }
            _uiEvent.trySend(HistoryUiEvent.MostrarMensagem("Mantenha ao menos um indicador visível."))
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
                val csv = exportador.gerarCsv(_uiState.value, empregoIdAtual, diasDoMesRh)
                if (csv == null) {
                    // Sem emprego para consultar o resumo: nada a exportar, e o botão não pode ficar preso.
                    _uiState.update { it.copy(isExporting = false) }
                    return@launch
                }
                _uiState.update { it.copy(csvParaExportar = csv, isExporting = false) }
                val nomeArquivo = "meuponto_relatorio_${
                    _uiState.value.mesRhVisivel.descricaoCurta.replace("/", "_")
                }.csv"
                _uiEvent.trySend(HistoryUiEvent.CompartilharCsv(csv, nomeArquivo))
            } catch (e: Exception) {
                Timber.e(e, "Erro ao exportar CSV")
                _uiState.update {
                    it.copy(
                        errorMessage = "Erro ao gerar CSV: ${e.message}",
                        isExporting = false
                    )
                }
                _uiEvent.trySend(HistoryUiEvent.MostrarMensagem("Erro ao gerar CSV: ${e.message}"))
            }
        }
    }

    fun abrirDialogoImportacao() = _uiState.update { it.copy(mostrarDialogoImportacao = true) }

    fun fecharDialogoImportacao() = _uiState.update { it.copy(mostrarDialogoImportacao = false) }

    /** Importa os feriados nacionais; a lista se atualiza sozinha e o resultado vai ao snackbar. */
    fun importarFeriadosNacionais() {
        if (_uiState.value.importacaoEmAndamento) return
        viewModelScope.launch {
            _uiState.update { it.copy(importacaoEmAndamento = true) }
            val mensagem = gestorFeriados.importarNacionais()
            _uiState.update { it.copy(importacaoEmAndamento = false, mostrarDialogoImportacao = false) }
            _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(mensagem))
        }
    }

    /** Ativa/desativa um feriado; só avisa o usuário quando der erro. */
    fun alternarFeriadoAtivo(feriado: Feriado) {
        viewModelScope.launch {
            gestorFeriados.alternarAtivo(feriado)?.let { _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(it)) }
        }
    }

    fun limparCsvExportado() = _uiState.update { it.copy(csvParaExportar = null) }

    fun recarregar() = carregarConfiguracaoEHistorico()

    /** Ponto único de entrada das ações da tela; apenas encaminha para as funções públicas. */
    fun onAction(action: HistoryAction) {
        when (action) {
            is HistoryAction.AlterarFiltro -> alterarFiltro(action.filtro)
            HistoryAction.LimparFiltros -> limparFiltros()
            is HistoryAction.AbrirDia -> abrirDia(action.data)
            HistoryAction.FecharDia -> fecharDia()
            HistoryAction.ToggleResumoExpandido -> toggleResumoExpandido()
            HistoryAction.ToggleVisualizacao -> toggleVisualizacao()
            is HistoryAction.SalvarResumoConfig ->
                salvarResumoPeriodoConfiguracao(action.itens, action.ordem)
            HistoryAction.DispensarDicaArrastar -> dispensarDicaArrastarResumo()
            HistoryAction.Exportar -> exportarParaCsv()
            HistoryAction.IrParaHoje -> irParaHoje()
            is HistoryAction.IrParaMes -> irParaMes(action.ano, action.mes)
            HistoryAction.ImportarFeriados -> abrirDialogoImportacao()
            HistoryAction.ConfirmarImportacaoFeriados -> importarFeriadosNacionais()
            HistoryAction.FecharDialogoImportacao -> fecharDialogoImportacao()
            is HistoryAction.AlternarFeriadoAtivo -> alternarFeriadoAtivo(action.feriado)
        }
    }
}
