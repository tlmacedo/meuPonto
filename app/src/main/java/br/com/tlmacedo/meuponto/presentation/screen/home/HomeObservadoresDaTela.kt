// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeObservadoresDaTela.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.selecionarProximaFeriasCountdown
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Observadores internos da Home que reagem ao próprio estado: mudança nas ausências do emprego,
 * contador de férias, contagem de documentos das férias, finalização do resumo calculado e
 * relógio da tela.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeObservadoresDaTela(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val viewModelScope: CoroutineScope,
    private val uiState: StateFlow<HomeUiState>,
    private val ausenciaRepository: AusenciaRepository,
    private val obterDocumentosFeriasUseCase: br.com.tlmacedo.meuponto.domain.usecase.ferias.documentos.ObterDocumentosFeriasUseCase,
    private val atualizarWidget: () -> Unit,
    private val carregarBancoHoras: () -> Unit,
    private val carregarPontosDoDia: () -> Unit,
    private val recarregarAjustesSaldoDoDiaAtual: suspend () -> Unit
) {
    /**
     * Observa alterações de ausência do emprego ativo e força recálculo da Home.
     *
     * Isso cobre criação, edição e exclusão de ausência feitas em tela/modal
     * separado. A primeira emissão é ignorada para evitar recálculo duplicado
     * logo na abertura da Home.
     */
    internal fun observarMudancasAusenciasDoEmprego() {
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id }
                .distinctUntilChanged()
                .collectLatest { empregoId ->
                    if (empregoId == null || empregoId <= 0L) {
                        return@collectLatest
                    }

                    var primeiraEmissao = true

                    ausenciaRepository.observarPorEmprego(empregoId)
                        .map { ausencias ->
                            ausencias
                                .map { ausencia ->
                                    listOf(
                                        ausencia.id,
                                        ausencia.dataInicio,
                                        ausencia.dataFim,
                                        ausencia.tipo.descricao,
                                        ausencia.ativo,
                                        ausencia.exibirContadorFerias,
                                        ausencia.atualizadoEm
                                    ).joinToString("|")
                                }
                                .sorted()
                        }
                        .distinctUntilChanged()
                        .collectLatest {
                            if (primeiraEmissao) {
                                primeiraEmissao = false
                                return@collectLatest
                            }

                            Timber.i(
                                "Ausências alteradas. Recalculando Home: empregoId=%d, dataSelecionada=%s",
                                empregoId,
                                _uiState.value.dataSelecionada
                            )

                            _uiState.update { state ->
                                state.copy(
                                    resumoDiaCompleto = null,
                                    bancoHorasDiaAnteriorMinutos = null,
                                    isResumoDiaCalculando = true,
                                    isBancoHorasCalculando = true
                                )
                            }

                            carregarPontosDoDia()
                            carregarBancoHoras()
                            recarregarAjustesSaldoDoDiaAtual()
                            atualizarWidget()
                        }
                }
        }
    }

    internal fun observarContadorFerias() {
        viewModelScope.launch {
            uiState
                .map { state -> state.empregoAtivo?.id to state.dataSelecionada }
                .distinctUntilChanged()
                .collectLatest { (empregoId, dataAtiva) ->
                    if (empregoId == null || empregoId <= 0L) {
                        _uiState.update { it.copy(feriasCountdown = null) }
                        return@collectLatest
                    }

                    ausenciaRepository.observarPorEmprego(empregoId)
                        .collectLatest { ausencias ->
                            _uiState.update { state ->
                                /*
                                 * O contador da Home deve ser calculado a partir do
                                 * dia ativo na tela, não do relógio do dispositivo.
                                 *
                                 * Assim, ao navegar entre os dias, o card acompanha
                                 * a data que o usuário está consultando.
                                 */
                                state.copy(
                                    feriasCountdown = selecionarProximaFeriasCountdown(
                                        ausencias = ausencias,
                                        empregoId = empregoId,
                                        hoje = dataAtiva
                                    )
                                )
                            }
                        }
                }
        }
    }

    /**
     * Garante que o placeholder "--h --min" saia da tela assim que o resumo
     * calculado chegar no UiState.
     *
     * Esse observador é defensivo para fluxos externos, como criação/edição/
     * exclusão de ausência, onde o dado muda fora da Home e o recálculo vem
     * por observer.
     */
    internal fun observarFinalizacaoResumoDiaCalculado() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarFinalizacaoResumoDiaCalculado")
        viewModelScope.launch {
            uiState
                .map { state ->
                    Triple(
                        state.dataSelecionada,
                        state.resumoDiaCompleto,
                        state.isResumoDiaCalculando
                    )
                }
                .distinctUntilChanged()
                .collectLatest { (_, resumoCompleto, calculando) ->
                    if (calculando && resumoCompleto != null) {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                isResumoDiaCalculando = false
                            )
                        }
                    }
                }
        }
    }

    internal fun iniciarRelogioAtualizado() {
        viewModelScope.launch {
            while (true) {
                val agora = LocalTime.now()
                var proximoDelayMs = 60_000L

                _uiState.update { state ->
                    // ProximoPontoCard exibe segundos (HH:mm:ss) sempre que estamos em "hoje" e precisa receber atualização a cada segundo,
                    // então atualizamos a cada 1 s ao ver o dia atual — independente de turno aberto.
                    val deveAtualizarEmTempoReal = state.isHoje
                    val deveAtualizarMinuto = !deveAtualizarEmTempoReal &&
                            (state.horaAtual.hour != agora.hour || state.horaAtual.minute != agora.minute)

                    proximoDelayMs = if (deveAtualizarEmTempoReal) {
                        1_000L
                    } else {
                        60_000L
                    }

                    if (deveAtualizarEmTempoReal || deveAtualizarMinuto) {
                        state.copy(horaAtual = agora)
                    } else {
                        state
                    }
                }

                delay(proximoDelayMs)
            }
        }
    }

    internal fun atualizarHora() {
        _uiState.update { it.copy(horaAtual = LocalTime.now()) }
    }

    /**
     * Observa a quantidade de documentos das férias do dia selecionado, para o contador no cartão.
     * O dia muda → a lista de ausências muda → a observação é refeita só se o conjunto de férias mudar.
     */
    internal fun observarContagemDocumentosFerias() {
        viewModelScope.launch {
            uiState
                .map { it.ausenciasDoDia }
                .distinctUntilChanged()
                .contagemDocumentosFerias(obterDocumentosFeriasUseCase)
                .catch { Timber.w(it, "Falha ao observar documentos das férias") }
                .collect { contagem ->
                    _uiState.update { it.copy(contagemDocumentosFerias = contagem) }
                }
        }
    }
}
