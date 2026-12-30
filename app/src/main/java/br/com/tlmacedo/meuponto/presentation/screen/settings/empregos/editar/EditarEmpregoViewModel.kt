// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/settings/empregos/editar/EditarEmpregoViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.editar

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.data.service.GeofenceManager
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.emprego.AtualizarEmpregoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.AtualizarEmpregoUseCase.Parametros
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.usecase.emprego.CriarEmpregoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.emprego.ObterEmpregoComConfiguracaoUseCase
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

/**
 * ViewModel da tela de edição/criação de emprego.
 */
@HiltViewModel
class EditarEmpregoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    savedStateHandle: SavedStateHandle,
    private val obterEmpregoComConfiguracaoUseCase: ObterEmpregoComConfiguracaoUseCase,
    private val criarEmpregoUseCase: CriarEmpregoUseCase,
    private val atualizarEmpregoUseCase: AtualizarEmpregoUseCase,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val geofenceManager: GeofenceManager
) : ViewModel() {

    private val empregoId: Long =
        savedStateHandle.get<Long>(MeuPontoDestinations.ARG_EMPREGO_ID) ?: -1L

    private val _uiState = MutableStateFlow(EditarEmpregoUiState())
    val uiState: StateFlow<EditarEmpregoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<EditarEmpregoEvent>()
    val eventos: SharedFlow<EditarEmpregoEvent> = _eventos.asSharedFlow()

    init {
        if (empregoId > 0) {
            carregarEmprego(empregoId)
        } else {
            _uiState.update { it.copy(isNovoEmprego = true, isLoading = false) }
        }
    }

    fun onAction(action: EditarEmpregoAction) {
        when (action) {
            // Dados básicos
            is EditarEmpregoAction.AlterarNome -> alterarNome(action.nome)
            is EditarEmpregoAction.AlterarApelido -> _uiState.update { it.copy(apelido = action.apelido) }
            is EditarEmpregoAction.AlterarEndereco -> _uiState.update { it.copy(endereco = action.endereco) }
            is EditarEmpregoAction.AlterarDescricao -> _uiState.update { it.copy(descricao = action.descricao) }
            is EditarEmpregoAction.AlterarDataInicioTrabalho -> alterarDataInicioTrabalho(action.data)
            is EditarEmpregoAction.AlterarDataTerminoTrabalho -> _uiState.update { it.copy(dataTerminoTrabalho = action.data) }

            is EditarEmpregoAction.AlterarLogo -> _uiState.update { it.copy(logo = action.uri) }

            // Cargo Inicial
            is EditarEmpregoAction.AlterarFuncaoInicial -> _uiState.update { it.copy(funcaoInicial = action.funcao) }
            is EditarEmpregoAction.AlterarSalarioInicial -> _uiState.update { it.copy(salarioInicial = action.valor) }

            // UI
            is EditarEmpregoAction.ToggleSecao -> toggleSecao(action.secao)
            is EditarEmpregoAction.Salvar -> if (_uiState.value.isNovoEmprego) salvar() else salvarDadosBasicos()
            is EditarEmpregoAction.SalvarESair -> salvarDadosBasicos(sair = true)
            is EditarEmpregoAction.Descartar -> descartar()
            is EditarEmpregoAction.Cancelar -> cancelar()
            is EditarEmpregoAction.LimparErro -> limparErro()
        }
    }

    private fun carregarEmprego(id: Long, mostrarCarregando: Boolean = true) {
        viewModelScope.launch {
            if (mostrarCarregando) _uiState.update { it.copy(isLoading = true) }

            when (val resultado = obterEmpregoComConfiguracaoUseCase(id)) {
                is ObterEmpregoComConfiguracaoUseCase.Resultado.Sucesso -> {
                    val emprego = resultado.emprego
                    val config = resultado.configuracao

                    _uiState.update {
                        it.copy(
                            empregoId = emprego.id,
                            isNovoEmprego = false,
                            nome = emprego.nome,
                            apelido = emprego.apelido ?: "",
                            endereco = emprego.endereco ?: "",
                            descricao = emprego.descricao ?: "",
                            dataInicioTrabalho = emprego.dataInicioTrabalho,
                            dataTerminoTrabalho = emprego.dataTerminoTrabalho,
                            logo = emprego.logo,

                            originalNome = emprego.nome,
                            originalApelido = emprego.apelido ?: "",
                            originalEndereco = emprego.endereco ?: "",
                            originalDescricao = emprego.descricao ?: "",
                            originalDataInicioTrabalho = emprego.dataInicioTrabalho,
                            originalDataTerminoTrabalho = emprego.dataTerminoTrabalho,
                            originalLogo = emprego.logo,

                            originalHabilitarNsr = config.habilitarNsr,
                            originalTipoNsr = config.tipoNsr,
                            originalHabilitarLocalizacao = config.habilitarLocalizacao,
                            originalLocalizacaoAutomatica = config.localizacaoAutomatica,
                            originalExibirLocalizacaoDetalhes = config.exibirLocalizacaoDetalhes,
                            originalLatitude = config.latitude,
                            originalLongitude = config.longitude,
                            originalRaioGeofencing = config.raioGeofencing,
                            originalFotoHabilitada = config.fotoHabilitada,
                            originalFotoObrigatoria = config.fotoObrigatoria,
                            originalFotoValidarComprovante = config.fotoValidarComprovante,
                            originalComentarioHabilitado = config.comentarioHabilitado,
                            originalComentarioObrigatorioHoraExtra = config.comentarioObrigatorioHoraExtra,
                            originalExibirDuracaoTurno = config.exibirDuracaoTurno,
                            originalExibirDuracaoIntervalo = config.exibirDuracaoIntervalo,

                            isLoading = false
                        )
                    }
                }

                is ObterEmpregoComConfiguracaoUseCase.Resultado.NaoEncontrado -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _eventos.emit(EditarEmpregoEvent.MostrarErro(context.getString(R.string.config_emprego_nao_encontrado)))
                    _eventos.emit(EditarEmpregoEvent.Voltar)
                }

                is ObterEmpregoComConfiguracaoUseCase.Resultado.Erro -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _eventos.emit(EditarEmpregoEvent.MostrarErro(textos.de(resultado.texto)))
                }
            }
        }
    }

    private fun alterarNome(nome: String) {
        val erro = when {
            nome.isBlank() -> context.getString(R.string.config_nome_e_obrigatorio)
            nome.length < 2 -> context.getString(R.string.config_nome_muito_curto)
            else -> null
        }
        _uiState.update { it.copy(nome = nome, nomeErro = erro) }
    }

    private fun alterarDataInicioTrabalho(data: LocalDate?) =
        _uiState.update { it.copy(dataInicioTrabalho = data) }

    private fun toggleSecao(secao: SecaoFormulario) =
        _uiState.update { state -> state.copy(secaoExpandida = if (state.secaoExpandida == secao) null else secao) }

    /** Descartar: volta os campos ao valor salvo; a contagem zera e a barra de salvar some. */
    fun descartar() {
        _uiState.update { it.descartado() }
    }

    /**
     * Salva os dados da empresa (edição). Com [sair] verdadeiro volta à tela anterior só se gravar; sem ele, fica na
     * tela, recarrega o salvo (sem spinner) e a barra de salvar some.
     */
    fun salvarDadosBasicos(sair: Boolean = false) {
        val state = _uiState.value
        if (state.isSaving || state.isNovoEmprego) return
        if (!state.podeSalvar) {
            viewModelScope.launch {
                _eventos.emit(EditarEmpregoEvent.MostrarErro(state.nomeErro ?: context.getString(R.string.config_nome_e_obrigatorio)))
            }
            return
        }
        executarAtualizacaoGranular(
            Parametros(
                empregoId = state.empregoId!!,
                nome = state.nome,
                apelido = state.apelido,
                endereco = state.endereco,
                descricao = state.descricao,
                dataInicioTrabalho = state.dataInicioTrabalho ?: LocalDate.now(),
                dataTerminoTrabalho = state.dataTerminoTrabalho,
                logo = state.logo,

                habilitarNsr = state.originalHabilitarNsr,
                tipoNsr = state.originalTipoNsr,
                habilitarLocalizacao = state.originalHabilitarLocalizacao,
                localizacaoAutomatica = state.originalLocalizacaoAutomatica,
                exibirLocalizacaoDetalhes = state.originalExibirLocalizacaoDetalhes,
                latitude = state.originalLatitude,
                longitude = state.originalLongitude,
                raioGeofencing = state.originalRaioGeofencing,
                fotoHabilitada = state.originalFotoHabilitada,
                fotoObrigatoria = state.originalFotoObrigatoria,
                fotoValidarComprovante = state.originalFotoValidarComprovante,

                comentarioHabilitado = state.originalComentarioHabilitado,
                comentarioObrigatorioHoraExtra = state.originalComentarioObrigatorioHoraExtra,
                exibirDuracaoTurno = state.originalExibirDuracaoTurno,
                exibirDuracaoIntervalo = state.originalExibirDuracaoIntervalo
            ),
            sucessoMsg = context.getString(R.string.config_dados_da_empresa_atualizados),
            sair = sair
        )
    }

    private fun executarAtualizacaoGranular(params: Parametros, sucessoMsg: String, sair: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                when (val resultado = atualizarEmpregoUseCase(params)) {
                    is AtualizarEmpregoUseCase.Resultado.Sucesso -> {
                        if (params.localizacaoAutomatica && params.latitude != null && params.longitude != null) {
                            geofenceManager.monitorarTrabalho(
                                params.latitude,
                                params.longitude,
                                params.raioGeofencing.toFloat()
                            )
                        } else {
                            geofenceManager.pararMonitoramento()
                        }
                        _eventos.emit(EditarEmpregoEvent.MostrarErro(sucessoMsg))
                        if (sair) _eventos.emit(EditarEmpregoEvent.Voltar)
                        else carregarEmprego(params.empregoId, mostrarCarregando = false)
                    }

                    is AtualizarEmpregoUseCase.Resultado.NaoEncontrado -> _eventos.emit(
                        EditarEmpregoEvent.MostrarErro(context.getString(R.string.config_emprego_nao_encontrado))
                    )

                    is AtualizarEmpregoUseCase.Resultado.Erro -> _eventos.emit(
                        EditarEmpregoEvent.MostrarErro(
                            textos.de(resultado.texto)
                        )
                    )
                }
            } catch (e: Exception) {
                _eventos.emit(EditarEmpregoEvent.MostrarErro(context.getString(
                    R.string.config_erro_ao_salvar,
                    textos.deFalha(e),
                )))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    /**
     * Cria o emprego (a edição salva em [salvarDadosBasicos]).
     *
     * As opções de registro deixaram de ser pedidas nesta tela: o emprego novo nasce com [OPCOES_REGISTRO_PADRAO]
     * (os mesmos valores iniciais que o formulário tinha antes) e o dono ajusta depois em "Opções de registro".
     */
    private fun salvar() {
        val state = _uiState.value
        if (!state.isNovoEmprego) return

        if (state.nome.isBlank()) {
            viewModelScope.launch { _eventos.emit(EditarEmpregoEvent.MostrarErro(context.getString(R.string.config_nome_e_obrigatorio))) }
            return
        }
        if (state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            try {
                val params = CriarEmpregoUseCase.Parametros(
                    nome = state.nome,
                    apelido = state.apelido,
                    endereco = state.endereco,
                    dataInicioTrabalho = state.dataInicioTrabalho ?: LocalDate.now(),
                    dataTerminoTrabalho = state.dataTerminoTrabalho,
                    logo = state.logo,
                    funcao = state.funcaoInicial,
                    salarioInicial = state.salarioInicial ?: 0.0,
                    habilitarNsr = OPCOES_REGISTRO_PADRAO.habilitarNsr,
                    tipoNsr = OPCOES_REGISTRO_PADRAO.tipoNsr,
                    habilitarLocalizacao = OPCOES_REGISTRO_PADRAO.habilitarLocalizacao,
                    localizacaoAutomatica = OPCOES_REGISTRO_PADRAO.localizacaoAutomatica,
                    latitude = OPCOES_REGISTRO_PADRAO.latitude,
                    longitude = OPCOES_REGISTRO_PADRAO.longitude,
                    raioGeofencing = OPCOES_REGISTRO_PADRAO.raioGeofencing,
                    fotoHabilitada = OPCOES_REGISTRO_PADRAO.fotoHabilitada,
                    fotoObrigatoria = OPCOES_REGISTRO_PADRAO.fotoObrigatoria
                )

                when (val resultado = criarEmpregoUseCase(params)) {
                    is CriarEmpregoUseCase.Resultado.Sucesso ->
                        _eventos.emit(EditarEmpregoEvent.SalvoComSucesso(context.getString(R.string.config_emprego_criado_com_sucesso)))

                    is CriarEmpregoUseCase.Resultado.Validacao ->
                        _eventos.emit(EditarEmpregoEvent.MostrarErro(textos.de(resultado.erros.first())))

                    is CriarEmpregoUseCase.Resultado.Erro ->
                        _eventos.emit(EditarEmpregoEvent.MostrarErro(textos.de(resultado.texto)))
                }
            } catch (e: Exception) {
                _eventos.emit(EditarEmpregoEvent.MostrarErro(context.getString(
                    R.string.config_erro_ao_salvar,
                    textos.deFalha(e),
                )))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun cancelar() = viewModelScope.launch { _eventos.emit(EditarEmpregoEvent.Voltar) }
    private fun limparErro() = _uiState.update { it.copy(erro = null) }
}

/**
 * Opções de registro de um emprego novo: os valores iniciais que o formulário de criação já usava (note que a
 * captura automática de localização nasce desligada aqui, ao contrário do padrão do caso de uso).
 */
private data class OpcoesRegistroIniciais(
    val habilitarNsr: Boolean = false,
    val tipoNsr: TipoNsr = TipoNsr.NUMERICO,
    val habilitarLocalizacao: Boolean = false,
    val localizacaoAutomatica: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val raioGeofencing: Int = 200,
    val fotoHabilitada: Boolean = false,
    val fotoObrigatoria: Boolean = false
)

private val OPCOES_REGISTRO_PADRAO = OpcoesRegistroIniciais()
