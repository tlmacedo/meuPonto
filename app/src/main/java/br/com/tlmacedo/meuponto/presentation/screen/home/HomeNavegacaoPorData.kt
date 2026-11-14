// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeNavegacaoPorData.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import timber.log.Timber

/**
 * Navegação por data na Home: dia anterior/próximo, ir para hoje, seleção de data (com destaque de
 * item vindo da busca), prévia dos dias vizinhos e seletor de data.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeNavegacaoPorData(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val obterResumoDiaCompletoUseCase: ObterResumoDiaCompletoUseCase,
    private val compartilhado: HomeEstadoCompartilhado,
    private val carregarBancoHoras: () -> Unit,
    private val carregarFechamentoCicloAnterior: () -> Unit,
    private val carregarPontosDoDia: () -> Unit
) {
    private var pontoIdPendenteDestaque by compartilhado::pontoIdPendenteDestaque

    /** Momento da última seleção de data; impede que uma marca de saída antiga desfaça a escolha do usuário. */
    private var ultimaSelecaoMs: Long = -1L

    internal fun navegarDiaAnterior() {
        val novaData = _uiState.value.dataSelecionada.minusDays(1)
        if (_uiState.value.podeNavegarAnterior) {
            selecionarData(novaData)
        }
    }

    internal fun navegarProximoDia() {
        val novaData = _uiState.value.dataSelecionada.plusDays(1)
        if (_uiState.value.podeNavegarProximo) {
            selecionarData(novaData)
        }
    }

    internal fun irParaHoje() {
        selecionarData(LocalDate.now())
    }

    /**
     * Reabertura do app (CHM-20261113-B0A07551): volta para hoje se ficou fora de vista pelo tempo
     * mínimo definido em [HomeRetornoAoDiaAtual]. Registra no log o esperado e o recebido.
     */
    internal fun aoRetornarAoPrimeiroPlano(instanteSaidaMs: Long?) {
        val selecionada = _uiState.value.dataSelecionada
        val hoje = LocalDate.now()
        val agoraMs = System.currentTimeMillis()
        val resetar = HomeRetornoAoDiaAtual.deveVoltarParaHoje(selecionada, hoje, instanteSaidaMs, agoraMs, ultimaSelecaoMs)
        Timber.i(
            "evento=home_retorno_primeiro_plano selecionada=%s hoje=%s foraMs=%s limiteMs=%d resetar=%s",
            selecionada, hoje, instanteSaidaMs?.let { agoraMs - it }, HomeRetornoAoDiaAtual.LIMITE_SEGUNDO_PLANO_MS, resetar
        )
        if (resetar) irParaHoje()
    }

    internal fun selecionarData(data: LocalDate) {
        ultimaSelecaoMs = System.currentTimeMillis()
        // Fechar modais ao trocar de data
        if (_uiState.value.temModalAberto) {
            _uiState.update {
                it.copy(
                    edicaoModal = null,
                    exclusaoModal = null,
                    localizacaoModal = null,
                    fotoModal = null
                )
            }
        }

        // Zera os dados do dia imediatamente para evitar exibir valores da data anterior
        // enquanto os dados da nova data ainda estão carregando.
        _uiState.update {
            it.copy(
                dataSelecionada = data,
                pontosHoje = emptyList(),
                resumoDia = br.com.tlmacedo.meuponto.domain.model.ResumoDia(data = data),
                resumoDiaCompleto = null,
                bancoHoras = BancoHoras(),
                bancoHorasDiaAnteriorMinutos = null,
                feriadosDoDia = emptyList(),
                ausenciasDoDia = emptyList(),
                ausenciaDoDia = null,
                metadataFerias = null,
                /*
                 * Evita exibir alertas da data anterior enquanto a nova data
                 * ainda está carregando e será revalidada.
                 */
                pendenciaDiaSelecionado = null,
                isLoading = true
            )
        }
        carregarPontosDoDia()
        carregarBancoHoras()
        carregarFechamentoCicloAnterior()
    }

    /**
     * CHM-20260808-DEC2531B: preview leve de um dia vizinho para o carrossel de swipe da Home.
     *
     * Diferente de carregarPontosDoDia() (que observa um Flow contínuo via
     * obterResumoDiaCompletoUseCase.observar(...) e atualiza pontosCollectionJob/_uiState),
     * esta função faz uma leitura pontual (obterResumoDiaCompletoUseCase(...), operator invoke
     * suspend) sem afetar o job de observação do dia oficialmente selecionado nem o _uiState.
     * Não calcula banco de horas nem fechamento de ciclo — desnecessários para uma prévia.
     */
    suspend fun carregarPreviaDia(data: LocalDate): DiaPreviewUiState {
        val empregoId = _uiState.value.empregoAtivo?.id
            ?: return DiaPreviewUiState(data = data, carregando = false)

        return try {
            val resumo = obterResumoDiaCompletoUseCase(empregoId, data)
            DiaPreviewUiState(
                data = data,
                carregando = false,
                temPontos = resumo.pontos.isNotEmpty(),
                horasTrabalhadasMinutos = resumo.horasTrabalhadasMinutos,
                saldoDiaMinutos = resumo.saldoDiaMinutos,
                tipoAusencia = resumo.tipoAusencia,
                isFeriado = resumo.temFeriado
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "evento=home_previa_dia_falha func=carregarPreviaDia data=%s", data)
            DiaPreviewUiState(data = data, carregando = false)
        }
    }

    /**
     * Usado pela pesquisa da Home: navega para a data do resultado e destaca o item
     * correspondente na lista (sem abrir modal). Quando pontoId é informado, o
     * item-alvo (turno) só é conhecido após carregar os intervalos do dia.
     */
    internal fun selecionarDataEDestacarItem(data: LocalDate, itemKey: String?, pontoId: Long?) {
        Timber.i(
            "evento=home_busca_destacar_item func=selecionarDataEDestacarItem data=%s itemKey=%s pontoId=%s",
            data,
            itemKey,
            pontoId
        )
        if (pontoId != null) {
            pontoIdPendenteDestaque = pontoId
            _uiState.update { it.copy(itemKeyParaDestacar = null) }
        } else {
            _uiState.update { it.copy(itemKeyParaDestacar = itemKey) }
        }
        selecionarData(data)
    }

    internal fun abrirDatePicker() {
        _uiState.update { it.copy(showDatePicker = true) }
    }

    internal fun fecharDatePicker() {
        _uiState.update { it.copy(showDatePicker = false) }
    }
}
