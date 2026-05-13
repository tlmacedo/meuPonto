package br.com.tlmacedo.meuponto.presentation.screen.settings.design

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoAtivoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class PrivacidadeUiState(
    val biometriaHabilitada: Boolean = false,
    val bloqueioAutomatico: Boolean = false,
    val ocultarPreview: Boolean = false,
    val isExportando: Boolean = false,
    val empregoApelido: String? = null,
    val empregoNome: String? = null,
    val empregoLogo: String? = null
)

@HiltViewModel
class PrivacidadeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferenciasRepository: PreferenciasRepository,
    private val obterEmpregoAtivoUseCase: ObterEmpregoAtivoUseCase,
    private val pontoRepository: PontoRepository,
    private val empregoRepository: EmpregoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrivacidadeUiState())
    val uiState: StateFlow<PrivacidadeUiState> = _uiState.asStateFlow()

    init {
        carregarPreferencias()
        carregarEmpregoAtivo()
    }

    private fun carregarPreferencias() {
        viewModelScope.launch {
            preferenciasRepository.observarBiometriaHabilitada().collectLatest { habilitada ->
                _uiState.update { it.copy(biometriaHabilitada = habilitada) }
            }
        }
        viewModelScope.launch {
            preferenciasRepository.observarBloqueioAutomaticoHabilitado()
                .collectLatest { habilitada ->
                    _uiState.update { it.copy(bloqueioAutomatico = habilitada) }
                }
        }
        viewModelScope.launch {
            preferenciasRepository.observarOcultarPreviewHabilitado().collectLatest { habilitada ->
                _uiState.update { it.copy(ocultarPreview = habilitada) }
            }
        }
    }

    private fun carregarEmpregoAtivo() {
        viewModelScope.launch {
            obterEmpregoAtivoUseCase.observar().collectLatest { emprego ->
                _uiState.update {
                    it.copy(
                        empregoApelido = emprego?.apelido,
                        empregoNome = emprego?.nome,
                        empregoLogo = emprego?.logo
                    )
                }
            }
        }
    }

    fun toggleBiometria(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirBiometriaHabilitada(habilitado)
            if (!habilitado) {
                preferenciasRepository.definirBloqueioAutomaticoHabilitado(false)
            }
        }
    }

    fun toggleBloqueioAutomatico(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirBloqueioAutomaticoHabilitado(habilitado)
        }
    }

    fun toggleOcultarPreview(habilitado: Boolean) {
        viewModelScope.launch {
            preferenciasRepository.definirOcultarPreviewHabilitado(habilitado)
        }
    }

    fun exportarDados(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportando = true) }
            try {
                val pontos = pontoRepository.listarTodos().first()
                val empregos = empregoRepository.observarTodos().first()

                val json = buildString {
                    append("{")
                    append("\"exportadoEm\":\"${java.time.LocalDateTime.now()}\",")
                    append("\"pontos\":[")
                    pontos.forEachIndexed { i, p ->
                        if (i > 0) append(",")
                        append("{")
                        append("\"id\":${p.id},")
                        append("\"empregoId\":${p.empregoId},")
                        append("\"dataHora\":\"${p.dataHora}\",")
                        append("\"nsr\":${if (p.nsr != null) "\"${p.nsr}\"" else "null"},")
                        append("\"observacao\":${if (p.observacao != null) "\"${p.observacao}\"" else "null"}")
                        append("}")
                    }
                    append("],")
                    append("\"empregos\":[")
                    empregos.forEachIndexed { i, e ->
                        if (i > 0) append(",")
                        append("{")
                        append("\"id\":${e.id},")
                        append("\"nome\":\"${e.nome}\",")
                        append("\"ativo\":${e.ativo}")
                        append("}")
                    }
                    append("]}")
                }

                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
            } catch (e: Exception) {
                Timber.e(e, "Erro ao exportar dados LGPD")
            } finally {
                _uiState.update { it.copy(isExportando = false) }
            }
        }
    }
}
