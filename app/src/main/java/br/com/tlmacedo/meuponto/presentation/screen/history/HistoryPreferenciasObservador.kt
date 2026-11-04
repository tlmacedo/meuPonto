// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryPreferenciasObservador.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Observa as preferências do usuário que moldam o Histórico (visão Calendário/Lista e itens do
 * resumo) e as aplica ao estado. Extraído do HistoryViewModel para mantê-lo dentro do limite de linhas.
 */
internal class HistoryPreferenciasObservador(
    private val preferenciasRepository: PreferenciasRepository,
    private val escopo: CoroutineScope,
    private val atualizar: ((HistoryUiState) -> HistoryUiState) -> Unit,
    /** Verdadeiro quando a rota já fixou a visão inicial: a preferência salva não a sobrescreve. */
    private val visaoFixadaPorArgumento: () -> Boolean
) {

    /** Liga as observações; cada uma roda no [escopo] até ele ser cancelado. */
    fun iniciar() {
        observarVisualizacao()
        observarResumoCiclo()
        observarResumoPeriodo()
    }

    private fun observarVisualizacao() {
        escopo.launch {
            preferenciasRepository.observarHistoricoVisualizacaoCalendario().resilienteALeitura("visualização").collect { calendario ->
                if (!visaoFixadaPorArgumento()) {
                    atualizar { state -> state.copy(visualizacaoCalendario = calendario) }
                }
            }
        }
    }

    private fun observarResumoCiclo() {
        escopo.launch {
            preferenciasRepository.observarHistoricoResumoCiclo().resilienteALeitura("resumo por ciclo").collect { ciclo ->
                atualizar { state -> state.copy(resumoPorCiclo = ciclo) }
            }
        }
    }

    private fun observarResumoPeriodo() {
        escopo.launch {
            combine(
                preferenciasRepository.observarResumoPeriodoItensVisiveis(),
                preferenciasRepository.observarResumoPeriodoOrdemItens(),
                preferenciasRepository.observarDicaArrastarResumoVista()
            ) { visibles, order, dicaVista ->
                Triple(visibles, order, dicaVista)
            }.resilienteALeitura("resumo do período").collect { (keys, orderKeys, dicaVista) ->
                atualizar {
                    it.copy(
                        resumoPeriodoItensVisiveis = itensResumoDasPreferencias(keys),
                        resumoPeriodoOrdemItens = ordemResumoDasPreferencias(orderKeys),
                        showResumoDragTip = !dicaVista
                    )
                }
            }
        }
    }

    /**
     * Falha de leitura não encerra a observação: o estado mantém o último valor e o fluxo é
     * reassinado com espera crescente (até 30 s). O cancelamento nunca é engolido.
     */
    private fun <T> Flow<T>.resilienteALeitura(nome: String): Flow<T> =
        retryWhen { causa, tentativa ->
            if (causa is CancellationException) return@retryWhen false
            Timber.e(causa, "Erro ao ler a preferência de $nome; mantendo o último valor")
            delay(minOf(1_000L shl minOf(tentativa, 5L).toInt(), 30_000L))
            true
        }
}
