// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeEmpregosENavegacao.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.usecase.emprego.TrocarEmpregoAtivoUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.content.Context
import br.com.tlmacedo.meuponto.R

/**
 * Menu e seletor de emprego, troca do emprego ativo e navegações simples da Home
 * (histórico, configurações, backup, edição de jornada e de ponto) além da limpeza de erro.
 *
 * Extraído do [HomeViewModel] sem alterar a lógica: o corpo das funções é o original.
 */
internal class HomeEmpregosENavegacao(
    private val context: Context,
    private val textos: ResolvedorTextos,
    private val _uiState: MutableStateFlow<HomeUiState>,
    private val _uiEvent: MutableSharedFlow<HomeUiEvent>,
    private val viewModelScope: CoroutineScope,
    private val trocarEmpregoAtivoUseCase: TrocarEmpregoAtivoUseCase,
    private val carregarConfiguracaoEmprego: (Long) -> Unit,
    private val recarregarDados: () -> Unit
) {
    internal fun abrirMenuEmprego() {
        _uiState.update { it.copy(showEmpregoMenu = true) }
    }

    internal fun fecharMenuEmprego() {
        _uiState.update { it.copy(showEmpregoMenu = false) }
    }

    internal fun navegarParaNovoEmprego() {
        viewModelScope.launch {
            fecharMenuEmprego()
            _uiEvent.emit(HomeUiEvent.NavegarParaNovoEmprego)
        }
    }

    internal fun navegarParaEditarEmprego() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        viewModelScope.launch {
            fecharMenuEmprego()
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarEmprego(empregoId))
        }
    }

    internal fun abrirSeletorEmprego() {
        _uiState.update { it.copy(showEmpregoSelector = true) }
    }

    internal fun fecharSeletorEmprego() {
        _uiState.update { it.copy(showEmpregoSelector = false) }
    }

    internal fun selecionarEmprego(emprego: Emprego) {
        viewModelScope.launch {
            // Fechar modais ao trocar de emprego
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

            when (val resultado = trocarEmpregoAtivoUseCase(emprego)) {
                is TrocarEmpregoAtivoUseCase.Resultado.Sucesso -> {
                    fecharSeletorEmprego()
                    _uiEvent.emit(HomeUiEvent.EmpregoTrocado(emprego.nome))
                    carregarConfiguracaoEmprego(emprego.id)
                    recarregarDados()
                }

                is TrocarEmpregoAtivoUseCase.Resultado.NaoEncontrado -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_emprego_nao_encontrado)))
                }

                is TrocarEmpregoAtivoUseCase.Resultado.EmpregoIndisponivel -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro(context.getString(R.string.home_emprego_indisponivel)))
                }

                is TrocarEmpregoAtivoUseCase.Resultado.Erro -> {
                    _uiEvent.emit(HomeUiEvent.MostrarErro(textos.de(resultado.texto)))
                }
            }
        }
    }

    private fun navegarParaEdicao(pontoId: Long) {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarPonto(pontoId))
        }
    }

    internal fun navegarParaHistorico() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaHistorico)
        }
    }

    internal fun navegarParaConfiguracoes() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaConfiguracoes)
        }
    }

    internal fun navegarParaBackup() {
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaBackup)
        }
    }

    internal fun navegarParaEditarJornada() {
        val empregoId = _uiState.value.empregoAtivo?.id ?: return
        viewModelScope.launch {
            _uiEvent.emit(HomeUiEvent.NavegarParaEditarJornada(empregoId))
        }
    }

    internal fun limparErro() {
        _uiState.update { it.copy(erro = null) }
    }
}
