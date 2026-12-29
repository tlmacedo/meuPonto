package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.service.LocationService
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

@HiltViewModel
class LocalizacaoTrabalhoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    savedStateHandle: SavedStateHandle,
    private val configuracaoRepository: ConfiguracaoEmpregoRepository,
    private val empregoRepository: EmpregoRepository,
    private val locationService: LocationService
) : ViewModel() {

    private val empregoId: Long =
        checkNotNull(savedStateHandle[MeuPontoDestinations.ARG_EMPREGO_ID])

    private val _uiState = MutableStateFlow(LocalizacaoTrabalhoUiState())
    val uiState = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<LocalizacaoTrabalhoEvent>()
    val eventos = _eventos.asSharedFlow()

    init {
        carregarDados()
    }

    private fun carregarDados() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val emprego = empregoRepository.buscarPorId(empregoId)
            val config = configuracaoRepository.buscarPorEmpregoId(empregoId)

            val loc = if (config?.latitude != null && config.longitude != null) {
                LatLng(config.latitude!!, config.longitude!!)
            } else null

            // Sem local salvo ainda: tenta centralizar o mapa no GPS do dispositivo
            // (best-effort, só para a câmera inicial - não pré-seleciona o local).
            val localizacaoInicial = loc ?: if (locationService.hasLocationPermission()) {
                locationService.getCurrentLocation()?.let { LatLng(it.latitude, it.longitude) }
            } else null

            val raio = config?.raioGeofencing ?: 200

            _uiState.update {
                it.copy(
                    isLoading = false,
                    nomeEmprego = emprego?.nome ?: "",
                    localizacaoInicial = localizacaoInicial,
                    localizacaoSelecionada = loc,
                    localizacaoSalva = loc,
                    raioMetros = raio,
                    raioSalvo = raio
                )
            }
        }
    }

    fun onAction(action: LocalizacaoTrabalhoAction) {
        when (action) {
            is LocalizacaoTrabalhoAction.SelecionarLocalizacao -> {
                _uiState.update { it.copy(localizacaoSelecionada = action.latLng) }
            }

            LocalizacaoTrabalhoAction.SolicitarLocalizacaoAtual -> {
                if (locationService.hasLocationPermission()) {
                    viewModelScope.launch {
                        locationService.getCurrentLocation()?.let { localizacao ->
                            _eventos.emit(
                                LocalizacaoTrabalhoEvent.LocalizacaoAtualObtida(
                                    LatLng(localizacao.latitude, localizacao.longitude)
                                )
                            )
                        }
                    }
                }
            }

            is LocalizacaoTrabalhoAction.AlterarRaio -> {
                _uiState.update { it.copy(raioMetros = action.raio) }
            }

            LocalizacaoTrabalhoAction.Salvar -> salvar(sair = false)
            LocalizacaoTrabalhoAction.SalvarESair -> salvar(sair = true)
            LocalizacaoTrabalhoAction.Descartar -> descartar()

            LocalizacaoTrabalhoAction.Voltar -> {
                viewModelScope.launch {
                    _eventos.emit(LocalizacaoTrabalhoEvent.Voltar)
                }
            }
        }
    }

    /** Descartar: volta o ponto e o raio ao salvo; a contagem zera e a barra de salvar some. */
    fun descartar() {
        _uiState.update { it.copy(localizacaoSelecionada = it.localizacaoSalva, raioMetros = it.raioSalvo) }
    }

    /**
     * Grava o local e o raio na configuração do emprego (e liga a localização, como sempre fez). Usa [isSaving] em
     * vez de [LocalizacaoTrabalhoUiState.isLoading] para NÃO trocar o mapa por um spinner (isso destruiria a câmera
     * e o marcador). Sem ponto escolhido não grava. Fica na tela e rebaseia; com [sair] só volta se gravar.
     */
    private fun salvar(sair: Boolean) {
        val estado = _uiState.value
        val loc = estado.localizacaoSelecionada ?: return
        if (estado.isSaving || estado.isLoading) return
        val raio = estado.raioMetros

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val config = configuracaoRepository.buscarPorEmpregoId(empregoId)
                val configParaSalvar =
                    (config ?: br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego(empregoId = empregoId)).copy(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        raioGeofencing = raio,
                        habilitarLocalizacao = true // Habilita automaticamente se configurar o local
                    )

                if (configParaSalvar.id == 0L) {
                    configuracaoRepository.inserir(configParaSalvar)
                } else {
                    configuracaoRepository.atualizar(configParaSalvar)
                }

                _uiState.update { it.copy(localizacaoSalva = loc, raioSalvo = raio) }
                if (sair) {
                    _eventos.emit(LocalizacaoTrabalhoEvent.Confirmado(loc.latitude, loc.longitude, raio))
                } else {
                    _eventos.emit(LocalizacaoTrabalhoEvent.Salvo(context.getString(R.string.config_local_de_trabalho_salvo)))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar o local de trabalho do emprego %d", empregoId)
                _eventos.emit(LocalizacaoTrabalhoEvent.MostrarErro(context.getString(
                    R.string.config_erro_ao_salvar,
                    textos.deFalha(e),
                )))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}
