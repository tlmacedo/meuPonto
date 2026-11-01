// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryPreferenciasObservador.kt
package br.com.tlmacedo.meuponto.presentation.screen.history

import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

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

    /** Liga as duas observações; cada uma roda no [escopo] até ele ser cancelado. */
    fun iniciar() {
        observarVisualizacao()
        observarResumoPeriodo()
    }

    private fun observarVisualizacao() {
        escopo.launch {
            preferenciasRepository.observarHistoricoVisualizacaoCalendario().collect { calendario ->
                if (!visaoFixadaPorArgumento()) {
                    atualizar { state -> state.copy(visualizacaoCalendario = calendario) }
                }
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
            }.collect { (keys, orderKeys, dicaVista) ->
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
}
