// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeCargaDoDia.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ListarEmpregosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.foto.ResolverFotoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ListarPendenciasPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.ValidarIntegridadeDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalcularPrevisaoPontosUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.DeterminarProximoTipoPontoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.util.ComprovanteImageStorage
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Carga do dia na Home: usuário, emprego ativo e configuração, pontos/resumo do dia observados,
 * validação de integridade, pendências gerais e atualização do widget.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeCargaDoDia(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val viewModelScope: CoroutineScope,
    private val calcularPrevisaoPontosUseCase: CalcularPrevisaoPontosUseCase,
    private val determinarProximoTipoPontoUseCase: DeterminarProximoTipoPontoUseCase,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val listarEmpregosUseCase: ListarEmpregosUseCase,
    private val configuracaoEmpregoRepository: ConfiguracaoEmpregoRepository,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val comprovanteImageStorage: ComprovanteImageStorage,
    private val pontoRepository: PontoRepository,
    private val authRepository: AuthRepository,
    private val syncPontoStatusWithWearUseCase: br.com.tlmacedo.meuponto.domain.usecase.wear.SyncPontoStatusWithWearUseCase,
    private val validarIntegridadeDiaUseCase: ValidarIntegridadeDiaUseCase,
    private val listarPendenciasPontoUseCase: ListarPendenciasPontoUseCase,
    private val resolverFotoPontoUseCase: ResolverFotoPontoUseCase,
    private val compartilhado: HomeEstadoCompartilhado,
    private val carregarBancoHoras: () -> Unit,
    private val carregarFechamentoCicloAnterior: () -> Unit,
    private val verificarCicloBancoHoras: () -> Unit,
    private val obterApelidoSalvo: suspend () -> String? = { null }
) {
    private var usuarioLogado by compartilhado::usuarioLogado
    private var pontoIdPendenteDestaque by compartilhado::pontoIdPendenteDestaque

    private var pontosCollectionJob: Job? = null
    private var pendenciasGeraisJob: Job? = null

    // ══════════════════════════════════════════════════════════════════════
    // RECARREGAR CONFIGURAÇÃO E PENDÊNCIAS GERAIS (quando volta de outras telas)
    // Também recarrega as pendências gerais do emprego ativo; o nome foi mantido para não
    // alterar HomeAction, o despachante, a HomeScreen e os testes.
    // ══════════════════════════════════════════════════════════════════════
    internal fun recarregarConfiguracaoEmprego() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        // Retomada da Home (ex.: volta da tela de Pendências): mantém a lista atual até chegar a nova
        carregarPendenciasGerais(empregoId)
        viewModelScope.launch {
            val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            _uiState.update { it.copy(configuracaoEmprego = configuracao) }
            Timber.d("Configuração recarregada: fotoObrigatoria=${configuracao?.fotoObrigatoria}")
        }
    }

    internal fun carregarUsuarioLogado() {
        viewModelScope.launch {
            authRepository.observarUsuarioLogado().collect { usuario ->
                usuarioLogado = usuario
                // Nome curto para o texto compartilhado (CHM-20261110-DED31C20), mesma ordem da splash.
                val nome = runCatching {
                    resolverNomeParaCompartilhar(obterApelidoSalvo, { authRepository.obterApelidoUltimoUsuario() }, usuario)
                }.getOrNull()
                _uiState.update { it.copy(nomeUsuarioLogado = nome) }
            }
        }
    }

    internal fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collect { emprego ->
                val empregoAnterior = _uiState.value.empregoAtivo
                _uiState.update { it.copy(empregoAtivo = emprego) }

                if (emprego != null) {
                    if (empregoAnterior?.id != emprego.id) {
                        carregarConfiguracaoEmprego(emprego.id)
                        carregarPontosDoDia()
                        carregarBancoHoras()
                        carregarFechamentoCicloAnterior()
                        verificarCicloBancoHoras()
                    }
                    // Carrega pendências sempre que o emprego ativo mudar (ou periodicamente)
                    carregarPendenciasGerais(emprego.id)
                }
            }
        }
    }

    internal fun carregarConfiguracaoEmprego(empregoId: Long) {
        viewModelScope.launch {
            val configuracao = configuracaoEmpregoRepository.buscarPorEmpregoId(empregoId)
            _uiState.update { it.copy(configuracaoEmprego = configuracao) }
        }
    }

    internal fun carregarEmpregos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEmpregos = true) }
            listarEmpregosUseCase.observarAtivos().collect { empregosComResumo ->
                _uiState.update {
                    it.copy(
                        empregosDisponiveis = empregosComResumo.map { er -> er.emprego },
                        isLoadingEmpregos = false
                    )
                }
            }
        }
    }

    internal fun carregarPontosDoDia() {
        Timber.i("evento=home_estado_fluxo_inicio func=carregarPontosDoDia")
        pontosCollectionJob?.cancel()

        val data = _uiState.value.dataSelecionada
        val empregoId = _uiState.value.empregoAtivo?.id ?: return

        pontosCollectionJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            obterResumoDiaCompletoUseCase.observar(empregoId, data).catch { erro ->
                /*
                 * O emprego pode deixar de existir com a Home ainda viva na pilha (exclusão de
                 * conta apaga o banco). Sem tratar, a falha derrubava o app no meio da exclusão.
                 */
                Timber.w(erro, "evento=home_resumo_dia_falha empregoId=%d", empregoId)
                _uiState.update { it.copy(isLoading = false) }
            }.collect { resumoCompleto ->
                val proximoTipo = determinarProximoTipoPontoUseCase(resumoCompleto.pontos)

                val previsao = if (data == LocalDate.now()) {
                    resumoCompleto.contextoJornadaDia?.let { contexto ->
                        calcularPrevisaoPontosUseCase(
                            pontosRegistrados = resumoCompleto.pontos,
                            contextoJornadaDia = contexto
                        )
                    }
                } else null

                _uiState.update {
                    it.copy(
                        pontosHoje = resumoCompleto.pontos,
                        resumoDia = resumoCompleto.resumoDia,
                        resumoDiaCompleto = resumoCompleto,
                        feriadosDoDia = resumoCompleto.feriadosDoDia,
                        ausenciasDoDia = resumoCompleto.ausencias,
                        ausenciaDoDia = resumoCompleto.ausenciaPrincipal,
                        metadataFerias = resumoCompleto.metadataFerias,
                        versaoJornadaAtual = null,
                        proximoTipo = proximoTipo,
                        previsaoPontos = previsao,
                        isLoading = false
                    )
                }

                pontoIdPendenteDestaque?.let { pendenteId ->
                    pontoIdPendenteDestaque = null
                    val intervalo = resumoCompleto.intervalos.firstOrNull {
                        it.entrada.id == pendenteId || it.saida?.id == pendenteId
                    }
                    if (intervalo != null) {
                        Timber.i(
                            "evento=home_busca_destacar_item_resolvido func=carregarPontosDoDia pontoId=%d itemKey=intervalo-%d",
                            pendenteId,
                            intervalo.entrada.id
                        )
                        _uiState.update {
                            it.copy(itemKeyParaDestacar = "intervalo-${intervalo.entrada.id}")
                        }
                    } else {
                        Timber.w(
                            "evento=home_busca_destacar_item_nao_encontrado func=carregarPontosDoDia pontoId=%d data=%s",
                            pendenteId,
                            resumoCompleto.data
                        )
                    }
                }

                // Reconciliar fotos: detecta arquivos novos no disco E limpa paths obsoletos
                viewModelScope.launch {
                    resumoCompleto.pontos.forEach { ponto ->
                        resolverFotoPontoUseCase(ponto)
                    }
                }

                // Sincronizar com Wear OS sempre que os pontos do dia mudarem
                if (data == LocalDate.now()) {
                    syncPontoStatusWithWearUseCase()
                }
                verificarInconsistencias(empregoId, resumoCompleto)
            }
        }
    }

    private suspend fun verificarInconsistencias(
        empregoId: Long,
        resumoCompleto: br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
    ) {
        val configuracao = _uiState.value.configuracaoEmprego
        val pontosAnteriores = if (resumoCompleto.pontos.isNotEmpty()) {
            pontoRepository.buscarPorEmpregoEData(empregoId, resumoCompleto.data.minusDays(1))
        } else emptyList()

        val pendencia = validarIntegridadeDiaUseCase(
            resumo = resumoCompleto,
            configuracaoEmprego = configuracao,
            pontosAnteriores = pontosAnteriores
        )

        _uiState.update {
            it.copy(
                pendenciaDiaSelecionado = pendencia,
                pendenciasGerais = reconciliarPendenciasGeraisHome(
                    atuais = it.pendenciasGerais,
                    pendenciaAtualizada = pendencia,
                    dataAtualizada = resumoCompleto.data,
                    diaTemPontos = resumoCompleto.pontos.isNotEmpty()
                ),
                // InconsistênciaHoje continua apenas para o popup de 'Hoje'
                inconsistenciaHoje = if (resumoCompleto.isHoje) pendencia else it.inconsistenciaHoje
            )
        }
    }

    private fun carregarPendenciasGerais(empregoId: Long) {
        // Uma nova recarga cancela a anterior: só a última grava as pendências gerais
        pendenciasGeraisJob?.cancel()
        pendenciasGeraisJob = viewModelScope.launch {
            try {
                // Carrega pendências dos últimos 30 dias até hoje
                val dataFim = LocalDate.now()
                val dataInicio = dataFim.minusDays(30)

                val resultado = listarPendenciasPontoUseCase(empregoId, dataInicio, dataFim)

                // Consolida todas as pendências (BLOQUEADOS, PENDENTES e INFORMATIVOS)
                val todas = (resultado.bloqueados + resultado.pendentes + resultado.informativos)
                    .distinctBy { it.data }
                    .sortedByDescending { it.data }

                _uiState.update { it.copy(pendenciasGerais = todas) }
            } catch (e: CancellationException) {
                // Cancelamento não é erro e não limpa a lista atual
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar pendências gerais")
            }
        }
    }

    internal fun recarregarDados() {
        carregarPontosDoDia()
        carregarBancoHoras()
    }

    internal fun atualizarWidget() {
        val request =
            androidx.work.OneTimeWorkRequestBuilder<br.com.tlmacedo.meuponto.presentation.widget.WidgetUpdateWorker>()
                .build()
        // O WorkManager usa o contexto da aplicação para agendar a tarefa de atualização do widget
        androidx.work.WorkManager.getInstance(comprovanteImageStorage.appContext).enqueue(request)
    }
}

/**
 * Mantém a lista geral de pendências sincronizada com a validação mais recente
 * do dia selecionado.
 *
 * A Home usa pendenciasGerais para exibir alertas de dias anteriores. Quando uma
 * pendência é justificada no próprio dia, pendenciaDiaSelecionado passa a ser INFO,
 * mas pendenciasGerais pode continuar com a versão antiga bloqueante/pendente.
 * Esta reconciliação substitui a entrada da mesma data pela versão atualizada.
 */
internal fun reconciliarPendenciasGeraisHome(
    atuais: List<PendenciaDia>,
    pendenciaAtualizada: PendenciaDia?,
    dataAtualizada: LocalDate,
    diaTemPontos: Boolean = false
): List<PendenciaDia> {
    // A validação do dia selecionado roda sem o contexto de "dia sem registro"; ao não
    // devolver pendência, não pode apagar a falta de um dia ainda vazio (o aviso oscilaria);
    // se o dia ganhou ponto, a falta deixa de valer e sai.
    val semDataAtualizada = atuais.filterNot {
        it.data == dataAtualizada && !(pendenciaAtualizada == null && !diaTemPontos && it.isFaltaSemJustificativa())
    }

    return if (pendenciaAtualizada != null) {
        (semDataAtualizada + pendenciaAtualizada)
    } else {
        semDataAtualizada
    }
        .distinctBy { it.data }
        .sortedByDescending { it.data }
}

private fun PendenciaDia.isFaltaSemJustificativa() =
    inconsistencias.any { it.inconsistencia == Inconsistencia.FALTA_SEM_JUSTIFICATIVA }
