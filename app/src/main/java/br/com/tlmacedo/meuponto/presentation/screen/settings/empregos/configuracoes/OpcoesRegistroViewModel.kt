package br.com.tlmacedo.meuponto.presentation.screen.settings.empregos.configuracoes

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.presentation.navigation.MeuPontoDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import br.com.tlmacedo.meuponto.R

/**
 * ViewModel das Opções de registro do emprego, no padrão de salvar (C-92): estado com o valor atual e o salvo,
 * contagem de alterações, descartar e um salvar só (na barra), que fica na tela e rebaseia; "Salvar e sair" (do
 * aviso ao sair) só sai se gravar.
 *
 * Esta tela e "Local de trabalho" gravam na MESMA linha de configuração. Por isso a linha é observada (o local
 * aparece no resumo e mudanças externas entram sem apagar edições pendentes) e, ao salvar, relida do banco: só os
 * campos editáveis aqui são copiados sobre ela, nunca latitude, longitude nem raio.
 */
@HiltViewModel
class OpcoesRegistroViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textos: ResolvedorTextos,
    savedStateHandle: SavedStateHandle,
    private val configuracaoRepository: ConfiguracaoEmpregoRepository,
    private val empregoRepository: EmpregoRepository
) : ViewModel() {

    private val empregoId: Long =
        checkNotNull(savedStateHandle[MeuPontoDestinations.ARG_EMPREGO_ID])

    private val _uiState = MutableStateFlow(OpcoesRegistroUiState())
    val uiState = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<OpcoesRegistroEvent>()
    val eventos = _eventos.asSharedFlow()

    init {
        carregarConfiguracao()
        observarConfiguracao()
    }

    fun onAction(action: OpcoesRegistroAction) {
        when (action) {
            is OpcoesRegistroAction.AlterarHabilitarNsr -> editar {
                // Desligar o NSR também desliga "obrigatório" (regra que a tela já tinha).
                it.copy(
                    habilitarNsr = action.habilitar,
                    nsrObrigatorio = if (!action.habilitar) false else it.nsrObrigatorio
                )
            }
            is OpcoesRegistroAction.AlterarTipoNsr -> editar { it.copy(tipoNsr = action.tipo) }
            is OpcoesRegistroAction.AlterarNsrObrigatorio -> editar {
                if (it.habilitarNsr) it.copy(nsrObrigatorio = action.obrigatorio) else it
            }
            is OpcoesRegistroAction.AlterarHabilitarLocalizacao -> editar {
                it.copy(
                    habilitarLocalizacao = action.habilitar,
                    localizacaoObrigatoria = if (!action.habilitar) false else it.localizacaoObrigatoria
                )
            }
            is OpcoesRegistroAction.AlterarLocalizacaoObrigatoria -> editar {
                if (it.habilitarLocalizacao) it.copy(localizacaoObrigatoria = action.obrigatoria) else it
            }
            is OpcoesRegistroAction.AlterarLocalizacaoAutomatica -> editar { it.copy(localizacaoAutomatica = action.automatica) }
            is OpcoesRegistroAction.AlterarExibirLocalizacaoDetalhes -> editar { it.copy(exibirLocalizacaoDetalhes = action.exibir) }
            is OpcoesRegistroAction.AlterarFotoHabilitada -> editar { it.copy(fotoHabilitada = action.habilitada) }
            is OpcoesRegistroAction.AlterarFotoObrigatoria -> editar { it.copy(fotoObrigatoria = action.obrigatoria) }
            is OpcoesRegistroAction.AlterarFotoValidarComprovante -> editar { it.copy(fotoValidarComprovante = action.validar) }
            is OpcoesRegistroAction.AlterarComentarioHabilitado -> editar {
                it.copy(
                    comentarioHabilitado = action.habilitado,
                    comentarioObrigatorioHoraExtra = if (!action.habilitado) false else it.comentarioObrigatorioHoraExtra
                )
            }
            is OpcoesRegistroAction.AlterarComentarioObrigatorioHoraExtra -> editar {
                if (it.comentarioHabilitado) it.copy(comentarioObrigatorioHoraExtra = action.obrigatorio) else it
            }
            // A tolerância vem de um campo numérico livre: fica entre 0 e 120 min, como o controle antigo.
            is OpcoesRegistroAction.AlterarLimiteHoraExtraSemComentario -> editar {
                it.copy(limiteHoraExtraSemComentario = action.limite.coerceIn(0, LIMITE_MAXIMO_TOLERANCIA_MINUTOS))
            }
            is OpcoesRegistroAction.AlterarExibirDuracaoTurno -> editar { it.copy(exibirDuracaoTurno = action.exibir) }
            is OpcoesRegistroAction.AlterarExibirDuracaoIntervalo -> editar { it.copy(exibirDuracaoIntervalo = action.exibir) }

            is OpcoesRegistroAction.AlternarSecao -> _uiState.update {
                it.copy(
                    secoesAbertas = if (action.secao in it.secoesAbertas) it.secoesAbertas - action.secao
                    else it.secoesAbertas + action.secao
                )
            }
            is OpcoesRegistroAction.AbrirSecao -> _uiState.update { it.copy(secoesAbertas = it.secoesAbertas + action.secao) }

            OpcoesRegistroAction.ConfigurarLocalizacao -> viewModelScope.launch {
                _eventos.emit(OpcoesRegistroEvent.NavegarParaLocalizacao(empregoId))
            }
            OpcoesRegistroAction.Salvar -> salvar(sair = false)
            OpcoesRegistroAction.SalvarESair -> salvar(sair = true)
            OpcoesRegistroAction.Descartar -> descartar()
            OpcoesRegistroAction.Voltar -> viewModelScope.launch { _eventos.emit(OpcoesRegistroEvent.Voltar) }
        }
    }

    private fun editar(transformar: (OpcoesRegistroValores) -> OpcoesRegistroValores) =
        _uiState.update { it.copy(valores = transformar(it.valores)) }

    /** Descartar: volta os valores ao salvo; a contagem zera e a barra de salvar some. */
    fun descartar() {
        _uiState.update { it.descartado() }
    }

    private fun carregarConfiguracao() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val emprego = empregoRepository.buscarPorId(empregoId)
                val config = configuracaoRepository.buscarPorEmpregoId(empregoId)
                val valores = config.paraValores()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        nomeEmprego = emprego?.nome ?: "",
                        apelidoEmprego = emprego?.apelido,
                        logoEmprego = emprego?.logo,
                        valores = valores,
                        salvo = valores,
                        latitude = config?.latitude,
                        longitude = config?.longitude,
                        raioGeofencing = config?.raioGeofencing ?: 200,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao carregar as opções de registro do emprego %d", empregoId)
                _uiState.update { it.copy(isLoading = false) }
                _eventos.emit(OpcoesRegistroEvent.MostrarErro(context.getString(
                    R.string.config_nao_foi_possivel_carregar_as_opcoes,
                    textos.deFalha(e),
                )))
            }
        }
    }

    /**
     * Acompanha a linha de configuração: o "Local de trabalho" grava nela (e liga a localização ao confirmar) por
     * outra tela, com esta ainda na pilha. Cada mudança entra no resumo do local e nos valores salvos; edições
     * pendentes do usuário ficam como estão (ver [mesclar]).
     */
    private fun observarConfiguracao() {
        viewModelScope.launch {
            configuracaoRepository.observarPorEmpregoId(empregoId).catch { e ->
                // Sem isto o erro do Flow derrubaria o app (corrotina do viewModelScope sem handler).
                Timber.e(e, "Erro ao acompanhar a configuração do emprego %d", empregoId)
                _eventos.emit(OpcoesRegistroEvent.MostrarErro(context.getString(
                    R.string.config_nao_foi_possivel_acompanhar_a_configuracao,
                    textos.deFalha(e),
                )))
            }.collect { config ->
                _uiState.update { s ->
                    if (s.isLoading || config == null) return@update s
                    val novoSalvo = config.paraValores()
                    s.copy(
                        valores = s.valores.mesclar(s.salvo, novoSalvo),
                        salvo = novoSalvo,
                        latitude = config.latitude,
                        longitude = config.longitude,
                        raioGeofencing = config.raioGeofencing,
                    )
                }
            }
        }
    }

    /**
     * Grava as opções. Fica na tela e rebaseia (a barra some); com [sair] volta à tela anterior só se gravar.
     * Relê a linha do banco antes de gravar, para não desfazer o local de trabalho confirmado em outra tela.
     */
    private fun salvar(sair: Boolean) {
        val estado = _uiState.value
        if (estado.isSaving || estado.isLoading || estado.totalAlteracoes == 0) return
        val valoresParaGravar = estado.valores

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val atual = configuracaoRepository.buscarPorEmpregoId(empregoId)
                val paraSalvar = (atual ?: ConfiguracaoEmprego(empregoId = empregoId)).comValores(valoresParaGravar)
                if (paraSalvar.id == 0L) {
                    configuracaoRepository.inserir(paraSalvar)
                } else {
                    configuracaoRepository.atualizar(paraSalvar)
                }
                // O gravado vira o novo "salvo"; o que o usuário digitou durante a gravação continua pendente.
                _uiState.update { it.copy(salvo = valoresParaGravar) }
                _eventos.emit(OpcoesRegistroEvent.SalvoComSucesso(context.getString(R.string.config_opcoes_de_registro_salvas)))
                if (sair) _eventos.emit(OpcoesRegistroEvent.Voltar)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Erro ao salvar as opções de registro do emprego %d", empregoId)
                _eventos.emit(OpcoesRegistroEvent.MostrarErro(context.getString(
                    R.string.config_erro_ao_salvar,
                    textos.deFalha(e),
                )))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}
