// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/components/CompartilharDiaViewModel.kt
package br.com.tlmacedo.meuponto.presentation.screen.home.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.tlmacedo.meuponto.domain.model.DadosCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.model.OpcoesCompartilhamentoDia
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.usecase.ponto.GerarTextoCompartilhamentoDiaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Guarda as caixas da folha "Compartilhar o dia". Existe à parte do HomeViewModel porque
 * HomeUiState/HomeScreen estão no teto da catraca de tamanho (CHM-20261110-DED31C20).
 * Cada alteração é gravada na hora: a próxima abertura já vem com a última escolha.
 */
@HiltViewModel
class CompartilharDiaViewModel @Inject constructor(
    private val preferencias: PreferenciasRepository,
    private val gerarTexto: GerarTextoCompartilhamentoDiaUseCase
) : ViewModel() {

    private val _opcoes = MutableStateFlow<OpcoesCompartilhamentoDia?>(null)

    /** Nulo até as preferências carregarem. */
    val opcoes: StateFlow<OpcoesCompartilhamentoDia?> = _opcoes

    init {
        viewModelScope.launch {
            // Falha de leitura do DataStore não pode derrubar o app nem deixar a folha sem abrir:
            // cai nas opções padrão e registra o motivo (revisão final do CHM-20261110-DED31C20).
            _opcoes.value = runCatching { preferencias.obterOpcoesCompartilhamentoDia() }
                .onFailure { Timber.e(it, "evento=compartilhar_dia_ler_opcoes_falha usando_padrao=true") }
                .getOrElse { OpcoesCompartilhamentoDia() }
        }
    }

    /** Prévia da folha: o MESMO texto que será enviado, no idioma do app. */
    fun previa(dados: DadosCompartilhamentoDia, opcoes: OpcoesCompartilhamentoDia): String = gerarTexto(dados, opcoes)

    fun alterar(novas: OpcoesCompartilhamentoDia) {
        _opcoes.value = novas
        viewModelScope.launch {
            runCatching { preferencias.definirOpcoesCompartilhamentoDia(novas) }
                .onFailure { Timber.e(it, "evento=compartilhar_dia_salvar_opcoes_falha opcoes=$novas") }
        }
    }
}
