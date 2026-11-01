// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomePreferenciasESincronizacao.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.content.Context
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.domain.model.SincronizacaoStatus
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import br.com.tlmacedo.meuponto.worker.CloudSyncQueueWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Preferências visuais da Home (estilo do resumo, botão de registro fixo, visualização do turno)
 * e status de sincronização da fila de nuvem.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomePreferenciasESincronizacao(
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val viewModelScope: CoroutineScope,
    private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val cloudSyncQueueDao: CloudSyncQueueDao
) {
    internal fun dispararSyncQueueWorkerSeNecessario() {
        viewModelScope.launch {
            cloudSyncQueueDao.contarPendentes().collectLatest { count ->
                if (count > 0) CloudSyncQueueWorker.enqueue(context)
            }
        }
    }

    internal fun observarSyncStatus() {
        viewModelScope.launch {
            cloudSyncQueueDao.observarTodos().collectLatest { fila ->
                val status = when {
                    fila.isEmpty() -> SincronizacaoStatus.Sincronizado
                    fila.any { it.ultimoErro != null } -> SincronizacaoStatus.Erro
                    else -> SincronizacaoStatus.Pendente(fila.size)
                }
                _uiState.update { it.copy(sincronizacaoStatus = status) }
            }
        }
    }

    internal fun observarEstiloResumoDia() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarEstiloResumoDia")
        viewModelScope.launch {
            preferenciasRepository.observarEstiloResumoDia().collectLatest { estiloKey ->
                _uiState.update { it.copy(estiloResumoDia = EstiloResumoDia.fromKey(estiloKey)) }
            }
        }
    }

    internal fun definirEstiloResumoDia(estilo: EstiloResumoDia) {
        Timber.i("evento=home_resumo_dia_estilo_alterado estiloAnterior=${_uiState.value.estiloResumoDia.key} estiloNovo=${estilo.key}")
        _uiState.update { it.copy(estiloResumoDia = estilo) }
        viewModelScope.launch {
            preferenciasRepository.definirEstiloResumoDia(estilo.key)
        }
    }

    internal fun observarManterResumoBotaoRegistroFixos() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarManterResumoBotaoRegistroFixos")
        viewModelScope.launch {
            preferenciasRepository.observarManterResumoBotaoRegistroFixos().collectLatest { fixo ->
                _uiState.update { it.copy(manterResumoBotaoRegistroFixos = fixo) }
            }
        }
    }

    internal fun definirResumoBotaoRegistroFixos(fixo: Boolean) {
        _uiState.update { it.copy(manterResumoBotaoRegistroFixos = fixo) }
        viewModelScope.launch {
            preferenciasRepository.definirManterResumoBotaoRegistroFixos(fixo)
        }
    }

    internal fun observarEstiloVisualizacaoTurno() {
        Timber.i("evento=home_estado_fluxo_inicio func=observarEstiloVisualizacaoTurno")
        viewModelScope.launch {
            preferenciasRepository.observarEstiloVisualizacaoTurno().collectLatest { estilo ->
                _uiState.update { it.copy(estiloVisualizacaoTurno = estilo) }
            }
        }
    }
}
