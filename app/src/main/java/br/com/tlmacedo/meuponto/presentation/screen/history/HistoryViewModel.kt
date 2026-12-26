// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import androidx.annotation.StringRes
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import br.com.tlmacedo.meuponto.R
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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/**
 * ViewModel da tela de Histórico. Observação: esta tela deve consumir o banco histórico na data,
 * respeitando eventos de zeramento sem apagar o histórico anterior.
 */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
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
    savedStateHandle: SavedStateHandle,
    clock: Clock = Clock.systemDefaultZone()
) : ViewModel() {

    /** "Hoje" sempre lido do relógio injetado (fixo nos testes). */
    private val hoje: () -> LocalDate = { LocalDate.now(clock) }

    private val saldoCalculador = HistorySaldoCalculador(calcularBancoHorasUseCase, hoje)
    private val exportador = HistoryExportador(gerarResumoPeriodoUseCase, exportarRelatorioCsvUseCase, ajusteSaldoRepository)
    private val gestorFeriados = HistoryFeriadosGestor(feriadoRepository, importarFeriadosNacionaisUseCase, context.resources)
    private val carga = HistoryCarga(
        pontoRepository, ausenciaRepository, feriadoRepository, ajusteSaldoRepository,
        resolverFotoPontoUseCase, montarDiasHistoricoUseCase, saldoCalculador,
        versaoJornadaRepository, configuracaoEmpregoRepository, hoje
    )

    private val _uiState = MutableStateFlow(estadoInicial(hoje()))
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private val preferenciasObservador = HistoryPreferenciasObservador(
        preferenciasRepository, viewModelScope, { transformar -> atualizarEstado(transformar) }, { visualizacaoDefinidaPorArgumento }
    )

    private val _uiEvent = Channel<HistoryUiEvent>(Channel.BUFFERED)
    val uiEvent: Flow<HistoryUiEvent> = _uiEvent.receiveAsFlow()

    private var carregarJob: Job? = null
    private var resumoJob: Job? = null
    private var observacaoJob: Job? = null
    private var saltoPendente: SaltoPendente? = null
    internal var diasDoMesRh: List<InfoDiaHistorico> = emptyList()
    private var empregoIdAtual: Long? = null
    private var empregoAtual: Emprego? = null
    private var configuracaoAtual: ConfiguracaoEmprego? = null
    private var visualizacaoDefinidaPorArgumento: Boolean = false

    init {
        preferenciasObservador.iniciar()

        // Aplica a visão ou o filtro inicial pedido pela navegação.
        when (val argumento = interpretarArgumentoFiltro(savedStateHandle.get<String>(MeuPontoDestinations.ARG_FILTRO))) {
            is ArgumentoFiltroHistory.Visao -> {
                visualizacaoDefinidaPorArgumento = true
                _uiState.update {
                    it.copy(visualizacaoCalendario = argumento.calendario, filtrosAtivos = emptySet())
                }
                gravarPreferencia { preferenciasRepository.definirHistoricoVisualizacaoCalendario(argumento.calendario) }
            }

            is ArgumentoFiltroHistory.Filtro -> _uiState.update { it.copy(filtrosAtivos = setOf(argumento.filtro)) }
            null -> Unit
        }
        carregarConfiguracaoEHistorico()
    }

    fun dispensarDicaArrastarResumo() {
        gravarPreferencia { preferenciasRepository.marcarDicaArrastarResumoVista() }
    }

    fun toggleVisualizacao() {
        val novaVisualizacaoCalendario = !_uiState.value.visualizacaoCalendario

        _uiState.update {
            it.copy(visualizacaoCalendario = novaVisualizacaoCalendario)
        }

        gravarPreferencia { preferenciasRepository.definirHistoricoVisualizacaoCalendario(novaVisualizacaoCalendario) }
    }

    /** Grava a escolha do seletor; o estado muda quando a preferência observada volta. */
    fun definirResumoCiclo(ciclo: Boolean) =
        gravarPreferencia { preferenciasRepository.definirHistoricoResumoCiclo(ciclo) }

    fun alterarFiltro(filtro: FiltroHistorico) =
        _uiState.update { it.copy(filtrosAtivos = alternarFiltro(it.filtrosAtivos, filtro)) }

    fun limparFiltros() =
        _uiState.update { it.copy(filtrosAtivos = emptySet()) }

    private fun carregarConfiguracaoEHistorico() {
        // Um único coletor do emprego ativo: recarregar não pode deixar o anterior vivo.
        observacaoJob?.cancel()
        observacaoJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                obterEmpregoAtivoUseCase.observar().collect { emprego ->
                    val empregoId = emprego?.id

                    if (empregoId == null) {
                        saltoPendente = null // sem emprego não há carga que o conclua
                        _uiState.update { it.copy(isLoading = false, semEmprego = true, erroCarga = null) }
                        return@collect
                    }

                    // Qualquer emissão do emprego ativo pode mudar o saldo (jornada, banco de horas).
                    carga.invalidarSaldos()
                    val trocouDeEmprego = empregoIdAtual != null && empregoIdAtual != empregoId
                    if (trocouDeEmprego) descartarDadosDoEmpregoAnterior()
                    empregoIdAtual = empregoId
                    empregoAtual = emprego
                    configuracaoAtual = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
                    val versaoVigente = versaoJornadaRepository.buscarVigente(empregoId)

                    val diaInicio = versaoVigente?.diaInicioFechamentoRH ?: 1

                    _uiState.update { state ->
                        state.comLimiteDoEmprego(emprego, hoje()).copy(
                            nomeEmprego = emprego.nome,
                            apelidoEmprego = emprego.apelido,
                            logoEmprego = emprego.logo,
                            diaInicioFechamento = diaInicio,
                            bancoHorasHabilitado = versaoVigente?.temBancoHoras == true,
                            versaoCiclo = versaoVigente,
                            semEmprego = false
                        )
                    }

                    carregarHistorico()
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar configuração e histórico")
                // A coleta acabou: cargas em voo não têm mais quem as renove nem mostre o erro.
                carregarJob?.cancel()
                resumoJob?.cancel()
                // Sem configuração lida, "Tentar de novo" precisa refazer este fluxo, não só a janela.
                empregoIdAtual = null
                val mensagem = mensagemDeErroDeCarga(context.resources, e)
                publicarErroDeCarga(mensagem) { it.comErroDaJanela(mensagem) }
            }
        }
    }

    /** Único ponto que publica uma falha de carga: atualiza o estado e avisa o usuário pelo snackbar. */
    private fun publicarErroDeCarga(mensagem: String, transformar: (HistoryUiState) -> HistoryUiState) {
        _uiState.update(transformar)
        saltoPendente?.let { salto ->
            // Falha com salto à espera: dia visível e resumo voltam ao que eram antes do salto.
            saltoPendente = null
            atualizarEstado { it.copy(diaVisivel = salto.diaVisivelAnterior) }
        }
        _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(mensagem))
    }

    /** Só pede a rolagem quando os dados do mês do salto já chegaram. */
    private fun rolarSeJanelaChegou() {
        val salto = saltoPendente?.takeIf { _uiState.value.janelaRecebidaCobre(it.dia) } ?: return
        saltoPendente = null
        _uiEvent.trySend(HistoryUiEvent.RolarParaData(salto.dia))
    }

    /** Troca de emprego: cargas em voo são do emprego anterior e seus dados não podem ficar na tela. */
    private fun descartarDadosDoEmpregoAnterior() {
        carregarJob?.cancel()
        resumoJob?.cancel()
        diasDoMesRh = emptyList()
        saltoPendente = null
        _uiState.update { it.paraNovoEmprego(hoje()) }
    }

    /** Lê a janela de meses carregada e o mês de RH visível (resumo do cabeçalho). */
    fun carregarHistorico() {
        carregarJanela()
        carregarResumo()
    }

    /** Carga contínua: do 1º dia do mês mais antigo ao fim do mais recente. */
    private fun carregarJanela() {
        carregarJob?.cancel()
        val empregoId = empregoIdAtual
        val emprego = empregoAtual
        if (empregoId == null || emprego == null) {
            saltoPendente = null // sem emprego nenhuma carga conclui o salto: descarta em vez de deixá-lo vivo
            return
        }
        val estado = _uiState.value
        carregarJob = viewModelScope.launch {
            // O indicador de carregando só aparece na primeira carga: ao ampliar a janela a lista
            // continua na tela e a posição de rolagem é preservada.
            _uiState.update { it.copy(isLoading = it.diasHistorico.isEmpty(), errorMessage = null) }
            try {
                carga.observarPorMes(
                    empregoId, emprego, configuracaoAtual,
                    estado.janelaPedida.maisAntigo.atDay(1),
                    estado.janelaPedida.maisRecente.atEndOfMonth()
                ).collect { dados ->
                    _uiState.update {
                        it.comDadosDaJanela(dados, estado.janelaPedida)
                    }
                    rolarSeJanelaChegou()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar histórico")
                // Falha encerra a carga em voo: sem isso a rolagem ficaria esperando para sempre.
                val mensagem = mensagemDeErroDeCarga(context.resources, e)
                publicarErroDeCarga(mensagem) { it.comErroDaJanela(mensagem) }
            }
        }
    }

    /**
     * Resumo do cabeçalho: calculado sobre o período visível (mês de RH ou ciclo do banco), com o mesmo
     * caso de uso. Roda à parte da janela porque o período pode ultrapassar o fim do mês carregado.
     */
    private fun carregarResumo() {
        resumoJob?.cancel()
        val empregoId = empregoIdAtual ?: return
        val emprego = empregoAtual ?: return
        val periodo = _uiState.value.periodoResumoVisivel
        // Novo pedido (troca de mês, retry): o erro do pedido anterior não vale mais.
        _uiState.update { it.copy(erroResumo = false) }
        resumoJob = viewModelScope.launch {
            try {
                carga.observar(empregoId, emprego, configuracaoAtual, periodo.dataInicio, periodo.dataFim)
                    .collect { dados ->
                        diasDoMesRh = dados.resultado.diasHistorico
                        _uiState.update { it.comResumoDoMes(dados, periodo) }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao calcular o resumo do período")
                // Sem números velhos: o resumo de outro mês não pode alimentar a tela nem a exportação.
                diasDoMesRh = emptyList()
                val mensagem = mensagemDeErroDoResumo(context.resources, e)
                _uiState.update { it.comErroDoResumo(mensagem) }
                _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(mensagem))
            }
        }
    }

    fun carregarMesAnterior() {
        // No limite da admissão a rolagem para trás simplesmente para: nada é pedido ao banco.
        // Com falha de carga pendente a rolagem não repete o pedido sozinha: só "Tentar de novo".
        if (!_uiState.value.podeVoltarMes || _uiState.value.erroCarga != null) return
        _uiState.update { it.copy(janelaPedida = it.janelaPedida.copy(maisAntigo = it.janelaPedida.maisAntigo.minusMonths(1))) }
        carregarJanela()
    }

    /** "Carregar mais" do rodapé do filtro: reinicia o limite de cargas sem novidade e pede o mês anterior. */
    fun carregarMaisComFiltro() {
        if (!_uiState.value.podeVoltarMes) return
        // Sem emprego lido (a observação falhou) não há janela a ampliar: refaz a leitura inteira.
        if (empregoIdAtual == null) return tentarDeNovo()
        // Ação explícita do usuário: libera o pedido mesmo depois de uma falha de carga.
        _uiState.update { it.copy(geracaoCarregarMais = it.geracaoCarregarMais + 1, erroCarga = null) }
        carregarMesAnterior()
    }

    /** "Tentar de novo" do resumo do período. */
    fun tentarResumoDeNovo() = carregarResumo()

    /** "Tentar de novo" do estado de erro: relê a janela ou, se nem o emprego chegou, a configuração. */
    fun tentarDeNovo() {
        // O erro fica até a primeira entrega de dados (comDadosDaJanela): a rolagem segue pausada no retry.
        if (empregoIdAtual == null) recarregar() else carregarHistorico()
    }

    fun carregarProximoMes() {
        if (!_uiState.value.podeAvancarMes(hoje()) || _uiState.value.erroCarga != null) return
        _uiState.update { it.copy(janelaPedida = it.janelaPedida.copy(maisRecente = it.janelaPedida.maisRecente.plusMonths(1))) }
        carregarJanela()
    }

    /** Aplica [transformar] ao estado; se o período do resumo mudou (rolagem, preferência Mês de RH | Ciclo), relê o resumo. */
    private fun atualizarEstado(transformar: (HistoryUiState) -> HistoryUiState) {
        val antes = _uiState.value.periodoResumoVisivel
        _uiState.update(transformar)
        if (_uiState.value.periodoResumoVisivel != antes) carregarResumo()
    }

    /** Informa o dia à vista na rolagem; só relê o resumo quando o período (mês de RH ou ciclo) muda. */
    fun definirDiaVisivel(data: LocalDate) {
        atualizarEstado { it.copy(diaVisivel = data) }
    }

    fun irParaHoje() = irParaDia(hoje())

    fun irParaMes(ano: Int, mes: Int) {
        val alvo = YearMonth.of(ano, mes)
        val ultimo = YearMonth.from(hoje()).plusYears(LIMITE_FUTURO_ANOS)
        irParaDia(diaRepresentativo(minOf(alvo, ultimo), hoje()))
    }

    /** Garante o mês de [dia] na janela, torna-o o dia visível e pede à tela para rolar até ele. */
    fun irParaDia(diaPedido: LocalDate) {
        val antes = _uiState.value
        val dia = antes.diaDentroDoLimite(diaPedido, hoje())
        saltoPendente = SaltoPendente(dia, saltoPendente?.diaVisivelAnterior ?: antes.diaVisivel)
        val janela = antes.janelaPedida.incluindo(
            YearMonth.from(dia), YearMonth.from(hoje()).plusYears(LIMITE_FUTURO_ANOS), antes.mesMaisAntigoPermitido
        )
        _uiState.update {
            it.copy(janelaPedida = janela, diaVisivel = dia)
        }
        val depois = _uiState.value
        if (depois.janelaPedida != antes.janelaPedida) carregarJanela()
        if (depois.periodoResumoVisivel != antes.periodoResumoVisivel) carregarResumo()
        rolarSeJanelaChegou()
    }

    fun abrirDia(data: LocalDate) = _uiState.update { it.copy(diaAberto = data) }

    fun fecharDia() = _uiState.update { it.copy(diaAberto = null) }

    fun salvarResumoPeriodoConfiguracao(
        itens: Set<ResumoPeriodoCardItem>,
        ordem: List<ResumoPeriodoCardItem>
    ) {
        if (itens.isEmpty()) {
            val mensagem = texto(R.string.historico_manter_um_indicador)
            _uiState.update { it.copy(errorMessage = mensagem) }
            _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(mensagem))
            return
        }
        val ordemNormalizada = normalizarOrdemResumo(ordem)
        _uiState.update {
            it.copy(
                resumoPeriodoItensVisiveis = itens,
                resumoPeriodoOrdemItens = ordemNormalizada
            )
        }
        gravarPreferencia {
            preferenciasRepository.definirResumoPeriodoItensVisiveis(itens.map { item -> item.name }.toSet())
            preferenciasRepository.definirResumoPeriodoOrdemItens(ordemNormalizada.map { item -> item.name })
        }
    }

    /** Grava preferência sem derrubar o viewModelScope: falha vira aviso (o cancelamento passa). */
    private fun gravarPreferencia(gravar: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                gravar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar preferência do Histórico")
                _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(texto(R.string.historico_erro_preferencia)))
            }
        }
    }

    private fun texto(@StringRes id: Int): String = context.resources.getString(id)

    fun limparErro() = _uiState.update { it.copy(errorMessage = null) }

    fun exportarParaCsv() {
        if (_uiState.value.erroResumo || (empregoIdAtual != null && !_uiState.value.resumoEmDia)) {
            // Resumo com erro ou pendente (retry em voo; sem emprego o exportador avisa à parte): nada é exportado e o usuário é avisado.
            _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(texto(R.string.historico_erro_csv)))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val csv = exportador.gerarCsv(_uiState.value, empregoIdAtual, diasDoMesRh)
                if (csv == null) {
                    // Sem emprego para consultar o resumo: nada a exportar. O botão não pode ficar preso
                    // e o usuário precisa saber que nada foi gerado.
                    _uiState.update { it.copy(isExporting = false) }
                    _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(texto(R.string.historico_csv_indisponivel)))
                    return@launch
                }
                _uiState.update { it.copy(csvParaExportar = csv, isExporting = false) }
                val nomeArquivo = nomeArquivoCsv(_uiState.value.periodoResumoVisivel)
                _uiEvent.trySend(HistoryUiEvent.CompartilharCsv(csv, nomeArquivo))
            } catch (e: CancellationException) {
                // O botão não pode ficar preso em "exportando" e o cancelamento não é erro do usuário.
                _uiState.update { it.copy(isExporting = false) }
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao exportar CSV")
                val mensagem = texto(R.string.historico_erro_csv)
                _uiState.update { it.copy(errorMessage = mensagem, isExporting = false) }
                _uiEvent.trySend(HistoryUiEvent.MostrarMensagem(mensagem))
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
            HistoryAction.CarregarMais -> carregarMaisComFiltro()
            is HistoryAction.DefinirResumoCiclo -> definirResumoCiclo(action.ciclo)
            HistoryAction.TentarDeNovo -> tentarDeNovo()
            HistoryAction.TentarResumoDeNovo -> tentarResumoDeNovo()
        }
    }
}
